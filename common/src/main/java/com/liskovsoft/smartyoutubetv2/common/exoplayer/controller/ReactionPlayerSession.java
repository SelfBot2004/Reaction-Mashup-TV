package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import android.content.Context;

import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.ExoPlaybackException;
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
    private final SimpleExoPlayer player;
    private final DefaultTrackSelector trackSelector;
    private PlayerView attachedView;
    private boolean muted = true;
    private float volume = 1.0f;
    private float mixGain = 1.0f;
    private boolean released;
    private float lastPlaybackSpeed = 1.0f;
    private Listener listener;

    public interface Listener {
        void onPlayerStateChanged(boolean playWhenReady, int playbackState);
        void onPlayerError(ExoPlaybackException error);
    }

    private final Player.EventListener playerEventListener = new Player.EventListener() {
        @Override
        public void onPlayerStateChanged(boolean playWhenReady, int playbackState) {
            if (listener != null) {
                listener.onPlayerStateChanged(playWhenReady, playbackState);
            }
        }

        @Override
        public void onPlayerError(ExoPlaybackException error) {
            if (listener != null) {
                listener.onPlayerError(error);
            }
        }
    };

    public ReactionPlayerSession(Context context) {
        Context appContext = context.getApplicationContext();
        DefaultRenderersFactory renderersFactory = new DefaultRenderersFactory(appContext);
        trackSelector = new DefaultTrackSelector(new AdaptiveTrackSelection.Factory());
        // Reactions are secondary tiles, so cap their decode cost. The original
        // SmartTube master remains at its own selected quality.
        trackSelector.setParameters(trackSelector.buildUponParameters()
                .setMaxVideoSize(854, 480)
                .setMaxVideoBitrate(1_500_000)
                .build());

        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(8_000, 20_000, 1_000, 2_000)
                .setBackBuffer(0, false)
                .setTargetBufferBytes(8 * 1024 * 1024)
                .createDefaultLoadControl();

        player = ExoPlayerFactory.newSimpleInstance(
                appContext,
                renderersFactory,
                trackSelector,
                loadControl);

        player.addListener(playerEventListener);
        player.setVolume(0.0f);
        player.setPlayWhenReady(false);
        setAudioRenderersDisabled(true);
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

    public boolean isPlaying() {
        return !released && player.getPlayWhenReady();
    }

    public void setListener(Listener listener) {
        ensureActive();
        this.listener = listener;
    }

    public void setMuted(boolean shouldMute) {
        ensureActive();
        muted = shouldMute;
        // Muting only the volume still decodes every reaction's audio stream.
        // Disable the audio renderer as well to preserve decoder/CPU headroom.
        setAudioRenderersDisabled(muted);
        player.setVolume(muted ? 0.0f : volume * mixGain);
    }

    /** Apply wall-wide commentary headroom without changing the user's level. */
    public void setMixGain(float value) {
        ensureActive();
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            value = 1.0f;
        }
        mixGain = Math.max(0.0f, Math.min(1.0f, value));
        if (!muted) {
            player.setVolume(volume * mixGain);
        }
    }

    private void setAudioRenderersDisabled(boolean disabled) {
        for (int i = 0; i < player.getRendererCount(); i++) {
            if (player.getRendererType(i) == C.TRACK_TYPE_AUDIO) {
                trackSelector.setParameters(
                        trackSelector.buildUponParameters()
                                .setRendererDisabled(i, disabled)
                                .build());
            }
        }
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
        if (Float.isNaN(value)) {
            value = 0.0f;
        } else if (Float.isInfinite(value)) {
            value = value > 0.0f ? 1.0f : 0.0f;
        }
        volume = Math.max(0.0f, Math.min(1.0f, value));
        if (!muted) {
            player.setVolume(volume * mixGain);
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
        if (masterPositionMs < 0L) {
            if (player.getPlayWhenReady()) player.setPlayWhenReady(false);
            return;
        }

        long targetPositionMs = ReactionSyncPolicy.targetPositionMs(masterPositionMs, offsetMs);
        int playbackState = player.getPlaybackState();
        long durationMs = player.getDuration();

        // A shorter reaction must park at its end instead of issuing the same
        // impossible seek every sync tick. If the master later seeks backwards,
        // restart the ended VOD reaction at the corresponding source position.
        if (ReactionSyncPolicy.isAtOrBeyondDuration(targetPositionMs, durationMs)) {
            if (playbackState != Player.STATE_ENDED && durationMs > 0L) {
                player.seekTo(durationMs);
            }
            if (player.getPlayWhenReady()) {
                player.setPlayWhenReady(false);
            }
            return;
        }

        if (playbackState == Player.STATE_ENDED) {
            // Only finite-duration sources can be safely restarted after ending.
            if (durationMs > 0L) {
                player.seekTo(targetPositionMs);
                setPlaybackSpeedIfChanged(masterSpeed);
                if (player.getPlayWhenReady() != masterPlaying) {
                    player.setPlayWhenReady(masterPlaying);
                }
            }
            return;
        }

        if (playbackState != Player.STATE_READY) {
            if (playbackState == Player.STATE_BUFFERING) {
                if (player.getPlayWhenReady() != masterPlaying) {
                    player.setPlayWhenReady(masterPlaying);
                }
            } else if (player.getPlayWhenReady()) {
                player.setPlayWhenReady(false);
            }
            return;
        }

        long currentPositionMs = player.getCurrentPosition();
        long driftMs = targetPositionMs - currentPositionMs;

        if (ReactionSyncPolicy.shouldSeek(driftMs)) {
            // Avoid repeated seeks for small timing differences; seek only when
            // the two timelines are visibly out of step.
            player.seekTo(targetPositionMs);
            setPlaybackSpeedIfChanged(ReactionSyncPolicy.correctedSpeed(0L, masterSpeed));
        } else {
            setPlaybackSpeedIfChanged(
                    ReactionSyncPolicy.correctedSpeed(driftMs, masterSpeed, lastPlaybackSpeed));
        }

        if (player.getPlayWhenReady() != masterPlaying) {
            player.setPlayWhenReady(masterPlaying);
        }
    }

    private void setPlaybackSpeedIfChanged(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed) || speed <= 0.0f) {
            speed = 1.0f;
        }
        lastPlaybackSpeed = speed;
        float current = player.getPlaybackParameters().speed;
        if (Float.isNaN(current) || Math.abs(current - speed) > 0.005f) {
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
        player.removeListener(playerEventListener);
        listener = null;
        player.release();
    }

    private void ensureActive() {
        if (released) {
            throw new IllegalStateException("ReactionPlayerSession has been released");
        }
    }
}
