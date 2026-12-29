package com.zkcarl.zhitang.xiaomi

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * Reads the identity an install command needs. Firmware and unknown files are rejected.
 */
object XiaomiBandPackage {
    private val FACE_MAGIC = byteArrayOf(0x5A, 0xA5.toByte(), 0x34, 0x12)
    private const val FACE_ID_AT = 0x28
    private const val FACE_ID_LEN = 9
    const val MAX_BYTES = 8 * 1024 * 1024

    enum class Kind { RPK, WATCHFACE }

    data class Info(
        val kind: Kind,
        val id: String,
        val versionCode: Int,
        val bytes: ByteArray,
    )

    fun inspect(bytes: ByteArray): Info {
        require(bytes.isNotEmpty()) { "empty" }
        require(bytes.size <= MAX_BYTES) { "too large" }
        faceId(bytes)?.let { id ->
            return Info(Kind.WATCHFACE, id, 0, bytes)
        }
        rpkInfo(bytes)?.let { return it }
        throw IllegalArgumentException("not an rpk or watch face")
    }

    fun faceId(bytes: ByteArray): String? {
        if (bytes.size < FACE_ID_AT + FACE_ID_LEN) return null
        for (i in FACE_MAGIC.indices) {
            if (bytes[i] != FACE_MAGIC[i]) return null
        }
        val id = String(bytes, FACE_ID_AT, FACE_ID_LEN, Charsets.US_ASCII)
        return if (id.length == FACE_ID_LEN && id.all { it in '0'..'9' }) id else null
    }

    private fun rpkInfo(bytes: ByteArray): Info? {
        if (bytes.size < 4 || bytes[0] != 'P'.code.toByte() || bytes[1] != 'K'.code.toByte()) return null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "manifest.json" || entry.name.endsWith("/manifest.json")) {
                    val text = zip.readBytes().toString(Charsets.UTF_8)
                    val pkg = Regex("\"package\"\\s*:\\s*\"([^\"]+)\"").find(text)?.groupValues?.get(1).orEmpty()
                    val version = Regex("\"versionCode\"\\s*:\\s*(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull()
                    if (pkg.isNotEmpty() && version != null && version > 0) {
                        return Info(Kind.RPK, pkg, version, bytes)
                    }
                    return null
                }
            }
        }
        return null
    }
}
