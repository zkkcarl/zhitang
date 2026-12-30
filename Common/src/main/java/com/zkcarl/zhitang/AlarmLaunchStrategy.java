package com.zkcarl.zhitang;

/** Pure launch ordering used by Notify and unit tests. */
final class AlarmLaunchStrategy {
    private AlarmLaunchStrategy() {
    }

    static boolean shouldAttemptDirectStart() {
        return true;
    }

    static boolean shouldQueueBackup(boolean directStartIsReliable) {
        return !directStartIsReliable;
    }

    /**
     * Alarm mode may skip the heads-up notification only when the window is actually
     * expected to open. A background or OEM-blocked start is not that case.
     */
    static boolean isWindowExpected(boolean startedOrQueued, boolean directStartIsReliable, boolean wearable) {
        return startedOrQueued && (directStartIsReliable || wearable);
    }
}
