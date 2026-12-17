package tv.debloat.inputs;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Layout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Minimal TV home screen: every TV input (AV, HDMI 1, HDMI 2, ..., antenna tuner) plus a
 * Settings tile, as big tiles filling the whole screen, and nothing else.
 *
 *  - Each input shows its live state: Connected / No signal / Not connected.
 *  - Inputs with a signal are placed first (left); the order updates live when a device
 *    is plugged in, unplugged, switched on or off.
 *  - OK on a tile switches to that input (through Live TV, passthrough channel URI).
 *  - The last used input is pre-selected, so OK alone goes back to it.
 *  - More than 6 tiles wrap into two rows. The remote's Menu button also opens Settings.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "inputs";
    private static final String KEY_LAST = "last_input";
    private static final String SETTINGS_ID = "settings";

    // Display states, in sort order.
    private static final int CONNECTED = 0;   // signal present
    private static final int NO_SIGNAL = 1;   // TV reports "standby": device off or no signal
    private static final int UNPLUGGED = 2;   // TV reports disconnected
    private static final int NO_STATUS = 3;   // antenna tuner: can't detect an antenna

    private static final int BG = Color.rgb(12, 14, 18);
    private static final int TILE = Color.rgb(34, 38, 46);
    private static final int TILE_FOCUS = Color.rgb(236, 240, 246);
    private static final int TEXT = Color.rgb(236, 240, 246);
    private static final int TEXT_FOCUS = Color.rgb(12, 14, 18);
    private static final int GREEN = Color.rgb(76, 175, 80);
    private static final int GREEN_ON_LIGHT = Color.rgb(46, 125, 50);
    private static final int AMBER = Color.rgb(255, 183, 77);
    private static final int AMBER_ON_LIGHT = Color.rgb(180, 110, 0);
    private static final int DIM = Color.rgb(130, 138, 150);
    private static final int DIM_ON_LIGHT = Color.rgb(90, 96, 106);

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<TextView> titles = new ArrayList<>();
    private TvInputManager tvInputs;
    private SharedPreferences prefs;
    private LinearLayout root;
    private String focusedId; // input (or SETTINGS_ID) that has focus right now

    // Live updates: plug/unplug, device on/off, inputs added or removed.
    // Polled every 2 s while the screen is visible; polling also covers drivers that never
    // send input-state callbacks. (No anonymous/inner classes in this file: d8 r34 crashes
    // on the inner classes JDK 23 emits. Lambdas and static nested classes are fine.)
    private static final long POLL_MS = 2000;
    private String shownSignature = "";
    private final Runnable poll = this::pollOnce;

    private void pollOnce() {
        if (!signature().equals(shownSignature)) buildTiles();
        main.postDelayed(poll, POLL_MS);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tvInputs = (TvInputManager) getSystemService(TV_INPUT_SERVICE);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        root = new LinearLayout(this); // one or two rows of tiles
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(32), dp(28), dp(32), dp(28));
        root.setClipChildren(false);
        root.setClipToPadding(false);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        focusedId = null; // on returning, pre-select the last used input again
        buildTiles();
        main.postDelayed(poll, POLL_MS);
    }

    @Override
    protected void onPause() {
        main.removeCallbacks(poll);
        super.onPause();
    }

    /** What the screen shows: tile order, names and states. Rebuild only when it changes. */
    private String signature() { return signature(entries()); }

    private String signature(List<Entry> entries) {
        StringBuilder sb = new StringBuilder();
        for (Entry e : entries) sb.append(e.info.getId()).append('=').append(e.state).append(label(e.info)).append(';');
        return sb.toString();
    }

    // ---- inputs ----

    private static final class Entry {
        final TvInputInfo info;
        final int state;
        final int order;
        Entry(TvInputInfo info, int state, int order) { this.info = info; this.state = state; this.order = order; }
    }

    private List<Entry> entries() {
        List<Entry> list = new ArrayList<>();
        if (tvInputs == null) return list;
        int order = 0;
        List<TvInputInfo> infos = new ArrayList<>(tvInputs.getTvInputList());
        // Fixed base order: AV, HDMI 1, 2, 3 ..., others, tuner.
        Collections.sort(infos, (a, b) -> {
            int ra = typeRank(a), rb = typeRank(b);
            return ra != rb ? ra - rb : a.getId().compareTo(b.getId());
        });
        for (TvInputInfo info : infos) {
            if (info.isHidden(this)) continue;            // hidden in Settings > Inputs
            if (info.getParentId() != null) continue;     // CEC device under an HDMI port
            ApplicationInfo app = info.getServiceInfo().applicationInfo;
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0) continue; // app-provided "inputs"
            if (!info.isPassthroughInput() && info.getType() != TvInputInfo.TYPE_TUNER) continue;
            list.add(new Entry(info, state(info), order++));
        }
        // Connected inputs first (left), then no signal, then unplugged, then the tuner;
        // inside each group keep the base order.
        Collections.sort(list, (a, b) -> a.state != b.state ? a.state - b.state : a.order - b.order);
        return list;
    }

    private static int typeRank(TvInputInfo info) {
        switch (info.getType()) {
            case TvInputInfo.TYPE_COMPOSITE: return 0;
            case TvInputInfo.TYPE_HDMI: return 1;
            case TvInputInfo.TYPE_TUNER: return 3;
            default: return 2;
        }
    }

    private int state(TvInputInfo info) {
        if (info.getType() == TvInputInfo.TYPE_TUNER) return NO_STATUS;
        try {
            switch (tvInputs.getInputState(info.getId())) {
                case TvInputManager.INPUT_STATE_CONNECTED: return CONNECTED;
                case TvInputManager.INPUT_STATE_CONNECTED_STANDBY: return NO_SIGNAL;
                default: return UNPLUGGED;
            }
        } catch (RuntimeException e) {
            return UNPLUGGED;
        }
    }

    private static String statusText(int state) {
        switch (state) {
            case CONNECTED: return "Connected";
            case NO_SIGNAL: return "No signal";
            case UNPLUGGED: return "Not connected";
            default: return "";
        }
    }

    private String label(TvInputInfo info) {
        CharSequence custom = info.loadCustomLabel(this); // name set in Settings > Inputs
        if (custom != null && custom.length() > 0) return custom.toString();
        if (info.getType() == TvInputInfo.TYPE_TUNER) return "Antenna TV"; // driver calls it "DroidLogicTvInput"
        CharSequence l = info.loadLabel(this);
        String s = l != null ? l.toString() : info.getId();
        return s.replaceAll("^(HDMI|AV)(\\d)$", "$1 $2"); // "HDMI1" -> "HDMI 1"
    }

    // ---- screen ----

    private void buildTiles() {
        if (focusedId == null) focusedId = prefs.getString(KEY_LAST, null);
        String want = focusedId;
        root.removeAllViews();
        titles.clear();
        List<View> tiles = new ArrayList<>();
        View focus = null;

        List<Entry> entries = entries();
        shownSignature = signature(entries);

        for (final Entry e : entries) {
            final String id = e.info.getId();
            View tile = tile(label(e.info), statusText(e.state), e.state, id);
            tile.setOnClickListener(v -> open(e.info));
            tiles.add(tile);
            if (focus == null || id.equals(want)) focus = tile; // keep focus on the same input
        }

        View settings = tile("Settings", "", NO_STATUS, SETTINGS_ID);
        settings.setOnClickListener(v -> openSettings());
        tiles.add(settings);
        if (focus == null || SETTINGS_ID.equals(want)) focus = settings;

        // Up to 6 tiles in one row; more than that wrap into two rows.
        int perRow = tiles.size() <= 6 ? tiles.size() : (tiles.size() + 1) / 2;
        LinearLayout line = null;
        for (int i = 0; i < tiles.size(); i++) {
            if (i % perRow == 0) {
                line = new LinearLayout(this);
                line.setOrientation(LinearLayout.HORIZONTAL);
                line.setClipChildren(false);
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
                lp.topMargin = dp(12);
                lp.bottomMargin = dp(12);
                root.addView(line, lp);
            }
            line.addView(tiles.get(i), tileLp());
        }
        int missing = perRow - tiles.size() % perRow; // keep last-row tiles the same width
        if (missing != perRow) for (int i = 0; i < missing; i++) line.addView(new View(this), tileLp());

        focus.requestFocus();
        root.post(this::fitTitles); // after layout, when tile widths are known
    }

    private View tile(String name, String status, final int state, final String id) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setFocusable(true);
        t.setClickable(true);

        final TextView title = new TextView(this);
        title.setText(name);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(TEXT);
        title.setPadding(dp(10), 0, dp(10), 0);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        title.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        title.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        titles.add(title);
        t.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final TextView sub = new TextView(this);
        sub.setText(status);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(6), dp(12), dp(6), 0);
        sub.setTextColor(statusColor(state, false));
        if (status.length() > 0) t.addView(sub);

        final GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(18));
        bg.setColor(TILE);
        t.setBackground(bg);

        t.setOnFocusChangeListener((v, has) -> {
            if (has) focusedId = id;
            bg.setColor(has ? TILE_FOCUS : TILE);
            title.setTextColor(has ? TEXT_FOCUS : TEXT);
            sub.setTextColor(statusColor(state, has));
            v.animate().scaleX(has ? 1.04f : 1f).scaleY(has ? 1.04f : 1f).setDuration(120).start();
        });
        return t;
    }

    private static int statusColor(int state, boolean onLight) {
        switch (state) {
            case CONNECTED: return onLight ? GREEN_ON_LIGHT : GREEN;
            case NO_SIGNAL: return onLight ? AMBER_ON_LIGHT : AMBER;
            default: return onLight ? DIM_ON_LIGHT : DIM;
        }
    }

    /** One text size for all tiles: the largest (up to 40sp) at which no word has to break. */
    private void fitTitles() {
        float sp = 40;
        TextPaint paint = new TextPaint();
        for (TextView tv : titles) {
            int avail = tv.getWidth() - tv.getPaddingLeft() - tv.getPaddingRight();
            if (avail <= 0) continue;
            paint.set(tv.getPaint());
            for (String word : tv.getText().toString().split("\\s+")) {
                while (sp > 14) {
                    paint.setTextSize(TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_SP, sp, getResources().getDisplayMetrics()));
                    if (paint.measureText(word) <= avail) break;
                    sp -= 1;
                }
            }
        }
        for (TextView tv : titles) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    private LinearLayout.LayoutParams tileLp() {
        // Equal share of the full width, full height: tiles fill the screen.
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        lp.leftMargin = dp(12);
        lp.rightMargin = dp(12);
        return lp;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    // ---- actions ----

    private void open(TvInputInfo info) {
        prefs.edit().putString(KEY_LAST, info.getId()).apply();
        Intent i;
        if (info.isPassthroughInput()) {
            i = new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(info.getId()));
        } else {
            // Antenna tuner: Live TV opens its last channel (or its channel setup).
            i = getPackageManager().getLaunchIntentForPackage("com.android.tv");
            if (i == null) i = new Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Live TV app is missing", Toast.LENGTH_LONG).show();
        }
    }

    private void openSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Settings not found", Toast.LENGTH_LONG).show();
        }
    }

    // Remote's Menu button opens Settings too.
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS) {
            openSettings();
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    // This is the home screen: Back has nowhere to go.
    @Override
    public void onBackPressed() { }
}
