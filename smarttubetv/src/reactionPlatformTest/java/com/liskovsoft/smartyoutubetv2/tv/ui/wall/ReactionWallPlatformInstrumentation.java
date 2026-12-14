package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import android.app.Activity;
import android.app.Instrumentation;
import android.app.UiAutomation;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Rect;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.exoplayer2.ExoPlaybackException;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.ProgressiveMediaSource;
import com.google.android.exoplayer2.ui.PlayerView;
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory;
import com.google.android.exoplayer2.video.VideoListener;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.providers.ReactionWallMenuProvider;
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
        Video localOriginal = Video.from("Aa0Bb1Cc2Dd");
        localOriginal.title = "Local Wall original";
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(
                ReactionWallActivity.class.getName(), null, false);
        instrumentation.runOnMainSync(() ->
                new ReactionWallMenuProvider(target, 0).onClicked(localOriginal, null));
        Activity launched = instrumentation.waitForMonitorWithTimeout(monitor, 10_000);
        require("Reaction Wall menu action did not launch its Activity", launched instanceof ReactionWallActivity);
        ReactionWallActivity wall = (ReactionWallActivity) launched;
        await(instrumentation, 5_000, "menu supplies original title and ID", () -> {
            LinearLayout originalTile = field(wall, "masterTile");
            TextView title = (TextView) originalTile.getChildAt(originalTile.getChildCount() - 1);
            return "Local Wall original".contentEquals(title.getText())
                    && "Aa0Bb1Cc2Dd".equals(wall.getIntent().getStringExtra("reaction_wall_video_id"));
        });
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
            // Use the activity's actual tile click and dialog buttons, not
            // private removal calls, to prove the malformed slot is freed.
            selectSlot(instrumentation, wall, 2);
            clickDialogButton(instrumentation, "Remove");
            await(instrumentation, 5_000, "failed tile removal frees its slot and releases session", () -> {
                Map<Integer, ReactionPlayerSession> active = field(wall, "reactionSessions");
                Map<Integer, LinearLayout> tiles = field(wall, "reactorTiles");
                LinearLayout tile = tiles.get(2);
                return !active.containsKey(2) && active.get(1) == sessions[1]
                        && sessions[2].getPositionMs() == -1
                        && "ADD REACTION".contentEquals(((TextView) tile.getChildAt(1)).getText());
            });
            instrumentation.runOnMainSync(() -> {
                initial[0] = sessions[0].getPositionMs();
                initial[1] = sessions[1].getPositionMs();
            });
            await(instrumentation, 5_000, "both healthy timelines remain active after removal",
                    () -> sessions[0].getPositionMs() >= initial[0] + 500
                            && sessions[1].getPositionMs() >= initial[1] + 500);
            UiAutomation ui = instrumentation.getUiAutomation();
            AccessibilityServiceInfo uiInfo = ui.getServiceInfo();
            uiInfo.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            ui.setServiceInfo(uiInfo);

            selectSlot(instrumentation, wall, 2);
            awaitUi(5_000, "reopened Add reaction modal receives focus",
                    () -> hasApplicationText(ui, "Add reaction 2"));
            // Some emulator images bring up an IME for the URL field. Its
            // Back is distinct from the dialog's Back; never count one as the other.
            if (imeVisible(ui)) {
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
                awaitUi(5_000, "Back hides IME but leaves Add reaction modal",
                        () -> !imeVisible(ui) && hasApplicationText(ui, "Add reaction 2"));
            }
            String beforeModalBack = modalWindowState(ui, "Add reaction 2");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            try {
                awaitUi(5_000, "first Wall Back dismisses Add reaction modal",
                        () -> !hasApplicationText(ui, "Add reaction 2"));
            } catch (AssertionError error) {
                throw new AssertionError(error.getMessage()
                        + "; before=" + beforeModalBack
                        + "; after=" + modalWindowState(ui, "Add reaction 2")
                        + "; differential=" + runModalBackDifferential(instrumentation, ui));
            }
            await(instrumentation, 5_000, "Wall stays alive and regains focus after modal Back",
                    () -> !wall.isFinishing() && !wall.isDestroyed() && wall.hasWindowFocus());
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            await(instrumentation, 5_000, "second Wall Back closes the Activity", wall::isDestroyed);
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

    private static void selectSlot(Instrumentation instrumentation, ReactionWallActivity wall, int number) {
        instrumentation.runOnMainSync(() -> {
            Map<Integer, LinearLayout> tiles = field(wall, "reactorTiles");
            require("Reactor tile is not focusable", tiles.get(number).requestFocus());
        });
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);
    }

    private static void clickDialogButton(Instrumentation instrumentation, String label) {
        long deadline = SystemClock.uptimeMillis() + 5_000;
        do {
            AccessibilityNodeInfo root = instrumentation.getUiAutomation().getRootInActiveWindow();
            if (root != null) {
                for (AccessibilityNodeInfo item : root.findAccessibilityNodeInfosByText(label)) {
                    CharSequence actual = item.getText();
                    if (actual != null && label.equalsIgnoreCase(actual.toString()) && item.isEnabled()
                            && item.isClickable() && item.isVisibleToUser()
                            && item.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return;
                }
            }
            SystemClock.sleep(75);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Reaction dialog button not reachable: " + label);
    }

    // Run only after the original Back check fails, therefore this comparison
    // cannot turn a failed Back assertion into a passing receipt.
    private static String runModalBackDifferential(Instrumentation instrumentation,
            UiAutomation ui) {
        String label = "Add reaction 2";
        String shellResult;
        try (android.os.ParcelFileDescriptor.AutoCloseInputStream result =
                     new android.os.ParcelFileDescriptor.AutoCloseInputStream(
                             ui.executeShellCommand("input keyevent KEYCODE_BACK"))) {
            // This fixed platform command has no output on success. Drain its
            // pipe so the window check cannot race the command launch.
            while (result.read() != -1) { /* do not log shell output */ }
            shellResult = modalDismissalState(ui, label);
        } catch (Exception error) {
            shellResult = "command-error";
        }
        String cancelResult = "not-needed";
        if (hasApplicationText(ui, label)) {
            try {
                clickDialogButton(instrumentation, "Cancel");
                cancelResult = modalDismissalState(ui, label);
            } catch (AssertionError error) {
                cancelResult = "unreachable";
            }
        }
        return "shell:" + shellResult + ",cancel:" + cancelResult
                + ",final:" + modalWindowState(ui, label);
    }

    private static String modalDismissalState(UiAutomation ui, String label) {
        try {
            awaitUi(2_000, "diagnostic modal exit", () -> !hasApplicationText(ui, label));
            return "dismissed";
        } catch (AssertionError error) {
            return "still-visible";
        }
    }

    // Report only bounded window-type/focus bits from this offline fixture.
    // Never copy window titles, node text, URLs, or input into CI logs.
    private static String modalWindowState(UiAutomation ui, String label) {
        int applicationWindows = 0;
        int focusedApplications = 0;
        int imeWindows = 0;
        int focusedIme = 0;
        boolean titleVisible = false;
        boolean titleWindowFocused = false;
        boolean titleWindowActive = false;
        for (AccessibilityWindowInfo window : ui.getWindows()) {
            int type = window.getType();
            if (type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                imeWindows++;
                if (window.isFocused()) focusedIme++;
            } else if (type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                applicationWindows++;
                if (window.isFocused()) focusedApplications++;
                AccessibilityNodeInfo root = window.getRoot();
                if (root == null) continue;
                for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText(label)) {
                    if (node.getText() != null && label.contentEquals(node.getText())
                            && node.isVisibleToUser()) {
                        titleVisible = true;
                        titleWindowFocused |= window.isFocused();
                        titleWindowActive |= window.isActive();
                    }
                }
            }
        }
        return "app=" + applicationWindows + "/" + focusedApplications
                + ",ime=" + imeWindows + "/" + focusedIme + ",modal=" + titleVisible
                + "/" + titleWindowFocused + "/" + titleWindowActive;
    }

    private static boolean imeVisible(UiAutomation ui) {
        for (AccessibilityWindowInfo window : ui.getWindows()) {
            if (window.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
            Rect bounds = new Rect();
            window.getBoundsInScreen(bounds);
            if (!bounds.isEmpty()) return true;
        }
        return false;
    }

    private static boolean hasApplicationText(UiAutomation ui, String label) {
        for (AccessibilityWindowInfo window : ui.getWindows()) {
            if (window.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root = window.getRoot();
            if (root == null) continue;
            for (AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText(label)) {
                CharSequence actual = node.getText();
                if (actual != null && label.contentEquals(actual) && node.isVisibleToUser()) return true;
            }
        }
        return false;
    }

    // Accessibility snapshot calls stay on the instrumentation thread, not
    // the application UI thread serving that snapshot.
    private static void awaitUi(long timeoutMs, String checkpoint, Probe probe) {
        long deadline = SystemClock.uptimeMillis() + timeoutMs;
        do {
            if (probe.reached()) return;
            SystemClock.sleep(50);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Local Wall checkpoint timed out: " + checkpoint);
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
