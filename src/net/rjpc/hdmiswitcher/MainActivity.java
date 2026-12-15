package net.rjpc.hdmiswitcher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputManager;
import android.media.tv.TvView;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String[][] PORTS = {
        {"HDMI 1", "com.mediatek.tis/.HdmiInputService/HW2"},
        {"HDMI 2", "com.mediatek.tis/.HdmiInputService/HW3"},
        {"HDMI 3", "com.mediatek.tis/.HdmiInputService/HW4"},
        {"HDMI 4 (eARC)", "com.mediatek.tis/.HdmiInputService/HW5"}
    };

    private TvView tvView;
    private LinearLayout menuOverlay;
    private TextView statusBanner;
    private boolean watchingHdmi = false;
    private View firstBtn = null;
    private View firstConnected = null;

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()
        );
    }

    private StateListDrawable makeButtonBg() {
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.parseColor("#2563EB"));
        focused.setCornerRadius(dp(12));
        focused.setStroke(dp(3), Color.parseColor("#93C5FD"));

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor("#1E293B"));
        normal.setCornerRadius(dp(12));
        normal.setStroke(dp(1), Color.parseColor("#334155"));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_focused}, focused);
        sld.addState(new int[]{android.R.attr.state_pressed}, focused);
        sld.addState(new int[]{}, normal);
        return sld;
    }

    private void switchToPort(String label, String inputId) {
        try {
            Uri uri = TvContract.buildChannelUriForPassthroughInput(inputId);
            menuOverlay.setVisibility(View.GONE);
            tvView.setVisibility(View.VISIBLE);
            statusBanner.setText("Switching to " + label + "...");
            statusBanner.setVisibility(View.VISIBLE);
            tvView.reset();
            tvView.tune(inputId, uri);
            watchingHdmi = true;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } catch (Exception e) {
            Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            showMenu();
        }
    }

    private void showMenu() {
        watchingHdmi = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (tvView != null) {
            tvView.reset();
            tvView.setVisibility(View.GONE);
        }
        statusBanner.setVisibility(View.GONE);
        menuOverlay.setVisibility(View.VISIBLE);
        if (firstConnected != null) {
            firstConnected.requestFocus();
        } else if (firstBtn != null) {
            firstBtn.requestFocus();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TvInputManager tim = (TvInputManager) getSystemService(Context.TV_INPUT_SERVICE);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.BLACK);

        tvView = new TvView(this);
        tvView.setVisibility(View.GONE);
        tvView.setCallback(new TvView.TvInputCallback() {
            @Override
            public void onVideoAvailable(String inputId) {
                runOnUiThread(() -> statusBanner.setVisibility(View.GONE));
            }

            @Override
            public void onVideoUnavailable(String inputId, int reason) {
                runOnUiThread(() -> {
                    if (watchingHdmi) {
                        statusBanner.setText("No signal (reason " + reason + ") — press Back for menu");
                        statusBanner.setVisibility(View.VISIBLE);
                    }
                });
            }

            @Override
            public void onConnectionFailed(String inputId) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Connection failed: " + inputId, Toast.LENGTH_LONG).show();
                    showMenu();
                });
            }
        });
        frame.addView(tvView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        statusBanner = new TextView(this);
        statusBanner.setTextColor(Color.WHITE);
        statusBanner.setBackgroundColor(Color.parseColor("#CC0F172A"));
        statusBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        statusBanner.setPadding(dp(24), dp(14), dp(24), dp(14));
        statusBanner.setVisibility(View.GONE);
        FrameLayout.LayoutParams bannerLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.CENTER_HORIZONTAL
        );
        bannerLp.topMargin = dp(32);
        frame.addView(statusBanner, bannerLp);

        menuOverlay = new LinearLayout(this);
        menuOverlay.setOrientation(LinearLayout.VERTICAL);
        menuOverlay.setGravity(Gravity.CENTER);
        menuOverlay.setBackgroundColor(Color.parseColor("#0B0F17"));
        menuOverlay.setPadding(dp(48), dp(36), dp(48), dp(36));

        TextView title = new TextView(this);
        title.setText("HDMI Inputs");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        titleLp.bottomMargin = dp(24);
        menuOverlay.addView(title, titleLp);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
            dp(420), LinearLayout.LayoutParams.WRAP_CONTENT
        );
        menuOverlay.addView(list, listLp);

        for (int i = 0; i < PORTS.length; i++) {
            final String label = PORTS[i][0];
            final String inputId = PORTS[i][1];

            boolean connected = false;
            if (tim != null) {
                try {
                    connected = (tim.getInputState(inputId) == TvInputManager.INPUT_STATE_CONNECTED);
                } catch (Exception ignored) {}
            }

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setFocusableInTouchMode(true);
            row.setClickable(true);
            row.setBackground(makeButtonBg());
            row.setPadding(dp(24), dp(18), dp(24), dp(18));

            TextView nameTv = new TextView(this);
            nameTv.setText(label);
            nameTv.setTextColor(Color.WHITE);
            nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            nameTv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            );
            row.addView(nameTv, nameLp);

            if (connected) {
                TextView badge = new TextView(this);
                badge.setText("● Active");
                badge.setTextColor(Color.parseColor("#4ADE80"));
                badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                badge.setTypeface(Typeface.DEFAULT_BOLD);
                row.addView(badge);
            }

            row.setOnClickListener(v -> switchToPort(label, inputId));

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowLp.bottomMargin = dp(14);
            list.addView(row, rowLp);

            if (firstBtn == null) firstBtn = row;
            if (connected && firstConnected == null) firstConnected = row;
        }

        frame.addView(menuOverlay, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ));

        setContentView(frame);
        showMenu();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (tvView != null) {
            tvView.reset();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (watchingHdmi && (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU)) {
            showMenu();
            return true;
        }
        if (!watchingHdmi && keyCode >= KeyEvent.KEYCODE_1 && keyCode <= KeyEvent.KEYCODE_4) {
            int idx = keyCode - KeyEvent.KEYCODE_1;
            switchToPort(PORTS[idx][0], PORTS[idx][1]);
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
