package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.widget.LinearLayout;

import com.google.android.exoplayer2.ExoPlaybackException;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.ProgressiveMediaSource;
import com.google.android.exoplayer2.ui.PlayerView;
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory;
import com.google.android.exoplayer2.video.VideoListener;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionPlaybackCoordinator;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionPlayerSession;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;


/** Android test APK only. No fixture intent, file route or service replacement ships. */
public final class ReactionWallPlatformInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        super.onStart();
        Bundle report = new Bundle();
        try {
            realWallSurfacesContinueWhenLocalSiblingFails();
            report.putString("stream", "\\nREACTION_WALL_LOCAL_FIXTURE_PASS\\n");
            finish(Activity.RESULT_OK, report);
        } catch (Throwable failure) {
            report.putString("stream", "\\nREACTION_WALL_LOCAL_FIXTURE_FAILED: "
                    + failure.getClass().getSimpleName() + ": " + failure.getMessage() + "\\n");
            finish(Activity.RESULT_CANCELED, report);
        }
    }

    private void realWallSurfacesContinueWhenLocalSiblingFails() throws Exception {
        Instrumentation instrumentation = this;
        Context target = instrumentation.getTargetContext();
        File dir = new File(target.getCacheDir(), "reaction-wall-test-fixtures");
        require("Fixture cache directory unavailable", dir.mkdirs() || dir.isDirectory());
        File mainFile = asset(instrumentation, dir, "master.mp4");
        File goodFile = asset(instrumentation, dir, "healthy-reactor.mp4");
        File badFile = asset(instrumentation, dir, "malformed-reactor.mp4");
        Intent launch = new Intent(target, ReactionWallActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ReactionWallActivity wall = (ReactionWallActivity) instrumentation.startActivitySync(launch);
        AtomicBoolean mainFrame = new AtomicBoolean();
        AtomicBoolean goodFrame = new AtomicBoolean();
        AtomicBoolean badError = new AtomicBoolean();
        ReactionPlayerSession[] sessions = new ReactionPlayerSession[3];

        try {
            instrumentation.runOnMainSync(() -> {
                ReactionPlayerSession master = sessions[0] = new ReactionPlayerSession(wall);
                ReactionPlayerSession good = sessions[1] = new ReactionPlayerSession(wall);
                ReactionPlayerSession bad = sessions[2] = new ReactionPlayerSession(wall);
                PlayerView masterView = field(wall, "masterWallView");
                LinearLayout masterTile = field(wall, "masterTile");
                // Without a preceding network player the real wall has a placeholder.
                // Replace only that placeholder, from instrumentation, with our local clock.
                masterTile.removeViewAt(masterTile.getChildCount() - 2);
                masterTile.addView(masterView, masterTile.getChildCount() - 1,
                        new LinearLayout.LayoutParams(-1, 0, 1f));
                master.attach(masterView);
                observeFirstFrame(master, mainFrame);
                observeFirstFrame(good, goodFrame);

                PlayerEngine clock = (PlayerEngine) Proxy.newProxyInstance(
                        PlayerEngine.class.getClassLoader(), new Class<?>[] {PlayerEngine.class},
                        (proxy, method, args) -> {
                            switch (method.getName()) {
                                case "containsMedia": return true;
                                case "getPositionMs": return master.getPositionMs();
                                case "isPlaying": return master.isReady() && master.isPlaying();
                                case "getSpeed": return 1f;
                                default: throw new AssertionError("Unexpected master clock method");
                            }
                        });
                ReactionPlaybackCoordinator coordinator = new ReactionPlaybackCoordinator(clock);
                setField(wall, "playbackCoordinator", coordinator);
                attach(wall, 1, good);
                attach(wall, 2, bad);
                bad.setListener(new ReactionPlayerSession.Listener() {
                    @Override public void onPlayerStateChanged(boolean play, int state) {}
                    @Override public void onPlayerError(ExoPlaybackException error) {
                        badError.set(true);
                    }
                });
                master.prepare(source(wall, mainFile));
                good.prepare(source(wall, goodFile));
                coordinator.addReaction(good, 0L);
                coordinator.addReaction(bad, 0L);
                bad.prepare(source(wall, badFile));
                SimpleExoPlayer clockPlayer = field(master, "player");
                clockPlayer.setPlayWhenReady(true);
                coordinator.start();
            });

            long[] initial = new long[2];
            await(instrumentation, 20_000, "two rendered frames and malformed sibling error", () -> mainFrame.get() && goodFrame.get()
                    && badError.get() && sessions[0].isReady() && sessions[1].isReady()
                    && shown(wall, "masterWallView") && shownReactor(wall, 1));
            instrumentation.runOnMainSync(() -> {
                initial[0] = sessions[0].getPositionMs();
                initial[1] = sessions[1].getPositionMs();
            });
            await(instrumentation, 5_000, "both healthy positions advance after the error", () -> sessions[0].getPositionMs() >= initial[0] + 750
                    && sessions[1].getPositionMs() >= initial[1] + 750);
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            await(instrumentation, 5_000, "Back closes Wall", wall::isDestroyed);
        } finally {
            instrumentation.runOnMainSync(() -> {
                if (!wall.isDestroyed()) wall.finish();
                for (ReactionPlayerSession session : sessions) {
                    if (session != null) session.release();
                }
            });
            for (File fixture : new File[] {mainFile, goodFile, badFile}) fixture.delete();
            dir.delete();
        }
    }

    private interface Probe { boolean reached(); }

    private static void await(Instrumentation instrumentation, long timeoutMs, String checkpoint, Probe probe) {
        long deadline = SystemClock.uptimeMillis() + timeoutMs;
        AtomicBoolean hit = new AtomicBoolean();
        do {
            instrumentation.runOnMainSync(() -> hit.set(probe.reached()));
            if (hit.get()) return;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        require("Local Wall checkpoint timed out: " + checkpoint, hit.get());
    }

    private static void require(String failure, boolean passed) {
        if (!passed) throw new AssertionError(failure);
    }

    private static boolean shown(ReactionWallActivity wall, String name) {
        PlayerView view = field(wall, name);
        return view.isShown() && view.getWidth() > 0 && view.getHeight() > 0;
    }

    private static boolean shownReactor(ReactionWallActivity wall, int slot) {
        Map<Integer, LinearLayout> tiles = field(wall, "reactorTiles");
        LinearLayout tile = tiles.get(slot);
        PlayerView view = (PlayerView) tile.getChildAt(tile.getChildCount() - 1);
        return view.isShown() && view.getWidth() > 0 && view.getHeight() > 0;
    }

    private static void attach(ReactionWallActivity wall, int slot, ReactionPlayerSession session) {
        Map<Integer, ReactionPlayerSession> sessions = field(wall, "reactionSessions");
        Map<Integer, LinearLayout> tiles = field(wall, "reactorTiles");
        sessions.put(slot, session);
        try {
            Method method = ReactionWallActivity.class.getDeclaredMethod(
                    "attachSessionView", int.class, LinearLayout.class);
            method.setAccessible(true);
            method.invoke(wall, slot, tiles.get(slot));
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not attach a test fixture to the real Wall tile", error);
        }
    }

    private static MediaSource source(Context context, File file) {
        return new ProgressiveMediaSource.Factory(new DefaultDataSourceFactory(context, "ReactionWallTest"))
                .createMediaSource(Uri.fromFile(file));
    }

    private static File asset(Instrumentation instrumentation, File dir, String name) throws Exception {
        File out = new File(dir, name);
        try (InputStream in = instrumentation.getContext().getAssets().open(name);
             FileOutputStream sink = new FileOutputStream(out)) {
            byte[] buffer = new byte[8192];
            for (int count; (count = in.read(buffer)) != -1;) sink.write(buffer, 0, count);
        }
        return out;
    }

    private static void observeFirstFrame(ReactionPlayerSession session, AtomicBoolean result) {
        SimpleExoPlayer player = field(session, "player");
        player.addVideoListener(new VideoListener() {
            @Override public void onRenderedFirstFrame() { result.set(true); }
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object from, String name) {
        try {
            Field field = from.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(from);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not find test observation point: " + name, error);
        }
    }

    private static void setField(Object object, String name, Object value) {
        try {
            Field field = object.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(object, value);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not register the test-only playback clock", error);
        }
    }
}
