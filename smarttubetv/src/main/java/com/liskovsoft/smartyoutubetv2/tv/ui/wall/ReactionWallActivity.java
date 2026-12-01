package com.liskovsoft.smartyoutubetv2.tv.ui.wall;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * First-stage Reaction Mashup TV wall UI.
 *
 * This screen establishes the TV layout and remote navigation. Stream
 * attachment and audio mixing are deliberately kept separate until the
 * multi-player pipeline is implemented and device-tested.
 */
public class ReactionWallActivity extends Activity {
    private static final int BG = Color.rgb(9, 12, 18);
    private static final int PANEL = Color.rgb(22, 28, 39);
    private static final int ACCENT = Color.rgb(53, 190, 157);
    private TextView status;
    private int selectedReactor = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(22), dp(14), dp(22), dp(14));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("REACTION MASHUP", 18, Color.WHITE, true);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(34), 1));
        TextView mode = text("5-VIDEO WALL  •  PREVIEW", 11, ACCENT, true);
        header.addView(mode);
        root.addView(header);

        GridLayout wall = new GridLayout(this);
        wall.setColumnCount(4);
        wall.setRowCount(4);
        wall.setUseDefaultMargins(false);
        LinearLayout.LayoutParams wallParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        wallParams.topMargin = dp(10);
        wallParams.bottomMargin = dp(10);
        root.addView(wall, wallParams);

        addTile(wall, "REACTION 1", "Top-left reactor", 0, 0, 2, 2, false);
        addTile(wall, "REACTION 2", "Top-right reactor", 0, 2, 2, 2, false);
        addTile(wall, "ORIGINAL VIDEO", "Main video • primary audio", 1, 1, 2, 2, true);
        addTile(wall, "REACTION 3", "Bottom-left reactor", 2, 0, 2, 2, false);
        addTile(wall, "REACTION 4", "Bottom-right reactor", 2, 2, 2, 2, false);

        status = text("Select a reaction tile • OK to choose • BACK to exit", 12,
                Color.rgb(180, 192, 207), false);
        status.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(status, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30)));

        setContentView(root);
        if (wall.getChildCount() > 0) wall.getChildAt(0).requestFocus();
    }

    private void addTile(GridLayout grid, String heading, String subtitle,
                         int row, int column, int rowSpan, int columnSpan,
                         boolean original) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setClickable(true);
        tile.setPadding(dp(8), dp(8), dp(8), dp(8));
        tile.setBackground(background(original ? Color.rgb(24, 48, 51) : PANEL,
                original ? ACCENT : Color.rgb(54, 66, 83), 12));

        TextView label = text(heading, original ? 17 : 13,
                original ? Color.WHITE : Color.rgb(219, 227, 238), true);
        TextView detail = text(subtitle, 10,
                Color.rgb(143, 158, 178), false);
        TextView placeholder = text(original ? "MAIN SOURCE" : "ADD REACTION",
                original ? 11 : 10, original ? ACCENT : Color.rgb(105, 124, 148), true);
        tile.addView(label);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = dp(5);
        tile.addView(detail, detailParams);
        LinearLayout.LayoutParams placeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        placeParams.topMargin = dp(12);
        tile.addView(placeholder, placeParams);

        tile.setOnFocusChangeListener((view, focused) -> {
            view.setBackground(background(
                    focused ? Color.rgb(34, 49, 62) : (original ? Color.rgb(24, 48, 51) : PANEL),
                    focused ? ACCENT : (original ? ACCENT : Color.rgb(54, 66, 83)),
                    focused ? 16 : 12));
            if (focused && !original) {
                selectedReactor = reactorNumber(heading);
                status.setText(heading + " selected • OK to add a source • volume keys adjust later");
            } else if (focused && original) {
                status.setText("Original video selected • its soundtrack remains the primary audio");
            }
        });
        tile.setOnClickListener(v -> {
            if (!original) {
                selectedReactor = reactorNumber(heading);
                status.setText(heading + " selected • source selection will be connected next");
            } else {
                status.setText("Original video selected • main audio");
            }
        });

        GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                GridLayout.spec(row, rowSpan, 1f),
                GridLayout.spec(column, columnSpan, 1f));
        params.width = 0;
        params.height = 0;
        params.setMargins(dp(4), dp(4), dp(4), dp(4));
        grid.addView(tile, params);
    }

    private int reactorNumber(String heading) {
        try {
            return Integer.parseInt(heading.replace("REACTION ", ""));
        } catch (Exception ignored) {
            return selectedReactor;
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (status != null) {
                status.setText("Reaction " + selectedReactor
                        + " selected • independent volume control is planned");
            }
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
