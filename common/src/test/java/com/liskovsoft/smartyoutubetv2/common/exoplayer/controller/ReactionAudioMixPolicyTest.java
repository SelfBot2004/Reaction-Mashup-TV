package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ReactionAudioMixPolicyTest {
    @Test
    public void leavesCommentaryGainUnchangedBelowBusLimit() {
        assertEquals(1.0f, ReactionAudioMixPolicy.scaleForTotalGain(0.4f, 0.65f), 0.0001f);
    }

    @Test
    public void scalesCombinedCommentaryToBusLimit() {
        assertEquals(0.325f, ReactionAudioMixPolicy.scaleForTotalGain(2.0f, 0.65f), 0.0001f);
    }

    @Test
    public void handlesZeroAndInvalidInputsSafely() {
        assertEquals(1.0f, ReactionAudioMixPolicy.scaleForTotalGain(0.0f, 0.65f), 0.0001f);
        assertEquals(1.0f, ReactionAudioMixPolicy.scaleForTotalGain(Float.NaN, 0.65f), 0.0001f);
        assertEquals(0.0f, ReactionAudioMixPolicy.scaleForTotalGain(1.0f, 0.0f), 0.0001f);
    }
}