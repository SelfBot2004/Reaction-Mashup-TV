package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

/** Pure timing policy shared by reaction players and unit tests. */
final class ReactionSyncPolicy {
    static final long SEEK_THRESHOLD_MS = 2_500L;
    static final long SPEED_CORRECTION_THRESHOLD_MS = 300L;

    private ReactionSyncPolicy() {
    }

    static long targetPositionMs(long masterPositionMs, long offsetMs) {
        if (masterPositionMs < 0L) return -1L;
        long target = masterPositionMs + offsetMs;
        if (offsetMs > 0L && target < masterPositionMs) return Long.MAX_VALUE;
        if (offsetMs < 0L && target > masterPositionMs) return 0L;
        return Math.max(0L, target);
    }

    static boolean shouldSeek(long driftMs) {
        return driftMs > SEEK_THRESHOLD_MS || driftMs < -SEEK_THRESHOLD_MS;
    }

    static float correctedSpeed(long driftMs, float masterSpeed) {
        float baseline = masterSpeed > 0.0f && !Float.isNaN(masterSpeed)
                && !Float.isInfinite(masterSpeed) ? masterSpeed : 1.0f;
        if (driftMs <= SPEED_CORRECTION_THRESHOLD_MS
                && driftMs >= -SPEED_CORRECTION_THRESHOLD_MS) return baseline;
        return baseline * (driftMs > 0L ? 1.02f : 0.98f);
    }
}
