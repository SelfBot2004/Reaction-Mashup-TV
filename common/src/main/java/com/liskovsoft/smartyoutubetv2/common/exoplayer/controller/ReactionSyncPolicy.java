package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

/** Pure timing policy shared by reaction players and unit tests. */
final class ReactionSyncPolicy {
    static final long SEEK_THRESHOLD_MS = 2_500L;
    static final long SPEED_CORRECTION_THRESHOLD_MS = 300L;
    static final long SPEED_CORRECTION_RELEASE_THRESHOLD_MS = 150L;
    static final float MIN_CORRECTION_SPEED = 0.1f;
    static final float MAX_CORRECTION_SPEED = 4.0f;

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

    /** A finite VOD reaction cannot seek beyond its duration. */
    static boolean isAtOrBeyondDuration(long targetPositionMs, long durationMs) {
        return durationMs > 0L && targetPositionMs >= durationMs;
    }

    static float correctedSpeed(long driftMs, float masterSpeed) {
        return correctedSpeed(driftMs, masterSpeed, safeBaselineSpeed(masterSpeed));
    }

    /**
     * Applies a small timing correction with separate activation and release
     * thresholds. previousSpeed is the last requested reaction playback speed.
     */
    static float correctedSpeed(long driftMs, float masterSpeed, float previousSpeed) {
        float baseline = safeBaselineSpeed(masterSpeed);
        boolean wasFaster = previousSpeed > baseline + 0.005f;
        boolean wasSlower = previousSpeed < baseline - 0.005f;
        float corrected = baseline;

        if (driftMs > SPEED_CORRECTION_THRESHOLD_MS
                || (driftMs > SPEED_CORRECTION_RELEASE_THRESHOLD_MS && wasFaster)) {
            corrected = baseline * 1.02f;
        } else if (driftMs < -SPEED_CORRECTION_THRESHOLD_MS
                || (driftMs < -SPEED_CORRECTION_RELEASE_THRESHOLD_MS && wasSlower)) {
            corrected = baseline * 0.98f;
        }

        return Math.max(MIN_CORRECTION_SPEED, Math.min(MAX_CORRECTION_SPEED, corrected));
    }

    private static float safeBaselineSpeed(float masterSpeed) {
        float baseline = masterSpeed > 0.0f && !Float.isNaN(masterSpeed)
                && !Float.isInfinite(masterSpeed) ? masterSpeed : 1.0f;
        return Math.max(MIN_CORRECTION_SPEED, Math.min(MAX_CORRECTION_SPEED, baseline));
    }
}
