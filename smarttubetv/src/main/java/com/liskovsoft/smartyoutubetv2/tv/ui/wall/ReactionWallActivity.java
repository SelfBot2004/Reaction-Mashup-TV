package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.widget.ImageView;
import androidx.gridlayout.widget.GridLayout;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.SurfaceView;
import android.view.TextureView;
import android.widget.EditText;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.ui.PlayerView;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ExoPlayerController;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionMediaSourceResolver;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionPlaybackCoordinator;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionPlayerSession;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.controller.ReactionVideoIdParser;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Dynamic Reaction Mashup wall preview.
 *
 * Supports 1-16 layout slots, independent reaction sources and selected-reactor
 * commentary controls. The existing SmartTube player remains the visible master.
 */
public class ReactionWallActivity extends Activity {
    private static final int BG = Color.rgb(17, 22, 19);
    private static final int PANEL = Color.rgb(28, 36, 32);
    private static final int ACCENT = Color.rgb(57, 217, 138);
    private static final int MAX_REACTORS = 16;
    // Keep the unverified target TV within a conservative decoder budget until
    // staged concurrency tests establish a safe higher limit.
    private static final int MAX_ACTIVE_REACTIONS = 2;

    private LinearLayout root;
    private TextView countLabel;
    private TextView status;
    private GridLayout reactorGrid;
    private LinearLayout masterTile;
    private int reactorCount = 4;
    private int selectedReactor = 1;
    private ReactionPlaybackCoordinator playbackCoordinator;
    private DebugLogShareServer debugLogServer;
    private ExoPlayerController masterController;
    private PlaybackFragment masterPlaybackFragment;
    private PlaybackView masterPlaybackView;
    private SimpleExoPlayer masterExoPlayer;
    private View originalMasterSurfaceView;
    private PlayerView masterWallView;
    private boolean masterEngineBlocked;
    private LinearLayout selectedAudioControls;
    private TextView selectedAudioLabel;
    private TextView selectedMuteButton;
    private final Map<Integer, Long> reactionOffsets = new HashMap<>();
    private final Map<Integer, Float> reactionVolumes = new HashMap<>();
    private final Map<Integer, Boolean> reactionMuted = new HashMap<>();
    private final Map<Integer, String> reactionVideoIds = new HashMap<>();
    private final Map<Integer, ReactionPlayerSession> reactionSessions = new HashMap<>();
    private final Map<Integer, ReactionMediaSourceResolver> sourceResolvers = new HashMap<>();
    private final Map<Integer, LinearLayout> reactorTiles = new HashMap<>();
    private final Map<Integer, TextView> reactorStateLabels = new HashMap<>();
    private final Set<Integer> failedReactors = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        // These window colour APIs were added in API 21; the app still supports API 17.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(BG);
        }

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(10), dp(20), dp(10));

        PlaybackPresenter.instance(this);
        PlaybackView currentPlayback = PlaybackPresenter.getCurrentPlayerView();
        if (currentPlayback instanceof PlaybackFragment) {
            masterPlaybackFragment = (PlaybackFragment) currentPlayback;
            masterPlaybackView = currentPlayback;
            masterController = masterPlaybackFragment.getExoPlayerController();
        }
        masterExoPlayer = masterController != null ? masterController.getPlayer() : null;
        if (masterPlaybackFragment != null) {
            originalMasterSurfaceView = masterPlaybackFragment.getSurfaceView();
        }
        // PlaybackFragment normally releases its ExoPlayer when its Activity is
        // stopped. The wall temporarily owns the video surface, so hold the
        // existing player alive until this Activity restores that surface.
        if (masterController != null && masterExoPlayer != null) {
            try {
                if (masterController.containsMedia()) {
                    masterPlaybackFragment.blockEngine(true);
                    masterEngineBlocked = true;
                    ReactionDebugLog.add("Held master playback engine for Reaction Wall");
                }
            } catch (RuntimeException error) {
                ReactionDebugLog.add("Could not hold master playback engine: "
                        + error.getClass().getSimpleName() + ": " + error.getMessage());
            }
        }

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("REACTION MASHUP TV", 18, Color.WHITE, true);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(32), 1));
        TextView exportLog = text("DEBUG LOG / QR", 12, Color.WHITE, true);
        exportLog.setFocusable(true);
        exportLog.setFocusableInTouchMode(true);
        exportLog.setClickable(true);
        exportLog.setContentDescription("Open QR code to download the debug log");
        exportLog.setMinWidth(dp(156));
        exportLog.setMinHeight(dp(42));
        exportLog.setPadding(dp(12), dp(6), dp(12), dp(6));
        exportLog.setBackground(background(Color.rgb(32, 83, 56), ACCENT, 8));
        exportLog.setOnFocusChangeListener((v, focused) ->
                v.setBackground(background(focused ? Color.rgb(49, 112, 75)
                        : Color.rgb(32, 83, 56), ACCENT, 8)));
        exportLog.setOnClickListener(v -> showDebugLogQr());
        header.addView(exportLog);
        header.addView(text("4 REACTORS • UP TO 2 ACTIVE", 10, ACCENT, true));
        root.addView(header);

        masterTile = new LinearLayout(this);
        masterTile.setOrientation(LinearLayout.VERTICAL);
        masterTile.setGravity(Gravity.CENTER);
        masterTile.setFocusable(true);
        masterTile.setFocusableInTouchMode(true);
        masterTile.setClickable(true);
        masterTile.setPadding(dp(4), dp(4), dp(4), dp(4));
        masterTile.setBackground(background(Color.rgb(28, 49, 37), ACCENT, 10));
        masterWallView = new PlayerView(this);
        masterWallView.setUseController(false);
        masterWallView.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
        masterWallView.setFocusable(false);
        if (masterExoPlayer != null && originalMasterSurfaceView != null) {
            masterWallView.setPlayer(masterExoPlayer);
            masterWallView.setKeepScreenOn(true);
            masterTile.addView(masterWallView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            masterTile.addView(text("MASTER VIDEO NOT AVAILABLE", 14, Color.WHITE, true),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }
        String sourceTitleValue = getIntent().getStringExtra("reaction_wall_video_title");
        TextView sourceTitle = text(sourceTitleValue != null && !sourceTitleValue.isEmpty()
                ? sourceTitleValue : "ORIGINAL VIDEO", 13, Color.WHITE, true);
        sourceTitle.setSingleLine(true);
        sourceTitle.setEllipsize(TextUtils.TruncateAt.END);
        masterTile.addView(sourceTitle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(22)));
        masterTile.setOnClickListener(v ->
                status.setText("Original video • original audio remains the master"));
        masterTile.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(background(focused ? Color.rgb(38, 62, 46)
                    : Color.rgb(28, 49, 37), ACCENT, focused ? 14 : 10));
            if (focused) status.setText("Original video selected • master audio");
        });
        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        TextView countTitle = text("REACTORS", 11, Color.rgb(170, 184, 175), true);
        controls.addView(countTitle);
        View spacer = new View(this);
        controls.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));

        TextView minus = control("−");
        minus.setContentDescription("Remove one reactor");
        minus.setOnClickListener(v -> setReactorCount(reactorCount - 1));
        controls.addView(minus);

        countLabel = text("", 12, Color.WHITE, true);
        // This is a read-only count, not a D-pad action target.
        countLabel.setFocusable(false);
        countLabel.setPadding(dp(12), 0, dp(12), 0);
        controls.addView(countLabel);

        TextView plus = control("+");
        plus.setContentDescription("Add one reactor");
        plus.setOnClickListener(v -> setReactorCount(reactorCount + 1));
        controls.addView(plus);
        LinearLayout.LayoutParams controlParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38));
        controlParams.topMargin = dp(4);
        root.addView(controls, controlParams);

        selectedAudioControls = new LinearLayout(this);
        selectedAudioControls.setGravity(Gravity.CENTER_VERTICAL);
        selectedAudioLabel = text("REACTOR 1", 10, Color.WHITE, true);
        selectedAudioLabel.setSingleLine(true);
        selectedAudioLabel.setEllipsize(TextUtils.TruncateAt.END);
        selectedAudioControls.addView(selectedAudioLabel,
                new LinearLayout.LayoutParams(0, dp(32), 1f));
        TextView volumeDown = audioControl("−");
        volumeDown.setContentDescription("Lower selected reactor volume");
        volumeDown.setOnClickListener(v -> adjustSelectedVolume(-0.1f));
        selectedAudioControls.addView(volumeDown, new LinearLayout.LayoutParams(dp(44), dp(32)));
        selectedMuteButton = audioControl("MUTED");
        selectedMuteButton.setContentDescription("Toggle selected reactor audio");
        selectedMuteButton.setOnClickListener(v -> toggleSelectedMute());
        selectedAudioControls.addView(selectedMuteButton,
                new LinearLayout.LayoutParams(dp(88), dp(32)));
        TextView volumeUp = audioControl("+");
        volumeUp.setContentDescription("Raise selected reactor volume");
        volumeUp.setOnClickListener(v -> adjustSelectedVolume(0.1f));
        selectedAudioControls.addView(volumeUp, new LinearLayout.LayoutParams(dp(44), dp(32)));
        TextView offset = audioControl("OFFSET");
        offset.setContentDescription("Adjust selected reactor sync offset");
        offset.setOnClickListener(v -> showOffsetDialog(selectedReactor));
        selectedAudioControls.addView(offset, new LinearLayout.LayoutParams(dp(76), dp(32)));
        LinearLayout.LayoutParams audioControlParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(36));
        audioControlParams.topMargin = dp(2);
        root.addView(selectedAudioControls, audioControlParams);

        reactorGrid = new GridLayout(this);
        reactorGrid.setOrientation(GridLayout.HORIZONTAL);
        reactorGrid.setUseDefaultMargins(false);
        reactorGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        gridParams.topMargin = dp(2);
        gridParams.bottomMargin = dp(2);
        root.addView(reactorGrid, gridParams);

        status = text("REACTION WALL • Add YouTube videos to reactor tiles",
                11, Color.rgb(170, 184, 175), false);
        status.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(status, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(26)));

        setContentView(root);
        restoreWallState();
        ReactionDebugLog.add("Reaction wall opened; Android " + android.os.Build.VERSION.RELEASE
                + " (SDK " + android.os.Build.VERSION.SDK_INT + "); device="
                + android.os.Build.MODEL);
        setReactorCount(reactorCount);

        // Any currently playing SmartTube video can act as the master. Do not
        // bind the feature to a temporary test video or auto-load test reactions.
        PlaybackView masterPlayback = PlaybackPresenter.getCurrentPlayerView();
        boolean masterAvailable = masterPlayback != null
                && masterPlayback.containsMedia()
                && masterPlayback.getVideo() != null
                && masterController != null
                && masterPlaybackView != null
                && masterExoPlayer != null
                && originalMasterSurfaceView != null;
        if (masterAvailable) {
            playbackCoordinator = new ReactionPlaybackCoordinator(masterPlaybackView);
            status.setText("MASTER TIMELINE CONNECTED • add up to two reactions");
            ReactionDebugLog.add("Master timeline connected: "
                    + masterPlayback.getVideo().videoId);
            for (int i = 1; i <= reactorCount; i++) {
                String savedId = reactionVideoIds.get(i);
                if (savedId != null) loadReaction(i, savedId);
            }
        } else {
            status.setText("Start a video in SmartTube, then open Reaction Wall again");
            ReactionDebugLog.add("Reaction wall opened without an available master player");
        }
    }


    private void showDebugLogQr() {
        try {
            if (debugLogServer != null) debugLogServer.stop();
            ReactionDebugLog.add("Debug log QR requested");
            debugLogServer = DebugLogShareServer.start();
            BitMatrix matrix = new QRCodeWriter().encode(
                    debugLogServer.getUrl(), BarcodeFormat.QR_CODE, 420, 420);
            Bitmap bitmap = Bitmap.createBitmap(420, 420, Bitmap.Config.RGB_565);
            for (int y = 0; y < 420; y++) {
                for (int x = 0; x < 420; x++) {
                    bitmap.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }

            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.CENTER);
            content.setPadding(dp(16), dp(8), dp(16), dp(8));
            ImageView qr = new ImageView(this);
            qr.setImageBitmap(bitmap);
            qr.setAdjustViewBounds(true);
            content.addView(qr, new LinearLayout.LayoutParams(dp(280), dp(280)));
            TextView instructions = text(
                    "Scan with your phone while it is on the same Wi-Fi network. "
                            + "The debug.txt download starts in your browser. "
                            + "This one-use link expires after 2 minutes.",
                    13, Color.WHITE, false);
            instructions.setPadding(0, dp(10), 0, 0);
            content.addView(instructions);

            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("Download diagnostic log")
                    .setView(content)
                    .setPositiveButton("Close", (d, which) -> {
                        if (debugLogServer != null) {
                            debugLogServer.stop();
                            debugLogServer = null;
                        }
                    })
                    .create();
            dialog.setOnDismissListener(d -> {
                if (debugLogServer != null) {
                    debugLogServer.stop();
                    debugLogServer = null;
                }
            });
            dialog.show();
        } catch (Exception error) {
            if (debugLogServer != null) {
                debugLogServer.stop();
                debugLogServer = null;
            }
            ReactionDebugLog.add("Could not start debug log sharing: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
            new AlertDialog.Builder(this)
                    .setTitle("Debug log sharing unavailable")
                    .setMessage(error.getMessage() == null
                            ? "Could not start the local download server." : error.getMessage())
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private void setReactorCount(int count) {
        reactorCount = Math.max(1, Math.min(MAX_REACTORS, count));
        selectedReactor = Math.max(1, Math.min(selectedReactor, reactorCount));
        countLabel.setText(reactorCount + " / " + MAX_REACTORS);
        reactorGrid.removeAllViews();
        reactorTiles.clear();
        reactorStateLabels.clear();

        for (Integer pendingNumber : new java.util.ArrayList<>(sourceResolvers.keySet())) {
            if (pendingNumber > reactorCount) {
                ReactionMediaSourceResolver resolver = sourceResolvers.remove(pendingNumber);
                reactionVideoIds.remove(pendingNumber);
                if (resolver != null) resolver.release();
                ReactionDebugLog.add("Cancelled pending reaction " + pendingNumber
                        + " because the reactor count was reduced");
            }
        }
        for (Integer activeNumber : new java.util.ArrayList<>(reactionSessions.keySet())) {
            if (activeNumber > reactorCount) removeReaction(activeNumber);
        }

        final int gridSize;
        final int masterRow;
        final int masterColumn;
        final int masterSpan;
        final int[][] positions;
        if (reactorCount <= 4) {
            gridSize = 3;
            masterRow = 1;
            masterColumn = 1;
            masterSpan = 1;
            if (reactorCount == 1) {
                positions = new int[][] {{1, 0}};
            } else if (reactorCount == 2) {
                positions = new int[][] {{1, 0}, {1, 2}};
            } else if (reactorCount == 3) {
                positions = new int[][] {{0, 1}, {1, 0}, {1, 2}};
            } else {
                positions = new int[][] {{0, 1}, {1, 0}, {1, 2}, {2, 1}};
            }
        } else if (reactorCount <= 12) {
            gridSize = 4;
            masterRow = 1;
            masterColumn = 1;
            masterSpan = 2;
            positions = new int[][] {
                    {0, 0}, {0, 1}, {0, 2}, {0, 3},
                    {1, 0}, {1, 3}, {2, 0}, {2, 3},
                    {3, 0}, {3, 1}, {3, 2}, {3, 3}
            };
        } else {
            gridSize = 5;
            masterRow = 1;
            masterColumn = 1;
            masterSpan = 3;
            // Sixteen reactors form an outer ring around the large central master.
            positions = new int[][] {
                    {0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4},
                    {1, 0}, {1, 4}, {2, 0}, {2, 4},
                    {3, 0}, {3, 4},
                    {4, 0}, {4, 1}, {4, 2}, {4, 3}, {4, 4}
            };
        }

        reactorGrid.setRowCount(gridSize);
        reactorGrid.setColumnCount(gridSize);
        addGridCell(masterTile, masterRow, masterColumn, masterSpan, masterSpan);

        for (int i = 0; i < reactorCount; i++) {
            addReactorTile(i + 1, positions[i][0], positions[i][1], gridSize);
        }

        status.setText(reactorCount + " visible reactor slots • select a tile and press OK to add a YouTube URL"
                + " • " + reactionSessions.size() + " active / " + sourceResolvers.size()
                + " loading • max " + MAX_ACTIVE_REACTIONS + " active");
        refreshSelectedAudioControls();
        LinearLayout selectedTile = reactorTiles.get(selectedReactor);
        if (selectedTile != null) selectedTile.requestFocus();
    }

    private void addGridCell(View child, int row, int column, int rowSpan, int columnSpan) {
        // The weighted Spec overload is API 21+, while SmartTube still supports
        // API 17. FILL keeps each child fitted to its allocated grid cell without
        // invoking that newer overload.
        // Use the alignment-plus-weight overload available since GridLayout
        // was introduced; the shorter weighted overload requires API 21.
        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(row, rowSpan, GridLayout.FILL, 1f),
                GridLayout.spec(column, columnSpan, GridLayout.FILL, 1f));
        params.width = 0;
        params.height = 0;
        params.setGravity(Gravity.FILL);
        params.setMargins(dp(3), dp(3), dp(3), dp(3));
        reactorGrid.addView(child, params);
    }

    private void addReactorTile(int number, int row, int column, int gridSize) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setClickable(true);
        tile.setPadding(dp(4), dp(4), dp(4), dp(4));
        tile.setBackground(background(PANEL, Color.rgb(58, 76, 64), 8));

        TextView heading = text("REACTOR " + number, gridSize >= 5 ? 8 : gridSize == 4 ? 9 : 11,
                Color.rgb(236, 243, 238), true);
        TextView detail = text("PRESS OK TO ADD", gridSize >= 5 ? 7 : 9,
                Color.rgb(111, 188, 143), true);
        tile.setContentDescription("Reactor " + number
                + (reactionSessions.containsKey(number)
                ? ", press OK to replace reaction" : ", press OK to add a YouTube reaction"));
        tile.setMinimumHeight(dp(72));
        tile.setMinimumWidth(dp(72));
        tile.addView(heading);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(3);
        tile.addView(detail, detailParams);

        tile.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(background(focused ? Color.rgb(38, 62, 46) : PANEL,
                    focused ? ACCENT : Color.rgb(54, 66, 83), focused ? 12 : 8));
            if (focused) {
                selectedReactor = number;
                refreshSelectedAudioControls();
                status.setText(reactionSessions.containsKey(number)
                        ? "Reactor " + number + " • OK: replace source • hold: mute"
                        : "Reactor " + number + " • press OK to paste a YouTube URL or video ID");
            }
        });
        reactorTiles.put(number, tile);
        if (reactionSessions.containsKey(number)) {
            attachSessionView(number, tile);
        } else if (sourceResolvers.containsKey(number)) {
            showTileMessage(number, "RESOLVING…");
        }
        tile.setOnClickListener(v -> {
            selectedReactor = number;
            refreshSelectedAudioControls();
            showSourceDialog(number);
        });
        tile.setOnLongClickListener(v -> {
            ReactionPlayerSession session = reactionSessions.get(number);
            if (session == null) {
                status.setText("Hold a loaded reactor to toggle its commentary audio");
                return true;
            }
            session.setMuted(!session.isMuted());
            reactionMuted.put(number, session.isMuted());
            saveWallState();
            refreshSelectedAudioControls();
            status.setText("Reactor " + number + " audio "
                    + (session.isMuted() ? "muted" : "enabled"));
            return true;
        });

        addGridCell(tile, row, column, 1, 1);
    }

    private void showSourceDialog(int reactorNumber) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("YouTube URL or video ID");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.LTGRAY);
        input.setSelectAllOnFocus(true);

        LinearLayout dialogContent = new LinearLayout(this);
        dialogContent.setPadding(dp(20), dp(8), dp(20), dp(4));
        dialogContent.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        new AlertDialog.Builder(this)
                .setTitle("Add reaction " + reactorNumber)
                .setMessage("Paste a YouTube link or enter its video ID.")
                .setView(dialogContent)
                .setPositiveButton("Load", (dialog, which) -> {
                    String videoId = extractVideoId(input.getText().toString());
                    if (videoId == null) {
                        status.setText("Invalid YouTube URL or video ID");
                        return;
                    }
                    loadReaction(reactorNumber, videoId);
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Remove", (dialog, which) -> removeReaction(reactorNumber))
                .show();
    }

    private String extractVideoId(String value) {
        return ReactionVideoIdParser.extract(value);
    }

    private void loadReaction(int reactorNumber, String videoId) {
        if (playbackCoordinator == null) {
            status.setText("Start an original video in SmartTube before loading reactions");
            return;
        }

        PlaybackView masterPlayback = PlaybackPresenter.getCurrentPlayerView();
        String masterVideoId = masterPlayback != null && masterPlayback.getVideo() != null
                ? masterPlayback.getVideo().videoId : null;
        if (videoId.equals(masterVideoId)) {
            status.setText("The original video cannot also be loaded as a reaction");
            return;
        }

        String existingVideoId = reactionVideoIds.get(reactorNumber);
        ReactionPlayerSession existingSession = reactionSessions.get(reactorNumber);
        boolean existingSessionFailed = existingSession != null
                && (failedReactors.contains(reactorNumber)
                || existingSession.getPlaybackState() == Player.STATE_IDLE);
        if (videoId.equals(existingVideoId)
                && (sourceResolvers.containsKey(reactorNumber)
                || (existingSession != null && !existingSessionFailed))) {
            status.setText("That video is already loaded or loading in reactor " + reactorNumber);
            return;
        }
        for (Map.Entry<Integer, String> entry : reactionVideoIds.entrySet()) {
            if (entry.getKey() != reactorNumber && videoId.equals(entry.getValue())) {
                status.setText("That reaction is already assigned to reactor " + entry.getKey());
                return;
            }
        }

        int reservedSlots = reactionSessions.size() + sourceResolvers.size();
        if (reactionSessions.containsKey(reactorNumber)) reservedSlots--;
        if (sourceResolvers.containsKey(reactorNumber)) reservedSlots--;
        if (reservedSlots >= MAX_ACTIVE_REACTIONS) {
            status.setText("Device test limit: " + MAX_ACTIVE_REACTIONS
                    + " active or loading reactions for now • remove one before adding another");
            return;
        }
        Long savedOffset = reactionOffsets.get(reactorNumber);
        removeReaction(reactorNumber);
        if (savedOffset != null) reactionOffsets.put(reactorNumber, savedOffset);
        reactionVideoIds.put(reactorNumber, videoId);
        saveWallState();
        status.setText("Resolving reaction " + reactorNumber + "…");
        showTileMessage(reactorNumber, "RESOLVING…");
        final ReactionMediaSourceResolver resolver;
        try {
            resolver = new ReactionMediaSourceResolver(this);
        } catch (RuntimeException error) {
            reactionVideoIds.remove(reactorNumber);
            saveWallState();
            showTileMessage(reactorNumber, "LOAD FAILED • SELECT TO RETRY");
            status.setText("Could not create the reaction resolver");
            ReactionDebugLog.add("Reaction " + reactorNumber + " resolver creation failed: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
            return;
        }
        sourceResolvers.put(reactorNumber, resolver);
        resolver.resolve(videoId, new ReactionMediaSourceResolver.Callback() {
            @Override
            public void onResolved(MediaSource source) {
                if (isFinishing() || isDestroyed()
                        || sourceResolvers.get(reactorNumber) != resolver) {
                    resolver.release();
                    return;
                }
                final ReactionPlayerSession session;
                try {
                    session = new ReactionPlayerSession(ReactionWallActivity.this);
                } catch (RuntimeException error) {
                    reactionVideoIds.remove(reactorNumber);
                    saveWallState();
                    resolver.release();
                    sourceResolvers.remove(reactorNumber);
                    showTileMessage(reactorNumber, "PLAYER FAILED • SELECT TO RETRY");
                    status.setText("Reaction " + reactorNumber + " player could not be created");
                    ReactionDebugLog.add("Reaction " + reactorNumber
                            + " player creation failed: " + error.getClass().getSimpleName()
                            + ": " + error.getMessage());
                    return;
                }
                session.setListener(new ReactionPlayerSession.Listener() {
                    @Override
                    public void onPlayerStateChanged(boolean playWhenReady, int playbackState) {
                        if (reactionSessions.get(reactorNumber) == session) {
                            TextView stateLabel = reactorStateLabels.get(reactorNumber);
                            if (stateLabel != null && !failedReactors.contains(reactorNumber)) {
                                stateLabel.setText(getPlaybackStateLabel(playbackState, playWhenReady));
                            }
                            ReactionDebugLog.add("Reaction " + reactorNumber
                                    + " player state=" + playbackState
                                    + ", playWhenReady=" + playWhenReady);
                        }
                    }

                    @Override
                    public void onPlayerError(com.google.android.exoplayer2.ExoPlaybackException error) {
                        if (reactionSessions.get(reactorNumber) == session) {
                            try {
                                session.setMuted(true);
                            } catch (IllegalStateException ignored) {
                                // The session may have been removed during teardown.
                            }
                            reactionMuted.put(reactorNumber, true);
                            saveWallState();
                            String detail = error == null || error.getMessage() == null
                                    ? "unknown playback error" : error.getMessage();
                            failedReactors.add(reactorNumber);
                            TextView stateLabel = reactorStateLabels.get(reactorNumber);
                            if (stateLabel != null) stateLabel.setText("FAILED");
                            status.setText("Reaction " + reactorNumber + " playback failed");
                            ReactionDebugLog.add("Reaction " + reactorNumber
                                    + " playback error: " + detail);
                        }
                    }
                });
                try {
                    session.prepare(source);
                    float savedVolume = reactionVolumes.containsKey(reactorNumber)
                            ? reactionVolumes.get(reactorNumber) : 1.0f;
                    boolean savedMuted = !reactionMuted.containsKey(reactorNumber)
                            || reactionMuted.get(reactorNumber);
                    session.setVolume(savedVolume);
                    session.setMuted(savedMuted);
                    reactionSessions.put(reactorNumber, session);
                    LinearLayout tile = reactorTiles.get(reactorNumber);
                    if (tile != null) attachSessionView(reactorNumber, tile);
                    if (playbackCoordinator != null) {
                        long offsetMs = reactionOffsets.containsKey(reactorNumber)
                                ? reactionOffsets.get(reactorNumber) : 0L;
                        playbackCoordinator.addReaction(session, offsetMs);
                        playbackCoordinator.synchronizeNow();
                    }
                    status.setText("Reaction " + reactorNumber
                            + " loaded • muted • timeline linked (offset not verified)");
                    saveWallState();
                    ReactionDebugLog.add("Reaction " + reactorNumber
                            + " source resolved and player prepared");
                } catch (RuntimeException error) {
                    reactionSessions.remove(reactorNumber);
                    reactionVideoIds.remove(reactorNumber);
                    saveWallState();
                    reactorStateLabels.remove(reactorNumber);
                    session.release();
                    showTileMessage(reactorNumber, "PLAYER FAILED • SELECT TO RETRY");
                    status.setText("Reaction " + reactorNumber + " could not start: "
                            + (error.getMessage() == null ? error.getClass().getSimpleName()
                            : error.getMessage()));
                    ReactionDebugLog.add("Reaction " + reactorNumber + " player setup failed: "
                            + error.getClass().getSimpleName() + ": " + error.getMessage());
                } finally {
                    resolver.release();
                    sourceResolvers.remove(reactorNumber);
                }
            }

            @Override
            public void onError(String message, Throwable error) {
                if (sourceResolvers.get(reactorNumber) != resolver) return;
                resolver.release();
                sourceResolvers.remove(reactorNumber);
                reactionVideoIds.remove(reactorNumber);
                saveWallState();
                showTileMessage(reactorNumber, "LOAD FAILED • SELECT TO RETRY");
                status.setText("Reaction " + reactorNumber + " failed: "
                        + (message == null ? "unknown error" : message));
                ReactionDebugLog.add("Reaction " + reactorNumber + " resolver error: " + message
                        + (error == null ? "" : " (" + error.getClass().getSimpleName() + ": " + error.getMessage() + ")"));
            }
        });
    }

    private void attachSessionView(int reactorNumber, LinearLayout tile) {
        ReactionPlayerSession session = reactionSessions.get(reactorNumber);
        if (session == null) return;
        tile.removeAllViews();

        TextView heading = text("REACTOR " + reactorNumber + " • LOADED",
                reactorCount > 9 ? 9 : 11, Color.rgb(236, 243, 238), true);
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        tile.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(20)));
        TextView stateLabel = text(
                failedReactors.contains(reactorNumber) ? "FAILED"
                        : getPlaybackStateLabel(session.getPlaybackState(), session.isPlaying()),
                8, Color.rgb(111, 188, 143), true);
        stateLabel.setSingleLine(true);
        tile.addView(stateLabel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(16)));
        reactorStateLabels.put(reactorNumber, stateLabel);

        PlayerView playerView = new PlayerView(this);
        playerView.setUseController(false);
        playerView.setResizeMode(com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
        playerView.setFocusable(false);
        session.attach(playerView);
        tile.addView(playerView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        refreshSelectedAudioControls();
    }

    private String getPlaybackStateLabel(int playbackState, boolean playWhenReady) {
        switch (playbackState) {
            case Player.STATE_BUFFERING:
                return "BUFFERING";
            case Player.STATE_READY:
                return playWhenReady ? "PLAYING" : "PAUSED";
            case Player.STATE_ENDED:
                return "ENDED";
            case Player.STATE_IDLE:
            default:
                return "IDLE";
        }
    }

    private void showTileMessage(int reactorNumber, String message) {
        LinearLayout tile = reactorTiles.get(reactorNumber);
        if (tile == null) return;
        tile.removeAllViews();
        reactorStateLabels.remove(reactorNumber);
        tile.addView(text("REACTOR " + reactorNumber,
                reactorCount > 9 ? 9 : 11, Color.rgb(236, 243, 238), true));
        tile.addView(text(message, reactorCount > 9 ? 7 : 9,
                Color.rgb(111, 188, 143), true));
    }

    private void refreshSelectedAudioControls() {
        if (selectedAudioLabel == null || selectedMuteButton == null) return;
        ReactionPlayerSession session = reactionSessions.get(selectedReactor);
        selectedAudioLabel.setText("REACTOR " + selectedReactor
                + (session == null ? " • no stream"
                : " • " + Math.round(session.getVolume() * 100) + "%"));
        selectedMuteButton.setText(session == null || session.isMuted() ? "MUTED" : "AUDIO");
        selectedMuteButton.setEnabled(session != null);
        selectedAudioControls.getChildAt(1).setEnabled(session != null);
        selectedAudioControls.getChildAt(3).setEnabled(session != null);
        selectedAudioControls.getChildAt(4).setEnabled(session != null);
    }

    private void adjustSelectedVolume(float delta) {
        ReactionPlayerSession session = reactionSessions.get(selectedReactor);
        if (session == null) {
            status.setText("Load reactor " + selectedReactor + " first");
            return;
        }
        session.setVolume(session.getVolume() + delta);
        reactionVolumes.put(selectedReactor, session.getVolume());
        saveWallState();
        refreshSelectedAudioControls();
        status.setText("Reactor " + selectedReactor + " volume "
                + Math.round(session.getVolume() * 100) + "%");
    }

    private void toggleSelectedMute() {
        ReactionPlayerSession session = reactionSessions.get(selectedReactor);
        if (session == null) {
            status.setText("Load reactor " + selectedReactor + " first");
            return;
        }
        session.setMuted(!session.isMuted());
        reactionMuted.put(selectedReactor, session.isMuted());
        saveWallState();
        refreshSelectedAudioControls();
        status.setText("Reactor " + selectedReactor + " audio "
                + (session.isMuted() ? "muted" : "enabled"));
    }

    private void showOffsetDialog(int reactorNumber) {
        ReactionPlayerSession session = reactionSessions.get(reactorNumber);
        if (session == null) {
            status.setText("Load reactor " + reactorNumber + " before adjusting its offset");
            return;
        }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(reactionOffsets.containsKey(reactorNumber)
                ? reactionOffsets.get(reactorNumber) / 1000.0 : 0.0));
        input.setHint("Seconds (e.g. 4.5 or -2)");
        new AlertDialog.Builder(this)
                .setTitle("Reactor " + reactorNumber + " sync offset")
                .setMessage("Positive values start further into the reaction video. "
                        + "Negative values start earlier. This is a manual adjustment.")
                .setView(input)
                .setPositiveButton("Apply", (dialog, which) -> {
                    try {
                        double seconds = Double.parseDouble(input.getText().toString().trim());
                        if (Double.isNaN(seconds) || Double.isInfinite(seconds)) {
                            throw new NumberFormatException("Offset must be a finite number");
                        }
                        seconds = Math.max(-300.0, Math.min(300.0, seconds));
                        long offsetMs = Math.round(seconds * 1000.0);
                        reactionOffsets.put(reactorNumber, offsetMs);
                        saveWallState();
                        if (playbackCoordinator != null) {
                            playbackCoordinator.addReaction(session, offsetMs);
                            playbackCoordinator.synchronizeNow();
                        }
                        status.setText("Reactor " + reactorNumber + " offset set to "
                                + String.format(java.util.Locale.US, "%.2f", seconds) + "s");
                        ReactionDebugLog.add("Reactor " + reactorNumber
                                + " manual sync offset set to " + offsetMs + "ms");
                    } catch (NumberFormatException error) {
                        status.setText("Enter a valid offset in seconds");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private TextView audioControl(String value) {
        TextView view = text(value, 10, Color.WHITE, true);
        view.setFocusable(true);
        view.setClickable(true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(background(Color.rgb(35, 45, 40),
                Color.rgb(70, 100, 82), 5));
        view.setOnFocusChangeListener((v, focused) ->
                view.setBackground(background(focused ? Color.rgb(38, 62, 46)
                        : Color.rgb(35, 45, 40), focused ? ACCENT
                        : Color.rgb(70, 100, 82), 5)));
        return view;
    }

    private void removeReaction(int reactorNumber) {
        ReactionMediaSourceResolver resolver = sourceResolvers.remove(reactorNumber);
        if (resolver != null) resolver.release();
        ReactionPlayerSession session = reactionSessions.remove(reactorNumber);
        if (session != null) {
            if (playbackCoordinator != null) playbackCoordinator.removeReaction(session);
            else session.release();
        }
        reactionOffsets.remove(reactorNumber);
        reactionVideoIds.remove(reactorNumber);
        failedReactors.remove(reactorNumber);
        showTileMessage(reactorNumber, "ADD REACTION");
        refreshSelectedAudioControls();
        saveWallState();
    }

    private SharedPreferences wallPreferences() {
        // Keep each original video's reactor wall separate. Reopening a
        // different master must not silently restore reactions matched to
        // the previous video.
        String masterVideoId = null;
        if (masterPlaybackView != null && masterPlaybackView.getVideo() != null) {
            masterVideoId = masterPlaybackView.getVideo().videoId;
        }
        String preferencesName = masterVideoId == null || masterVideoId.trim().isEmpty()
                ? "reaction_wall_session"
                : "reaction_wall_session_" + masterVideoId;
        return getSharedPreferences(preferencesName, MODE_PRIVATE);
    }

    /** Save layout and selected reaction IDs; live ExoPlayer objects are recreated. */
    private void saveWallState() {
        if (isFinishing() || isDestroyed()) return;
        SharedPreferences.Editor editor = wallPreferences().edit()
                .putInt("reactor_count", reactorCount)
                .putInt("selected_reactor", selectedReactor);
        for (int i = 1; i <= MAX_REACTORS; i++) {
            String id = reactionVideoIds.get(i);
            if (id == null || id.isEmpty()) editor.remove("reactor_" + i);
            else editor.putString("reactor_" + i, id);
            Long offset = reactionOffsets.get(i);
            if (offset == null) editor.remove("offset_" + i);
            else editor.putLong("offset_" + i, offset);
            Float volume = reactionVolumes.get(i);
            if (volume == null) editor.remove("volume_" + i);
            else editor.putFloat("volume_" + i, volume);
            Boolean muted = reactionMuted.get(i);
            if (muted == null) editor.remove("muted_" + i);
            else editor.putBoolean("muted_" + i, muted);
        }
        editor.apply();
    }

    private void restoreWallState() {
        SharedPreferences prefs = wallPreferences();
        reactorCount = Math.max(1, Math.min(MAX_REACTORS,
                prefs.getInt("reactor_count", reactorCount)));
        selectedReactor = Math.max(1, Math.min(reactorCount,
                prefs.getInt("selected_reactor", selectedReactor)));
        for (int i = 1; i <= MAX_REACTORS; i++) {
            String id = prefs.getString("reactor_" + i, null);
            if (id != null && !id.isEmpty()) reactionVideoIds.put(i, id);
            long offset = prefs.getLong("offset_" + i, 0L);
            if (offset != 0L) reactionOffsets.put(i, offset);
            float volume = prefs.getFloat("volume_" + i, 1.0f);
            if (!Float.isNaN(volume) && !Float.isInfinite(volume)) {
                reactionVolumes.put(i, Math.max(0.0f, Math.min(1.0f, volume)));
            }
            if (prefs.contains("muted_" + i)) {
                reactionMuted.put(i, prefs.getBoolean("muted_" + i, true));
            }
        }
    }

    private TextView control(String value) {
        TextView view = text(value, 20, Color.WHITE, true);
        view.setFocusable(true);
        view.setFocusableInTouchMode(true);
        view.setClickable(true);
        view.setGravity(Gravity.CENTER);
        view.setBackground(background(PANEL, Color.rgb(54, 66, 83), 7));
        view.setOnFocusChangeListener((v, focused) ->
                v.setBackground(background(focused ? Color.rgb(34, 49, 62) : PANEL,
                        focused ? ACCENT : Color.rgb(54, 66, 83), focused ? 10 : 7)));
        view.setMinWidth(dp(38));
        view.setMinHeight(dp(32));
        return view;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (playbackCoordinator != null) {
            playbackCoordinator.start();
        }
    }

    @Override
    protected void onPause() {
        if (playbackCoordinator != null) {
            playbackCoordinator.stop();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (debugLogServer != null) {
            debugLogServer.stop();
            debugLogServer = null;
        }
        for (ReactionMediaSourceResolver resolver : sourceResolvers.values()) {
            resolver.release();
        }
        sourceResolvers.clear();
        if (playbackCoordinator != null) {
            playbackCoordinator.release();
            playbackCoordinator = null;
        } else {
            for (ReactionPlayerSession session : reactionSessions.values()) session.release();
        }
        reactionSessions.clear();
        if (masterWallView != null) masterWallView.setPlayer(null);
        if (masterExoPlayer != null && originalMasterSurfaceView != null) {
            try {
                if (originalMasterSurfaceView instanceof SurfaceView) {
                    masterExoPlayer.setVideoSurfaceView((SurfaceView) originalMasterSurfaceView);
                } else if (originalMasterSurfaceView instanceof TextureView) {
                    masterExoPlayer.setVideoTextureView((TextureView) originalMasterSurfaceView);
                }
                ReactionDebugLog.add("Restored original master video surface");
            } catch (RuntimeException error) {
                ReactionDebugLog.add("Could not restore original master surface: "
                        + error.getClass().getSimpleName() + ": " + error.getMessage());
            }
        }
        if (masterController != null && masterEngineBlocked) {
            try {
                masterPlaybackFragment.blockEngine(false);
                masterEngineBlocked = false;
                ReactionDebugLog.add("Released master playback engine hold");
            } catch (RuntimeException error) {
                ReactionDebugLog.add("Could not release master playback engine hold: "
                        + error.getClass().getSimpleName() + ": " + error.getMessage());
            }
        }
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable background(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(2), stroke);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}