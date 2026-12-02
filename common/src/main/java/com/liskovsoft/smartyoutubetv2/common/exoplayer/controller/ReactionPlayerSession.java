package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import android.content.Context;

import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.ExoPlayerFactory;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.ui.PlayerView;

/**
 * Owns one independent reaction stream.
 *
 * The session deliberately does not own the original/master player. Its audio is
 * muted by default so creating a reaction cannot double the original soundtrack.
 * A caller supplies a prepared MediaSource and periodically aligns this session
 * to the original player's media position.
 *
 * This is playback infrastructure only; source discovery, offset estimation,
 * speech isolation and automatic drift correction are handled elsewhere.
 */
public final class ReactionPlayerSession {
    private static final long SEEK_CORRECTION_THRESHOLD_MS = 2_500L;
    private static final long SPEED_CORRECTION_THRESHOLD_MS = 300L;

    private final SimpleExoPlayer player;
    private PlayerView attachedView;
    private boolean muted = true;
    private float volume = 1.0f;
    private boolean released;

    public ReactionPlayerSession(Context context) {
        Context appContext = context.getApplicationContext();
        DefaultRenderersFactory renderersFactory = new DefaultRenderersFactory(appContext);
        DefaultTrackSelector trackSelector =
                new DefaultTrackSelector(new AdaptiveTrackSelection.Factory());
        // Reactions are secondary tiles, so cap their decode cost. The original
        // SmartTube master remains at its own selected quality.
        trackSelector.setParameters(trackSelector.buildUponParameters()
                .setMaxVideoSize(854, 480)
                .setMaxVideoBitrate(1_500_000)
                .build());

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(8_000, 20_000, 1_000, 2_000)
                .setBackBuffer(0, false)
                .createDefaultLoadControl();

        player = ExoPlayerFactory.newSimpleInstance(
                appContext,
                renderersFactory,
                trackSelector,
                loadControl);

        player.setVolume(0.0f);
        player.setPlayWhenReady(false);
    }

    /** Attach this independent stream to its own ExoPlayer PlayerView. */
    public void attach(PlayerView view) {
        ensureActive();
        if (attachedView != null && attachedView != view) {
            attachedView.setPlayer(null);
        }
        attachedView = view;
        if (attachedView != null) {
            attachedView.setUseController(false);
            attachedView.setPlayer(player);
        }
    }

    /** Prepare a reaction source. Playback remains paused until explicitly started. */
    public void prepare(MediaSource source) {
        ensureActive();
        if (source == null) {
            throw new IllegalArgumentException("Reaction MediaSource must not be null");
        }
        player.setPlayWhenReady(false);
        player.prepare(source);
    }

    public long getPositionMs() {
        return released ? -1L : player.getCurrentPosition();
    }

    public int getPlaybackState() {
        return released ? Player.STATE_IDLE : player.getPlaybackState();
    }

    public boolean isReady() {
        return !released && player.getPlaybackState() == Player.STATE_READY;
    }

    public void setMuted(boolean shouldMute) {
        ensureActive();
        muted = shouldMute;
        player.setVolume(muted ? 0.0f : volume);
    }

    public boolean isMuted() {
        return muted;
    }

    /** Current commentary gain, independent of the mute state. */
    public float getVolume() {
        return volume;
    }

    /** Set commentary gain from 0.0 (silent) to 1.0 (normal player volume). */
    public void setVolume(float value) {
        ensureActive();
        volume = Math.max(0.0f, Math.min(1.0f, value));
        if (!muted) {
            player.setVolume(volume);
        }
    }

    /**
     * Align this reaction to the master timeline.
     *
     * offsetMs is the reaction's source-time offset relative to the master:
     * targetPosition = masterPosition + offsetMs. Large corrections use a seek;
     * small differences are left alone to avoid constant seek churn.
     */
    public void syncToMaster(long masterPositionMs, long offsetMs, boolean masterPlaying) {
        syncToMaster(masterPositionMs, offsetMs, masterPlaying, 1.0f);
    }

    /**
     * Follow the master clock. Moderate drift is corrected with a small temporary
     * playback-rate adjustment; large drift is corrected with a seek. The master
     * player's requested speed is preserved as the baseline.
     */
    public void syncToMaster(long masterPositionMs, long offsetMs,
                             boolean masterPlaying, float masterSpeed) {
        ensureActive();
        if (masterPositionMs < 0L || player.getPlaybackState() != Player.STATE_READY) {
            player.setPlayWhenReady(false);
            return;
        }

        long targetPositionMs = Math.max(0L, masterPositionMs + offsetMs);
        long currentPositionMs = player.getCurrentPosition();
        long driftMs = targetPositionMs - currentPositionMs;
        float safeMasterSpeed = masterSpeed > 0.0f ? masterSpeed : 1.0f;

        if (Math.abs(driftMs) > SEEK_CORRECTION_THRESHOLD_MS) {
            // Avoid repeated seeks for small timing differences; seek only when
            // the two timelines are visibly out of step.
            player.seekTo(targetPositionMs);
            setPlaybackSpeedIfChanged(safeMasterSpeed);
        } else if (Math.abs(driftMs) > SPEED_CORRECTION_THRESHOLD_MS) {
            float correction = driftMs > 0L ? 1.02f : 0.98f;
            setPlaybackSpeedIfChanged(safeMasterSpeed * correction);
        } else {
            setPlaybackSpeedIfChanged(safeMasterSpeed);
        }

        if (player.getPlayWhenReady() != masterPlaying) {
            player.setPlayWhenReady(masterPlaying);
        }
    }

    private void setPlaybackSpeedIfChanged(float speed) {
        float current = player.getPlaybackParameters().speed;
        if (Math.abs(current - speed) > 0.005f) {
            player.setPlaybackParameters(new PlaybackParameters(speed, 1.0f));
        }
    }

    /** Pause this reaction without releasing its decoder or buffered media. */
    public void pause() {
        if (!released) {
            player.setPlayWhenReady(false);
        }
    }

    public void release() {
        if (released) {
            return;
        }
        released = true;
        if (attachedView != null) {
            attachedView.setPlayer(null);
            attachedView = null;
        }
        player.release();
    }

    private void ensureActive() {
        if (released) {
            throw new IllegalStateException("ReactionPlayerSession has been released");
        }
    }
}
