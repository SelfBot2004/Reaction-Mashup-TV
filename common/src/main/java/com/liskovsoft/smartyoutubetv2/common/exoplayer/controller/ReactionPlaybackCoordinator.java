package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import android.os.Handler;
import android.os.Looper;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Coordinates independent reaction players against SmartTube's existing
 * original-video player. The original remains the sole master clock.
 *
 * Call start() after the original is playing and stop()/release() when the
 * reaction wall closes. Sources and per-reaction offsets must be supplied by
 * the caller; this class does not discover or download videos.
 */
public final class ReactionPlaybackCoordinator {
    private static final long SYNC_INTERVAL_MS = 1_000L;

    private final PlayerEngine masterController;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<ReactionPlayerSession, Long> reactions = new LinkedHashMap<>();
    private boolean running;
    private boolean released;

    private final Runnable syncTask = new Runnable() {
        @Override
        public void run() {
            if (!running || released) {
                return;
            }
            synchronizeNow();
            handler.postDelayed(this, SYNC_INTERVAL_MS);
        }
    };

    public ReactionPlaybackCoordinator(PlayerEngine masterController) {
        if (masterController == null) {
            throw new IllegalArgumentException("Master player controller must not be null");
        }
        this.masterController = masterController;
    }

    /** Register a prepared reaction and its source-time offset from the original. */
    public void addReaction(ReactionPlayerSession session, long offsetMs) {
        ensureActive();
        if (session == null) {
            throw new IllegalArgumentException("Reaction session must not be null");
        }
        reactions.put(session, offsetMs);
        if (running) {
            synchronizeNow();
        }
    }

    /** Remove and release one reaction session. */
    public void removeReaction(ReactionPlayerSession session) {
        if (released || session == null) {
            return;
        }
        if (reactions.remove(session) != null) {
            session.release();
        }
    }

    /** Start periodic alignment to the original player's timeline. */
    public void start() {
        ensureActive();
        if (running) {
            return;
        }
        running = true;
        handler.removeCallbacks(syncTask);
        handler.post(syncTask);
    }

    /** Stop periodic alignment and pause all reaction streams while retaining sessions. */
    public void stop() {
        if (released) {
            return;
        }
        running = false;
        handler.removeCallbacks(syncTask);
        pause();
    }

    /** Pause all reaction streams without releasing their decoders. */
    public void pause() {
        if (released) {
            return;
        }
        for (ReactionPlayerSession session : reactions.keySet()) {
            session.pause();
        }
    }

    /** Re-align immediately after a master seek or timeline discontinuity. */
    public void synchronizeNow() {
        if (released) {
            return;
        }
        long masterPositionMs = masterController.getPositionMs();
        boolean masterPlaying = masterController.isPlaying();
        float masterSpeed = masterController.getSpeed();
        if (masterSpeed <= 0.0f) {
            masterSpeed = 1.0f;
        }

        for (Map.Entry<ReactionPlayerSession, Long> entry : reactions.entrySet()) {
            entry.getKey().syncToMaster(
                    masterPositionMs,
                    entry.getValue(),
                    masterPlaying,
                    masterSpeed);
        }
    }

    /** Stop the coordinator and release all reaction decoders and surfaces. */
    public void release() {
        if (released) {
            return;
        }
        released = true;
        running = false;
        handler.removeCallbacks(syncTask);
        for (ReactionPlayerSession session : reactions.keySet()) {
            session.release();
        }
        reactions.clear();
    }

    private void ensureActive() {
        if (released) {
            throw new IllegalStateException("ReactionPlaybackCoordinator has been released");
        }
    }
}
