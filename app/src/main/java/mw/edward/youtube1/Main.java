package mw.edward.youtube1;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import org.mozilla.geckoview.*;

public class Main extends Activity {
    static final int RED = 0xFFD00000;
    static final String[] SIZE_NAMES = {"Low data", "Normal", "HD"};
    static final int[] SIZES = {640, 854, 1280};
    static final float[] RATES = {1f, 1.25f, 1.5f, 2f, 0.75f};
    static GeckoRuntime runtime; static boolean compat;

    float u; FrameLayout root; LinearLayout player, bar; FrameLayout screen; TextView msg, now, clock, status; ScrollView home;
    LinearLayout[] rows = new LinearLayout[Catalog.NAMES.length];
    @SuppressWarnings("unchecked") List<Catalog.Video>[] data = new List[Catalog.NAMES.length];
    GeckoView gv; GeckoSession session; Bridge bridge; View pointer; Button bPlay, bRate, bSize, bUpdate; org.json.JSONObject update; boolean updating;
    boolean debug, inPlayer, ready, pointing, demo, dead; int row, index, fails, rate, size; long lastRefresh;
    final Handler h = new Handler();
    final ExecutorService feeds = Executors.newFixedThreadPool(3), images = Executors.newFixedThreadPool(3), rowsPool = Executors.newSingleThreadExecutor();
    final Runnable hide = new Runnable() { public void run() { showBar(false); } };
    final Runnable slow = new Runnable() { public void run() { if (inPlayer) msg.setText("Still loading. The internet is slow right now.\nPress Back to choose another video."); } };

    int px(float v) { return Math.round(v * u); }
    TextView text(String s, float size, int color) { TextView t = new TextView(this); t.setText(s); t.setTextColor(color); t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * u); return t; }
    StateListDrawable focus(int normal, int width) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable f = new GradientDrawable(); f.setColor(RED); f.setStroke(px(width), Color.WHITE);
        s.addState(new int[]{android.R.attr.state_focused}, f); s.addState(new int[]{android.R.attr.state_pressed}, f);
        s.addState(new int[]{}, new ColorDrawable(normal)); return s;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Point p = new Point(); getWindowManager().getDefaultDisplay().getRealSize(p); u = Math.max(p.x, p.y) / 1920f;
        debug = getIntent().getBooleanExtra("debug", false); demo = getIntent().getBooleanExtra("demo", false);
        root = new FrameLayout(this); root.setBackgroundColor(Color.BLACK); setContentView(root);
        buildPlayer(); buildHome();
        for (int i = 0; i < rows.length; i++) { data[i] = Catalog.load(this, i); fill(i); }
        refresh(); tick();
        h.postDelayed(new Runnable() { public void run() { if (!dead) startEngine(); } }, 1500);
        if (demo) h.postDelayed(new Runnable() { public void run() { demo = false; if (inPlayer) leave(); } }, 175000);
        Log.i("YT1", "start " + p.x + "x" + p.y);
    }

    // ---------- home ----------
    void buildHome() {
        home = new ScrollView(this); home.setBackgroundColor(Color.BLACK); home.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(0, px(36), 0, px(60)); home.addView(col);
        LinearLayout top = new LinearLayout(this); top.setPadding(px(70), 0, px(70), px(10)); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = text("YouTube", 52, Color.WHITE); n.setTypeface(Typeface.DEFAULT_BOLD); top.addView(n);
        TextView one = text(" 1 ", 52, Color.WHITE); one.setTypeface(Typeface.DEFAULT_BOLD); one.setBackgroundColor(RED); top.addView(one);
        TextView un = text("Unofficial app, not made by YouTube", 24, 0xFFB0B0B0); un.setPadding(px(24), 0, 0, 0); top.addView(un, new LinearLayout.LayoutParams(0, -2, 1));
        bUpdate = new Button(this); bUpdate.setTextColor(Color.WHITE); bUpdate.setTextSize(TypedValue.COMPLEX_UNIT_PX, 28 * u); bUpdate.setBackgroundDrawable(focus(0xFF303030, 3)); bUpdate.setPadding(px(24), px(10), px(24), px(10)); bUpdate.setVisibility(View.GONE);
        bUpdate.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { update(); } });
        LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(-2, -2); ul.rightMargin = px(30); top.addView(bUpdate, ul);
        clock = text("", 40, Color.WHITE); top.addView(clock); col.addView(top);
        status = text("Loading videos...", 28, 0xFFB0B0B0); status.setPadding(px(70), px(4), 0, 0); col.addView(status);
        for (int i = 0; i < rows.length; i++) {
            TextView t = text(Catalog.NAMES[i], 36, Color.WHITE); t.setPadding(px(70), px(22), 0, px(8)); col.addView(t);
            HorizontalScrollView s = new HorizontalScrollView(this); s.setHorizontalScrollBarEnabled(false);
            rows[i] = new LinearLayout(this); rows[i].setPadding(px(60), 0, px(60), 0); s.addView(rows[i]); col.addView(s, new LinearLayout.LayoutParams(-1, px(330)));
        }
        root.addView(home, new FrameLayout.LayoutParams(-1, -1));
    }

    void fill(final int r) {
        View f = getCurrentFocus(); int keep = -1;
        for (int i = 0; i < rows[r].getChildCount(); i++) if (rows[r].getChildAt(i) == f) keep = i;
        rows[r].removeAllViews();
        for (int i = 0; i < data[r].size(); i++) {
            final int k = i; final Catalog.Video v = data[r].get(i);
            LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setFocusable(true); c.setClickable(true);
            c.setBackgroundDrawable(focus(0xFF1A1A1A, 4)); c.setPadding(px(8), px(8), px(8), px(8));
            final ImageView im = new ImageView(this); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackgroundColor(0xFF303030); c.addView(im, new LinearLayout.LayoutParams(px(368), px(207)));
            TextView t = text(v.title, 25, Color.WHITE); t.setLines(2); t.setEllipsize(TextUtils.TruncateAt.END); t.setPadding(px(4), px(6), px(4), 0); c.addView(t, new LinearLayout.LayoutParams(px(368), -2));
            TextView ch = text(v.channel, 20, 0xFFC0C0C0); ch.setSingleLine(); ch.setPadding(px(4), 0, px(4), 0); c.addView(ch, new LinearLayout.LayoutParams(px(368), -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(px(384), px(324)); lp.rightMargin = px(18); rows[r].addView(c, lp);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { fails = 0; play(r, k); } });
            images.execute(new Runnable() { public void run() { picture(v.id, im); } });
        }
        if (rows[r].getChildCount() > 0) {
            if (keep >= 0) rows[r].getChildAt(Math.min(keep, rows[r].getChildCount() - 1)).requestFocus();
            else if (r == 0 && !inPlayer && !home.hasFocus()) rows[r].getChildAt(0).requestFocus();
            status.setVisibility(View.GONE);
        }
    }

    void picture(String id, final ImageView im) {
        if (dead) return;
        try {
            byte[] b = Net.get("https://i.ytimg.com/vi/" + id + "/mqdefault.jpg");
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inPreferredConfig = Bitmap.Config.RGB_565;
            final Bitmap m = BitmapFactory.decodeByteArray(b, 0, b.length, o);
            if (m != null) h.post(new Runnable() { public void run() { im.setImageBitmap(m); } });
        } catch (Throwable e) { }
    }

    void refresh() {
        lastRefresh = SystemClock.elapsedRealtime(); checkUpdate();
        for (int i = 0; i < rows.length; i++) { final int r = i;
            rowsPool.execute(new Runnable() { public void run() {
                final List<Catalog.Video> l = Catalog.row(r, feeds);
                Log.i("YT1", "row " + Catalog.NAMES[r] + " " + l.size());
                h.post(new Runnable() { public void run() {
                    if (dead) return;
                    if (l.size() > 0) { Catalog.save(Main.this, r, l); if (!(inPlayer && row == r)) { data[r] = l; fill(r); } }
                    else if (r == rows.length - 1 && rows[0].getChildCount() == 0) { status.setVisibility(View.VISIBLE); status.setText("Can't reach YouTube. Check the Wi-Fi. Trying again soon..."); h.postDelayed(new Runnable() { public void run() { if (!dead) refresh(); } }, 30000); }
                    if (demo && r == 0 && l.size() > 0) { fails = 0; play(0, 0); }
                } });
            } });
        }
    }

    void checkUpdate() { if (bridge != null && ready && !updating) bridge.send("check"); }
    void found(String t) {
        try {
            org.json.JSONObject j = new org.json.JSONObject(t); int mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
            Log.i("YT1", "update check: have " + mine + ", newest " + j.getInt("code"));
            if (j.getInt("code") <= mine || updating) return;
            update = j; bUpdate.setText("Update to version " + j.getString("name")); bUpdate.setVisibility(View.VISIBLE);
            if (debug) update();
        } catch (Exception e) { Log.i("YT1", "update check failed " + e); }
    }
    void update() {
        if (updating || update == null || bridge == null) return;
        updating = true; bUpdate.setText("Downloading 0%"); bridge.send("fetch " + update.optInt("parts") + " " + update.optInt("code"));
    }
    void finishUpdate() {
        bUpdate.setText("Opening...");
        new Thread() { public void run() {
            String t = "Update to version " + update.optString("name");
            try { Updater.install(Main.this, update); } catch (Throwable e) { Log.i("YT1", "update failed " + e); t = "Update failed. Press to try again"; }
            final String x = t; h.post(new Runnable() { public void run() { updating = false; bUpdate.setText(x); } });
        } }.start();
    }

    void tick() {
        clock.setText(new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        if (!inPlayer && SystemClock.elapsedRealtime() - lastRefresh > 3600000) refresh();
        h.postDelayed(new Runnable() { public void run() { if (!dead) tick(); } }, 15000);
    }

    // ---------- player ----------
    void buildPlayer() {
        player = new LinearLayout(this); player.setOrientation(LinearLayout.VERTICAL);
        screen = new FrameLayout(this); player.addView(screen, new LinearLayout.LayoutParams(-1, 0, 1));
        msg = text("", 40, Color.WHITE); msg.setGravity(Gravity.CENTER); msg.setBackgroundColor(Color.BLACK); screen.addView(msg, new FrameLayout.LayoutParams(-1, -1));
        pointer = new View(this) { final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) { float r = getWidth() / 2f; q.setColor(Color.WHITE); c.drawCircle(r, r, r, q); q.setColor(RED); c.drawCircle(r, r, r * .7f, q); } };
        pointer.setVisibility(View.GONE); screen.addView(pointer, new FrameLayout.LayoutParams(px(36), px(36)));
        // Below the picture, not on top of it.
        bar = new LinearLayout(this); bar.setOrientation(LinearLayout.VERTICAL); bar.setBackgroundColor(Color.BLACK); bar.setPadding(px(50), px(10), px(50), px(20));
        now = text("", 28, Color.WHITE); now.setSingleLine(); now.setEllipsize(TextUtils.TruncateAt.END); now.setPadding(0, 0, 0, px(10)); bar.addView(now);
        LinearLayout bs = new LinearLayout(this); bar.addView(bs);
        bPlay = button(bs, "Play / Pause", new Runnable() { public void run() { bridge.send("toggle"); } });
        button(bs, "- 10 sec", new Runnable() { public void run() { bridge.send("seek -10"); } });
        button(bs, "+ 10 sec", new Runnable() { public void run() { bridge.send("seek 10"); } });
        button(bs, "Next", new Runnable() { public void run() { fails = 0; next(); } });
        bRate = button(bs, "Speed 1x", new Runnable() { public void run() { rate = (rate + 1) % RATES.length; bridge.send("rate " + RATES[rate]); labels(); } });
        bSize = button(bs, "", new Runnable() { public void run() { size = (size + 1) % SIZES.length; bridge.send("size " + SIZES[size]); labels(); } });
        button(bs, "Pointer", new Runnable() { public void run() { point(true); } });
        bar.setVisibility(View.GONE); player.addView(bar); labels();
        root.addView(player, new FrameLayout.LayoutParams(-1, -1));
    }
    void labels() { String r = String.valueOf(RATES[rate]); if (r.endsWith(".0")) r = r.substring(0, r.length() - 2); bRate.setText("Speed " + r + "x"); bSize.setText("Picture: " + SIZE_NAMES[size]); }
    Button button(LinearLayout p, String s, final Runnable r) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(TypedValue.COMPLEX_UNIT_PX, 26 * u); b.setBackgroundDrawable(focus(0xFF303030, 3));
        b.setPadding(px(22), px(12), px(22), px(12)); b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, -2); l.rightMargin = px(14); p.addView(b, l);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); keepBar(); } }); return b;
    }

    void startEngine() {
        try {
            InputStream i = getAssets().open("player.html"); byte[] page = new byte[i.available()]; new DataInputStream(i).readFully(page); i.close();
            bridge = new Bridge(page, new Bridge.Listener() { public void event(final String s) { h.post(new Runnable() { public void run() { if (!dead) onEvent(s); } }); }
                public void put(int part, byte[] d) throws IOException { Updater.add(Main.this, part, d); } });
            if (runtime == null) {
                // H264 is the only format this TV's video chip decodes, so keep the engine off WebM.
                Bundle x = new Bundle();
                x.putString("env0", "MOZ_DEFAULT_PREFS=pref(\"media.mediasource.webm.enabled\", false);\npref(\"browser.cache.disk.enable\", false);\npref(\"extensions.allowPrivateBrowsingByDefault\", true);\n");
                runtime = GeckoRuntime.create(getApplicationContext(), new GeckoRuntimeSettings.Builder().configFilePath("").extras(x)
                    .displayDensityOverride(1f).displayDpiOverride(160).autoplayDefault(GeckoRuntimeSettings.AUTOPLAY_DEFAULT_ALLOWED).consoleOutput(debug).build());
            }
            gv = new GeckoView(this); gv.setFocusable(false); gv.setFocusableInTouchMode(false); gv.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); gv.coverUntilFirstPaint(Color.BLACK);
            screen.addView(gv, 0, new FrameLayout.LayoutParams(-1, -1));
            // The small compatibility script has to be in place before YouTube's player loads.
            final Runnable go = new Runnable() { boolean done; public void run() { if (!done && !dead) { done = true; openSession(); } } };
            if (compat) go.run(); else {
                compat = true;
                runtime.registerWebExtension(new WebExtension("resource://android/assets/compat/")).then(new GeckoResult.OnValueListener<Void, Void>() {
                    public GeckoResult<Void> onValue(Void v) { Log.i("YT1", "compat ready"); h.post(go); return null; }
                }, new GeckoResult.OnExceptionListener<Void>() {
                    public GeckoResult<Void> onException(Throwable e) { Log.i("YT1", "compat failed " + e); h.post(go); return null; }
                });
                h.postDelayed(go, 15000);
            }
        } catch (Throwable e) { Log.i("YT1", "engine failed", e); status.setVisibility(View.VISIBLE); status.setText("The video player could not start on this TV."); }
    }

    void openSession() {
        ready = false;
        session = new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).suspendMediaWhenInactive(true).build());
        session.setContentDelegate(new GeckoSession.ContentDelegate() { @Override public void onCrash(GeckoSession s) {
            Log.i("YT1", "engine crashed");
            h.post(new Runnable() { public void run() { if (dead) return; gv.releaseSession(); openSession(); if (inPlayer) { if (++fails > 2) { leave(); toast("The video player stopped. Please try again."); } else play(row, index); } } });
        } });
        session.open(runtime); gv.setSession(session); session.loadUri(bridge.url());
        Log.i("YT1", "engine open");
    }

    void onEvent(String s) {
        Log.i("YT1", s);
        if (s.startsWith("newest ")) { found(s.substring(7)); return; }
        if (s.startsWith("dl ")) { bUpdate.setText("Downloading " + s.substring(3) + "%"); return; }
        if (s.equals("dldone")) { finishUpdate(); return; }
        if (s.startsWith("dlfail")) { updating = false; bUpdate.setText("Update failed. Press to try again"); return; }
        if (s.startsWith("page")) { ready = true; if (updating) { updating = false; bUpdate.setText("Update failed. Press to try again"); } checkUpdate(); bridge.send("size " + SIZES[size]); if (inPlayer) bridge.send("load " + data[row].get(index).id); return; }
        if (!inPlayer) { if (s.equals("state 1")) bridge.send("stop"); return; }
        if (s.equals("state 1") || s.equals("state 3")) { h.removeCallbacks(slow); msg.setVisibility(View.GONE); if (s.equals("state 1")) { fails = 0; if (rate != 0) bridge.send("rate " + RATES[rate]); } }
        else if (s.equals("state 0")) next();
        else if (s.startsWith("error")) { if (++fails > 5) { leave(); toast("These videos can't play here. Try another one."); } else { toast("That video can't play here. Trying the next one."); next(); } }
        else if (s.equals("noapi")) { msg.setVisibility(View.VISIBLE); msg.setText("Can't reach YouTube. Check the Wi-Fi."); }
    }

    void play(int r, int i) {
        row = r; index = i; Catalog.Video v = data[r].get(i); inPlayer = true;
        home.setVisibility(View.GONE); showBar(false); point(false);
        now.setText(v.title); msg.setVisibility(debug ? View.GONE : View.VISIBLE); msg.setText("Loading\n" + v.title);
        h.removeCallbacks(slow); h.postDelayed(slow, 45000);
        if (ready) bridge.send("load " + v.id);
        Log.i("YT1", "play " + v.id + " " + v.channel);
    }
    void next() { play(row, (index + 1) % data[row].size()); }
    void leave() {
        inPlayer = false; h.removeCallbacks(slow); showBar(false); point(false); if (bridge != null) bridge.send("stop");
        home.setVisibility(View.VISIBLE); View c = rows[row].getChildAt(Math.min(index, rows[row].getChildCount() - 1)); if (c != null) c.requestFocus();
    }
    void showBar(boolean on) { h.removeCallbacks(hide); bar.setVisibility(on ? View.VISIBLE : View.GONE); if (on) { bPlay.requestFocus(); keepBar(); } }
    void keepBar() { h.removeCallbacks(hide); if (bar.getVisibility() == View.VISIBLE) h.postDelayed(hide, 7000); }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    // The pointer lets a remote press things inside YouTube's own player, such as Skip ad.
    void point(boolean on) {
        pointing = on; pointer.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) { showBar(false); pointer.setX(root.getWidth() * .88f); pointer.setY(root.getHeight() * .8f); toast("Move with the arrows, press OK to click, Back to finish"); }
    }
    void click() {
        if (gv == null) return;
        float x = pointer.getX() + pointer.getWidth() / 2f, y = pointer.getY() + pointer.getHeight() / 2f; final long t = SystemClock.uptimeMillis();
        MotionEvent d = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0); d.setSource(InputDevice.SOURCE_TOUCHSCREEN); gv.dispatchTouchEvent(d); d.recycle();
        final float fx = x, fy = y;
        h.postDelayed(new Runnable() { public void run() { MotionEvent p = MotionEvent.obtain(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, fx, fy, 0); p.setSource(InputDevice.SOURCE_TOUCHSCREEN); gv.dispatchTouchEvent(p); p.recycle(); } }, 60);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(); boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (!inPlayer) return super.dispatchKeyEvent(e);
        if (k == KeyEvent.KEYCODE_BACK) { if (!down && !e.isCanceled()) { if (pointing) point(false); else if (bar.getVisibility() == View.VISIBLE) showBar(false); else leave(); } return true; }
        if (bridge != null && down && e.getRepeatCount() == 0) {
            if (k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || k == KeyEvent.KEYCODE_MEDIA_PLAY || k == KeyEvent.KEYCODE_MEDIA_PAUSE) { bridge.send("toggle"); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) { bridge.send("seek 10"); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_REWIND) { bridge.send("seek -10"); return true; }
            if (k == KeyEvent.KEYCODE_MEDIA_NEXT) { fails = 0; next(); return true; }
        }
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER, arrow = k >= KeyEvent.KEYCODE_DPAD_UP && k <= KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!ok && !arrow) return super.dispatchKeyEvent(e);
        if (pointing) {
            if (down) { float s = px(e.getRepeatCount() > 4 ? 48 : 24);
                if (k == KeyEvent.KEYCODE_DPAD_LEFT) pointer.setX(Math.max(0, pointer.getX() - s)); if (k == KeyEvent.KEYCODE_DPAD_RIGHT) pointer.setX(Math.min(screen.getWidth() - pointer.getWidth(), pointer.getX() + s));
                if (k == KeyEvent.KEYCODE_DPAD_UP) pointer.setY(Math.max(0, pointer.getY() - s)); if (k == KeyEvent.KEYCODE_DPAD_DOWN) pointer.setY(Math.min(screen.getHeight() - pointer.getHeight(), pointer.getY() + s));
                if (ok && e.getRepeatCount() == 0) click(); }
            return true;
        }
        if (bar.getVisibility() == View.VISIBLE) { keepBar(); return super.dispatchKeyEvent(e); }
        if (down && bridge != null) {
            if (k == KeyEvent.KEYCODE_DPAD_LEFT) bridge.send("seek -10"); else if (k == KeyEvent.KEYCODE_DPAD_RIGHT) bridge.send("seek 10");
            else if (e.getRepeatCount() == 0) showBar(true);
        }
        return true;
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); }
    @Override protected void onStop() { super.onStop(); if (bridge != null && inPlayer) bridge.send("pause"); if (session != null) session.setActive(false); }
    @Override protected void onStart() { super.onStart(); if (session != null) session.setActive(true); }
    @Override protected void onDestroy() {
        dead = true; h.removeCallbacksAndMessages(null); feeds.shutdownNow(); images.shutdownNow(); rowsPool.shutdownNow();
        if (session != null) session.close(); if (bridge != null) bridge.close(); super.onDestroy();
    }
}
