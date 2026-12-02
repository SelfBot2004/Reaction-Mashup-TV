package com.liskovsoft.smartyoutubetv2.common.exoplayer.other;

import android.media.audiofx.Equalizer;

/**
 * Optional equalizer attached to the active ExoPlayer audio session.
 *
 * Effects are disabled by default. The owner must release this object before
 * releasing or replacing the player/audio session.
 */
public final class PlaybackAudioEffects {
    private Equalizer mEqualizer;

    public PlaybackAudioEffects(int audioSessionId) {
        if (audioSessionId <= 0) {
            return;
        }

        try {
            mEqualizer = new Equalizer(0, audioSessionId);
            mEqualizer.setEnabled(false);
        } catch (RuntimeException ignored) {
            // Some TV audio HALs do not expose an attachable equalizer.
            release();
        }
    }

    public boolean isAvailable() {
        return mEqualizer != null;
    }

    public short getNumberOfBands() {
        try {
            return mEqualizer != null ? mEqualizer.getNumberOfBands() : 0;
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public short[] getBandLevelRange() {
        try {
            return mEqualizer != null ? mEqualizer.getBandLevelRange() : new short[] {0, 0};
        } catch (RuntimeException ignored) {
            return new short[] {0, 0};
        }
    }

    public int getCenterFrequency(short band) {
        try {
            return mEqualizer != null ? mEqualizer.getCenterFreq(band) : 0;
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public short getBandLevel(short band) {
        try {
            return mEqualizer != null ? mEqualizer.getBandLevel(band) : 0;
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public void setBandLevel(short band, short level) {
        if (mEqualizer == null || band < 0 || band >= getNumberOfBands()) {
            return;
        }

        short[] range = getBandLevelRange();
        short boundedLevel = (short) Math.max(range[0], Math.min(range[1], level));

        try {
            mEqualizer.setBandLevel(band, boundedLevel);
        } catch (RuntimeException ignored) {
            // Ignore device-specific audio-effect failures without affecting playback.
        }
    }

    public short getNumberOfPresets() {
        try {
            return mEqualizer != null ? mEqualizer.getNumberOfPresets() : 0;
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    public String getPresetName(short preset) {
        try {
            return mEqualizer != null && preset >= 0 && preset < getNumberOfPresets()
                    ? mEqualizer.getPresetName(preset) : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public void usePreset(short preset) {
        if (mEqualizer == null || preset < 0 || preset >= getNumberOfPresets()) {
            return;
        }

        try {
            mEqualizer.usePreset(preset);
        } catch (RuntimeException ignored) {
            // Ignore device-specific audio-effect failures without affecting playback.
        }
    }

    public void setEnabled(boolean enabled) {
        if (mEqualizer == null) {
            return;
        }

        try {
            mEqualizer.setEnabled(enabled);
        } catch (RuntimeException ignored) {
            // Ignore device-specific audio-effect failures without affecting playback.
        }
    }

    public boolean isEnabled() {
        if (mEqualizer == null) {
            return false;
        }

        try {
            return mEqualizer.getEnabled();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public void release() {
        if (mEqualizer == null) {
            return;
        }

        try {
            mEqualizer.setEnabled(false);
            mEqualizer.release();
        } catch (RuntimeException ignored) {
            // Best-effort cleanup; player teardown must continue.
        } finally {
            mEqualizer = null;
        }
    }
}
