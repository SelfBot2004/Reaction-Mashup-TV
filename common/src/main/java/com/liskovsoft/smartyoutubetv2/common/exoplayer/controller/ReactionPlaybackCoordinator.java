package com.liskovsoft.smartyoutubetv2.common.exoplayer.controller;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Coordinates independent reaction players against SmartTube's existing
 * original-video player. The original remains the sole master clock.
 *
 * Call start() after the original is playing and stop()/release() when the
 * reaction wall closes. Sources and per-reaction offsets must be supplied by
 * the caller; this class does not discover or download videos.
 */
public final class ReactionPlaybackCoordinator {
    private static final long SYNC_INTERVAL_MS = 500L;

    private final PlayerEngine masterController;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<ReactionPlayerSession, Long> reactions = new LinkedHashMap<>();
    private final Set<ReactionPlayerSession> sessionsWithSyncErrors = new HashSet<>();
    private boolean running;
    private boolean released;
    private boolean masterReadFailureLogged;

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
            sessionsWithSyncErrors.remove(session);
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
        for (ReactionPlayerSession session : new ArrayList<>(reactions.keySet())) {
            try {
                session.pause();
            } catch (RuntimeException error) {
                if (sessionsWithSyncErrors.add(session)) {
                    Log.e("ReactionPlaybackCoordinator",
                            "Unable to pause a reaction session", error);
                }
            }
        }
    }

    /** Re-align immediately after a master seek or timeline discontinuity. */
    public void synchronizeNow() {
        if (released) {
            return;
        }

        final long masterPositionMs;
        final boolean masterPlaying;
        final float masterSpeed;
        try {
            if (!masterController.containsMedia()) {
                pause();
                return;
            }
            masterPositionMs = masterController.getPositionMs();
            masterPlaying = masterController.isPlaying();
            masterSpeed = masterController.getSpeed();
            masterReadFailureLogged = false;
        } catch (RuntimeException error) {
            pause();
            if (!masterReadFailureLogged) {
                Log.e("ReactionPlaybackCoordinator",
                        "Unable to read the master playback clock; reactions paused", error);
                masterReadFailureLogged = true;
            }
            return;
        }

        // Work from a snapshot so teardown or listener callbacks cannot invalidate
        // the iterator while the remaining reactors are being synchronised.
        for (Map.Entry<ReactionPlayerSession, Long> entry
                : new ArrayList<>(reactions.entrySet())) {
            ReactionPlayerSession session = entry.getKey();
            try {
                session.syncToMaster(
                        masterPositionMs,
                        entry.getValue(),
                        masterPlaying,
                        masterSpeed);
                sessionsWithSyncErrors.remove(session);
            } catch (RuntimeException error) {
                try {
                    session.pause();
                } catch (RuntimeException ignored) {
                    // Keep isolating the failed session from the other players.
                }
                if (sessionsWithSyncErrors.add(session)) {
                    Log.e("ReactionPlaybackCoordinator",
                            "A reaction failed during synchronisation; other sessions continue",
                            error);
                }
            }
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
        for (ReactionPlayerSession session : new ArrayList<>(reactions.keySet())) {
            try {
                session.release();
            } catch (RuntimeException error) {
                Log.e("ReactionPlaybackCoordinator", "Unable to release reaction session", error);
            }
        }
        reactions.clear();
        sessionsWithSyncErrors.clear();
    }

    private void ensureActive() {
        if (released) {
            throw new IllegalStateException("ReactionPlaybackCoordinator has been released");
        }
    }
}
