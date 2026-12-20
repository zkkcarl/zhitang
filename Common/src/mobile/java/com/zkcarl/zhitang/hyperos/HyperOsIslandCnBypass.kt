package com.zkcarl.zhitang.hyperos

import android.content.Context
import android.os.IBinder
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.shizuku.ShizukuAccess
import com.zkcarl.zhitang.shizuku.ShizukuShell
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.util.concurrent.ConcurrentHashMap

/**
 * CN HyperOS Focus gate used by 1.2.110:
 * keep XMSF alive, briefly deny its networking, post, then restore.
 * Binder firewall first; shell connectivity commands if the binder path fails.
 */
object HyperOsIslandCnBypass {
    private const val LOG_ID = "HyperOsIslandCn"
    private const val XMSF_PACKAGE = "com.xiaomi.xmsf"
    private val FIREWALL_CHAINS = intArrayOf(9, 1, 2, 3)
    private const val RULE_ALLOW = 0
    private const val RULE_DENY = 2
    private const val GATE_SETTLE_MS = 50L
    private const val RESTORE_AFTER_MS = 1_000L

    private val mutex = Mutex()
    private val hooked = ConcurrentHashMap<String, Any>()

    data class GateResult(val gated: Boolean, val detail: String)

    suspend fun <T> withBypass(context: Context, block: suspend () -> T): Pair<T, GateResult> {
        if (!ShizukuAccess.isReady()) {
            return block() to GateResult(false, "shizuku-not-ready")
        }
        return mutex.withLock {
            val uid = xmsfUid(context)
            if (uid == null) {
                return@withLock block() to GateResult(false, "xmsf-missing")
            }
            runCatching {
                ShizukuShell.exec("cmd package resolve-activity --brief $XMSF_PACKAGE")
            }
            val gate = runCatching {
                setUidNetworking(uid, enabled = false)
            }.getOrElse { binderError ->
                Log.w(LOG_ID, "binder gate failed: ${binderError.message}")
                runCatching {
                    shellGateXmsf(enabled = false)
                }.getOrElse { shellError ->
                    GateResult(
                        false,
                        "gate-fail:binder=${binderError.message};shell=${shellError.message}",
                    )
                }
            }
            try {
                if (gate.gated) delay(GATE_SETTLE_MS)
                val value = block()
                value to gate
            } finally {
                if (gate.gated) {
                    // Restore even if the posting coroutine is cancelled.
                    withContext(NonCancellable) {
                        delay(RESTORE_AFTER_MS)
                        runCatching {
                            if (gate.detail.startsWith("shell-")) {
                                shellGateXmsf(enabled = true)
                            } else {
                                setUidNetworking(uid, enabled = true)
                            }
                        }.onFailure { Log.w(LOG_ID, "XMSF restore failed: ${it.message}") }
                            .onSuccess { Log.i(LOG_ID, "XMSF networking restored uid=$uid") }
                    }
                }
            }
        }
    }

    private fun xmsfUid(context: Context): Int? =
        runCatching {
            context.packageManager.getPackageUid(XMSF_PACKAGE, 0)
        }.getOrNull()

    private fun shellGateXmsf(enabled: Boolean): GateResult {
        if (!enabled) {
            for (cmd in listOf(
                "cmd connectivity set-chain3-enabled true",
                "cmd connectivity firewall set-chain-enabled 9 true",
            )) {
                val result = ShizukuShell.exec(cmd)
                if (result.ok) {
                    Log.i(LOG_ID, "shell ok: $cmd")
                } else {
                    Log.w(LOG_ID, "shell fail: $cmd exit=${result.exitCode}")
                }
            }
        }
        val networking = if (enabled) "true" else "false"
        val restrict = if (enabled) "false" else "true"
        val commands = listOf(
            "cmd connectivity set-package-networking-enabled $networking $XMSF_PACKAGE",
            "cmd connectivity set-package-networking-enabled $XMSF_PACKAGE $networking",
            "cmd netpolicy set restrict-background-blacklist $restrict $XMSF_PACKAGE",
        )
        for (cmd in commands) {
            val result = ShizukuShell.exec(cmd)
            if (result.ok) {
                Log.i(LOG_ID, "shell networking=$enabled via $cmd")
                return GateResult(true, "shell-cmd-connectivity net=$enabled")
            }
            Log.w(LOG_ID, "shell fail: $cmd exit=${result.exitCode}")
        }
        val chain = ShizukuShell.exec(
            "service call connectivity 86 i32 9 i32 ${if (enabled) 0 else 1}",
        )
        if (chain.ok) {
            Log.i(LOG_ID, "shell service-call chain ok")
            return GateResult(true, "shell-service-call-chain net=$enabled")
        }
        throw IllegalStateException("shell gate failed exit=${chain.exitCode}")
    }

    private fun setUidNetworking(uid: Int, enabled: Boolean): GateResult {
        val rule = if (enabled) RULE_ALLOW else RULE_DENY
        val errors = ArrayList<String>(4)
        val backends = listOf(
            Context.CONNECTIVITY_SERVICE to "android.net.IConnectivityManager\$Stub",
            "network_management" to "android.os.INetworkManagementService\$Stub",
        )
        for ((service, stub) in backends) {
            runCatching {
                val svc = hookedService(service, stub)
                val used = applyUidRule(svc, uid, rule, enableChain = !enabled)
                Log.i(
                    LOG_ID,
                    "XMSF uid=$uid networking=${if (enabled) "on" else "off"} via $service ($used)",
                )
                return GateResult(true, "$service:$used")
            }.onFailure { errors += "${service.substringBefore('.')}:${it.message}" }
        }
        runCatching {
            val cm = hookedService(
                Context.CONNECTIVITY_SERVICE,
                "android.net.IConnectivityManager\$Stub",
            )
            val names = cm.javaClass.methods
                .filter { it.name.contains("Firewall", ignoreCase = true) }
                .joinToString(";") { "${it.name}/${it.parameterCount}" }
            Log.w(LOG_ID, "firewall methods on Connectivity: $names")
        }
        throw IllegalStateException(errors.joinToString(" | "))
    }

    private fun applyUidRule(svc: Any, uid: Int, rule: Int, enableChain: Boolean): String {
        val attempts = ArrayList<String>()
        if (enableChain) {
            for (chain in FIREWALL_CHAINS) {
                runCatching {
                    invokeFlexible(svc, listOf("setFirewallChainEnabled"), chain, true)
                    attempts += "chainEnabled($chain)"
                }
            }
        }
        for (chain in FIREWALL_CHAINS) {
            runCatching {
                invokeFlexible(
                    svc,
                    listOf("setUidFirewallRule", "setFirewallUidRule"),
                    chain,
                    uid,
                    rule,
                )
                return (attempts + "uidRule($chain)").joinToString("+")
            }.onFailure { attempts += "uidRule($chain):${it.message}" }
        }
        runCatching {
            invokeFlexible(svc, listOf("setUidFirewallRule", "setFirewallUidRule"), uid, rule)
            return (attempts + "uidRule2").joinToString("+")
        }.onFailure { attempts += "uidRule2:${it.message}" }
        throw IllegalStateException(attempts.joinToString(" | "))
    }

    private fun hookedService(serviceName: String, stubClassName: String): Any {
        hooked[stubClassName]?.let { return it }
        synchronized(this) {
            hooked[stubClassName]?.let { return it }
            val original: IBinder = SystemServiceHelper.getSystemService(serviceName)
                ?: throw IllegalStateException("$serviceName binder null")
            val wrapper: IBinder = ShizukuBinderWrapper(original)
            val stub = Class.forName(stubClassName)
            val asInterface = stub.getMethod("asInterface", IBinder::class.java)
            val hookedSvc = asInterface.invoke(null, wrapper)
                ?: throw IllegalStateException("$stubClassName.asInterface null")
            hooked[stubClassName] = hookedSvc
            return hookedSvc
        }
    }

    private fun invokeFlexible(target: Any, names: List<String>, vararg args: Any): String {
        val candidates = target.javaClass.methods.filter {
            it.name in names && it.parameterCount == args.size
        }
        if (candidates.isEmpty()) {
            throw NoSuchMethodException(
                "${names.joinToString("|")}/${args.size} on ${target.javaClass.name}",
            )
        }
        var last: Throwable? = null
        for (method in candidates) {
            try {
                method.isAccessible = true
                val adapted = Array(args.size) { i ->
                    adaptArg(method.parameterTypes[i], args[i])
                }
                method.invoke(target, *adapted)
                return method.name
            } catch (t: Throwable) {
                last = t.cause ?: t
            }
        }
        throw last ?: NoSuchMethodException(names.joinToString("|"))
    }

    private fun adaptArg(expected: Class<*>, arg: Any): Any = when {
        expected == Int::class.javaPrimitiveType && arg is Int -> arg
        expected == Boolean::class.javaPrimitiveType && arg is Boolean -> arg
        expected == Boolean::class.javaPrimitiveType && arg is Number -> arg.toInt() != 0
        expected == Int::class.javaPrimitiveType && arg is Boolean -> if (arg) 1 else 0
        expected == Integer::class.java && arg is Int -> arg
        else -> arg
    }
}
