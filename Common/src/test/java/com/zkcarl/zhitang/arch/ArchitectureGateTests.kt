package com.zkcarl.zhitang.arch

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hard gate of plan §2.3 (docs/architecture/direction.md). Five checks whose direction is
 * never in doubt, each scanned directly from sources rather than through a shell script — a
 * broken grep in a bash gate reports "0, all clean" silently; a broken scan here just finds
 * fewer files, which [theScansActuallySeeSourceFiles] catches.
 *
 * Four of the five start from a nonzero count and use a shrink-only allow-list, the same
 * mechanism as [NoDuplicateFqnTest]: a new violation, or a stale line for one already fixed,
 * fails the build. The fifth (`fallbackToDestructiveMigration`) is already at zero and stays
 * there with no allow-list.
 *
 * Deliberately not here: duplicate mobile/wear FQNs (already guarded by [NoDuplicateFqnTest] —
 * counting it twice would mean two gates to update for one fix), and the broad per-file/per-line
 * counters the previous version of this gate used (`Applic.`/`Natives.` touched anywhere,
 * root-package line count, ...). Those move where every PR can see them without blocking one:
 * `scripts/arch-metrics.sh --print`, run in CI as a report step that never fails the build.
 */
class ArchitectureGateTests {

    private val moduleRoot = File("").absoluteFile.let { working ->
        generateSequence(working) { it.parentFile }
            .firstOrNull { File(it, "src/main/java/com/zkcarl/zhitang/MessageSender.kt").exists() }
            ?: working
    }

    private fun allowlist(name: String): Set<String> =
        File(moduleRoot, "src/test/resources/arch/$name").readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toSet()

    /** Files under `src/main`, `src/mobile`, `src/wear` that declare a `@Composable`. */
    private fun composableFiles(): List<File> =
        listOf("main", "mobile", "wear").flatMap { flavor ->
            File(moduleRoot, "src/$flavor/java").walkTopDown()
                .filter { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
                .filter { it.readText().contains("@Composable") }
                .toList()
        }

    private fun relativePath(file: File): String = file.relativeTo(moduleRoot).invariantSeparatorsPath

    /**
     * A shrink-only gate: [violating] must be a subset of the allow-list, and the allow-list
     * must not name anything outside [violating] — a fixed pair left in the list would stop the
     * gate noticing if the same violation came back.
     */
    private fun assertShrinkOnly(violating: Set<String>, allowlistFile: String, describe: String) {
        val allowed = allowlist(allowlistFile)
        val new = (violating - allowed).sorted()
        val stale = (allowed - violating).sorted()
        assertTrue(
            "new $describe: $new. Either remove the cause, or add it to $allowlistFile with a reason.",
            new.isEmpty(),
        )
        assertTrue(
            "$allowlistFile lists $stale as $describe, but they no longer are. Remove them — the " +
                "list may only shrink, and a stale line hides the violation coming back.",
            stale.isEmpty(),
        )
    }

    @Test
    fun composablesDoNotGrowInCallsToNatives() {
        val violating = composableFiles().filter { it.readText().contains("Natives.") }
            .map(::relativePath).toSet()
        assertShrinkOnly(violating, "composable-natives-allowlist.txt", "Composables calling Natives.*")
    }

    @Test
    fun composablesDoNotGrowInCallsToApplic() {
        val violating = composableFiles().filter { it.readText().contains("Applic.") }
            .map(::relativePath).toSet()
        assertShrinkOnly(violating, "composable-applic-allowlist.txt", "Composables calling Applic.*")
    }

    @Test
    fun composablesDoNotGrowInDirectSharedPreferencesUse() {
        val violating = composableFiles().filter { it.readText().contains("SharedPreferences") }
            .map(::relativePath).toSet()
        assertShrinkOnly(
            violating,
            "composable-sharedprefs-allowlist.txt",
            "Composables touching SharedPreferences directly",
        )
    }

    /**
     * `Class.forName` from `src/main` into phone- or watch-only code (plan §6, Q1): each call
     * needs a ProGuard keep rule that only breaks in a minified build, and nothing in `src/main`
     * should know a variant class by name in the first place (plan P1).
     *
     * `Log.java`'s dynamic lookup is not a phone/watch bridge — it is not counted (direction.md
     * §2.3), so it is filtered out here rather than pinned in the allow-list forever.
     */
    @Test
    fun classForNameFromMainDoesNotGrow() {
        val violating = File(moduleRoot, "src/main/java").walkTopDown()
            .filter { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
            .filterNot { it.name == "Log.java" }
            .filter { it.readText().contains("Class.forName") }
            .map(::relativePath).toSet()
        assertShrinkOnly(violating, "class-forname-allowlist.txt", "Class.forName from src/main")
    }

    /**
     * `fallbackToDestructiveMigration` on a Room database silently drops the user's history on a
     * migration Room cannot run, instead of failing loudly. It is at zero today and has no
     * allow-list: the direction here is not "shrink toward zero", it is "never introduced".
     */
    @Test
    fun fallbackToDestructiveMigrationIsNeverUsed() {
        val hits = listOf("main", "mobile", "wear").flatMap { flavor ->
            File(moduleRoot, "src/$flavor/java").walkTopDown()
                .filter { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
                .filter { it.readText().contains("fallbackToDestructiveMigration") }
                .map(::relativePath)
        }
        assertTrue(
            "fallbackToDestructiveMigration found in: $hits. A migration that cannot run must fail " +
                "loudly, not silently drop the user's history — write a real Migration instead.",
            hits.isEmpty(),
        )
    }

    /**
     * Who may project a reading through the calibration model. The decision itself is written
     * out in more than one place today (#523), and every extra copy is a place where the
     * displayed value, the lane or the sensor can drift from the others.
     *
     * The list is the caller set as it stands, so this does not ask for a refactor first — it
     * asks that adding one be deliberate. Shrinking it is the point: the extraction moves the
     * surfaces onto the shared projection, and a stale line fails the build, so the list can
     * only get shorter on purpose.
     */
    @Test
    fun calibrationProjectionCallersStayAllowListed() {
        val violating = listOf("main", "mobile", "wear").flatMap { flavor ->
            File(moduleRoot, "src/$flavor/java").walkTopDown()
                .filter { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
                .filter { file ->
                    file.readLines().any { line ->
                        // A call, not the declaration, a doc line or a comment about it.
                        !line.trimStart().startsWith("//") &&
                            !line.trimStart().startsWith("*") &&
                            !line.trimStart().startsWith("/*") &&
                            !Regex("\\bfun\\s+getCalibratedValue").containsMatchIn(line) &&
                            Regex("getCalibratedValue\\s*\\(").containsMatchIn(line)
                    }
                }
                .map(::relativePath).toSet()
        }
        assertShrinkOnly(
            violating.toSet(),
            "calibration-projection-callers.txt",
            "getCalibratedValue call sites outside the allow-list",
        )
    }

    /**
     * Notify.java and MainActivity.java are the heaviest legacy surfaces. New screens such as
     * post-meal review and AGP stay in Compose; these two files may shrink, never grow.
     */
    @Test
    fun legacyViewHostsDoNotGrow() {
        val notify = File(moduleRoot, "src/main/java/com/zkcarl/zhitang/Notify.java").readLines().size
        val activity = File(moduleRoot, "src/main/java/com/zkcarl/zhitang/MainActivity.java").readLines().size
        // Ceiling tracks the island-home branch after alarm-window and Libre 3
        // handoff work; new screens still belong in Compose.
        assertTrue("Notify.java grew to $notify lines; put new UI in Compose instead", notify <= 6228)
        assertTrue("MainActivity.java grew to $activity lines; put new UI in Compose instead", activity <= 2501)
    }

    @Test
    fun postMealAndAgpSurfacesStayCompose() {
        val meal = File(moduleRoot, "src/mobile/java/com/zkcarl/zhitang/ui/journal/JournalCompose.kt").readText()
        val stats = File(moduleRoot, "src/mobile/java/com/zkcarl/zhitang/ui/stats/StatsScreen.kt").readText()
        assertTrue("post-meal review left Compose", meal.contains("MealHorizonReviewCard") && meal.contains("@Composable"))
        assertTrue("AGP left Compose", stats.contains("PatternTab.AGP") && stats.contains("@Composable"))
    }

    @Test
    fun theScansActuallySeeSourceFiles() {
        // If the source-set paths stop matching, every test above would pass by finding nothing
        // to compare — the same failure mode this gate exists to catch in application code.
        assertTrue("no @Composable files found", composableFiles().size > 50)
        val mainFileCount = File(moduleRoot, "src/main/java").walkTopDown()
            .count { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
        assertTrue("no src/main sources found", mainFileCount > 100)
    }

    private fun sourceFiles(): Sequence<File> =
        listOf("main", "mobile", "wear").asSequence().flatMap { flavor ->
            File(moduleRoot, "src/$flavor/java").walkTopDown()
                .filter { it.isFile && (it.name.endsWith(".kt") || it.name.endsWith(".java")) }
        }

    private fun countMatches(pattern: Regex): Int =
        sourceFiles().sumOf { pattern.findAll(it.readText()).count() }

    /**
     * Global mutable `object` singletons are normal for process-wide BLE state, but the count
     * must not keep climbing. Same shrink-or-hold idea as the allow-lists above: lower the
     * ceiling in the same PR that deletes one.
     *
     * Pattern matches [scripts/arch-metrics.sh] `metric_object_singletons`.
     */
    @Test
    fun objectSingletonsDoNotGrow() {
        val count = countMatches(
            Regex("""^[ \t]*(internal |private |public )*object [A-Za-z]""", RegexOption.MULTILINE),
        )
        assertTrue(
            "object singletons grew to $count (ceiling 693). Prefer constructor-injected state " +
                "or shrink an existing singleton in this PR, then lower the ceiling.",
            count <= 693,
        )
    }

    /** `@Suppress` / `@SuppressLint` / `@SuppressWarnings` — raise only with a documented reason. */
    @Test
    fun suppressAnnotationsDoNotGrow() {
        val count = countMatches(Regex("""@Suppress(?:Lint|Warnings)?\b"""))
        assertTrue(
            "@Suppress* annotations grew to $count (ceiling 220). Fix the warning or lower the " +
                "ceiling after deleting one.",
            count <= 220,
        )
    }

    @Test
    fun todoAndFixmeMarkersDoNotGrow() {
        val count = countMatches(Regex("""\b(?:TODO|FIXME)\b"""))
        assertTrue(
            "TODO/FIXME markers grew to $count (ceiling 31). Resolve one or turn it into a tracked " +
                "issue, then lower the ceiling.",
            count <= 31,
        )
    }

    /**
     * Java↔Kotlin / flavour seams. See docs/architecture/java-kotlin-bridges.md for when a
     * new `*Access.kt` / `*Bridge.kt` is allowed at all.
     */
    @Test
    fun accessAndBridgeFilesDoNotGrow() {
        val count = sourceFiles().count { it.name.endsWith("Access.kt") || it.name.endsWith("Bridge.kt") }
        assertTrue(
            "*Access.kt/*Bridge.kt files grew to $count (ceiling 58). Read " +
                "docs/architecture/java-kotlin-bridges.md before adding another; lower the " +
                "ceiling when one is deleted.",
            count <= 58,
        )
    }
}
