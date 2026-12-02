package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

/** Static headroom policy for the combined reaction-commentary bus. */
final class ReactionAudioMixPolicy {
    private ReactionAudioMixPolicy() {
    }

    static float scaleForTotalGain(float totalRequestedGain, float maximumBusGain) {
        if (Float.isNaN(totalRequestedGain) || Float.isInfinite(totalRequestedGain)
                || totalRequestedGain <= 0.0f) {
            return 1.0f;
        }
        if (Float.isNaN(maximumBusGain) || Float.isInfinite(maximumBusGain)
                || maximumBusGain <= 0.0f) {
            return 0.0f;
        }
        float maximum = Math.min(1.0f, maximumBusGain);
        return totalRequestedGain > maximum ? maximum / totalRequestedGain : 1.0f;
    }
}