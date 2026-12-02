package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReactionSyncPolicyTest {
    @Test
    public void appliesPositiveAndNegativeOffsets() {
        assertEquals(15_000L, ReactionSyncPolicy.targetPositionMs(10_000L, 5_000L));
        assertEquals(5_000L, ReactionSyncPolicy.targetPositionMs(10_000L, -5_000L));
        assertEquals(0L, ReactionSyncPolicy.targetPositionMs(1_000L, -5_000L));
    }

    @Test
    public void invalidMasterPositionRemainsInvalid() {
        assertEquals(-1L, ReactionSyncPolicy.targetPositionMs(-1L, 2_000L));
    }

    @Test
    public void seeksOnlyForLargeDrift() {
        assertFalse(ReactionSyncPolicy.shouldSeek(2_500L));
        assertFalse(ReactionSyncPolicy.shouldSeek(-2_500L));
        assertTrue(ReactionSyncPolicy.shouldSeek(2_501L));
        assertTrue(ReactionSyncPolicy.shouldSeek(-2_501L));
    }

    @Test
    public void appliesSmallSpeedCorrectionAndRejectsInvalidMasterSpeed() {
        assertEquals(1.02f, ReactionSyncPolicy.correctedSpeed(1_000L, 1.0f), 0.0001f);
        assertEquals(0.98f, ReactionSyncPolicy.correctedSpeed(-1_000L, 1.0f), 0.0001f);
        assertEquals(1.0f, ReactionSyncPolicy.correctedSpeed(0L, Float.NaN), 0.0001f);
        assertEquals(1.0f, ReactionSyncPolicy.correctedSpeed(0L, Float.POSITIVE_INFINITY), 0.0001f);
        assertEquals(1.0f, ReactionSyncPolicy.correctedSpeed(0L, -2.0f), 0.0001f);
    }

    @Test
    public void capsExtremeMasterPlaybackSpeedsBeforeCorrection() {
        assertEquals(4.0f, ReactionSyncPolicy.correctedSpeed(1_000L, Float.MAX_VALUE), 0.0001f);
    }

    @Test
    public void usesSeparateActivationAndReleaseThresholdsToAvoidOscillation() {
        assertEquals(1.02f, ReactionSyncPolicy.correctedSpeed(301L, 1.0f, 1.0f), 0.0001f);
        assertEquals(1.02f, ReactionSyncPolicy.correctedSpeed(200L, 1.0f, 1.02f), 0.0001f);
        assertEquals(1.0f, ReactionSyncPolicy.correctedSpeed(150L, 1.0f, 1.02f), 0.0001f);

        assertEquals(0.98f, ReactionSyncPolicy.correctedSpeed(-301L, 1.0f, 1.0f), 0.0001f);
        assertEquals(0.98f, ReactionSyncPolicy.correctedSpeed(-200L, 1.0f, 0.98f), 0.0001f);
        assertEquals(1.0f, ReactionSyncPolicy.correctedSpeed(-150L, 1.0f, 0.98f), 0.0001f);
    }

    @Test
    public void clampsOffsetsWhenTheTimelineWouldOverflow() {
        assertEquals(Long.MAX_VALUE,
                ReactionSyncPolicy.targetPositionMs(Long.MAX_VALUE - 1_000L, 5_000L));
        assertEquals(0L, ReactionSyncPolicy.targetPositionMs(500L, -1_000L));
    }

    @Test
    public void recognisesFiniteReactionEndWithoutTreatingUnknownDurationAsEnded() {
        assertTrue(ReactionSyncPolicy.isAtOrBeyondDuration(100_000L, 100_000L));
        assertTrue(ReactionSyncPolicy.isAtOrBeyondDuration(120_000L, 100_000L));
        assertFalse(ReactionSyncPolicy.isAtOrBeyondDuration(99_999L, 100_000L));
        assertFalse(ReactionSyncPolicy.isAtOrBeyondDuration(120_000L, -1L));
    }
}
