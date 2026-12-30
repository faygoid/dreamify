package id.faygo.dreamify;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewAnimationUtils;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Dreamify - aplikasi pencatat mimpi offline. Tanpa akun, tanpa internet, tanpa iklan. */
public class MainActivity extends Activity {
    static int BG, BG2, CARD, CARD2, LINE, TEXT, TEXT2, MUTED, ACCENT, BTN, ON_BTN;
    static int MOON, ON_MOON, MOON_TEXT, MOON_PRESSED, MINT, CORAL, NAVBG, SETCARD, NAVBAR;
    boolean lightTheme = false;
    boolean themeAnimating = false;
    void applyTheme(boolean light) {
        lightTheme = light;
        if (light) {
            BG = Color.parseColor("#F5F2FF"); BG2 = Color.parseColor("#EDE8FF");
            CARD = Color.WHITE; CARD2 = Color.parseColor("#E9E3FF");
            LINE = Color.parseColor("#A99BDD"); TEXT = Color.parseColor("#241E42");
            TEXT2 = Color.parseColor("#4A4370"); MUTED = Color.parseColor("#5E568A");
            ACCENT = Color.parseColor("#5B3FD4"); BTN = Color.parseColor("#5B3FD4");
            ON_BTN = Color.WHITE; MOON = Color.parseColor("#FFD98A");
            ON_MOON = Color.parseColor("#241E42"); MOON_TEXT = Color.parseColor("#8A5A00");
            MOON_PRESSED = Color.parseColor("#EFC25E"); MINT = Color.parseColor("#0F6B5C");
            CORAL = Color.parseColor("#B3261E"); NAVBG = Color.WHITE;
            SETCARD = Color.WHITE; NAVBAR = Color.WHITE;
        } else {
            BG = Color.parseColor("#17142B"); BG2 = Color.parseColor("#100D20");
            CARD = Color.parseColor("#241E42"); CARD2 = Color.parseColor("#2E2654");
            LINE = Color.parseColor("#3D3470"); TEXT = Color.parseColor("#F2EFFF");
            TEXT2 = Color.parseColor("#C9C2E8"); MUTED = Color.parseColor("#C2B9EA");
            ACCENT = Color.parseColor("#CDBFFF"); BTN = Color.parseColor("#6D5BD0");
            ON_BTN = Color.WHITE; MOON = Color.parseColor("#FFD98A");
            ON_MOON = Color.parseColor("#17142B"); MOON_TEXT = Color.parseColor("#FFD98A");
            MOON_PRESSED = Color.parseColor("#E8BE6B"); MINT = Color.parseColor("#9AD1C8");
            CORAL = Color.parseColor("#FFB4A2"); NAVBG = Color.parseColor("#171E3D");
            SETCARD = Color.parseColor("#171E3D"); NAVBAR = Color.parseColor("#100D20");
        }
        if (root != null) root.setBackgroundColor(BG);
        try {
            getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(NAVBAR);
            int flags = 0;
            if (light) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (light && Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        } catch (Exception ignored) {}
    }
    AlertDialog.Builder dlg() {
        return new AlertDialog.Builder(this, lightTheme ? R.style.Theme_Dreamify_Dialog_Light : R.style.Theme_Dreamify_Dialog);
    }
    void switchTheme(View origin, final boolean light) {
        if (light == lightTheme || themeAnimating) return;
        themeAnimating = true;
        int[] loc = new int[2], rloc = new int[2];
        origin.getLocationOnScreen(loc); root.getLocationOnScreen(rloc);
        final int cx = loc[0] - rloc[0] + origin.getWidth() / 2;
        final int cy = loc[1] - rloc[1] + origin.getHeight() / 2;
        Bitmap bmp = null;
        try {
            bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bmp));
        } catch (Throwable ignored) { bmp = null; }
        prefs.edit().putBoolean("theme_light", light).apply();
        applyTheme(light);
        showSettings();
        if (bmp == null) {
            View page = root.getChildAt(0);
            page.setAlpha(0f); page.setScaleX(0.98f); page.setScaleY(0.98f);
            page.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() { public void run() { themeAnimating = false; } });
            return;
        }
        final Bitmap snap = bmp;
        final ImageView overlay = new ImageView(this);
        overlay.setImageBitmap(snap);
        overlay.setScaleType(ImageView.ScaleType.FIT_XY);
        overlay.setClickable(true);
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        float radius = (float) Math.hypot(Math.max(cx, root.getWidth() - cx), Math.max(cy, root.getHeight() - cy));
        Animator a = ViewAnimationUtils.createCircularReveal(overlay, cx, cy, radius, 0f);
        a.setDuration(480);
        a.setInterpolator(new DecelerateInterpolator(1.6f));
        a.addListener(new AnimatorListenerAdapter() {
            public void onAnimationEnd(Animator an) { root.removeView(overlay); snap.recycle(); themeAnimating = false; }
            public void onAnimationCancel(Animator an) { onAnimationEnd(an); }
        });
        a.start();
    }

    static final String[] SLEEP_OPTS = {"Sangat buruk", "Kurang nyenyak", "Biasa saja", "Nyenyak", "Sangat nyenyak"};
    static final String[] CLARITY_OPTS = {"Aku tidak bermimpi", "Berkabut", "Normal", "Jelas", "Super jelas"};
    static final String[] MOOD_OPTS = {"Sangat tidak menyenangkan", "Tidak menyenangkan", "Biasa saja", "Menyenangkan", "Sangat menyenangkan"};
    static final String[] EMOTIONS = {"Tenang", "Senang", "Cemas", "Sedih", "Takut", "Bingung", "Marah", "Netral"};
    static final int REQ_BACKUP = 41, REQ_RESTORE = 42, REQ_EXPORT = 43, REQ_BACKUP_ENC = 44;
    static final int BG_MAX_EDGE = 1600;
    static final String[] PRESET_SLUGS = {"bulan-ungu","awan-mimpi","bintang-malam","gelombang-laut","senja-persik","mint-manis","sakura-malam","pelangi-awan","hujan-bintang","permen-kapas"};
    static final String[] PRESET_NAMES = {"Bulan Ungu","Awan Mimpi","Bintang Malam","Gelombang Laut","Senja Persik","Mint Manis","Sakura Malam","Pelangi Awan","Hujan Bintang","Permen Kapas"};
    static final String[][] PRESET_COLORS = {
        {"#241E5E","#4B348F","#7C5CD6"},{"#7FB2F0","#A8C8FF","#FFD6E8"},
        {"#100D2E","#1E2A5A","#35508F"},{"#0E4D64","#12809C","#5EC8C0"},
        {"#5B2A6E","#C65D7B","#FFB37E"},{"#1F6F5B","#3FA98A","#9AD1C8"},
        {"#3D1E4E","#7B3F6E","#D98CB3"},{"#4A5FBF","#7C8FE8","#B8C6FF"},
        {"#16123A","#33256E","#6D5BD0"},{"#8E5BB5","#C77FB8","#FFB4D6"}};
    String edBackground = "";
    String edPeople = "", edPlace = "", edSymbols = "";
    ImageView bgImageView; View bgOverlayView; PresetBgView bgPresetView; LinearLayout screenWrap;
    String bgCacheName = null; Bitmap bgCacheBitmap = null;
    Button bgRemoveBtn; TextView bgMissingNote, bgLegacyNote;
    final List<PresetBgView> bgSwatchViews = new ArrayList<>();
    final List<String> bgSwatchValues = new ArrayList<>();
    String bgSectionDreamId = null;
    String pendingBackupPassword;

    final List<JSONObject> dreams = new ArrayList<>();
    SharedPreferences prefs;
    FrameLayout root;
    String screen = "list";
    String query = "";
    String filterDate = null;
    boolean filterBad, filterRepeat, filterLucid;
    LinearLayout filterRow;
    long pausedAt = 0;
    boolean unlocked = false;
    boolean splashDone = false;
    View splashView;
    Handler splashHandler;
    Runnable splashFinish;
    final List<Animator> splashAnims = new ArrayList<>();
    Calendar calCursor = Calendar.getInstance();
    AlertDialog activeDialog;
    boolean externalActive = false;
    String storageNote = "";
    long lastDraftSync = 0;
    long dataSeq = 0;
    long readSeq = -1;
    JSONObject readDraft = null;
    boolean clickGuard() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastGuardClick < 320) return true;
        lastGuardClick = now; return false;
    }
    AlertDialog track(AlertDialog d) {
        activeDialog = d;
        return d;
    }
    // ---------- animasi (splash, tekan, transisi) ----------
    boolean animOff() {
        try {
            return Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) { return false; }
    }
    void rippleFg(View v, int radiusDp) {
        if (Build.VERSION.SDK_INT < 23) return;
        int c = lightTheme ? Color.argb(56, 36, 30, 66) : Color.argb(72, 255, 255, 255);
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(c), null,
                round(Color.WHITE, radiusDp, 0)));
    }
    View pressable(final View v, final float down) { return pressable(v, down, null, 0f); }
    View pressable(final View v, final float down, final View extra, final float rot) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                if (!view.isEnabled()) return false;
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (animOff()) break;
                        view.animate().cancel();
                        view.animate().scaleX(down).scaleY(down).rotation(rot)
                                .setDuration(120).setInterpolator(PRESS_IN).start();
                        if (extra != null) {
                            extra.animate().cancel();
                            extra.animate().scaleX(1.18f).scaleY(1.18f)
                                    .translationY(-dp(3)).setDuration(140)
                                    .setInterpolator(PRESS_IN).start();
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                    case MotionEvent.ACTION_OUTSIDE:
                        if (animOff()) {
                            view.setScaleX(1f); view.setScaleY(1f); view.setRotation(0f);
                            if (extra != null) {
                                extra.setScaleX(1f); extra.setScaleY(1f);
                                extra.setTranslationY(0f);
                            }
                            break;
                        }
                        view.animate().cancel();
                        view.animate().scaleX(1f).scaleY(1f).rotation(0f)
                                .setDuration(280).setInterpolator(PRESS_OUT).start();
                        if (extra != null) {
                            extra.animate().cancel();
                            extra.animate().scaleX(1f).scaleY(1f).translationY(0f)
                                    .setDuration(300).setInterpolator(PRESS_OUT).start();
                        }
                        break;
                }
                return false; // event tidak ditelan: klik, long-press, scroll tetap jalan
            }
        });
        return v;
    }
    int tabIndex(String name) {
        if ("list".equals(name)) return 0;
        if ("calendar".equals(name)) return 1;
        if ("stats".equals(name)) return 2;
        if ("settings".equals(name)) return 3;
        return -1;
    }
    void animateScreenIn(String prev, String name, final View body, int prevWizard) {
        int dirOverride = pendingDir; pendingDir = 0;
        boolean stagger = listStaggerPending; listStaggerPending = false;
        if (themeAnimating || body == null || animOff()) return;
        int dir;
        if (dirOverride != 0) dir = dirOverride;
        else if ("editor".equals(prev) && "editor".equals(name)) {
            dir = Integer.signum(wizardStep - prevWizard);
            if (dir == 0) return;
        } else if (name.equals(prev)) return;
        else if (tabIndex(prev) >= 0 && tabIndex(name) >= 0)
            dir = Integer.signum(tabIndex(name) - tabIndex(prev));
        else if ("list".equals(name) && ("detail".equals(prev) || "editor".equals(prev))) dir = -1;
        else if ("detail".equals(name) || "editor".equals(name)) dir = 1;
        else dir = 0;
        boolean listStagger = stagger && "list".equals(name);
        float rtl = getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1f : 1f;
        body.setAlpha(0f);
        body.setTranslationX(listStagger ? 0f : dp(28) * dir * rtl);
        body.setTranslationY(!listStagger && dir == 0 ? dp(12) : 0f);
        body.animate().alpha(1f).translationX(0f).translationY(0f)
            .setDuration("editor".equals(prev) && "editor".equals(name) ? 300 : 300)
            .setInterpolator(TRANSITION_INTERP)
            .withEndAction(new Runnable() {
                public void run() { body.setAlpha(1f); body.setTranslationX(0f); body.setTranslationY(0f); }
            });
    }
    AlertDialog showDlg(AlertDialog.Builder b) { return showDlg(b.create()); }
    AlertDialog showDlg(AlertDialog d) {
        track(d);
        if (d.getWindow() != null) d.getWindow().setWindowAnimations(0);
        d.show();
        if (d.getWindow() != null) {
            int w = Math.min((int)(getResources().getDisplayMetrics().widthPixels * 0.88f), dp(420));
            d.getWindow().setLayout(w, WindowManager.LayoutParams.WRAP_CONTENT);
            d.getWindow().setGravity(Gravity.CENTER);
        }
        animateDialogIn(d);
        return d;
    }
    void animateDialogIn(AlertDialog d) {
        if (animOff() || d.getWindow() == null) return;
        final View decor = d.getWindow().getDecorView();
        decor.setAlpha(0f);
        decor.setScaleX(0.92f); decor.setScaleY(0.92f);
        decor.setTranslationY(dp(10));
        decor.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(260).setInterpolator(TRANSITION_INTERP)
            .withEndAction(new Runnable() {
                public void run() {
                    decor.setAlpha(1f); decor.setScaleX(1f); decor.setScaleY(1f); decor.setTranslationY(0f);
                }
            });
    }

    // editor state
    String editingId = null;
    String edEmotion = "";
    String edSleep = "", edClarity = "", edMood = "";
    boolean edBad, edRepeat, edLucid, edLucidSet;
    boolean savingEditor = false;
    int wizardStep = -1;
    int lastWizardStep = -1;
    int pendingDir = 0;
    boolean listStaggerPending = false;
    static final DecelerateInterpolator TRANSITION_INTERP = new DecelerateInterpolator(1.4f);
    static final DecelerateInterpolator PRESS_IN = new DecelerateInterpolator();
    static final OvershootInterpolator PRESS_OUT = new OvershootInterpolator(1.35f);
    long lastGuardClick = 0;
    int editorSession = 0;
    String currentDetailId = null;
    boolean resumeEditor = false;
    String keepTitle = "", keepStory = "";
    boolean editorFromDraft = false;
    long edDate = System.currentTimeMillis();
    String edTime = "";
    String edZoneId = "";
    boolean dataLoadTrusted = false;
    EditText inTitle, inStory, inPeople, inPlace, inSymbols;
    TextView edDateLabel, edTimeLabel;
    LinearLayout emotionRow, tagRow;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("dreamify", MODE_PRIVATE);
        applyTheme(prefs.getBoolean("theme_light", false));
        setTheme(lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lpw = getWindow().getAttributes();
            lpw.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER;
            getWindow().setAttributes(lpw);
        }
        prefs.edit().remove("bg_pick_editor").remove("bg_pick_target").remove("bg_pick_session").apply();
        loadDreams();
        cleanupBackgroundOrphans();
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        showSplash();
    }

    @Override protected void onPause() { super.onPause(); pausedAt = System.currentTimeMillis(); lastDraftSync = 0; saveDraftIfEditing(); }
    @Override protected void onResume() {
        super.onResume();
        if (!"splash".equals(screen) && hasPin() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 60000) showLock();
    }
    @Override protected void onDestroy() {
        splashDone = true;
        if (splashHandler != null && splashFinish != null) splashHandler.removeCallbacks(splashFinish);
        for (Animator a : splashAnims) a.cancel();
        splashAnims.clear();
        if (splashView != null) splashView.animate().cancel();
        super.onDestroy();
    }
    @Override public void onBackPressed() {
        if ("splash".equals(screen)) finishSplash();
        else if ("list".equals(screen)) super.onBackPressed();
        else if ("lock".equals(screen)) super.onBackPressed();
        else if ("editor".equals(screen) && wizardStep > 0) { saveDraftIfEditing(); showWizard(wizardStep - 1); }
        else if ("editor".equals(screen) && wizardStep == 0) { saveDraftIfEditing(); reopenEditor(); }
        else { saveDraftIfEditing(); showList(); }
    }

    // ---------- data ----------
    // Satu file utama: Android/data/id.faygo.dreamify/files/dreamify.json
    // Berisi semua mimpi + draf, format sama dengan file cadangan, jadi bisa
    // disalin lewat file manager untuk backup dan dipulihkan lagi.
    // PIN sengaja TIDAK masuk file itu, tetap di penyimpanan internal.
    File externalDir() {
        try {
            if (!Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) return null;
            File d = getExternalFilesDir(null);
            if (d == null) return null;
            if (!d.exists() && !d.mkdirs()) return null;
            return d.canWrite() ? d : null;
        } catch (Exception e) { return null; }
    }
    File mainFile() { File d = externalDir(); return d == null ? null : new File(d, "dreamify.json"); }
    File internalFile() { return new File(getFilesDir(), "dreams.json"); }
    String mainPathText() {
        return "Android/data/id.faygo.dreamify/files/dreamify.json";
    }
    JSONObject draftJson() throws Exception {
        JSONObject d = new JSONObject();
        d.put("id", prefs.getString("draft_id", ""));
        d.put("title", prefs.getString("draft_title", ""));
        d.put("story", prefs.getString("draft_story", ""));
        d.put("people", prefs.getString("draft_people", ""));
        d.put("place", prefs.getString("draft_place", ""));
        d.put("symbols", prefs.getString("draft_symbols", ""));
        d.put("emotion", prefs.getString("draft_emotion", ""));
        d.put("sleepQuality", prefs.getString("draft_sleep", ""));
        d.put("clarity", prefs.getString("draft_clarity", ""));
        d.put("mood", prefs.getString("draft_mood", ""));
        d.put("bad", prefs.getBoolean("draft_bad", false));
        d.put("repeat", prefs.getBoolean("draft_repeat", false));
        d.put("lucid", prefs.getBoolean("draft_lucid", false));
        d.put("lucidSet", prefs.getBoolean("draft_lucid_set", false));
        d.put("background", sanitizeBackground(prefs.getString("draft_background", "")));
        String dt = sanitizeDreamTime(prefs.getString("draft_time", ""));
        d.put("dreamTime", dt);
        d.put("timeSet", !dt.isEmpty());
        d.put("zoneId", dt.isEmpty() ? "" : sanitizeZoneId(prefs.getString("draft_zone_id", "")));
        d.put("date", prefs.getLong("draft_date", 0));
        d.put("updatedAt", prefs.getLong("draft_updated", 0));
        return d;
    }
    boolean validDraft(JSONObject d) {
        if (d == null) return true;
        try {
            strictStr(d, "id", 100); strictStr(d, "title", 500);
            strictStr(d, "story", 100000); strictStr(d, "people", 1000);
            strictStr(d, "place", 1000); strictStr(d, "symbols", 1000);
            strictStr(d, "emotion", 50); strictStr(d, "sleepQuality", 50);
            strictStr(d, "clarity", 50); strictStr(d, "mood", 50);
            strictBool(d, "bad"); strictBool(d, "repeat"); strictBool(d, "lucid"); strictBool(d, "lucidSet");
            strictBool(d, "timeSet"); strictStr(d, "zoneId", 64);
            strictLong(d, "date", 0); strictLong(d, "updatedAt", 0);
            return true;
        } catch (Exception e) { return false; }
    }
    void applyDraft(JSONObject d) {
        if (d == null || !validDraft(d)) return;
        long incoming = d.optLong("updatedAt", 0);
        long current = prefs.getLong("draft_updated", 0);
        boolean incomingEmpty = d.optString("story").isEmpty() && d.optString("title").isEmpty();
        boolean currentFull = !prefs.getString("draft_story", "").isEmpty()
                || !prefs.getString("draft_title", "").isEmpty();
        if (incoming < current) return;
        if (incomingEmpty && currentFull && incoming <= current) return;
        prefs.edit()
            .putString("draft_id", d.optString("id"))
            .putString("draft_title", d.optString("title"))
            .putString("draft_story", d.optString("story"))
            .putString("draft_people", d.optString("people"))
            .putString("draft_place", d.optString("place"))
            .putString("draft_symbols", d.optString("symbols"))
            .putString("draft_emotion", pickOpt(d.optString("emotion"), EMOTIONS))
            .putString("draft_sleep", pickOpt(d.optString("sleepQuality"), SLEEP_OPTS))
            .putString("draft_clarity", pickOpt(d.optString("clarity"), CLARITY_OPTS))
            .putString("draft_mood", pickOpt(d.optString("mood"), MOOD_OPTS))
            .putBoolean("draft_bad", d.optBoolean("bad"))
            .putBoolean("draft_repeat", d.optBoolean("repeat"))
            .putBoolean("draft_lucid", d.optBoolean("lucid"))
            .putBoolean("draft_lucid_set", d.optBoolean("lucidSet") || d.optBoolean("lucid"))
            .putString("draft_background", sanitizeBackground(d.opt("background")))
            .putString("draft_time", sanitizeDreamTime(d.opt("dreamTime")))
            .putBoolean("draft_time_set", !sanitizeDreamTime(d.opt("dreamTime")).isEmpty())
            .putString("draft_zone_id", sanitizeZoneId(d.optString("zoneId")))
            .putLong("draft_date", d.optLong("date"))
            .putLong("draft_updated", Math.max(incoming, current))
            .commit();
    }
    String mainJson() throws Exception { return mainJson(true); }
    String mainJson(boolean includeDraft) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Dreamify");
        root.put("version", 1);
        root.put("format", "dreamify-main");
        root.put("mainVersion", 1);
        root.put("seq", dataSeq);
        root.put("savedAt", System.currentTimeMillis());
        root.put("exportedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));
        JSONArray a = new JSONArray();
        for (JSONObject d : dreams) a.put(d);
        root.put("dreams", a);
        root.put("draft", includeDraft ? draftJson() : new JSONObject());
        return root.toString(2);
    }
    byte[] readBytes(File f) throws Exception {
        if (f.length() > 20L * 1024 * 1024) throw new Exception("terlalu besar");
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        FileInputStream in = new FileInputStream(f);
        byte[] chunk = new byte[8192]; int n; long total = 0;
        while ((n = in.read(chunk)) != -1) {
            total += n;
            if (total > 20L * 1024 * 1024) { in.close(); throw new Exception("terlalu besar"); }
            bos.write(chunk, 0, n);
        }
        in.close();
        return bos.toByteArray();
    }
    boolean writeAtomic(File target, byte[] bytes) {
        try {
            File dir = target.getParentFile();
            if (dir != null && !dir.exists()) dir.mkdirs();
            File tmp = new File(dir, target.getName() + "." + System.nanoTime() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(bytes); out.getFD().sync(); out.close();
            if (target.exists()) {
                try {
                    File gen = new File(dir, target.getName() + ".bak");
                    FileInputStream cin = new FileInputStream(target);
                    FileOutputStream cout = new FileOutputStream(gen);
                    byte[] buf = new byte[8192]; int rn;
                    while ((rn = cin.read(buf)) != -1) cout.write(buf, 0, rn);
                    cout.getFD().sync(); cout.close(); cin.close();
                } catch (Exception ignored) {}
            }
            if (tmp.renameTo(target)) return true;
            File bak = new File(dir, target.getName() + ".bak");
            if (bak.exists()) bak.delete();
            boolean movedOld = !target.exists() || target.renameTo(bak);
            if (movedOld && tmp.renameTo(target)) { bak.delete(); return true; }
            if (movedOld && bak.exists() && !target.exists()) bak.renameTo(target);
            tmp.delete();
            return false;
        } catch (Exception e) { return false; }
    }
    void quarantine(File f, String prefix) {
        try {
            if (f != null && f.exists())
                f.renameTo(new File(f.getParentFile(), prefix + System.currentTimeMillis() + "-" + System.nanoTime() + ".json"));
        } catch (Exception ignored) {}
    }
    String pickOpt(String v, String[] opts) {
        if ("Meh".equals(v)) v = "Kurang nyenyak";
        else if ("Hebat".equals(v)) v = "Nyenyak";
        else if ("Super duper".equals(v)) v = "Sangat nyenyak";
        else if ("Sangat negatif".equals(v)) v = "Sangat tidak menyenangkan";
        else if ("Negatif".equals(v)) v = "Tidak menyenangkan";
        else if ("Normal".equals(v)) v = "Biasa saja";
        else if ("Wah Wah".equals(v)) v = "Sangat menyenangkan";
        for (String o : opts) if (o.equals(v)) return v;
        return "";
    }
    List<JSONObject> parseDreamArray(JSONArray a) throws Exception {
        if (a.length() > 5000) throw new Exception("terlalu banyak");
        List<JSONObject> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            JSONObject src = a.getJSONObject(i);
            JSONObject d = new JSONObject();
            String id = strictStr(src, "id", 100);
            String story = strictStr(src, "story", 100000);
            if (id.trim().isEmpty() || story.trim().isEmpty()) throw new Exception("mimpi rusak");
            if (!seen.add(id)) throw new Exception("id ganda");
            d.put("id", id); d.put("story", story);
            d.put("title", strictStr(src, "title", 500));
            d.put("people", strictStr(src, "people", 1000));
            d.put("place", strictStr(src, "place", 1000));
            d.put("symbols", strictStr(src, "symbols", 1000));
            String emo = strictStr(src, "emotion", 50);
            boolean emoOk = emo.isEmpty();
            for (String e : EMOTIONS) if (e.equals(emo)) emoOk = true;
            d.put("emotion", emoOk ? emo : "");
            d.put("sleepQuality", pickOpt(strictStr(src, "sleepQuality", 50), SLEEP_OPTS));
            d.put("clarity", pickOpt(strictStr(src, "clarity", 50), CLARITY_OPTS));
            d.put("mood", pickOpt(strictStr(src, "mood", 50), MOOD_OPTS));
            d.put("bad", strictBool(src, "bad"));
            d.put("repeat", strictBool(src, "repeat"));
            boolean lucidVal = strictBool(src, "lucid");
            d.put("lucid", lucidVal);
            d.put("lucidSet", strictBool(src, "lucidSet") || lucidVal);
            long dd = strictLong(src, "dreamDate", now);
            if (dd < 0 || dd > now) dd = now;
            d.put("dreamDate", dd);
            long ua = strictLong(src, "updatedAt", dd);
            if (ua < 0 || ua > now) ua = Math.min(dd, now);
            d.put("updatedAt", ua);
            long ca = strictLong(src, "createdAt", now);
            if (ca <= 0 || ca > now) ca = dd;
            d.put("createdAt", ca);
            String zoneId = sanitizeZoneId(strictStr(src, "dreamZoneId", 64));
            boolean timeSet = strictBool(src, "dreamTimeSet");
            String dreamTime = sanitizeDreamTime(src.opt("dreamTime"));
            if (timeSet) {
                SimpleDateFormat zf = new SimpleDateFormat("HH:mm", Locale.US);
                if (!zoneId.isEmpty()) zf.setTimeZone(TimeZone.getTimeZone(zoneId));
                dreamTime = zf.format(new Date(dd));
            } else if (!dreamTime.isEmpty()) {
                timeSet = true;
            } else {
                zoneId = "";
            }
            d.put("dreamTime", dreamTime);
            d.put("dreamTimeSet", timeSet);
            d.put("dreamZoneId", timeSet ? zoneId : "");
            d.put("background", sanitizeBackground(src.opt("background")));
            d.put("reflectionFeeling", strictStr(src, "reflectionFeeling", 80));
            d.put("reflectionEnding", strictStr(src, "reflectionEnding", 80));
            d.put("reflectionContext", strictStr(src, "reflectionContext", 80));
            d.put("reflectionNeed", strictStr(src, "reflectionNeed", 80));
            d.put("reflectionText", strictStr(src, "reflectionText", 5000));
            d.put("visualStyle", pickOpt(strictStr(src, "visualStyle", 40),
                new String[]{"Sketsa pensil", "Cat air", "Ilustrasi malam lembut", "Kolase simbol"}));
            out.add(d);
        }
        return out;
    }
    List<JSONObject> readDataFile(File f, boolean applyDraftToo) {
        readSeq = -1; readDraft = null;
        try {
            String text = new String(readBytes(f), StandardCharsets.UTF_8).trim();
            if (text.startsWith("[")) { readSeq = 0; return parseDreamArray(new JSONArray(text)); }
            JSONObject root = new JSONObject(text);
            if (!"Dreamify".equals(root.optString("app"))) return null;
            if (root.optInt("mainVersion", 1) > 1 || root.optDouble("version", 1) > 1) return null;
            List<JSONObject> list = parseDreamArray(root.getJSONArray("dreams"));
            readSeq = root.optLong("seq", 0);
            if (root.has("draft") && !root.isNull("draft")) {
                JSONObject d = root.getJSONObject("draft");
                if (validDraft(d)) readDraft = d;
            }
            return list;
        } catch (Exception e) { return null; }
        catch (StackOverflowError e) { return null; }
    }
    void loadDreams() {
        dreams.clear();
        File ext = mainFile();
        File internal = internalFile();
        List<JSONObject> extList = (ext != null && ext.exists()) ? readDataFile(ext, false) : null;
        long extSeq = readSeq; JSONObject extDraft = readDraft;
        if (extList == null && ext != null) {
            for (String suf : new String[]{".bak", ".tmp"}) {
                File alt = new File(ext.getParentFile(), ext.getName() + suf);
                if (alt.exists()) { extList = readDataFile(alt, false); if (extList != null) { extSeq = readSeq; extDraft = readDraft; break; } }
            }
        }
        List<JSONObject> intList = internal.exists() ? readDataFile(internal, false) : null;
        long intSeq = readSeq; JSONObject intDraft = readDraft;
        if (intList == null) {
            File intBak = new File(internal.getParentFile(), internal.getName() + ".bak");
            if (intBak.exists()) { intList = readDataFile(intBak, false); if (intList != null) { intSeq = readSeq; intDraft = readDraft; } }
        }
        boolean seqEqualConflict = extList != null && intList != null && extSeq == intSeq
                && !extList.toString().equals(intList.toString());
        boolean migrated = prefs.getBoolean("main_migrated", false);
        boolean useExt;
        if (extList != null && intList != null) {
            if (extSeq != intSeq) useExt = extSeq > intSeq;
            else if (extList.size() != intList.size()) useExt = migrated ? extList.size() >= intList.size() : extList.size() > intList.size();
            else useExt = true;
        } else useExt = extList != null;
        if (useExt) {
            dataLoadTrusted = true;
            dreams.addAll(extList);
            dataSeq = Math.max(extSeq, prefs.getLong("data_seq", 0));
            if (extDraft != null) applyDraft(extDraft);
            externalActive = true;
            prefs.edit().putBoolean("main_migrated", true).putLong("data_seq", dataSeq).commit();
            if (intList == null && internal.exists()) quarantine(internal, "dreams-rusak-");
            else if (intList != null && (intSeq < extSeq || seqEqualConflict)) quarantine(internal, "dreams-konflik-");
            try {
                byte[] cur = mainJson().getBytes(StandardCharsets.UTF_8);
                writeAtomic(internal, cur);
                if (ext != null) writeAtomic(ext, cur);
            } catch (Exception ignored) {}
        } else if (intList != null) {
            dataLoadTrusted = true;
            dreams.addAll(intList);
            dataSeq = Math.max(intSeq, prefs.getLong("data_seq", 0));
            if (intDraft != null) applyDraft(intDraft);
            if (ext != null && ext.exists() && extList == null) quarantine(ext, "dreamify-rusak-");
            else if (extList != null && (extSeq < intSeq || seqEqualConflict)) quarantine(ext, "dreamify-konflik-");
            boolean ok = false;
            if (ext != null) {
                try {
                    ok = writeAtomic(ext, mainJson().getBytes(StandardCharsets.UTF_8));
                    if (ok) {
                        List<JSONObject> check = readDataFile(ext, false);
                        ok = check != null && check.size() == dreams.size();
                    }
                } catch (Exception e) { ok = false; }
            }
            externalActive = ok;
            if (ok) prefs.edit().putBoolean("main_migrated", true).putLong("data_seq", dataSeq).commit();
            else storageNote = "Folder Android/data belum bisa ditulis, data sementara tetap di penyimpanan internal.";
        } else {
            if (ext != null && ext.exists()) {
                quarantine(ext, "dreamify-rusak-");
                storageNote = "File data rusak dipindah agar bisa diselamatkan manual.";
            }
            if (internal.exists()) quarantine(internal, "dreams-rusak-");
            dataSeq = prefs.getLong("data_seq", 0);
            if (prefs.getBoolean("main_migrated", false)) {
                storageNote = "File data tidak ditemukan. Ini bukan berarti mimpi kosong: periksa folder Android/data atau pulihkan cadangan. File kosong tidak dibuat agar data lama tidak tertimpa.";
                externalActive = false;
            } else if (ext != null) {
                dataLoadTrusted = true;
                try { externalActive = writeAtomic(ext, mainJson().getBytes(StandardCharsets.UTF_8)); }
                catch (Exception e) { externalActive = false; }
                if (externalActive) prefs.edit().putBoolean("main_migrated", true).commit();
            }
        }
        sortDreams();
    }
    void sortDreams() {
        Collections.sort(dreams, new Comparator<JSONObject>() {
            public int compare(JSONObject x, JSONObject y) {
                return Long.compare(y.optLong("dreamDate"), x.optLong("dreamDate"));
            }
        });
    }
    boolean saveDreams() {
        if (dreams.size() > 5000) { toast("Mimpi sudah 5.000, hapus atau ekspor dulu sebelum menambah"); return false; }
        dataSeq++;
        prefs.edit().putLong("data_seq", dataSeq).commit();
        byte[] bytes;
        try { bytes = mainJson().getBytes(StandardCharsets.UTF_8); }
        catch (Exception e) { toast("Gagal menyimpan data"); return false; }
        if (bytes.length > 19L * 1024 * 1024) { toast("Data terlalu besar untuk disimpan aman, pendekkan cerita terpanjang dulu"); return false; }
        File ext = mainFile();
        boolean extOk = ext != null && writeAtomic(ext, bytes);
        boolean intOk = writeAtomic(internalFile(), bytes);
        externalActive = extOk;
        if (extOk) prefs.edit().putBoolean("main_migrated", true).commit();
        if (!extOk && intOk) toast("Tersimpan di internal, folder Android/data sedang bermasalah");
        if (!extOk && !intOk) { toast("Gagal menyimpan data"); return false; }
        return true;
    }
    JSONObject findDream(String id) {
        for (JSONObject d : dreams) if (id.equals(d.optString("id"))) return d;
        return null;
    }

    // ---------- helpers UI ----------
    boolean lockedOut() { return hasPin() && !unlocked; }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    GradientDrawable round(int color, int radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }
    TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    LinearLayout.LayoutParams lpM(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b)); return p;
    }
    Button btn(String s, int bg, int fg) {
        Button b = new Button(this);
        b.setText(s); b.setTextColor(fg); b.setTextSize(15); b.setAllCaps(false);
        b.setBackground(round(bg, 16, 0)); b.setPadding(dp(16), dp(10), dp(16), dp(10));
        b.setMinHeight(dp(52));
        rippleFg(b, 16); pressable(b, 0.96f);
        return b;
    }
    ImageView icon(int res, int sizeDp) {
        ImageView i = new ImageView(this);
        i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        i.setImageResource(res);
        if (res == R.drawable.ic_moon || res == R.drawable.ic_star || res == R.drawable.ic_lock
                || res == R.drawable.ic_flame || res == R.drawable.ic_sun || res == R.drawable.ic_sparkles
                || res == R.drawable.ic_sunrise) i.setColorFilter(MOON_TEXT);
        else if (res == R.drawable.ic_trash || res == R.drawable.ic_heart || res == R.drawable.ic_pin) i.setColorFilter(CORAL);
        else if (res == R.drawable.ic_eye || res == R.drawable.ic_ghost || res == R.drawable.ic_cloud
                || res == R.drawable.ic_cloud_rain || res == R.drawable.ic_storm) i.setColorFilter(TEXT);
        else i.setColorFilter(ACCENT);
        i.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
        return i;
    }
    EditText input(String hint, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setHintTextColor(MUTED); e.setTextColor(TEXT); e.setTextSize(16);
        e.setBackground(round(CARD2, 14, LINE));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        e.setMinHeight(dp(52));
        if (multi) { e.setMinLines(6); e.setGravity(Gravity.TOP); }
        return e;
    }
    ScrollView scroll(View child) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(child, new ScrollView.LayoutParams(-1, -2));
        return s;
    }
    String fmtDate(long ms) {
        return new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID")).format(new Date(ms));
    }
    String fmtShort(long ms) {
        return new SimpleDateFormat("d MMM yyyy", new Locale("id", "ID")).format(new Date(ms));
    }
    String fmtTimeMs(long ms) {
        return new SimpleDateFormat("HH.mm", new Locale("id", "ID")).format(new Date(ms));
    }
    String fmtDateTime(long ms) {
        return new SimpleDateFormat("EEEE, d MMMM yyyy, HH.mm", new Locale("id", "ID")).format(new Date(ms));
    }
    String fmtShortDateTime(long ms) {
        return new SimpleDateFormat("d MMM yyyy, HH.mm", new Locale("id", "ID")).format(new Date(ms));
    }
    String sanitizeDreamTime(Object v) {
        return (v instanceof String && ((String) v).matches("([01][0-9]|2[0-3]):[0-5][0-9]")) ? (String) v : "";
    }
    String sanitizeZoneId(Object v) {
        if (!(v instanceof String)) return "";
        String z = ((String) v).trim();
        if (z.isEmpty() || z.length() > 64 || !z.matches("[A-Za-z0-9_+\\-/]+")) return "";
        for (String id : TimeZone.getAvailableIDs()) if (id.equals(z)) return z;
        return "";
    }
    String displayDreamTime(String t) {
        String v = sanitizeDreamTime(t);
        return v.isEmpty() ? "" : v.replace(':', '.');
    }
    String dayKey(long ms) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ms));
    }

    LinearLayout shell(String title, String subtitle) {
        LinearLayout page = col();
        page.setBackgroundColor(Color.TRANSPARENT);
        page.setPadding(dp(20), dp(24), dp(20), dp(16));
        LinearLayout head = row();
        head.addView(icon(R.drawable.ic_moon, 30));
        LinearLayout ht = col(); ht.setPadding(dp(10), 0, 0, 0);
        ht.addView(tv(title, 26, TEXT, true));
        if (subtitle != null) ht.addView(tv(subtitle, 13, MUTED, false));
        head.addView(ht);
        page.addView(head);
        return page;
    }
    void setScreen(String name, View content, boolean nav) { setScreen(name, content, nav, true); }
    void setScreen(String name, View content, boolean nav, boolean scrollContent) {
        setScreen(name, content, nav, scrollContent, null);
    }
    void setScreen(String name, View content, boolean nav, boolean scrollContent, String bgName) {
        String prevScreen = screen;
        int prevWizard = lastWizardStep;
        screen = name;
        root.removeAllViews();
        FrameLayout frame = new FrameLayout(this);
        bgImageView = new ImageView(this);
        bgImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImageView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bgImageView.setVisibility(View.GONE);
        frame.addView(bgImageView, new FrameLayout.LayoutParams(-1, -1));
        bgPresetView = new PresetBgView(0, false);
        bgPresetView.setVisibility(View.GONE);
        bgPresetView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        frame.addView(bgPresetView, new FrameLayout.LayoutParams(-1, -1));
        bgOverlayView = new View(this);
        int shadeTop = lightTheme ? Color.argb(208, 245, 242, 255) : Color.argb(218, 16, 13, 32);
        int shadeBot = lightTheme ? Color.argb(232, 245, 242, 255) : Color.argb(238, 16, 13, 32);
        bgOverlayView.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{shadeTop, shadeBot}));
        bgOverlayView.setVisibility(View.GONE);
        frame.addView(bgOverlayView, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout wrap = col();
        screenWrap = wrap;
        View body = scrollContent ? scroll(content) : content;
        wrap.addView(body, lp(-1, 0));
        ((LinearLayout.LayoutParams) body.getLayoutParams()).weight = 1;
        wrap.setClipChildren(false);
        if (nav) wrap.addView(bottomNav(), lp(-1, dp(96)));
        frame.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
        root.addView(frame, new FrameLayout.LayoutParams(-1, -1));
        applyBackgroundLayer(bgName);
        animateScreenIn(prevScreen, name, body, prevWizard);
        lastWizardStep = wizardStep;
    }
    boolean applyBackgroundLayer(String name) {
        boolean shown = false;
        int preset = presetIndex(name);
        if (preset >= 0 && bgPresetView != null) {
            bgPresetView.setPreset(preset); shown = true;
            if (bgImageView != null) bgImageView.setVisibility(View.GONE);
            bgPresetView.setVisibility(View.VISIBLE);
        } else {
            if (bgPresetView != null) bgPresetView.setVisibility(View.GONE);
            if (validBackgroundName(name) && bgImageView != null) {
                Bitmap bmp = loadBackgroundBitmap(name);
                if (bmp != null) { bgImageView.setImageBitmap(bmp); shown = true; }
            }
            if (bgImageView != null) bgImageView.setVisibility(shown ? View.VISIBLE : View.GONE);
        }
        if (bgOverlayView != null) {
            int top, bot;
            if (preset >= 0) {
                top = lightTheme ? Color.argb(120, 245, 242, 255) : Color.argb(110, 16, 13, 32);
                bot = lightTheme ? Color.argb(175, 245, 242, 255) : Color.argb(165, 16, 13, 32);
            } else {
                top = lightTheme ? Color.argb(208, 245, 242, 255) : Color.argb(218, 16, 13, 32);
                bot = lightTheme ? Color.argb(232, 245, 242, 255) : Color.argb(238, 16, 13, 32);
            }
            bgOverlayView.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot}));
            bgOverlayView.setVisibility(shown ? View.VISIBLE : View.GONE);
        }
        if (screenWrap != null) screenWrap.setBackgroundColor(shown ? Color.TRANSPARENT : BG);
        return shown;
    }
    Bitmap loadBackgroundBitmap(String name) {
        if (name != null && name.equals(bgCacheName) && bgCacheBitmap != null && !bgCacheBitmap.isRecycled())
            return bgCacheBitmap;
        try {
            File f = backgroundFile(name);
            if (f == null || !f.exists() || f.length() == 0 || f.length() > 10L * 1024 * 1024) return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > 8000 || bounds.outHeight > 8000 || (long) bounds.outWidth * bounds.outHeight > 25L * 1000 * 1000) return null;
            int sample = 1;
            while (sample < 64 && (bounds.outWidth / (sample * 2) >= BG_MAX_EDGE
                    || bounds.outHeight / (sample * 2) >= BG_MAX_EDGE)) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
            if (bmp != null) { bgCacheName = name; bgCacheBitmap = bmp; }
            return bmp;
        } catch (Exception e) { return null; }
        catch (OutOfMemoryError e) { return null; }
    }
    View bottomNav() {
        FrameLayout box = new FrameLayout(this);
        box.setClipChildren(false); box.setClipToPadding(false);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(-1, dp(72));
        barLp.gravity = Gravity.BOTTOM;
        box.addView(new NavBarView(), barLp);
        LinearLayout nav = row();
        nav.setPadding(dp(8), 0, dp(8), dp(2));
        String[] names = {"list", "calendar", "stats", "settings"};
        String[] labels = {"Awal", "Jurnal", "Tren", "Atur"};
        int[] icons = {R.drawable.ic_book, R.drawable.ic_calendar, R.drawable.ic_chart, R.drawable.ic_settings};
        for (int i = 0; i < names.length; i++) {
            if (i == 2) nav.addView(new View(this), lp(dp(76), dp(1)));
            LinearLayout.LayoutParams p = lp(0, -1); p.weight = 1;
            p.setMargins(dp(2), dp(4), dp(2), dp(4));
            nav.addView(navCell(names[i], labels[i], icons[i]), p);
        }
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(-1, dp(72));
        navLp.gravity = Gravity.BOTTOM;
        box.addView(nav, navLp);
        ImageView add = new ImageView(this);
        add.setImageResource(R.drawable.ic_plus);
        add.setColorFilter(Color.parseColor("#0B1026"));
        add.setPadding(dp(15), dp(15), dp(15), dp(15));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed},
                fabBg(new int[]{Color.parseColor("#9D8CFF"), Color.parseColor("#7DD3FC")}));
        bg.addState(new int[]{}, fabBg(new int[]{Color.parseColor("#B8A1FF"),
                Color.parseColor("#9DB4FF"), Color.parseColor("#7DD3FC")}));
        add.setBackground(bg);
        add.setElevation(dp(8));
        add.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
        });
        add.setClickable(true); add.setFocusable(true);
        add.setContentDescription("Catat mimpi");
        rippleFg(add, 999); pressable(add, 0.90f, null, 90f);
        add.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openEditor(null); }
        });
        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(dp(60), dp(60));
        fabLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        box.addView(add, fabLp);
        TextView catat = tv("Catat", 12, ACCENT, true);
        catat.setGravity(Gravity.CENTER);
        catat.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        catat.setClickable(true);
        pressable(catat, 0.92f);
        catat.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor(null); } });
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(76), dp(24));
        clp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        clp.bottomMargin = dp(4);
        box.addView(catat, clp);
        return box;
    }
    GradientDrawable fabBg(int[] colors) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(1), Color.argb(90, 205, 191, 255));
        return g;
    }
    LinearLayout navCell(final String name, String label, int iconRes) {
        boolean selected = name.equals(screen);
        LinearLayout cell = col(); cell.setGravity(Gravity.CENTER);
        cell.setPadding(0, dp(6), 0, dp(4));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed}, round(CARD2, 16, 0));
        bg.addState(new int[]{}, round(selected ? CARD2 : Color.TRANSPARENT, 16, 0));
        cell.setBackground(bg); cell.setSelected(selected); cell.setClickable(true); cell.setFocusable(true);
        cell.setContentDescription(label);
        ImageView ic = icon(iconRes, 24);
        ic.setColorFilter(selected ? ACCENT : MUTED);
        cell.addView(ic);
        TextView t = tv(label, 12, selected ? ACCENT : MUTED, selected);
        t.setGravity(Gravity.CENTER); t.setMaxLines(1);
        cell.addView(t);
        rippleFg(cell, 16); pressable(cell, 0.94f, ic, 0f);
        cell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if ("list".equals(name)) { filterDate = null; showList(); }
                else if ("calendar".equals(name)) showCalendar();
                else if ("stats".equals(name)) showStats();
                else showSettings();
            }
        });
        return cell;
    }
    class NavBarView extends View {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path fillPath = new Path();
        final Path topPath = new Path();
        NavBarView() {
            super(MainActivity.this);
            fill.setColor(NAVBG); fill.setStyle(Paint.Style.FILL);
            stroke.setColor(LINE); stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(Math.max(1f, dp(1)));
            stroke.setStrokeJoin(Paint.Join.ROUND); stroke.setStrokeCap(Paint.Cap.ROUND);
        }
        void topEdge(Path p, float w, float cx, float cr) {
            // lekuk 92x42 di tengah untuk lingkaran Catat
            p.quadTo(0, 0, cr, 0);
            p.lineTo(cx - dp(46), 0);
            p.quadTo(cx - dp(46), dp(42), cx, dp(42));
            p.quadTo(cx + dp(46), dp(42), cx + dp(46), 0);
            p.lineTo(w - cr, 0);
            p.quadTo(w, 0, w, cr);
        }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float cx = w / 2f, cr = dp(24);
            fillPath.reset(); topPath.reset();
            fillPath.moveTo(0, h); fillPath.lineTo(0, cr);
            topEdge(fillPath, w, cx, cr);
            fillPath.lineTo(w, h); fillPath.close();
            topPath.moveTo(0, cr);
            topEdge(topPath, w, cx, cr);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            c.drawPath(fillPath, fill);
            c.drawPath(topPath, stroke);
        }
    }

    // ---------- daftar mimpi ----------
    void showList() {
        if (lockedOut()) { showLock(); return; }
        LinearLayout page = shell("Dreamify", dreams.isEmpty()
                ? "Catat mimpimu sebelum hilang"
                : dreams.size() + " mimpi tersimpan di HP ini");
        if (!prefs.getString("draft_story", "").trim().isEmpty() || !prefs.getString("draft_title", "").trim().isEmpty()) {
            Button draft = btn("Lanjutkan draf yang belum selesai", CARD2, ACCENT);
            draft.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor("draft"); } });
            page.addView(draft, lpM(-1, -2, 0, 18, 0, 4));
            Button delDraft = btn("Hapus draf", CARD2, CORAL);
            delDraft.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    showDlg(dlg()
                        .setTitle("Hapus draf?")
                        .setMessage("Draf yang belum selesai akan dihapus. Mimpi yang sudah tersimpan tidak ikut terhapus.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus draf", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int w) { if (lockedOut()) { showLock(); return; } String bg = prefs.getString("draft_background", ""); clearDraft(); deleteBackgroundIfUnreferenced(bg); toast("Draf dihapus"); showList(); }
                        }));
                }
            });
            page.addView(delDraft, lpM(-1, -2, 0, 0, 0, 4));
        }
        // cari
        final EditText search = input("Cari judul, cerita, orang, tempat, simbol...", false);
        search.setText(query);
        search.setSelection(query.length());
        page.addView(search, lpM(-1, -2, 0, 12, 0, 8));
        page.addView(tv("Saring tanda mimpi", 13, MUTED, true), lpM(-1, -2, 0, 4, 0, 6));
        filterRow = row();
        page.addView(filterRow, lpM(-1, -2, 0, 0, 0, 8));
        final LinearLayout listBox = col();
        page.addView(listBox);
        refreshFilters(listBox);
        fillList(listBox, true);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { query = s.toString(); fillList(listBox); }
            public void afterTextChanged(Editable s) {}
        });
        setScreen("list", page, true);
    }
    void refreshFilters(final LinearLayout listBox) {
        if (filterRow == null) return;
        filterRow.removeAllViews();
        String[] labels = {"Semua", "Tidak nyaman", "Berulang", "Sadar"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean selected = idx == 0 ? !(filterBad || filterRepeat || filterLucid)
                    : idx == 1 ? filterBad : idx == 2 ? filterRepeat : filterLucid;
            Button b = chip(labels[idx], selected);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == 0) { filterBad = false; filterRepeat = false; filterLucid = false; }
                    else if (idx == 1) filterBad = !filterBad;
                    else if (idx == 2) filterRepeat = !filterRepeat;
                    else filterLucid = !filterLucid;
                    refreshFilters(listBox);
                    fillList(listBox);
                }
            });
            LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1;
            if (i > 0) p.setMargins(dp(6), 0, 0, 0);
            filterRow.addView(b, p);
        }
    }
    void fillList(LinearLayout box) { fillList(box, false); }
    void fillList(LinearLayout box, boolean stagger) {
        boolean doStagger = stagger && !animOff();
        if (doStagger) listStaggerPending = true;
        int animIdx = 0;
        box.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        if (filterDate != null) {
            TextView f = tv("Menampilkan mimpi tanggal " + filterDate + "  (ketuk tab Awal untuk semua)", 13, MINT, false);
            box.addView(f, lpM(-1, -2, 0, 4, 0, 8));
        }
        for (final JSONObject d : dreams) {
            if (filterDate != null && !filterDate.equals(dayKey(d.optLong("dreamDate")))) continue;
            if (filterBad && !d.optBoolean("bad")) continue;
            if (filterRepeat && !d.optBoolean("repeat")) continue;
            if (filterLucid && !d.optBoolean("lucid")) continue;
            String hay = (d.optString("title") + " " + d.optString("story") + " " + d.optString("people")
                    + " " + d.optString("place") + " " + d.optString("symbols") + " " + d.optString("emotion") + " " + d.optString("sleepQuality") + " " + d.optString("clarity") + " " + d.optString("mood")
                    + " " + d.optString("dreamTime") + " " + displayDreamTime(d.optString("dreamTime")))
                    .toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !hay.contains(q)) continue;
            shown++;
            final LinearLayout card = col();
            card.setBackground(round(CARD, 18, LINE));
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            String title = d.optString("title").trim();
            card.addView(tv(title.isEmpty() ? "Mimpi tanpa judul" : title, 17, TEXT, true));
            String jamMimpi = displayDreamTime(d.optString("dreamTime"));
            card.addView(tv("Mimpi: " + fmtShort(d.optLong("dreamDate")) + (jamMimpi.isEmpty() ? "" : ", " + jamMimpi), 12, MUTED, false));
            if (d.optLong("createdAt") > 0)
                card.addView(tv("Dicatat: " + fmtShortDateTime(d.optLong("createdAt")), 12, MUTED, false));
            String story = d.optString("story").trim().replace("\n", " ");
            if (story.length() > 110) story = story.substring(0, 110) + "...";
            TextView st = tv(story, 14, TEXT2, false);
            card.addView(st, lpM(-1, -2, 0, 6, 0, 0));
            String chips = chipLine(d);
            if (!chips.isEmpty()) card.addView(tv(chips, 12, ACCENT, false), lpM(-1, -2, 0, 8, 0, 0));
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showDetail(d.optString("id")); }
            });
            rippleFg(card, 18); pressable(card, 0.985f);
            box.addView(card, lpM(-1, -2, 0, 0, 0, 12));
            if (doStagger && animIdx < 8) {
                card.setAlpha(0f);
                card.setTranslationY(dp(14));
                card.setClickable(false);
                card.animate().alpha(1f).translationY(0f)
                    .setStartDelay(animIdx * 30L).setDuration(220)
                    .setInterpolator(TRANSITION_INTERP)
                    .withEndAction(new Runnable() {
                        public void run() { card.setAlpha(1f); card.setTranslationY(0f); card.setClickable(true); }
                    });
            }
            animIdx++;
        }
        if (shown == 0) {
            final LinearLayout empty = col(); empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(36), 0, dp(12));
            ImageView cloud = icon(R.drawable.ic_cloud, 64); cloud.setAlpha(0.7f);
            empty.addView(cloud);
            TextView t = tv(q.isEmpty() && filterDate == null && !filterBad && !filterRepeat && !filterLucid
                    ? "Belum ada mimpi tersimpan.\nBegitu bangun, ketuk tombol + di tengah bawah dan tulis apa pun yang masih kamu ingat."
                    : "Tidak ada mimpi yang cocok.", 15, TEXT2, false);
            t.setGravity(Gravity.CENTER);
            empty.addView(t, lpM(-1, -2, 12, 14, 12, 0));
            box.addView(empty);
            if (doStagger) {
                empty.setAlpha(0f);
                empty.setTranslationY(dp(14));
                empty.animate().alpha(1f).translationY(0f)
                    .setDuration(220).setInterpolator(TRANSITION_INTERP)
                    .withEndAction(new Runnable() {
                        public void run() { empty.setAlpha(1f); empty.setTranslationY(0f); }
                    });
            }
        }
    }
    String chipLine(JSONObject d) {
        List<String> c = new ArrayList<>();
        if (!d.optString("emotion").isEmpty()) c.add(d.optString("emotion"));
        if (d.optBoolean("bad")) c.add("Mimpi buruk");
        if (d.optBoolean("repeat")) c.add("Berulang");
        if (d.optBoolean("lucid")) c.add("Sadar");
        StringBuilder sb = new StringBuilder();
        for (String s : c) { if (sb.length() > 0) sb.append("  -  "); sb.append(s); }
        return sb.toString();
    }

    // ---------- detail ----------
    void showDetail(final String id) {
        if (lockedOut()) { showLock(); return; }
        currentDetailId = id; wizardStep = -1;
        final JSONObject d = findDream(id);
        if (d == null) { showList(); return; }
        String jamDetail = displayDreamTime(d.optString("dreamTime"));
        LinearLayout page = shell("Detail mimpi", "Mimpi: " + fmtDate(d.optLong("dreamDate")) + (jamDetail.isEmpty() ? "" : ", " + jamDetail));
        String title = d.optString("title").trim();
        page.addView(tv(title.isEmpty() ? "Mimpi tanpa judul" : title, 24, TEXT, true), lpM(-1, -2, 0, 18, 0, 6));
        String chips = chipLine(d);
        if (!chips.isEmpty()) page.addView(tv(chips, 14, ACCENT, true));
        TextView story = tv(d.optString("story"), 17, TEXT, false);
        story.setLineSpacing(dp(4), 1.15f);
        LinearLayout card = col();
        card.setBackground(round(CARD, 18, LINE));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(story);
        page.addView(card, lpM(-1, -2, 0, 14, 0, 6));
        if (d.optLong("createdAt") > 0) addMeta(page, "Dicatat", fmtDateTime(d.optLong("createdAt")));
        addMeta(page, "Jam mimpi", jamDetail);
        addMeta(page, "Kualitas tidur", d.optString("sleepQuality"));
        addMeta(page, "Kejernihan mimpi", d.optString("clarity"));
        addMeta(page, "Suasana mimpi", d.optString("mood"));
        addMeta(page, "Orang yang muncul", d.optString("people"));
        addMeta(page, "Tempat", d.optString("place"));
        addMeta(page, "Simbol / benda", d.optString("symbols"));
        page.addView(reflectionSection(id, d));
        page.addView(backgroundSection(id));
        LinearLayout actions = row();
        Button edit = btn("Ubah", BTN, ON_BTN);
        edit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor(id); } });
        Button del = btn("Hapus", CARD2, CORAL);
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showDlg(dlg()
                    .setTitle("Hapus mimpi ini?")
                    .setMessage("Mimpi yang dihapus tidak bisa dikembalikan, kecuali kamu punya file cadangan.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface di, int w) {
                            if (lockedOut()) { showLock(); return; }
                            String bgName = d.optString("background");
                            dreams.remove(d);
                            if (saveDreams()) {
                                if (id.equals(prefs.getString("draft_id", ""))) clearDraft();
                                deleteBackgroundIfUnreferenced(bgName); toast("Mimpi dihapus"); showList();
                            }
                            else { dreams.add(d); sortDreams(); }
                        }
                    }));
            }
        });
        Button back = btn("Kembali", CARD2, TEXT2);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showList(); } });
        actions.addView(edit, lpM(0, -2, 0, 0, 6, 0));
        ((LinearLayout.LayoutParams) actions.getChildAt(0).getLayoutParams()).weight = 1;
        actions.addView(del, lpM(0, -2, 6, 0, 6, 0));
        ((LinearLayout.LayoutParams) actions.getChildAt(1).getLayoutParams()).weight = 1;
        actions.addView(back, lpM(0, -2, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) actions.getChildAt(2).getLayoutParams()).weight = 1;
        page.addView(actions, lpM(-1, -2, 0, 20, 0, 0));
        setScreen("detail", page, true, true, d.optString("background"));
    }
    void addMeta(LinearLayout page, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        page.addView(tv(label, 12, MUTED, true), lpM(-1, -2, 0, 14, 0, 2));
        page.addView(tv(value.trim(), 16, TEXT, false));
    }

    // ---------- editor ----------
    void reopenEditor() {
        keepTitle = inTitle == null ? "" : inTitle.getText().toString();
        keepStory = inStory == null ? "" : inStory.getText().toString();
        resumeEditor = true;
        openEditor(editingId);
    }
    void openEditor(String id) {
        if (lockedOut()) { showLock(); return; }
        editorSession++; wizardStep = -1; currentDetailId = null;
        savingEditor = false;
        boolean fromDraft = "draft".equals(id);
        editingId = fromDraft ? (prefs.getString("draft_id", "").isEmpty() ? null : prefs.getString("draft_id", "")) : id;
        JSONObject d = editingId == null ? null : findDream(editingId);
        if (!fromDraft && editingId != null && editingId.equals(prefs.getString("draft_id", ""))
                && (!prefs.getString("draft_story", "").trim().isEmpty() || !prefs.getString("draft_title", "").trim().isEmpty())) fromDraft = true;
        if (fromDraft) d = null;
        editorFromDraft = fromDraft;
        boolean draftFull = !prefs.getString("draft_story", "").trim().isEmpty() || !prefs.getString("draft_title", "").trim().isEmpty();
        if (draftFull && !fromDraft && (editingId == null || !prefs.getString("draft_id", "").equals(editingId)))
            toast("Draf lama dipertahankan dan tidak ditimpa. Selesaikan atau hapus draf itu dari Beranda agar catatan ini ikut tersimpan otomatis.");
        if (!resumeEditor) {
        edEmotion = d != null ? d.optString("emotion") : (fromDraft ? prefs.getString("draft_emotion", "") : "");
        edSleep = d != null ? d.optString("sleepQuality") : (fromDraft ? prefs.getString("draft_sleep", "") : "");
        edClarity = d != null ? d.optString("clarity") : (fromDraft ? prefs.getString("draft_clarity", "") : "");
        edMood = d != null ? d.optString("mood") : (fromDraft ? prefs.getString("draft_mood", "") : "");
        edBad = d != null ? d.optBoolean("bad") : (fromDraft && prefs.getBoolean("draft_bad", false));
        edRepeat = d != null ? d.optBoolean("repeat") : (fromDraft && prefs.getBoolean("draft_repeat", false));
        edLucid = d != null ? d.optBoolean("lucid") : (fromDraft && prefs.getBoolean("draft_lucid", false));
        edLucidSet = d != null ? (d.optBoolean("lucidSet") || edLucid) : (fromDraft && prefs.getBoolean("draft_lucid_set", false));
        edDate = d != null ? d.optLong("dreamDate", System.currentTimeMillis())
                : (fromDraft && prefs.getLong("draft_date", 0) > 0 ? prefs.getLong("draft_date", System.currentTimeMillis()) : System.currentTimeMillis());
        edPeople = d != null ? d.optString("people") : (fromDraft ? prefs.getString("draft_people", "") : "");
        edPlace = d != null ? d.optString("place") : (fromDraft ? prefs.getString("draft_place", "") : "");
        edSymbols = d != null ? d.optString("symbols") : (fromDraft ? prefs.getString("draft_symbols", "") : "");
        edTime = d != null ? sanitizeDreamTime(d.opt("dreamTime"))
                : (fromDraft ? sanitizeDreamTime(prefs.getString("draft_time", ""))
                : new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        edZoneId = d != null ? sanitizeZoneId(d.optString("dreamZoneId"))
                : (fromDraft ? sanitizeZoneId(prefs.getString("draft_zone_id", ""))
                : TimeZone.getDefault().getID());
        edBackground = d != null ? sanitizeBackground(d.opt("background"))
                : (fromDraft ? sanitizeBackground(prefs.getString("draft_background", "")) : "");
        }
        inPeople = null; inPlace = null; inSymbols = null; emotionRow = null; tagRow = null;

        LinearLayout page = col();
        page.setBackgroundColor(Color.TRANSPARENT);
        page.setPadding(dp(20), dp(8), dp(20), dp(16));
        LinearLayout dateTimeLabels = row();
        TextView dateLbl = tv("Tanggal mimpi", 13, MUTED, true);
        TextView timeLbl = tv("Jam mimpi", 13, MUTED, true);
        dateTimeLabels.addView(dateLbl, lpM(0, -2, 0, 10, 8, 6));
        ((LinearLayout.LayoutParams) dateLbl.getLayoutParams()).weight = 1.45f;
        dateTimeLabels.addView(timeLbl, lpM(0, -2, 0, 10, 0, 6));
        ((LinearLayout.LayoutParams) timeLbl.getLayoutParams()).weight = 1f;
        page.addView(dateTimeLabels);
        LinearLayout dateTimeRow = row();
        edDateLabel = tv(fmtShort(edDate), 16, ACCENT, true);
        edDateLabel.setBackground(round(CARD2, 14, LINE));
        edDateLabel.setPadding(dp(14), dp(14), dp(14), dp(14));
        edDateLabel.setMinHeight(dp(52));
        edDateLabel.setGravity(Gravity.CENTER_VERTICAL);
        edDateLabel.setClickable(true); edDateLabel.setFocusable(true);
        rippleFg(edDateLabel, 14); pressable(edDateLabel, 0.97f);
        edDateLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = Calendar.getInstance(); c.setTimeInMillis(edDate);
                DatePickerDialog dlg = new DatePickerDialog(MainActivity.this,
                        lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify,
                        new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(android.widget.DatePicker p, int y, int m, int day) {
                        if (lockedOut()) { showLock(); return; }
                        Calendar old = Calendar.getInstance(); old.setTimeInMillis(edDate);
                        Calendar n = Calendar.getInstance();
                        n.set(y, m, day, old.get(Calendar.HOUR_OF_DAY), old.get(Calendar.MINUTE), 0);
                        n.set(Calendar.MILLISECOND, 0);
                        edDate = Math.min(n.getTimeInMillis(), System.currentTimeMillis());
                        refreshEdDateTimeLabels();
                        saveDraftIfEditing();
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
                dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
                showDlg(dlg);
            }
        });
        dateTimeRow.addView(edDateLabel, lpM(0, -2, 0, 0, 8, 0));
        ((LinearLayout.LayoutParams) edDateLabel.getLayoutParams()).weight = 1.45f;
        edTimeLabel = tv("", 16, ACCENT, true);
        edTimeLabel.setBackground(round(CARD2, 14, LINE));
        edTimeLabel.setPadding(dp(14), dp(14), dp(14), dp(14));
        edTimeLabel.setMinHeight(dp(52));
        edTimeLabel.setGravity(Gravity.CENTER);
        edTimeLabel.setClickable(true); edTimeLabel.setFocusable(true);
        rippleFg(edTimeLabel, 14); pressable(edTimeLabel, 0.97f);
        edTimeLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                int min = Calendar.getInstance().get(Calendar.MINUTE);
                if (!edTime.isEmpty()) {
                    h = Integer.parseInt(edTime.substring(0, 2));
                    min = Integer.parseInt(edTime.substring(3, 5));
                }
                TimePickerDialog dlg = new TimePickerDialog(MainActivity.this,
                        lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify,
                        new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(android.widget.TimePicker p, int hour, int minute) {
                        if (lockedOut()) { showLock(); return; }
                        edTime = String.format(Locale.US, "%02d:%02d", hour, minute);
                        if (edZoneId.isEmpty()) edZoneId = TimeZone.getDefault().getID();
                        refreshEdDateTimeLabels();
                        saveDraftIfEditing();
                    }
                }, h, min, true);
                dlg.setTitle("Pilih jam mimpi");
                showDlg(dlg);
            }
        });
        edTimeLabel.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                edTime = ""; edZoneId = "";
                refreshEdDateTimeLabels();
                saveDraftIfEditing();
                toast("Jam mimpi dikosongkan");
                return true;
            }
        });
        dateTimeRow.addView(edTimeLabel, lp(0, -2));
        ((LinearLayout.LayoutParams) edTimeLabel.getLayoutParams()).weight = 1f;
        page.addView(dateTimeRow);
        refreshEdDateTimeLabels();
        page.addView(tv("Judul (boleh kosong)", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        inTitle = input("Contoh: Terbang di atas sawah", false);
        inTitle.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        inTitle.setText(resumeEditor ? keepTitle : (d != null ? d.optString("title") : (fromDraft ? prefs.getString("draft_title", "") : "")));
        page.addView(inTitle);
        page.addView(tv("Cerita mimpi", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        inStory = input("Semalam aku bermimpi...", true);
        inStory.setMinLines(10);
        inStory.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        inStory.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100000)});
        inStory.setText(resumeEditor ? keepStory : (d != null ? d.optString("story") : (fromDraft ? prefs.getString("draft_story", "") : "")));
        resumeEditor = false;
        page.addView(inStory);
        page.addView(backgroundSection(null));
        TextView auto = tv("Draf tersimpan otomatis saat kamu menulis. Perasaan, tanda, orang, tempat, dan simbol ada di halaman Berikutnya.", 12, MUTED, false);
        page.addView(auto, lpM(-1, -2, 0, 12, 0, 0));
        Button save = btn("Simpan mimpi", MOON, ON_MOON);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { saveEditor(); } });
        page.addView(save, lpM(-1, -2, 0, 14, 0, 6));
        Button cancel = btn("Keluar (draf tersimpan)", CARD2, TEXT2);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveDraftIfEditing(); showList(); }
        });
        page.addView(cancel, lpM(-1, -2, 0, 0, 0, 12));
        TextWatcher tw = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { saveDraftIfEditing(); }
            public void afterTextChanged(Editable s) {}
        };
        inStory.addTextChangedListener(tw); inTitle.addTextChangedListener(tw);
        LinearLayout top = row();
        top.setBackgroundColor(Color.TRANSPARENT);
        top.setPadding(dp(20), dp(28), dp(20), dp(10));
        ImageView back = icon(R.drawable.ic_back, 24);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setBackground(round(CARD2, 999, LINE));
        back.setClickable(true); back.setFocusable(true);
        back.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        back.setContentDescription("Kembali");
        rippleFg(back, 999); pressable(back, 0.90f);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveDraftIfEditing(); showList(); }
        });
        top.addView(back, lp(dp(48), dp(48)));
        LinearLayout dots = row();
        dots.setGravity(Gravity.CENTER);
        dots.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < 8; i++) {
            View dot = new View(this);
            dot.setBackground(round(i == 0 ? ACCENT : LINE, 999, 0));
            dots.addView(dot, lpM(dp(8), dp(8), 3, 0, 3, 0));
        }
        LinearLayout.LayoutParams dotsLp = lp(0, -2); dotsLp.weight = 1;
        top.addView(dots, dotsLp);
        Button next = btn("Berikutnya", MOON, ON_MOON);
        next.setTypeface(Typeface.DEFAULT_BOLD);
        next.setTextSize(16);
        next.setMinWidth(dp(112));
        next.setMinHeight(dp(52));
        next.setPadding(dp(20), dp(12), dp(20), dp(12));
        StateListDrawable nextBg = new StateListDrawable();
        nextBg.addState(new int[]{android.R.attr.state_pressed}, round(MOON_PRESSED, 999, 0));
        nextBg.addState(new int[]{}, round(MOON, 999, 0));
        next.setBackground(nextBg);
        rippleFg(next, 999);
        next.setElevation(dp(4));
        next.setContentDescription("Berikutnya");
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (clickGuard()) return;
                if (inStory.getText().toString().trim().isEmpty()) { inStory.setError("Tulis dulu cerita mimpinya, walau cuma sebaris"); inStory.requestFocus(); toast("Tulis dulu cerita mimpinya, walau cuma sebaris"); return; }
                saveDraftIfEditing(); showWizard(0);
            }
        });
        top.addView(next, lp(-2, -2));
        LinearLayout editorRoot = col();
        editorRoot.setBackgroundColor(Color.TRANSPARENT);
        editorRoot.addView(top, lp(-1, -2));
        LinearLayout.LayoutParams fieldLp = lp(-1, 0); fieldLp.weight = 1;
        editorRoot.addView(scroll(page), fieldLp);
        setScreen("editor", editorRoot, false, false, edBackground);
        inStory.requestFocus();
    }
    void refreshEdDateTimeLabels() {
        if (edDateLabel != null) {
            edDateLabel.setText(fmtShort(edDate));
            edDateLabel.setContentDescription("Tanggal mimpi, " + fmtDate(edDate) + ", ketuk untuk mengubah");
        }
        if (edTimeLabel != null) {
            String jam = displayDreamTime(edTime);
            edTimeLabel.setText(jam.isEmpty() ? "Atur jam" : jam);
            edTimeLabel.setContentDescription(jam.isEmpty()
                    ? "Jam mimpi belum diatur, ketuk untuk mengatur"
                    : "Jam mimpi, " + jam + ", ketuk untuk mengubah, tekan lama untuk mengosongkan");
        }
    }
    Button chip(String label, boolean selected) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(selected ? ON_MOON : TEXT2);
        b.setBackground(round(selected ? MOON : CARD2, 999, selected ? 0 : LINE));
        b.setSelected(selected);
        b.setContentDescription(label + (selected ? ", terpilih" : ""));
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.setMinHeight(dp(48));
        rippleFg(b, 999); pressable(b, 0.94f);
        return b;
    }
    void refreshEmotions() {
        if (emotionRow == null) return;
        emotionRow.removeAllViews();
        for (final String e : EMOTIONS) {
            Button c = chip(e, e.equals(edEmotion));
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { edEmotion = e.equals(edEmotion) ? "" : e; refreshEmotions(); saveDraftIfEditing(); }
            });
            emotionRow.addView(c, lpM(-2, -2, 0, 0, 8, 0));
        }
    }
    void refreshTags() {
        if (tagRow == null) return;
        tagRow.removeAllViews();
        String[] labels = {"Tidak nyaman", "Berulang", "Sadar"};
        boolean[] vals = {edBad, edRepeat, edLucid};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button c = chip(labels[i], vals[i]);
            c.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == 0) edBad = !edBad; else if (idx == 1) edRepeat = !edRepeat; else { edLucid = !edLucid; edLucidSet = true; }
                    refreshTags(); saveDraftIfEditing();
                }
            });
            tagRow.addView(c, lpM(-2, -2, 0, 0, 8, 0));
        }
    }
    void syncDetailInputs() {
        if (inPeople != null) edPeople = inPeople.getText().toString();
        if (inPlace != null) edPlace = inPlace.getText().toString();
        if (inSymbols != null) edSymbols = inSymbols.getText().toString();
    }
    void saveDraftIfEditing() {
        if (!"editor".equals(screen) || inStory == null) return;
        syncDetailInputs();
        boolean empty = inStory.getText().toString().trim().isEmpty() && inTitle.getText().toString().trim().isEmpty();
        boolean draftFull = !prefs.getString("draft_story", "").trim().isEmpty() || !prefs.getString("draft_title", "").trim().isEmpty();
        if (empty && editorFromDraft) { clearDraft(); return; }
        if (empty && draftFull) return;
        if (draftFull && !editorFromDraft
                && (editingId == null || !prefs.getString("draft_id", "").equals(editingId))) return;
        prefs.edit()
            .putString("draft_id", editingId == null ? "" : editingId)
            .putString("draft_title", inTitle.getText().toString())
            .putString("draft_story", inStory.getText().toString())
            .putString("draft_people", edPeople)
            .putString("draft_place", edPlace)
            .putString("draft_symbols", edSymbols)
            .putString("draft_emotion", edEmotion)
            .putString("draft_sleep", edSleep).putString("draft_clarity", edClarity).putString("draft_mood", edMood)
            .putBoolean("draft_bad", edBad).putBoolean("draft_repeat", edRepeat).putBoolean("draft_lucid", edLucid)
            .putBoolean("draft_lucid_set", edLucidSet)
            .putString("draft_background", edBackground)
            .putString("draft_time", edTime)
            .putBoolean("draft_time_set", !edTime.isEmpty())
            .putString("draft_zone_id", edTime.isEmpty() ? "" : sanitizeZoneId(edZoneId))
            .putLong("draft_date", edDate)
            .putLong("draft_updated", System.currentTimeMillis())
            .commit();
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastDraftSync > 2000) { lastDraftSync = nowMs; saveDreamsQuiet(); }
    }
    void saveDreamsQuiet() {
        try {
            byte[] bytes = mainJson().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > 19L * 1024 * 1024) return;
            File ext = mainFile();
            if (ext != null) writeAtomic(ext, bytes);
            writeAtomic(internalFile(), bytes);
        } catch (Exception ignored) {}
    }
    void clearDraft() {
        prefs.edit().remove("draft_id").remove("draft_title").remove("draft_story").remove("draft_people")
            .remove("draft_place").remove("draft_symbols").remove("draft_emotion")
            .remove("draft_sleep").remove("draft_clarity").remove("draft_mood")
            .remove("draft_bad").remove("draft_repeat").remove("draft_lucid").remove("draft_lucid_set").remove("draft_background").remove("draft_time").remove("draft_time_set").remove("draft_zone_id").remove("draft_date")
            .putLong("draft_updated", System.currentTimeMillis()).commit();
        saveDreamsQuiet();
    }
    void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null)
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        } catch (Exception ignored) {}
    }
    LinearLayout iconChip(String label, int iconRes, boolean selected) {
        LinearLayout c = row();
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setBackground(round(selected ? MOON : CARD, 999, selected ? 0 : LINE));
        c.setPadding(dp(16), dp(10), dp(16), dp(10));
        c.setMinimumHeight(dp(56));
        c.setClickable(true); c.setFocusable(true); c.setSelected(selected);
        c.setContentDescription(label + (selected ? ", terpilih" : ""));
        ImageView ic = icon(iconRes, 26);
        if (selected) ic.setColorFilter(ON_MOON);
        c.addView(ic);
        TextView t = tv(label, 15, selected ? ON_MOON : TEXT, selected);
        t.setPadding(dp(10), 0, 0, 0);
        c.addView(t);
        rippleFg(c, 999); pressable(c, 0.96f);
        return c;
    }
    void showWizard(final int step) {
        if (lockedOut()) { showLock(); return; }
        wizardStep = step;
        hideKeyboard();
        final int total = 7;
        String[] questions = {"Bagaimana tidurmu?", "Seberapa jelas mimpimu?", "Bagaimana suasana mimpimu?",
                "Apakah mimpi ini sadar (lucid)?", "Bagaimana perasaanmu saat bangun?",
                "Ada tanda khusus di mimpi ini?", "Detail mimpi"};
        int[] icons = {R.drawable.ic_moon, R.drawable.ic_eye, R.drawable.ic_heart, R.drawable.ic_sparkles,
                R.drawable.ic_sunrise, R.drawable.ic_star, R.drawable.ic_gem};
        LinearLayout page = col();
        page.setBackgroundColor(Color.TRANSPARENT);
        page.setPadding(dp(20), dp(28), dp(20), dp(16));
        LinearLayout top = row();
        ImageView back = icon(R.drawable.ic_back, 24);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setBackground(round(CARD2, 999, LINE));
        back.setClickable(true); back.setFocusable(true);
        back.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        back.setContentDescription("Kembali");
        rippleFg(back, 999); pressable(back, 0.90f);
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (clickGuard()) return; saveDraftIfEditing(); if (step > 0) showWizard(step - 1); else reopenEditor(); }
        });
        top.addView(back, lp(dp(48), dp(48)));
        LinearLayout dots = row(); dots.setGravity(Gravity.CENTER);
        dots.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < total + 1; i++) {
            View dot = new View(this);
            dot.setBackground(round(i <= step + 1 ? ACCENT : LINE, 999, 0));
            dots.addView(dot, lpM(dp(8), dp(8), 3, 0, 3, 0));
        }
        LinearLayout.LayoutParams dlp = lp(0, -2); dlp.weight = 1;
        top.addView(dots, dlp);
        Button skip = btn("Lewati", CARD2, TEXT2);
        skip.setMinHeight(dp(48)); skip.setMinWidth(dp(88));
        skip.setContentDescription("Lewati, kosongkan jawaban langkah ini");
        skip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (clickGuard()) return;
                if (step == 0) edSleep = ""; else if (step == 1) edClarity = "";
                else if (step == 2) edMood = ""; else if (step == 3) { edLucid = false; edLucidSet = false; }
                else if (step == 4) edEmotion = "";
                else if (step == 5) { edBad = false; edRepeat = false; edLucid = false; edLucidSet = false; }
                else { edPeople = ""; edPlace = ""; edSymbols = ""; inPeople = null; inPlace = null; inSymbols = null; }
                saveDraftIfEditing();
                if (step < total - 1) showWizard(step + 1); else showWizard(step);
            }
        });
        top.addView(skip, lp(-2, -2));
        page.addView(top);
        LinearLayout q = col(); q.setGravity(Gravity.CENTER_HORIZONTAL);
        q.setPadding(0, dp(24), 0, dp(8));
        LinearLayout halo = col(); halo.setGravity(Gravity.CENTER);
        halo.setBackground(round(CARD2, 999, LINE));
        halo.addView(icon(icons[step], 44));
        q.addView(halo, lp(dp(76), dp(76)));
        TextView qt = tv(questions[step], 24, TEXT, true);
        qt.setGravity(Gravity.CENTER);
        q.addView(qt, lpM(-1, -2, 0, 14, 0, 4));
        String subText = step == 5 ? "Langkah 6 dari 7. Boleh pilih lebih dari satu, boleh juga tidak sama sekali."
                : step == 6 ? "Langkah 7 dari 7. Semua boleh kosong, draf tersimpan otomatis."
                : "Langkah " + (step + 1) + " dari 7. Lewati mengosongkan jawaban ini. Ketuk pilihan terpilih lagi untuk membatalkannya.";
        TextView sub = tv(subText, 13, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        q.addView(sub);
        page.addView(q);

        if (step <= 3) {
            String[][] opts = {SLEEP_OPTS, CLARITY_OPTS, MOOD_OPTS, {"Tidak sadar", "Sadar"}};
            int[][] optIcons = {
                {R.drawable.ic_storm, R.drawable.ic_cloud_rain, R.drawable.ic_half_circle, R.drawable.ic_sun, R.drawable.ic_sparkles},
                {R.drawable.ic_cloud_rain, R.drawable.ic_cloud, R.drawable.ic_half_circle, R.drawable.ic_eye, R.drawable.ic_sparkles},
                {R.drawable.ic_storm, R.drawable.ic_drop, R.drawable.ic_half_circle, R.drawable.ic_heart, R.drawable.ic_sun},
                {R.drawable.ic_cloud, R.drawable.ic_eye}};
            String current = step == 0 ? edSleep : step == 1 ? edClarity : step == 2 ? edMood
                    : (edLucidSet ? (edLucid ? "Sadar" : "Tidak sadar") : "");
            for (int i = 0; i < opts[step].length; i++) {
                final String o = opts[step][i];
                final boolean sel = o.equals(current);
                LinearLayout b = iconChip(o, optIcons[step][i], sel);
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (clickGuard()) return;
                        if (sel) {
                            if (step == 0) edSleep = ""; else if (step == 1) edClarity = "";
                            else if (step == 2) edMood = ""; else { edLucid = false; edLucidSet = false; }
                            saveDraftIfEditing(); showWizard(step); return;
                        }
                        if (step == 0) edSleep = o; else if (step == 1) edClarity = o;
                        else if (step == 2) edMood = o; else { edLucid = "Sadar".equals(o); edLucidSet = true; }
                        saveDraftIfEditing();
                        showWizard(step + 1);
                    }
                });
                page.addView(b, lpM(-1, -2, 0, 10, 0, 0));
            }
        } else if (step == 4) {
            int[] emoIcons = {R.drawable.ic_leaf, R.drawable.ic_sun, R.drawable.ic_cloud_rain, R.drawable.ic_drop,
                    R.drawable.ic_ghost, R.drawable.ic_help, R.drawable.ic_flame, R.drawable.ic_half_circle};
            for (int r = 0; r < 4; r++) {
                LinearLayout rowL = row();
                for (int cIdx = 0; cIdx < 2; cIdx++) {
                    final String e = EMOTIONS[r * 2 + cIdx];
                    final boolean sel = e.equals(edEmotion);
                    LinearLayout chipV = iconChip(e, emoIcons[r * 2 + cIdx], sel);
                    chipV.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            if (clickGuard()) return;
                            if (sel) { edEmotion = ""; saveDraftIfEditing(); showWizard(4); return; }
                            edEmotion = e; saveDraftIfEditing(); showWizard(5);
                        }
                    });
                    LinearLayout.LayoutParams cp = lp(0, -2); cp.weight = 1;
                    cp.setMargins(cIdx == 0 ? 0 : dp(6), dp(10), cIdx == 0 ? dp(6) : 0, 0);
                    rowL.addView(chipV, cp);
                }
                page.addView(rowL);
            }
        } else if (step == 5) {
            String[] labels = {"Tidak nyaman", "Berulang", "Sadar"};
            int[] tagIcons = {R.drawable.ic_storm, R.drawable.ic_repeat, R.drawable.ic_eye};
            boolean[] vals = {edBad, edRepeat, edLucid};
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                LinearLayout chipV = iconChip(labels[i], tagIcons[i], vals[i]);
                chipV.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (idx == 0) edBad = !edBad;
                        else if (idx == 1) edRepeat = !edRepeat;
                        else { edLucid = !edLucid; edLucidSet = true; }
                        saveDraftIfEditing(); showWizard(5);
                    }
                });
                page.addView(chipV, lpM(-1, -2, 0, 10, 0, 0));
            }
            Button nextBtn = btn("Berikutnya", MOON, ON_MOON);
            nextBtn.setTypeface(Typeface.DEFAULT_BOLD);
            nextBtn.setMinHeight(dp(52));
            nextBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { saveDraftIfEditing(); showWizard(6); }
            });
            page.addView(nextBtn, lpM(-1, -2, 0, 18, 0, 0));
        } else {
            page.addView(tv("Orang yang muncul", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
            inPeople = input("Contoh: Ibu, Ayah", false);
            inPeople.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
            inPeople.setText(edPeople);
            page.addView(inPeople);
            page.addView(tv("Tempat", 13, MUTED, true), lpM(-1, -2, 0, 14, 0, 6));
            inPlace = input("Contoh: rumah lama, pantai", false);
            inPlace.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
            inPlace.setText(edPlace);
            page.addView(inPlace);
            page.addView(tv("Simbol / benda yang menonjol", 13, MUTED, true), lpM(-1, -2, 0, 14, 0, 6));
            inSymbols = input("Contoh: bulan, kunci, air", false);
            inSymbols.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
            inSymbols.setText(edSymbols);
            page.addView(inSymbols);
            TextWatcher tw = new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                public void onTextChanged(CharSequence s, int a, int b, int c) { saveDraftIfEditing(); }
                public void afterTextChanged(Editable s) {}
            };
            inPeople.addTextChangedListener(tw); inPlace.addTextChangedListener(tw); inSymbols.addTextChangedListener(tw);
        }
        if (step < 5) {
            Button retain = btn("Berikutnya (pertahankan jawaban)", CARD2, ACCENT);
            retain.setMinHeight(dp(52));
            retain.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { if (clickGuard()) return; saveDraftIfEditing(); showWizard(step + 1); }
            });
            page.addView(retain, lpM(-1, -2, 0, 18, 0, 0));
        }
        Button save = btn(step == total - 1 ? "Simpan mimpi" : "Simpan", MOON, ON_MOON);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setMinHeight(dp(52));
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveEditor(); }
        });
        page.addView(save, lpM(-1, -2, 0, 20, 0, 12));
        setScreen("editor", page, false, true, edBackground);
    }
    void saveEditor() {
        if (lockedOut()) { showLock(); return; }
        if (savingEditor) return;
        syncDetailInputs();
        String story = inStory.getText().toString().trim();
        if (story.isEmpty()) { toast("Tulis dulu cerita mimpinya, walau cuma sebaris"); return; }
        savingEditor = true;
        try {
            JSONObject found = editingId == null ? null : findDream(editingId);
            String beforeEdit = found == null ? null : found.toString();
            JSONObject d = found == null ? new JSONObject() : found;
            final String oldBg = d.optString("background");
            long now = System.currentTimeMillis();
            if (!d.has("id")) {
                String newId = UUID.randomUUID().toString();
                d.put("id", newId); d.put("createdAt", now);
                editingId = newId;
                if (canSaveDraft()) prefs.edit().putString("draft_id", newId).commit();
            }
            d.put("title", inTitle.getText().toString().trim());
            d.put("story", story);
            String cleanTime = sanitizeDreamTime(edTime);
            if (!cleanTime.isEmpty()) {
                Calendar dc = Calendar.getInstance();
                if (!sanitizeZoneId(edZoneId).isEmpty()) dc.setTimeZone(TimeZone.getTimeZone(sanitizeZoneId(edZoneId)));
                dc.setTimeInMillis(edDate);
                dc.set(Calendar.HOUR_OF_DAY, Integer.parseInt(cleanTime.substring(0, 2)));
                dc.set(Calendar.MINUTE, Integer.parseInt(cleanTime.substring(3, 5)));
                dc.set(Calendar.SECOND, 0); dc.set(Calendar.MILLISECOND, 0);
                if (dc.getTimeInMillis() > now) {
                    savingEditor = false;
                    toast("Jam mimpi tidak boleh di masa depan untuk tanggal ini");
                    return;
                }
                edDate = dc.getTimeInMillis();
            } else {
                edDate = Math.min(edDate, now);
            }
            d.put("dreamDate", edDate);
            d.put("dreamTime", cleanTime);
            d.put("dreamTimeSet", !cleanTime.isEmpty());
            d.put("dreamZoneId", cleanTime.isEmpty() ? ""
                    : (sanitizeZoneId(edZoneId).isEmpty() ? TimeZone.getDefault().getID() : sanitizeZoneId(edZoneId)));
            d.put("emotion", edEmotion);
            d.put("people", edPeople.trim());
            d.put("place", edPlace.trim());
            d.put("symbols", edSymbols.trim());
            d.put("sleepQuality", edSleep); d.put("clarity", edClarity); d.put("mood", edMood);
            d.put("bad", edBad); d.put("repeat", edRepeat); d.put("lucid", edLucid); d.put("lucidSet", edLucidSet);
            d.put("background", edBackground);
            d.put("updatedAt", now);
            boolean isNew = editingId == null || findDream(editingId) == null;
            if (isNew) dreams.add(0, d);
            sortDreams();
            if (!saveDreams()) {
                savingEditor = false;
                if (isNew) dreams.remove(d);
                else if (beforeEdit != null) { dreams.remove(d); dreams.add(new JSONObject(beforeEdit)); sortDreams(); }
                return;
            }
            String draftIdNow = prefs.getString("draft_id", "");
            boolean ownDraft = editorFromDraft || draftIdNow.equals(d.optString("id"))
                    || (prefs.getString("draft_story", "").trim().isEmpty() && prefs.getString("draft_title", "").trim().isEmpty());
            if (ownDraft) clearDraft(); else saveDreamsQuiet();
            wizardStep = -1;
            if (!oldBg.equals(edBackground)) deleteBackgroundIfUnreferenced(oldBg);
            filterDate = null; query = "";
            toast("Mimpi tersimpan");
            showDetail(d.optString("id"));
        } catch (Exception e) { savingEditor = false; toast("Gagal menyimpan mimpi"); }
    }

    // ---------- kalender ----------
    void showCalendar() {
        if (lockedOut()) { showLock(); return; }
        LinearLayout page = shell("Kalender mimpi", "Ketuk tanggal untuk melihat mimpi hari itu");
        Map<String, Integer> counts = new HashMap<>();
        for (JSONObject d : dreams) {
            String k = dayKey(d.optLong("dreamDate"));
            counts.put(k, counts.containsKey(k) ? counts.get(k) + 1 : 1);
        }
        LinearLayout head = row();
        Button prev = btn("", CARD2, TEXT); prev.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_back, 0, 0, 0); prev.setContentDescription("Bulan sebelumnya");
        if (prev.getCompoundDrawables()[0] != null) prev.getCompoundDrawables()[0].mutate().setColorFilter(TEXT, android.graphics.PorterDuff.Mode.SRC_IN);
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pendingDir = -1; calCursor.add(Calendar.MONTH, -1); showCalendar(); } });
        Button next = btn("", CARD2, TEXT); next.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_chevron, 0); next.setContentDescription("Bulan berikutnya");
        if (next.getCompoundDrawables()[2] != null) next.getCompoundDrawables()[2].mutate().setColorFilter(TEXT, android.graphics.PorterDuff.Mode.SRC_IN);
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pendingDir = 1; calCursor.add(Calendar.MONTH, 1); showCalendar(); } });
        TextView month = tv(new SimpleDateFormat("MMMM yyyy", new Locale("id", "ID")).format(calCursor.getTime()), 19, TEXT, true);
        month.setGravity(Gravity.CENTER);
        head.addView(prev, lp(dp(52), -2));
        LinearLayout.LayoutParams mp = lp(0, -2); mp.weight = 1;
        head.addView(month, mp);
        head.addView(next, lp(dp(52), -2));
        page.addView(head, lpM(-1, -2, 0, 18, 0, 10));
        String[] days = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
        LinearLayout dh = row();
        for (String dn : days) {
            TextView t = tv(dn, 12, MUTED, true); t.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1; dh.addView(t, p);
        }
        page.addView(dh);
        Calendar first = (Calendar) calCursor.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Senin=0
        int maxDay = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        String today = dayKey(System.currentTimeMillis());
        LinearLayout grid = col();
        int cell = 0;
        LinearLayout week = row();
        for (int i = 0; i < offset; i++) { LinearLayout.LayoutParams p = lp(0, dp(52)); p.weight = 1; week.addView(new View(this), p); cell++; }
        for (int day = 1; day <= maxDay; day++) {
            Calendar c = (Calendar) first.clone(); c.set(Calendar.DAY_OF_MONTH, day);
            final String key = dayKey(c.getTimeInMillis());
            int n = counts.containsKey(key) ? counts.get(key) : 0;
            LinearLayout box = col(); box.setGravity(Gravity.CENTER);
            box.setBackground(round(n > 0 ? CARD2 : BG, 12, key.equals(today) ? MOON_TEXT : 0));
            TextView num = tv(String.valueOf(day), 15, n > 0 ? TEXT : MUTED, n > 0);
            num.setGravity(Gravity.CENTER); box.addView(num);
            if (n > 0) {
                TextView dot = tv(n > 1 ? n + " mimpi" : "1 mimpi", 11, MINT, true);
                dot.setGravity(Gravity.CENTER); box.addView(dot);
            }
            if (n > 0) {
                box.setClickable(true); box.setFocusable(true);
                box.setContentDescription(fmtDate(c.getTimeInMillis()) + ", " + n + " mimpi");
                rippleFg(box, 12); pressable(box, 0.92f);
                box.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { filterDate = key; query = ""; showList(); }
                });
            }
            LinearLayout.LayoutParams p = lpM(0, dp(52), 2, 2, 2, 2); p.weight = 1;
            week.addView(box, p); cell++;
            if (cell % 7 == 0) { grid.addView(week); week = row(); }
        }
        if (cell % 7 != 0) {
            while (cell % 7 != 0) { LinearLayout.LayoutParams p = lp(0, dp(52)); p.weight = 1; week.addView(new View(this), p); cell++; }
            grid.addView(week);
        }
        page.addView(grid, lpM(-1, -2, 0, 6, 0, 0));
        page.addView(tv("Lingkaran kuning menandai hari ini. Tanggal berwarna berarti ada mimpi tersimpan.", 12, MUTED, false), lpM(-1, -2, 0, 14, 0, 0));
        setScreen("calendar", page, true);
    }

    // ---------- statistik ----------
    void showStats() {
        if (lockedOut()) { showLock(); return; }
        LinearLayout page = shell("Pola mimpimu", "Ringkasan sederhana dari catatanmu sendiri");
        streakCard(page);
        if (dreams.isEmpty()) {
            page.addView(tv("Belum ada data. Catat beberapa mimpi dulu, polanya akan muncul di sini.", 15, TEXT2, false), lpM(-1, -2, 0, 20, 0, 0));
            setScreen("stats", page, true); return;
        }
        Calendar now = Calendar.getInstance();
        int thisMonth = 0, bad = 0, repeat = 0, lucid = 0;
        Set<String> days = new HashSet<>();
        Map<String, Integer> emotions = new HashMap<>(), symbols = new HashMap<>(), people = new HashMap<>(), places = new HashMap<>();
        for (JSONObject d : dreams) {
            Calendar c = Calendar.getInstance(); c.setTimeInMillis(d.optLong("dreamDate"));
            if (c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.MONTH) == now.get(Calendar.MONTH)) thisMonth++;
            days.add(dayKey(d.optLong("dreamDate")));
            if (d.optBoolean("bad")) bad++;
            if (d.optBoolean("repeat")) repeat++;
            if (d.optBoolean("lucid")) lucid++;
            bump(emotions, d.optString("emotion"));
            bumpList(symbols, d.optString("symbols"));
            bumpList(people, d.optString("people"));
            bumpList(places, d.optString("place"));
        }
        long oldest = Long.MAX_VALUE, newest = 0;
        for (JSONObject d : dreams) {
            long t = d.optLong("dreamDate");
            if (t > 0 && t < oldest) oldest = t;
            if (t > newest) newest = t;
        }
        double weeks = oldest == Long.MAX_VALUE ? 1 : Math.max(1.0, (newest - oldest) / 604800000.0 + 1.0);
        String weekly = String.format(Locale.ROOT, "%.1f", dreams.size() / weeks).replace('.', ',');
        statCard(page, "Total mimpi", String.valueOf(dreams.size()));
        statCard(page, "Rata-rata per minggu", weekly);
        statCard(page, "Mimpi bulan ini", String.valueOf(thisMonth));
        statCard(page, "Hari berbeda tercatat", String.valueOf(days.size()));
        statCard(page, "Mimpi buruk / berulang / sadar", bad + " / " + repeat + " / " + lucid);
        statCard(page, "Tidak nyaman", bad + " (" + percent(bad, dreams.size()) + "%)");
        statCard(page, "Berulang", repeat + " (" + percent(repeat, dreams.size()) + "%)");
        statCard(page, "Sadar", lucid + " (" + percent(lucid, dreams.size()) + "%)");
        if (dreams.size() < 10) {
            page.addView(tv("Catatan masih sedikit, pola di bawah ini belum tentu jelas. Terus catat mimpi agar ringkasannya lebih berguna.", 13, MUTED, false), lpM(-1, -2, 0, 14, 0, 0));
        }
        trendList(page);
        topList(page, "Perasaan paling sering", emotions);
        topList(page, "Simbol paling sering muncul", symbols);
        topList(page, "Orang paling sering muncul", people);
        topList(page, "Tempat paling sering muncul", places);
        setScreen("stats", page, true);
    }
    void streakCard(LinearLayout page) {
        Set<String> days = new HashSet<>();
        for (JSONObject d : dreams) {
            long ca = d.optLong("createdAt", 0);
            if (ca > 0) days.add(dayKey(Math.min(ca, System.currentTimeMillis())));
        }
        Calendar cur = Calendar.getInstance();
        if (!days.contains(dayKey(cur.getTimeInMillis()))) cur.add(Calendar.DAY_OF_MONTH, -1);
        int current = 0;
        while (days.contains(dayKey(cur.getTimeInMillis()))) { current++; cur.add(Calendar.DAY_OF_MONTH, -1); }
        List<Long> sorted = new ArrayList<>();
        for (String k : days) {
            try { sorted.add(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(k).getTime()); } catch (Exception ignored) {}
        }
        Collections.sort(sorted);
        int longest = 0, run = 0; long prev = Long.MIN_VALUE;
        for (long t : sorted) {
            Calendar c = Calendar.getInstance(); c.setTimeInMillis(t);
            Calendar pc = Calendar.getInstance(); pc.setTimeInMillis(prev);
            pc.add(Calendar.DAY_OF_MONTH, 1);
            run = (prev != Long.MIN_VALUE && dayKey(pc.getTimeInMillis()).equals(dayKey(t))) ? run + 1 : 1;
            if (run > longest) longest = run;
            prev = t;
        }
        LinearLayout card = col();
        card.setBackground(round(CARD, 20, LINE));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout head = row();
        head.addView(icon(R.drawable.ic_flame, 30));
        LinearLayout ht = col(); ht.setPadding(dp(10), 0, 0, 0);
        ht.addView(tv(current > 0 ? "Streak " + current + " hari" : "Mulai streak kamu", 18, TEXT, true));
        ht.addView(tv("Streak dihitung dari hari kamu mencatat, bukan tanggal mimpinya.", 13, MUTED, false));
        head.addView(ht);
        card.addView(head);
        LinearLayout nums = row();
        nums.setPadding(0, dp(14), 0, dp(4));
        String[][] vals = {{String.valueOf(current), "Saat ini"}, {String.valueOf(longest), "Terpanjang"}};
        for (String[] v : vals) {
            LinearLayout cell = col(); cell.setGravity(Gravity.CENTER);
            cell.addView(tv(v[0], 24, MOON_TEXT, true));
            cell.addView(tv(v[1], 13, MUTED, false));
            LinearLayout.LayoutParams cp = lp(0, -2); cp.weight = 1;
            nums.addView(cell, cp);
        }
        card.addView(nums);
        LinearLayout week = row();
        week.setPadding(0, dp(10), 0, 0);
        String[] dayNames = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};
        for (int i = 6; i >= 0; i--) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, -i);
            boolean has = days.contains(dayKey(c.getTimeInMillis()));
            LinearLayout cell = col(); cell.setGravity(Gravity.CENTER);
            ImageView mark = icon(has ? R.drawable.ic_flame : R.drawable.ic_plus, 20);
            if (!has) mark.setColorFilter(MUTED);
            cell.addView(mark, lp(dp(28), dp(28)));
            cell.addView(tv(String.valueOf(c.get(Calendar.DAY_OF_MONTH)), 14, i == 0 ? TEXT : TEXT2, i == 0));
            cell.addView(tv(i == 0 ? "Hari ini" : dayNames[c.get(Calendar.DAY_OF_WEEK) - 1], 11, MUTED, false));
            LinearLayout.LayoutParams cp = lp(0, -2); cp.weight = 1;
            week.addView(cell, cp);
        }
        card.addView(week);
        page.addView(card, lpM(-1, -2, 0, 16, 0, 4));
    }
    int percent(int part, int total) {
        return total <= 0 ? 0 : Math.round(part * 100f / total);
    }
    void trendList(LinearLayout page) {
        page.addView(tv("Tren 6 bulan terakhir", 16, TEXT, true), lpM(-1, -2, 0, 20, 0, 6));
        String[] months = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};
        int[] counts = new int[6];
        String[] labels = new String[6];
        Calendar cursor = Calendar.getInstance();
        cursor.set(Calendar.DAY_OF_MONTH, 1);
        cursor.add(Calendar.MONTH, -5);
        for (int i = 0; i < 6; i++) {
            labels[i] = months[cursor.get(Calendar.MONTH)] + " " + cursor.get(Calendar.YEAR);
            for (JSONObject d : dreams) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(d.optLong("dreamDate"));
                if (c.get(Calendar.YEAR) == cursor.get(Calendar.YEAR)
                        && c.get(Calendar.MONTH) == cursor.get(Calendar.MONTH)) counts[i]++;
            }
            cursor.add(Calendar.MONTH, 1);
        }
        int max = 1;
        for (int n : counts) if (n > max) max = n;
        for (int i = 0; i < 6; i++) {
            LinearLayout r = row();
            TextView name = tv(labels[i], 14, TEXT2, false);
            LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1;
            r.addView(name, p);
            r.addView(tv(counts[i] + " mimpi", 14, ACCENT, true));
            page.addView(r, lpM(-1, -2, 0, 4, 0, 0));
            View bar = new View(this);
            bar.setBackground(round(MINT, 999, 0));
            int w = counts[i] == 0 ? 8 : Math.max(24, (int) (220f * counts[i] / max));
            page.addView(bar, lpM(dp(w), dp(6), 0, 4, 0, 6));
        }
        page.addView(tv("Berdasarkan mimpi yang kamu catat dan beri tanda, bukan tafsir mimpi.", 12, MUTED, false), lpM(-1, -2, 0, 8, 0, 0));
    }
    void bump(Map<String, Integer> m, String k) {
        k = k == null ? "" : k.trim();
        if (k.isEmpty()) return;
        m.put(k, m.containsKey(k) ? m.get(k) + 1 : 1);
    }
    void bumpList(Map<String, Integer> m, String csv) {
        if (csv == null) return;
        for (String part : csv.split("[,;]")) bump(m, part.trim());
    }
    void statCard(LinearLayout page, String label, String value) {
        LinearLayout card = row();
        card.setBackground(round(CARD, 16, LINE));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView l = tv(label, 15, TEXT2, false);
        LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1;
        card.addView(l, p);
        card.addView(tv(value, 20, MOON_TEXT, true));
        page.addView(card, lpM(-1, -2, 0, 12, 0, 0));
    }
    void topList(LinearLayout page, String title, Map<String, Integer> m) {
        if (m.isEmpty()) return;
        page.addView(tv(title, 16, TEXT, true), lpM(-1, -2, 0, 20, 0, 6));
        List<Map.Entry<String, Integer>> list = new ArrayList<>(m.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) { return b.getValue() - a.getValue(); }
        });
        int max = list.get(0).getValue();
        for (int i = 0; i < Math.min(5, list.size()); i++) {
            Map.Entry<String, Integer> e = list.get(i);
            LinearLayout r = row();
            TextView name = tv(e.getKey(), 14, TEXT2, false);
            LinearLayout.LayoutParams p = lp(0, -2); p.weight = 1;
            r.addView(name, p);
            r.addView(tv(e.getValue() + "x", 14, ACCENT, true));
            page.addView(r, lpM(-1, -2, 0, 4, 0, 0));
            View bar = new View(this);
            bar.setBackground(round(BTN, 999, 0));
            int w = Math.max(24, (int) (220f * e.getValue() / max));
            page.addView(bar, lpM(dp(w), dp(6), 0, 4, 0, 6));
        }
    }

    // ---------- pengaturan, cadangan, PIN ----------
    LinearLayout settingCard(LinearLayout page, String label) {
        TextView t = tv(label, 12, MUTED, true);
        t.setLetterSpacing(0.08f);
        page.addView(t, lpM(-1, -2, 4, 24, 0, 8));
        LinearLayout card = col();
        card.setBackground(round(SETCARD, 20, LINE));
        card.setPadding(0, dp(6), 0, dp(6));
        page.addView(card);
        return card;
    }
    void settingDivider(LinearLayout card) {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        card.addView(d, lpM(-1, dp(1), 68, 0, 0, 0));
    }
    void settingRow(LinearLayout card, int iconRes, String title, String desc,
                    String trailing, int trailingColor, View.OnClickListener click) {
        LinearLayout r = row();
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.setMinimumHeight(dp(68));
        LinearLayout box = col(); box.setGravity(Gravity.CENTER);
        box.setBackground(round(CARD2, 12, 0));
        box.addView(icon(iconRes, 22));
        r.addView(box, lp(dp(40), dp(40)));
        LinearLayout texts = col(); texts.setPadding(dp(14), 0, dp(8), 0);
        texts.addView(tv(title, 15, TEXT, true));
        if (desc != null) texts.addView(tv(desc, 13, MUTED, false));
        LinearLayout.LayoutParams tp = lp(0, -2); tp.weight = 1;
        r.addView(texts, tp);
        if (trailing != null) r.addView(tv(trailing, 13, trailingColor, true));
        if (click != null) {
            ImageView ch = icon(R.drawable.ic_chevron, 18); ch.setColorFilter(MUTED); r.addView(ch);
            r.setOnClickListener(click);
            r.setClickable(true); r.setFocusable(true);
            r.setContentDescription(title + (desc == null ? "" : ". " + desc));
            rippleFg(r, 16); pressable(r, 0.985f);
        }
        card.addView(r);
    }
    String appVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }
    void themeRow(LinearLayout card) {
        LinearLayout r = row();
        r.setPadding(dp(14), dp(12), dp(14), dp(12));
        r.setMinimumHeight(dp(68));
        LinearLayout box = col(); box.setGravity(Gravity.CENTER);
        box.setBackground(round(CARD2, 12, 0));
        box.addView(icon(lightTheme ? R.drawable.ic_sun : R.drawable.ic_moon, 22));
        r.addView(box, lp(dp(40), dp(40)));
        LinearLayout texts = col(); texts.setPadding(dp(14), 0, dp(8), 0);
        texts.addView(tv("Tema", 15, TEXT, true));
        texts.addView(tv(lightTheme ? "Terang lavender, teks gelap." : "Gelap ungu malam Dreamify.", 13, MUTED, false));
        LinearLayout.LayoutParams tp = lp(0, -2); tp.weight = 1;
        r.addView(texts, tp);
        Button gelap = chip("Gelap", !lightTheme);
        Button terang = chip("Terang", lightTheme);
        gelap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { switchTheme(v, false); } });
        terang.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { switchTheme(v, true); } });
        r.addView(gelap, lpM(-2, -2, 0, 0, 6, 0));
        r.addView(terang);
        card.addView(r);
    }
    void showSettings() {
        if (lockedOut()) { showLock(); return; }
        LinearLayout page = shell("Pengaturan", dreams.size() + " mimpi tersimpan di HP ini");

        LinearLayout jurnal = settingCard(page, "JURNAL");
        settingRow(jurnal, R.drawable.ic_star, "Tanda mimpi",
                "Mimpi buruk, Berulang, dan Sadar dipilih saat menulis mimpi.",
                "3 tanda", TEXT2, null);
        settingDivider(jurnal);
        settingRow(jurnal, R.drawable.ic_calendar, "Hari pertama dalam minggu",
                "Kalender mimpi dimulai dari hari Senin.",
                "Senin", TEXT2, null);
        settingDivider(jurnal);
        settingRow(jurnal, R.drawable.ic_edit, "Draf otomatis",
                "Draf tersimpan saat kamu menulis dan ikut masuk file data utama.",
                "Aktif", MINT, null);

        LinearLayout pref = settingCard(page, "PREFERENSI");
        themeRow(pref);
        settingDivider(pref);
        settingRow(pref, R.drawable.ic_edit, "Huruf",
                "Mengikuti huruf sans bawaan HP.",
                "Bawaan HP", TEXT2, null);
        settingDivider(pref);
        settingRow(pref, R.drawable.ic_book, "Bahasa",
                "Seluruh tampilan dan tanggal memakai Bahasa Indonesia.",
                "Indonesia", TEXT2, null);

        LinearLayout sec = settingCard(page, "KEAMANAN");
        settingRow(sec, R.drawable.ic_lock, "Kunci PIN",
                "Mengunci tampilan aplikasi saat dibuka dan setelah lebih dari 1 menit di latar belakang. PIN tidak mengenkripsi file data.",
                hasPin() ? "Aktif" : "Belum aktif", hasPin() ? MOON_TEXT : MUTED,
                new View.OnClickListener() { public void onClick(View v) { pinDialog(); } });
        TextView pinNote = tv("Tanpa akun, PIN yang lupa tidak bisa direset. Buat file cadangan dulu sebelum mengaktifkan PIN.", 12, MUTED, false);
        page.addView(pinNote, lpM(-1, -2, 4, 8, 4, 0));

        LinearLayout data = settingCard(page, "DATA");
        settingRow(data, R.drawable.ic_backup, "File data utama",
                mainPathText() + "\nSemua mimpi dan draf ada di satu file ini. Salin file ini lewat file manager untuk backup, lalu pulihkan dari file yang sama.",
                externalActive ? "Aktif" : "Internal", externalActive ? MINT : CORAL, null);
        if (!storageNote.isEmpty()) {
            TextView note = tv(storageNote, 12, CORAL, false);
            note.setPadding(dp(68), 0, dp(14), dp(10));
            data.addView(note);
        }
        settingDivider(data);
        settingRow(data, R.drawable.ic_lock, "Cadangan terenkripsi",
                "Dilindungi kata sandi pilihanmu, paling aman untuk disimpan di luar HP. Draf dan background gambar lama tidak ikut; background preset bawaan ikut.",
                "Disarankan", MOON_TEXT,
                new View.OnClickListener() { public void onClick(View v) { backupPasswordDialog(); } });
        settingDivider(data);
        settingRow(data, R.drawable.ic_backup, "Cadangan JSON",
                "Tanpa enkripsi, mudah dipulihkan di HP ini atau HP lain. Draf dan background gambar lama tidak ikut; background preset bawaan ikut.",
                null, MUTED,
                new View.OnClickListener() { public void onClick(View v) { startCreate("dreamify-cadangan.json", "application/json", REQ_BACKUP); } });
        settingDivider(data);
        settingRow(data, R.drawable.ic_restore, "Pulihkan cadangan",
                "Gabung atau timpa data sekarang, termasuk dari file data utama.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        try { startActivityForResult(i, REQ_RESTORE); }
                        catch (Exception e) { toast("Pemilih file tidak tersedia di HP ini"); }
                    }
                });
        settingDivider(data);
        settingRow(data, R.drawable.ic_export, "Ekspor TXT",
                "Untuk dibaca, tidak terenkripsi, tidak bisa dipulihkan.",
                null, MUTED,
                new View.OnClickListener() { public void onClick(View v) { startCreate("dreamify-mimpi.txt", "text/plain", REQ_EXPORT); } });
        TextView warn = tv("Penting: file data utama tidak terenkripsi dan bisa dibaca atau diganti lewat file manager tanpa membuka PIN. File itu juga ikut terhapus bila aplikasi di-uninstall atau datanya dibersihkan. Buat cadangan terenkripsi terpisah, misalnya ke folder Download.", 12, MUTED, false);
        page.addView(warn, lpM(-1, -2, 4, 8, 4, 0));

        LinearLayout help = settingCard(page, "DUKUNGAN & UMPAN BALIK");
        settingRow(help, R.drawable.ic_star, "Apa yang Baru",
                "Perubahan Dreamify versi ini.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showDlg(dlg()
                            .setTitle("Apa yang Baru - versi " + appVersion())
                            .setMessage("Ada Refleksi mimpi lokal offline di detail mimpi: jawab beberapa pertanyaan, lalu baca bahan renungan hati-hati, bukan tafsir pasti. Visualisasi suasana opsional 4 gaya termasuk sketsa pensil dan cat air, digambar prosedural di HP tanpa internet. Label kualitas tidur dan suasana dibuat lebih natural, contoh orang diganti, dialog hapus tidak lagi full halaman, logo splash tampil statis saat kurangi gerakan, dan animasi klik dibuat lebih lembut.")
                            .setPositiveButton("Mengerti", null));
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_help, "FAQ",
                "Jawaban soal data lokal, PIN, dan cadangan.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showDlg(dlg()
                            .setTitle("FAQ")
                            .setMessage("Di mana mimpi saya tersimpan? Di HP ini, di file data utama. Dreamify tanpa akun, tanpa cloud, dan tanpa internet.\n\nBagaimana cara backup? Buat Cadangan terenkripsi atau Cadangan JSON, simpan filenya di luar folder aplikasi, misalnya Download.\n\nBagaimana cara restore? Pilih Pulihkan cadangan lalu pilih file cadangan. Gabungkan menambah dan memperbarui yang sama, Timpa mengganti semua termasuk draf.\n\nLupa PIN? PIN tidak bisa direset tanpa akun. Hapus data lalu pulihkan dari cadangan terpisah di luar folder aplikasi, karena file data utama ikut terhapus.\n\nLupa kata sandi cadangan terenkripsi? File itu tidak bisa dibuka lagi.\n\nEkspor TXT bisa dipulihkan? Tidak, TXT hanya untuk dibaca.\n\nUninstall? File data utama ikut terhapus, buat cadangan terpisah dulu.\n\nBackground ikut cadangan? Background preset bawaan ikut cadangan dan langsung tampil di HP lain. Background gambar lama dari versi sebelumnya tidak ikut; restore di HP lain perlu menyalin folder backgrounds manual lewat file manager, atau ganti dengan preset bawaan. Gambar baru dari galeri tidak bisa dipilih lagi.")
                            .setPositiveButton("Mengerti", null));
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_book, "Cara backup dan restore",
                "Salin file data utama, atau buat cadangan, lalu pulihkan dari file itu.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        showDlg(dlg()
                            .setTitle("Cara backup dan restore")
                            .setMessage("Semua mimpi dan draf ada di satu file:\n" + mainPathText()
                                + "\n\nBackup lewat HP: buka file manager, salin file dreamify.json itu ke folder lain, misalnya Download.\n\nRestore: di Pengaturan pilih Pulihkan cadangan, lalu pilih file salinan tadi. File data utama juga bisa langsung dipilih.\n\nUntuk keamanan lebih, buat Cadangan terenkripsi dan simpan kata sandinya baik-baik.")
                            .setPositiveButton("Mengerti", null));
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_share, "Bagikan info aplikasi",
                "Kirim info Dreamify ke aplikasi lain.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_SUBJECT, "Dreamify");
                        send.putExtra(Intent.EXTRA_TEXT, "Dreamify - aplikasi pencatat mimpi offline. Tanpa akun, tanpa internet, tanpa iklan. Semua mimpi tersimpan di HP sendiri.");
                        try { startActivity(Intent.createChooser(send, "Bagikan info aplikasi")); }
                        catch (Exception e) { toast("Tidak ada aplikasi untuk membagikan"); }
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_moon, "Tentang Dreamify",
                "Tanpa akun, tanpa internet, tanpa iklan. Pola berasal dari catatanmu sendiri.",
                null, MUTED, null);
        settingDivider(help);
        settingRow(help, R.drawable.ic_info, "Versi",
                "Dreamify untuk pemasangan pribadi.",
                appVersion(), TEXT2, null);

        LinearLayout danger = settingCard(page, "ZONA BERBAHAYA");
        settingRow(danger, R.drawable.ic_trash, "Hapus semua mimpi",
                "Menghapus semua mimpi dan draf dari file data utama. Snapshot sebelum hapus disimpan sebagai dreamify-sebelum-hapus-semua.json.",
                null, CORAL,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        if (lockedOut()) { showLock(); return; }
                        showDlg(dlg()
                            .setTitle("Hapus semua mimpi?")
                            .setMessage(dreams.size() + " mimpi dan draf akan dihapus dari file data utama. Sebelum dihapus, snapshot disimpan sebagai dreamify-sebelum-hapus-semua.json di folder data aplikasi dan bisa dipulihkan lewat Pulihkan cadangan. Snapshot itu tidak terenkripsi, sama seperti file data utama. Gambar background lama juga ikut terhapus dan tidak bisa dipulihkan dari snapshot; background preset bawaan tersimpan di snapshot.")
                            .setNegativeButton("Batal", null)
                            .setPositiveButton("Hapus semua", new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface di, int w) {
                                    if (lockedOut()) { showLock(); return; }
                                    if (!snapshotBeforeDeleteAll()) { toast("Snapshot gagal, hapus semua dibatalkan"); return; }
                                    List<JSONObject> old = new ArrayList<>(dreams);
                                    dreams.clear();
                                    if (saveDreams()) { clearDraft(); cleanupAfterDeleteAll(); toast(verifyEmptyAfterDelete() ? "Semua mimpi dihapus. Snapshot tersimpan sebagai dreamify-sebelum-hapus-semua.json" : "Penghapusan belum tuntas di salah satu salinan file. Snapshot tersimpan, periksa folder data aplikasi."); showSettings(); }
                                    else { dreams.clear(); dreams.addAll(old); sortDreams(); toast("Gagal menghapus, data dan draf tidak diubah"); }
                                }
                            }));
                    }
                });
        setScreen("settings", page, true);
    }
    boolean startCreate(String name, String type, int req) {
        try {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType(type);
            i.putExtra(Intent.EXTRA_TITLE, name);
            startActivityForResult(i, req);
            return true;
        } catch (Exception e) { toast("Pemilih file tidak tersedia di HP ini"); return false; }
    }
    String backupJson() throws Exception { return mainJson(false); }
    String exportTxt() {
        StringBuilder sb = new StringBuilder();
        sb.append("Dreamify - Catatan Mimpi\n");
        sb.append("Diekspor ").append(fmtDate(System.currentTimeMillis())).append("\n");
        sb.append("File teks ini untuk dibaca, bukan untuk dipulihkan. Untuk pemulihan gunakan file cadangan JSON.\n");
        for (JSONObject d : dreams) {
            sb.append("\n----------------------------------------\n");
            String t = d.optString("title").trim();
            sb.append(t.isEmpty() ? "Mimpi tanpa judul" : t).append("\n");
            String jamTxt = displayDreamTime(d.optString("dreamTime"));
            sb.append(fmtDate(d.optLong("dreamDate"))).append(jamTxt.isEmpty() ? "" : ", " + jamTxt).append("\n");
            if (d.optLong("createdAt") > 0) sb.append("Dicatat: ").append(fmtDateTime(d.optLong("createdAt"))).append("\n");
            String chips = chipLine(d);
            if (!chips.isEmpty()) sb.append(chips).append("\n");
            sb.append("\n").append(d.optString("story")).append("\n");
            if (!d.optString("people").isEmpty()) sb.append("Orang: ").append(d.optString("people")).append("\n");
            if (!d.optString("place").isEmpty()) sb.append("Tempat: ").append(d.optString("place")).append("\n");
            if (!d.optString("symbols").isEmpty()) sb.append("Simbol: ").append(d.optString("symbols")).append("\n");
            if (!d.optString("sleepQuality").isEmpty()) sb.append("Kualitas tidur: ").append(d.optString("sleepQuality")).append("\n");
            if (!d.optString("clarity").isEmpty()) sb.append("Kejernihan: ").append(d.optString("clarity")).append("\n");
            if (!d.optString("mood").isEmpty()) sb.append("Suasana: ").append(d.optString("mood")).append("\n");
        }
        return sb.toString();
    }
    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) { pendingBackupPassword = null; return; }
        if (hasPin() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 60000) {
            toast("Dreamify terkunci, buka PIN dulu lalu ulangi");
            showLock(); return;
        }
        if (lockedOut()) { showLock(); return; }
        if (req == REQ_BACKUP_ENC && pendingBackupPassword == null) {
            toast("Ulangi pembuatan cadangan terenkripsi");
            return;
        }
        Uri uri = data.getData();
        try {
            if (req == REQ_BACKUP || req == REQ_EXPORT || req == REQ_BACKUP_ENC) {
                String content = req == REQ_BACKUP ? backupJson()
                        : req == REQ_BACKUP_ENC ? encryptedBackupJson(pendingBackupPassword) : exportTxt();
                pendingBackupPassword = null;
                OutputStream out = getContentResolver().openOutputStream(uri, "wt");
                out.write(content.getBytes(StandardCharsets.UTF_8)); out.close();
                toast(req == REQ_EXPORT ? "Ekspor TXT tersimpan" : "File cadangan tersimpan");
            } else if (req == REQ_RESTORE) {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) throw new Exception("file tidak bisa dibuka");
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192]; int n; long total = 0;
                while ((n = in.read(chunk)) != -1) {
                    total += n;
                    if (total > 20L * 1024 * 1024) { in.close(); throw new Exception("File terlalu besar"); }
                    bos.write(chunk, 0, n);
                }
                in.close();
                StringBuilder sb = new StringBuilder(new String(bos.toByteArray(), StandardCharsets.UTF_8));
                restoreFrom(sb.toString());
            }
        } catch (Exception e) {
            toast("Gagal: " + (e.getMessage() == null ? "file tidak bisa dibaca" : e.getMessage()));
        }
    }
    void restoreFrom(String text) {
        if (lockedOut()) { showLock(); return; }
        try {
            JSONObject probe = new JSONObject(text);
            if (probe.optBoolean("encrypted")) { restorePasswordDialog(probe); return; }
        } catch (StackOverflowError e) { toast("File cadangan tidak valid, data sekarang tidak diubah"); return; }
        catch (Exception ignored) {}
        final List<JSONObject> incoming;
        final JSONObject incomingDraft;
        final boolean isMainFile;
        try {
            JSONObject root = new JSONObject(text);
            if (!"Dreamify".equals(root.optString("app"))) { toast("Ini bukan file cadangan Dreamify"); return; }
            Object ver = root.opt("version");
            if (!(ver instanceof Number) || ((Number) ver).doubleValue() != 1.0) { toast("Versi cadangan tidak didukung"); return; }
            isMainFile = "dreamify-main".equals(root.optString("format"));
            incoming = parseDreamArray(root.getJSONArray("dreams"));
            incomingDraft = (root.has("draft") && !root.isNull("draft")) ? root.getJSONObject("draft") : null;
            if (incomingDraft != null && !validDraft(incomingDraft)) throw new Exception("draf rusak");
        } catch (StackOverflowError e) {
            toast("File cadangan tidak valid, data sekarang tidak diubah");
            return;
        } catch (Exception e) {
            toast("File cadangan tidak valid, data sekarang tidak diubah");
            return;
        }
        boolean draftHasText = incomingDraft != null && (!incomingDraft.optString("story").trim().isEmpty() || !incomingDraft.optString("title").trim().isEmpty());
        if (incoming.isEmpty() && !dreams.isEmpty() && !draftHasText) { toast("File cadangan kosong, data sekarang tidak ditimpa"); return; }
        int dup = 0; int incomingBg = 0;
        for (JSONObject d : incoming) { if (findDream(d.optString("id")) != null) dup++; if (validBackgroundName(d.optString("background"))) incomingBg++; }
        showDlg(dlg()
            .setTitle("Pulihkan cadangan?")
            .setMessage("File berisi " + incoming.size() + " mimpi. Data sekarang " + dreams.size()
                    + " mimpi, " + dup + " di antaranya sudah ada.\n\nGabungkan: mimpi baru ditambah, yang sama memakai versi terakhir diubah.\nTimpa: semua data sekarang diganti isi file."
                    + "\n\nBackground gambar lama yang tidak lagi dirujuk sesudah restore dipertahankan di folder backgrounds dan tidak dihapus otomatis."
                    + (incomingBg > 0 ? "\n\n" + incomingBg + " catatan menyebut background gambar. File cadangan tidak membawa gambarnya; background hanya tampil bila file gambarnya ada di folder backgrounds HP ini; bila tidak ada, ganti dengan preset bawaan atau salin folder backgrounds manual." : ""))
            .setNegativeButton("Batal", null)
            .setNeutralButton("Timpa", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (lockedOut()) { showLock(); return; }
                    if (!snapshotBeforeRestore()) { toast("Snapshot gagal, restore dibatalkan"); return; }
                    List<JSONObject> old = new ArrayList<>(dreams);
                    dreams.clear(); dreams.addAll(incoming); sortDreams();
                    if (saveDreams()) { if (incomingDraft != null) { forceApplyDraft(incomingDraft); saveDreamsQuiet(); } else clearDraft(); filterDate = null; query = ""; toast("Data ditimpa dari cadangan"); showList(); }
                    else { dreams.clear(); dreams.addAll(old); sortDreams(); }
                }
            })
            .setPositiveButton("Gabungkan", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (lockedOut()) { showLock(); return; }
                    if (!snapshotBeforeRestore()) { toast("Snapshot gagal, restore dibatalkan"); return; }
                    int newCount = 0;
                    for (JSONObject nd : incoming) if (findDream(nd.optString("id")) == null) newCount++;
                    if (dreams.size() + newCount > 5000) { toast("Hasil gabungan terlalu banyak, restore dibatalkan"); return; }
                    List<JSONObject> beforeMerge = new ArrayList<>(dreams);
                    int added = 0, updated = 0;
                    for (JSONObject d : incoming) {
                        JSONObject old = findDream(d.optString("id"));
                        if (old == null) { dreams.add(d); added++; }
                        else if (d.optLong("updatedAt") > old.optLong("updatedAt")) {
                            File inBg = backgroundFile(d.optString("background"));
                            File oldBg = backgroundFile(old.optString("background"));
                            try {
                                if (validBackgroundName(d.optString("background"))
                                        && (inBg == null || !inBg.exists()) && oldBg != null && oldBg.exists())
                                    d.put("background", old.optString("background"));
                            } catch (Exception ignored) {}
                            dreams.remove(old); dreams.add(d); updated++;
                        }
                    }
                    sortDreams();
                    if (saveDreams()) {
                        if (incomingDraft != null) { applyDraft(incomingDraft); saveDreamsQuiet(); }
                        filterDate = null; query = "";
                        toast("Selesai: " + added + " ditambah, " + updated + " diperbarui");
                        showList();
                    } else { dreams.clear(); dreams.addAll(beforeMerge); sortDreams(); }
                }
            }));
    }


    // ---------- background catatan ----------
    boolean validBackgroundName(String name) {
        return name != null && name.matches("bg-[0-9a-fA-F-]{36}\\.jpg");
    }
    int presetIndex(String name) {
        if (name == null || !name.startsWith("preset:")) return -1;
        String slug = name.substring(7);
        for (int i = 0; i < PRESET_SLUGS.length; i++) if (PRESET_SLUGS[i].equals(slug)) return i;
        return -1;
    }
    boolean isPresetBackground(String name) { return presetIndex(name) >= 0; }
    boolean validBackgroundValue(String name) {
        return validBackgroundName(name) || isPresetBackground(name);
    }
    String sanitizeBackground(Object v) {
        return (v instanceof String && validBackgroundValue((String) v)) ? (String) v : "";
    }
    File backgroundsDir() {
        File base = externalDir();
        if (base == null) return null;
        File dir = new File(base, "backgrounds");
        if (!dir.exists() && !dir.mkdirs()) return null;
        try { File nm = new File(dir, ".nomedia"); if (!nm.exists()) nm.createNewFile(); }
        catch (Exception ignored) {}
        return dir;
    }
    File backgroundFile(String name) {
        if (!validBackgroundName(name)) return null;
        File dir = backgroundsDir();
        if (dir == null) return null;
        try {
            File f = new File(dir, name);
            if (!dir.getCanonicalPath().equals(f.getCanonicalFile().getParent())) return null;
            return f;
        } catch (Exception e) { return null; }
    }
    boolean backgroundInUse(String name) {
        if (!validBackgroundName(name)) return false;
        if (name.equals(prefs.getString("draft_background", ""))) return true;
        if ("editor".equals(screen) && name.equals(edBackground)) return true;
        for (JSONObject d : dreams) if (name.equals(d.optString("background"))) return true;
        return false;
    }
    void deleteBackgroundIfUnreferenced(String name) {
        if (!validBackgroundName(name) || backgroundInUse(name)) return;
        File f = backgroundFile(name);
        if (f != null && f.exists()) f.delete();
        if (name.equals(bgCacheName)) { bgCacheName = null; bgCacheBitmap = null; }
    }
    boolean canSaveDraft() {
        boolean draftFull = !prefs.getString("draft_story", "").trim().isEmpty()
                || !prefs.getString("draft_title", "").trim().isEmpty();
        return !draftFull || editorFromDraft
                || (editingId != null && prefs.getString("draft_id", "").equals(editingId));
    }
    void applyBackgroundChoice(final String dreamId, final String value) {
        if (lockedOut()) { showLock(); return; }
        if (dreamId == null) {
            final String oldEd = edBackground;
            if (oldEd.equals(value)) { refreshBackgroundSection(); return; }
            Runnable applyEd = new Runnable() {
                public void run() {
                    if (lockedOut()) { showLock(); return; }
                    edBackground = value;
                    if (canSaveDraft()) prefs.edit().putString("draft_background", value).commit();
                    applyBackgroundLayer(edBackground);
                    refreshBackgroundSection();
                    toast(value.isEmpty() ? "Background akan dihapus saat mimpi disimpan"
                            : "Background dipilih, tersimpan saat mimpi disimpan");
                }
            };
            if (validBackgroundName(oldEd)) {
                showDlg(dlg()
                    .setTitle(value.isEmpty() ? "Hapus background?" : "Ganti background?")
                    .setMessage("Background gambar lama catatan ini akan dihapus dari HP ini saat mimpi disimpan dan tidak bisa dipilih lagi dari galeri. Catatan mimpinya tetap tersimpan.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton(value.isEmpty() ? "Hapus background" : "Ganti background",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int w) { applyEd.run(); }
                        }));
            } else applyEd.run();
            return;
        }
        final JSONObject d = findDream(dreamId);
        if (d == null) return;
        final String old = d.optString("background");
        if (old.equals(value)) { refreshBackgroundSection(); return; }
        Runnable apply = new Runnable() {
            public void run() {
                if (lockedOut()) { showLock(); return; }
                try {
                    d.put("background", value);
                    d.put("updatedAt", System.currentTimeMillis());
                    if (saveDreams()) {
                        if (!old.equals(value)) deleteBackgroundIfUnreferenced(old);
                        if ("detail".equals(screen) && dreamId.equals(currentDetailId)) applyBackgroundLayer(value);
                        toast(value.isEmpty() ? "Background dihapus" : "Background dipasang");
                    } else {
                        d.put("background", old);
                        toast("Gagal memasang background");
                    }
                } catch (Exception e) {
                    try { d.put("background", old); } catch (Exception ignored) {}
                    toast("Gagal memasang background");
                }
                refreshBackgroundSection();
            }
        };
        if (validBackgroundName(old)) {
            showDlg(dlg()
                .setTitle(value.isEmpty() ? "Hapus background?" : "Ganti background?")
                .setMessage("Background gambar lama catatan ini akan dihapus dari HP ini dan tidak bisa dipilih lagi dari galeri. Catatan mimpinya tetap tersimpan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton(value.isEmpty() ? "Hapus background" : "Ganti background",
                    new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface di, int w) { apply.run(); }
                    }));
        } else apply.run();
    }
    LinearLayout backgroundSection(final String dreamId) {
        bgSectionDreamId = dreamId;
        bgSwatchViews.clear(); bgSwatchValues.clear();
        LinearLayout box = col();
        box.addView(tv("Background catatan", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout swRow = row();
        for (int i = 0; i < PRESET_SLUGS.length; i++) {
            final String value = "preset:" + PRESET_SLUGS[i];
            LinearLayout cell = col();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            final PresetBgView sw = new PresetBgView(i, true);
            sw.setClickable(true); sw.setFocusable(true);
            sw.setContentDescription("Background " + PRESET_NAMES[i]);
            rippleFg(sw, 14); pressable(sw, 0.94f);
            sw.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { applyBackgroundChoice(dreamId, value); }
            });
            cell.addView(sw, lp(dp(68), dp(84)));
            TextView nm = tv(PRESET_NAMES[i], 11, TEXT2, false);
            nm.setGravity(Gravity.CENTER);
            cell.addView(nm, lpM(dp(76), -2, 0, 4, 0, 0));
            swRow.addView(cell, lpM(-2, -2, 0, 0, 8, 0));
            bgSwatchViews.add(sw); bgSwatchValues.add(value);
        }
        hsv.addView(swRow);
        box.addView(hsv);
        bgLegacyNote = tv("Background gambar lama sedang dipakai. Ketuk preset untuk menggantinya, atau hapus background. Gambar baru dari galeri tidak bisa dipilih lagi.", 12, MUTED, false);
        box.addView(bgLegacyNote, lpM(-1, -2, 0, 8, 0, 0));
        bgRemoveBtn = btn("Hapus background", CARD2, CORAL);
        bgRemoveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { removeBackground(dreamId); }
        });
        box.addView(bgRemoveBtn, lpM(-1, -2, 0, 10, 0, 0));
        bgMissingNote = tv("Background gambar lama tidak ditemukan di HP ini. Ganti dengan preset bawaan atau hapus background; gambar galeri baru tidak bisa dipilih lagi.", 12, CORAL, false);
        box.addView(bgMissingNote, lpM(-1, -2, 0, 8, 0, 0));
        box.addView(tv("Preset bawaan tersimpan di catatan dan ikut cadangan JSON maupun cadangan terenkripsi. Background gambar lama tidak ikut cadangan.", 12, MUTED, false), lpM(-1, -2, 0, 8, 0, 0));
        refreshBackgroundSection();
        return box;
    }
    String currentSectionBackground() {
        if (bgSectionDreamId == null) return edBackground;
        JSONObject d = findDream(bgSectionDreamId);
        return d == null ? "" : d.optString("background");
    }
    void refreshBackgroundSection() {
        if (bgRemoveBtn == null || bgMissingNote == null) return;
        String name = currentSectionBackground();
        boolean has = validBackgroundValue(name);
        boolean legacy = validBackgroundName(name);
        bgRemoveBtn.setVisibility(has ? View.VISIBLE : View.GONE);
        if (bgLegacyNote != null) bgLegacyNote.setVisibility(legacy ? View.VISIBLE : View.GONE);
        File f = legacy ? backgroundFile(name) : null;
        bgMissingNote.setVisibility(legacy && (f == null || !f.exists()) ? View.VISIBLE : View.GONE);
        for (int i = 0; i < bgSwatchViews.size() && i < bgSwatchValues.size(); i++) {
            boolean sel = bgSwatchValues.get(i).equals(name);
            bgSwatchViews.get(i).setSelectedPreset(sel);
            bgSwatchViews.get(i).setContentDescription("Background " + PRESET_NAMES[i] + (sel ? ", terpilih" : ""));
        }
    }
    void removeBackground(final String dreamId) {
        applyBackgroundChoice(dreamId, "");
    }

    String strictStr(JSONObject o, String k, int max) throws Exception {
        Object v = o.opt(k);
        if (v == null || v == JSONObject.NULL) return "";
        if (!(v instanceof String)) throw new Exception("tipe salah");
        String t = (String) v;
        if (t.length() > max) throw new Exception("terlalu panjang");
        return t;
    }
    boolean strictBool(JSONObject o, String k) throws Exception {
        Object v = o.opt(k);
        if (v == null || v == JSONObject.NULL) return false;
        if (!(v instanceof Boolean)) throw new Exception("tipe salah");
        return (Boolean) v;
    }
    long strictLong(JSONObject o, String k, long fallback) throws Exception {
        Object v = o.opt(k);
        if (v == null || v == JSONObject.NULL) return fallback;
        if (!(v instanceof Number)) throw new Exception("tipe salah");
        return ((Number) v).longValue();
    }
    void forceApplyDraft(JSONObject d) {
        if (d == null || !validDraft(d)) { clearDraft(); return; }
        prefs.edit()
            .putString("draft_id", d.optString("id"))
            .putString("draft_title", d.optString("title"))
            .putString("draft_story", d.optString("story"))
            .putString("draft_people", d.optString("people"))
            .putString("draft_place", d.optString("place"))
            .putString("draft_symbols", d.optString("symbols"))
            .putString("draft_emotion", pickOpt(d.optString("emotion"), EMOTIONS))
            .putString("draft_sleep", pickOpt(d.optString("sleepQuality"), SLEEP_OPTS))
            .putString("draft_clarity", pickOpt(d.optString("clarity"), CLARITY_OPTS))
            .putString("draft_mood", pickOpt(d.optString("mood"), MOOD_OPTS))
            .putBoolean("draft_bad", d.optBoolean("bad"))
            .putBoolean("draft_repeat", d.optBoolean("repeat"))
            .putBoolean("draft_lucid", d.optBoolean("lucid"))
            .putBoolean("draft_lucid_set", d.optBoolean("lucidSet") || d.optBoolean("lucid"))
            .putString("draft_background", sanitizeBackground(d.opt("background")))
            .putString("draft_time", sanitizeDreamTime(d.opt("dreamTime")))
            .putBoolean("draft_time_set", !sanitizeDreamTime(d.opt("dreamTime")).isEmpty())
            .putString("draft_zone_id", sanitizeZoneId(d.optString("zoneId")))
            .putLong("draft_date", d.optLong("date"))
            .putLong("draft_updated", System.currentTimeMillis())
            .commit();
    }
    void cleanupBackgroundOrphans() {
        try {
            File cache = getCacheDir();
            File[] cfs = cache == null ? null : cache.listFiles();
            if (cfs != null) for (File f : cfs) if (f.getName().startsWith("tmp-") && f.getName().endsWith(".src")) f.delete();
            File bgDir = backgroundsDir();
            if (bgDir == null) return;
            File[] bfs = bgDir.listFiles();
            if (bfs == null) return;
            for (File f : bfs) {
                String n = f.getName();
                if ((n.startsWith("tmp-") && n.endsWith(".src")) || n.endsWith(".jpg.tmp")) f.delete();
                // Background gambar lama tidak pernah dihapus otomatis di sini:
                // data rusak/restore bisa membuat berkas tampak yatim padahal
                // masih bisa disambungkan lagi. Penghapusan hanya lewat jalur
                // eksplisit berkonfirmasi (ganti/hapus background, hapus mimpi,
                // hapus semua).
            }
        } catch (Exception ignored) {}
    }
    void cleanupAfterDeleteAll() {
        File bgDir = backgroundsDir();
        if (bgDir != null) {
            File[] bfs = bgDir.listFiles();
            if (bfs != null) for (File f : bfs) {
                String n = f.getName();
                if (validBackgroundName(n) || (n.startsWith("tmp-") && n.endsWith(".src"))) f.delete();
            }
        }
        File[] dirs = {externalDir(), getFilesDir()};
        String[] prefixes = {};
        String[] names = {"dreamify.json.bak", "dreams.json.bak",
                "cadangan-sebelum-hapus-semua.json.bak", "dreamify-sebelum-hapus-semua.json.bak"};
        for (File dir : dirs) {
            if (dir == null || !dir.exists()) continue;
            for (String n : names) { File f = new File(dir, n); if (f.exists()) f.delete(); }
            File[] fs = dir.listFiles();
            if (fs == null) continue;
            for (File f : fs) {
                String n = f.getName();
                for (String pre : prefixes) if (n.startsWith(pre)) f.delete();
                if (n.endsWith(".tmp")) f.delete();
            }
        }
    }
    boolean verifyEmptyAfterDelete() {
        File ext = mainFile();
        if (ext != null && ext.exists()) {
            List<JSONObject> l = readDataFile(ext, false);
            if (l == null || !l.isEmpty()) return false;
        }
        File internal = internalFile();
        if (internal.exists()) {
            List<JSONObject> l = readDataFile(internal, false);
            if (l == null || !l.isEmpty()) return false;
        }
        return true;
    }
    boolean snapshotBeforeDeleteAll() {
        try {
            byte[] bytes = mainJson().getBytes(StandardCharsets.UTF_8);
            boolean ok = writeAtomic(new File(getFilesDir(), "cadangan-sebelum-hapus-semua.json"), bytes);
            File extDir = externalDir();
            if (extDir != null) ok = writeAtomic(new File(extDir, "dreamify-sebelum-hapus-semua.json"), bytes) && ok;
            return ok;
        } catch (Exception e) { return false; }
    }
    boolean snapshotBeforeRestore() {
        try {
            return writeAtomic(new File(getFilesDir(), "cadangan-sebelum-restore.json"),
                    mainJson().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { return false; }
    }

    String encryptedBackupJson(String password) throws Exception {
        byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
        byte[] iv = new byte[12]; new SecureRandom().nextBytes(iv);
        javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, deriveKey(password, salt),
                new javax.crypto.spec.GCMParameterSpec(128, iv));
        byte[] enc = cipher.doFinal(mainJson(false).getBytes(StandardCharsets.UTF_8));
        JSONObject o = new JSONObject();
        o.put("app", "Dreamify"); o.put("version", 2); o.put("encrypted", true);
        o.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP));
        o.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP));
        o.put("data", Base64.encodeToString(enc, Base64.NO_WRAP));
        return o.toString(2);
    }
    javax.crypto.SecretKey deriveKey(String password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120000, 256);
        byte[] raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        return new javax.crypto.spec.SecretKeySpec(raw, "AES");
    }
    void backupPasswordDialog() {
        LinearLayout box = col(); box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText pw = input("Kata sandi cadangan (min. 8 karakter)", false);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final EditText pw2 = input("Ulangi kata sandi", false);
        pw2.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(pw, lpM(-1, -2, 0, 0, 0, 10)); box.addView(pw2);
        showDlg(dlg()
            .setTitle("Cadangan terenkripsi")
            .setMessage("Kata sandi ini tidak disimpan. Lupa kata sandi berarti file cadangan tidak bisa dibuka lagi.")
            .setView(box).setNegativeButton("Batal", null)
            .setPositiveButton("Lanjut", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (lockedOut()) { showLock(); return; }
                    String a = pw.getText().toString();
                    if (a.length() < 8) { toast("Kata sandi minimal 8 karakter"); return; }
                    if (!a.equals(pw2.getText().toString())) { toast("Ulangi kata sandi tidak sama"); return; }
                    pendingBackupPassword = a;
                    if (!startCreate("dreamify-cadangan-terenkripsi.json", "application/json", REQ_BACKUP_ENC))
                        pendingBackupPassword = null;
                }
            }));
    }
    void restorePasswordDialog(final JSONObject probe) {
        LinearLayout box = col(); box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText pw = input("Kata sandi cadangan", false);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(pw);
        showDlg(dlg()
            .setTitle("Cadangan terenkripsi")
            .setMessage("Masukkan kata sandi file cadangan ini.")
            .setView(box).setNegativeButton("Batal", null)
            .setPositiveButton("Buka", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (lockedOut()) { showLock(); return; }
                    try {
                        if (!"Dreamify".equals(probe.optString("app"))) throw new Exception("bukan Dreamify");
                        byte[] salt = Base64.decode(probe.getString("salt"), Base64.NO_WRAP);
                        byte[] iv = Base64.decode(probe.getString("iv"), Base64.NO_WRAP);
                        byte[] enc = Base64.decode(probe.getString("data"), Base64.NO_WRAP);
                        if (salt.length != 16 || iv.length != 12 || enc.length == 0) throw new Exception("amplop rusak");
                        javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
                        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, deriveKey(pw.getText().toString(), salt),
                                new javax.crypto.spec.GCMParameterSpec(128, iv));
                        restoreFrom(new String(cipher.doFinal(enc), StandardCharsets.UTF_8));
                    } catch (Exception e) { toast("Kata sandi salah atau file rusak, data tidak diubah"); }
                }
            }));
    }

    // ---------- PIN ----------
    boolean hasPin() { return prefs.contains("pin_hash"); }
    String hashPin(String pin, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 100000, 256);
        byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
    String toHex(byte[] bs) { StringBuilder sb = new StringBuilder(); for (byte b : bs) sb.append(String.format("%02x", b)); return sb.toString(); }
    byte[] fromHex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return out;
    }
    boolean checkPin(String pin) {
        try {
            String expected = prefs.getString("pin_hash", "");
            String actual = hashPin(pin, fromHex(prefs.getString("pin_salt", "")));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { return false; }
    }
    boolean setPin(String pin) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            boolean ok = prefs.edit().putString("pin_salt", toHex(salt)).putString("pin_hash", hashPin(pin, salt)).commit();
            return ok;
        } catch (Exception e) { return false; }
    }
    EditText pinInput(String hint) {
        EditText e = input(hint, false);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        return e;
    }
    void pinDialog() {
        LinearLayout box = col(); box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText oldPin = pinInput("PIN lama");
        final EditText newPin = pinInput("PIN baru 4-6 digit (kosongkan untuk mematikan)");
        final EditText again = pinInput("Ulangi PIN baru");
        if (hasPin()) box.addView(oldPin, lpM(-1, -2, 0, 0, 0, 10));
        box.addView(newPin, lpM(-1, -2, 0, 0, 0, 10));
        box.addView(again);
        showDlg(dlg()
            .setTitle(hasPin() ? "Ganti atau matikan PIN" : "Aktifkan PIN")
            .setMessage("PIN hanya mengunci aplikasi, bukan mengenkripsi file cadangan. Lupa PIN berarti data harus dihapus lalu dipulihkan dari cadangan.")
            .setView(box)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (lockedOut()) { showLock(); return; }
                    if (hasPin() && !checkPin(oldPin.getText().toString())) { toast("PIN lama salah"); return; }
                    String np = newPin.getText().toString();
                    if (np.isEmpty()) {
                        prefs.edit().remove("pin_hash").remove("pin_salt").apply();
                        toast("PIN dimatikan"); showSettings(); return;
                    }
                    if (np.length() < 4 || np.length() > 6 || !np.matches("[0-9]+")) { toast("PIN harus 4-6 digit angka"); return; }
                    if (!np.equals(again.getText().toString())) { toast("Ulangi PIN tidak sama"); return; }
                    if (setPin(np)) { toast("PIN tersimpan"); showSettings(); }
                    else toast("Gagal menyimpan PIN");
                }
            }));
    }
    // ---------- splash logo (cold start saja) ----------
    void showSplash() {
        screen = "splash";
        splashDone = false;
        float scale = 1f;
        try {
            scale = Settings.Global.getFloat(getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        } catch (Exception ignored) {}
        boolean reduced = scale == 0f;
        FrameLayout splash = new FrameLayout(this);
        splash.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BG, BG2}));
        splash.setContentDescription("Dreamify. Catat mimpi, sebelum hilang pagi ini. Ketuk untuk melewati.");
        splash.setClickable(true);
        splash.setFocusable(true);
        splash.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finishSplash(); }
        });
        LinearLayout content = col();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(28), dp(28), dp(28), dp(28));
        FrameLayout stage = new FrameLayout(this);
        content.addView(stage, lp(dp(240), dp(204)));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(round(Color.parseColor("#241E42"), 40, LINE));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_logo_splash);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setPadding(dp(8), dp(8), dp(8), dp(8));
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        badge.addView(logo, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(dp(148), dp(148));
        badgeLp.gravity = Gravity.CENTER;
        stage.addView(badge, badgeLp);
        int[][] starPos = {
            {Gravity.TOP | Gravity.START, 18, 22, 22},
            {Gravity.TOP | Gravity.END, 20, 8, 26},
            {Gravity.BOTTOM | Gravity.START, 28, 26, 16},
            {Gravity.BOTTOM | Gravity.END, 14, 34, 20},
            {Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 0, 14}};
        for (int i = 0; i < starPos.length; i++) {
            ImageView star = new ImageView(this);
            star.setImageResource(i % 2 == 0 ? R.drawable.ic_sparkles : R.drawable.ic_star);
            star.setColorFilter(i % 2 == 0 ? MOON_TEXT : ACCENT);
            star.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            star.setAlpha(0.25f);
            FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(dp(starPos[i][3]), dp(starPos[i][3]));
            slp.gravity = starPos[i][0];
            slp.setMargins(dp(starPos[i][1]), dp(starPos[i][2]), dp(starPos[i][1]), dp(starPos[i][2]));
            stage.addView(star, slp);
            ObjectAnimator tw = ObjectAnimator.ofFloat(star, "alpha", 0.25f, 1f);
            tw.setDuration(420 + i * 90);
            tw.setStartDelay(240 + i * 110);
            tw.setRepeatCount(ObjectAnimator.INFINITE);
            tw.setRepeatMode(ObjectAnimator.REVERSE);
            tw.setInterpolator(new DecelerateInterpolator());
            splashAnims.add(tw);
            tw.start();
        }
        TextView title = tv("Dreamify", 34, TEXT, true);
        title.setGravity(Gravity.CENTER);
        title.setLetterSpacing(0.02f);
        content.addView(title, lpM(-1, -2, 0, 20, 0, 6));
        TextView tagline = tv("Catat mimpi, sebelum hilang pagi ini", 15, TEXT2, false);
        tagline.setGravity(Gravity.CENTER);
        content.addView(tagline, lpM(-1, -2, 0, 0, 0, 0));
        FrameLayout.LayoutParams contentLp = new FrameLayout.LayoutParams(-1, -2);
        contentLp.gravity = Gravity.CENTER;
        splash.addView(content, contentLp);
        splashView = splash;
        root.removeAllViews();
        root.addView(splash, new FrameLayout.LayoutParams(-1, -1));
        badge.setAlpha(reduced ? 1f : 0.9f); badge.setScaleX(reduced ? 1f : 0.96f); badge.setScaleY(reduced ? 1f : 0.96f);
        badge.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(620)
            .setInterpolator(new OvershootInterpolator(1.1f)).start();
        title.setAlpha(reduced ? 1f : 0f); title.setTranslationY(dp(14));
        title.animate().alpha(1f).translationY(0f).setStartDelay(180).setDuration(450)
            .setInterpolator(new DecelerateInterpolator()).start();
        tagline.setAlpha(reduced ? 1f : 0f); tagline.setTranslationY(dp(10));
        tagline.animate().alpha(1f).translationY(0f).setStartDelay(320).setDuration(450)
            .setInterpolator(new DecelerateInterpolator()).start();
        splashHandler = new Handler(Looper.getMainLooper());
        splashFinish = new Runnable() { public void run() { finishSplash(); } };
        long delay = reduced ? 650L : (scale < 1f ? Math.max(650L, Math.round(1180f * scale)) : 1180L);
        splashHandler.postDelayed(splashFinish, delay);
    }
    void cancelViewAnims(View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setAlpha(1f); v.setScaleX(1f); v.setScaleY(1f); v.setTranslationY(0f);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) cancelViewAnims(g.getChildAt(i));
        }
    }
    void finishSplash() {
        if (splashDone) return;
        splashDone = true;
        if (splashHandler != null && splashFinish != null) splashHandler.removeCallbacks(splashFinish);
        for (Animator a : splashAnims) a.cancel();
        splashAnims.clear();
        final View overlay = splashView;
        splashView = null;
        if (overlay != null) cancelViewAnims(overlay);
        // Layar tujuan baru dibangun di sini: sebelum PIN dibuka,
        // isi mimpi/menu tidak pernah ada di bawah splash.
        if (hasPin()) showLock();
        else { unlocked = true; showList(); }
        if (overlay == null) return;
        overlay.setOnClickListener(null);
        overlay.setClickable(true); // blokir sentuhan selama fade keluar
        overlay.setAlpha(1f);
        final List<View> hidden = new ArrayList<>();
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            child.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            hidden.add(child);
        }
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.animate().alpha(0f).setDuration(220)
            .setInterpolator(new DecelerateInterpolator())
            .withEndAction(new Runnable() {
                public void run() {
                    root.removeView(overlay);
                    for (View child : hidden)
                        child.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
                }
            })
            .start();
    }
    void showLock() {
        pendingBackupPassword = null;
        unlocked = false;
        if (activeDialog != null && activeDialog.isShowing()) activeDialog.dismiss();
        activeDialog = null;
        LinearLayout page = col();
        page.setGravity(Gravity.CENTER);
        page.setBackgroundColor(BG2);
        page.setPadding(dp(28), dp(28), dp(28), dp(28));
        ImageView moon = icon(R.drawable.ic_moon, 72);
        page.addView(moon);
        TextView t = tv("Dreamify terkunci", 24, TEXT, true); t.setGravity(Gravity.CENTER);
        page.addView(t, lpM(-1, -2, 0, 16, 0, 6));
        TextView s = tv("Masukkan PIN untuk membuka catatan mimpimu", 14, TEXT2, false); s.setGravity(Gravity.CENTER);
        page.addView(s, lpM(-1, -2, 0, 0, 0, 18));
        final EditText pin = pinInput("PIN");
        pin.setGravity(Gravity.CENTER);
        page.addView(pin, lpM(-1, -2, 0, 0, 0, 12));
        final TextView err = tv("", 13, CORAL, false); err.setGravity(Gravity.CENTER);
        page.addView(err);
        Button open = btn("Buka", MOON, ON_MOON);
        open.setTypeface(Typeface.DEFAULT_BOLD);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                long until = prefs.getLong("pin_lock_until", 0);
                if (System.currentTimeMillis() < until) {
                    err.setText("Terlalu banyak PIN salah. Coba lagi nanti.");
                    return;
                }
                if (checkPin(pin.getText().toString())) {
                    prefs.edit().remove("pin_fails").remove("pin_lock_until").apply();
                    unlocked = true; showList();
                } else {
                    int fails = prefs.getInt("pin_fails", 0) + 1;
                    SharedPreferences.Editor ed = prefs.edit().putInt("pin_fails", fails);
                    if (fails >= 5) ed.putLong("pin_lock_until", System.currentTimeMillis() + 30000L * (fails - 4));
                    ed.commit();
                    err.setText("PIN salah");
                    pin.setText("");
                }
            }
        });
        page.addView(open, lpM(-1, -2, 0, 12, 0, 0));
        screen = "lock";
        root.removeAllViews();
        root.addView(scroll(page), new FrameLayout.LayoutParams(-1, -1));
    }


    // ---------- refleksi mimpi lokal offline ----------
    static final String[] VISUAL_STYLES = {"Sketsa pensil", "Cat air", "Ilustrasi malam lembut", "Kolase simbol"};
    LinearLayout reflectionSection(final String id, final JSONObject d) {
        LinearLayout box = col();
        box.setBackground(round(CARD, 18, LINE));
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        box.addView(tv("Refleksi mimpi", 18, TEXT, true));
        String text = d.optString("reflectionText");
        if (text.isEmpty()) {
            box.addView(tv("Jawab beberapa pertanyaan singkat untuk melihat tema yang mungkin terasa dekat. Ini bahan renungan lokal, bukan tafsir pasti.", 14, TEXT2, false), lpM(-1,-2,0,6,0,10));
            Button b = btn("Buat refleksi", BTN, ON_BTN);
            b.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showReflection(id); }});
            box.addView(b);
        } else {
            String style = d.optString("visualStyle");
            if (!style.isEmpty()) {
                DreamArtView art = new DreamArtView(style, id.hashCode());
                art.setContentDescription("Ilustrasi suasana gaya " + style + ", bukan gambar pasti dari mimpi");
                box.addView(art, lpM(-1, dp(190), 0, 12, 0, 6));
                box.addView(tv("Ilustrasi suasana: " + style + ". Susunan motif lokal, bukan gambar pasti dari mimpimu.", 12, MUTED, false));
            }
            TextView t = tv(text, 15, TEXT, false); t.setLineSpacing(dp(4), 1.15f);
            box.addView(t, lpM(-1,-2,0,10,0,12));
            LinearLayout r = row();
            Button again = btn("Buat ulang", CARD2, TEXT);
            again.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showReflection(id); }});
            Button del = btn("Hapus refleksi", CARD2, CORAL);
            del.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
                showDlg(dlg().setTitle("Hapus refleksi ini?")
                    .setMessage("Mimpinya tetap tersimpan, hanya refleksi dan pilihan visualisasinya yang dihapus.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus refleksi", new android.content.DialogInterface.OnClickListener(){
                        public void onClick(android.content.DialogInterface di, int w){
                            if (lockedOut()) { showLock(); return; }
                            try { d.put("reflectionText",""); d.put("reflectionFeeling",""); d.put("reflectionEnding","");
                                d.put("reflectionContext",""); d.put("reflectionNeed",""); d.put("visualStyle",""); } catch (Exception ignored) {}
                            if (saveDreams()) { toast("Refleksi dihapus"); showDetail(id); }
                        }}));
            }});
            r.addView(again, lpM(0,-2,0,0,6,0)); ((LinearLayout.LayoutParams)r.getChildAt(0).getLayoutParams()).weight=1;
            r.addView(del, lpM(0,-2,6,0,0,0)); ((LinearLayout.LayoutParams)r.getChildAt(1).getLayoutParams()).weight=1;
            box.addView(r);
        }
        LinearLayout wrap = col(); wrap.addView(box, lpM(-1,-2,0,18,0,0)); return wrap;
    }
    void showReflection(final String id) {
        if (lockedOut()) { showLock(); return; }
        final JSONObject d = findDream(id); if (d == null) { showList(); return; }
        final String[] feeling = {d.optString("reflectionFeeling")};
        final String[] ending = {d.optString("reflectionEnding")};
        final String[] context = {d.optString("reflectionContext")};
        final String[] need = {d.optString("reflectionNeed")};
        final String[] style = {d.optString("visualStyle")};
        LinearLayout page = shell("Refleksi mimpi", "Lokal offline, bukan tafsir pasti");
        page.addView(tv("Refleksi ini dibuat dari catatan dan jawabanmu sendiri di HP ini. Bukan tafsir pasti, bukan nasihat medis atau psikologis. Anggap sebagai bahan merenung. Semua pertanyaan boleh dilewati.", 14, TEXT2, false), lpM(-1,-2,0,16,0,6));
        addReflectionQuestion(page, "1. Perasaan apa yang paling kuat di dalam mimpi?", EMOTIONS, feeling);
        addReflectionQuestion(page, "2. Akhir mimpinya terasa bagaimana?",
            new String[]{"Selesai dengan lega","Terputus tiba-tiba","Berulang tanpa selesai","Berubah jadi mimpi lain","Tidak ingat"}, ending);
        addReflectionQuestion(page, "3. Ada hal akhir-akhir ini yang terasa mirip suasananya?",
            new String[]{"Pekerjaan atau uang","Keluarga atau hubungan","Badan lelah","Perubahan besar","Kehilangan atau kerinduan","Tidak ada","Tidak mau menjawab"}, context);
        addReflectionQuestion(page, "4. Setelah bangun, apa yang paling kamu butuhkan?",
            new String[]{"Menenangkan diri","Memahami pola","Mengingat detailnya","Melepaskannya","Tidak tahu"}, need);
        addReflectionQuestion(page, "5. Visualisasi suasana opsional, pilih gaya bila mau", VISUAL_STYLES, style);
        Button save = btn("Simpan refleksi", MOON, ON_MOON);
        save.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
            if (lockedOut()) { showLock(); return; }
            try {
                d.put("reflectionFeeling", feeling[0]); d.put("reflectionEnding", ending[0]);
                d.put("reflectionContext", context[0]); d.put("reflectionNeed", need[0]);
                d.put("visualStyle", style[0]);
                d.put("reflectionText", buildReflection(d, feeling[0], ending[0], context[0], need[0]));
            } catch (Exception ignored) {}
            if (saveDreams()) { toast("Refleksi tersimpan"); showDetail(id); }
        }});
        page.addView(save, lpM(-1,-2,0,22,0,8));
        Button back = btn("Kembali", CARD2, TEXT2);
        back.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ showDetail(id); }});
        page.addView(back);
        setScreen("reflection", page, true);
    }
    void addReflectionQuestion(LinearLayout page, String q, String[] opts, final String[] holder) {
        page.addView(tv(q, 16, TEXT, true), lpM(-1,-2,0,18,0,8));
        final LinearLayout flow = col(); page.addView(flow);
        final List<Button> buttons = new ArrayList<>();
        for (final String opt : opts) {
            final Button b = btn(opt, opt.equals(holder[0]) ? MOON : CARD2, opt.equals(holder[0]) ? ON_MOON : TEXT);
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            b.setContentDescription(opt + (opt.equals(holder[0]) ? ", terpilih" : ""));
            b.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
                holder[0] = opt.equals(holder[0]) ? "" : opt;
                for (Button x : buttons) {
                    boolean sel = x.getText().toString().equals(holder[0]);
                    x.setBackground(round(sel ? MOON : CARD2, 16, 0));
                    x.setTextColor(sel ? ON_MOON : TEXT);
                    x.setContentDescription(x.getText() + (sel ? ", terpilih" : ""));
                }
            }});
            buttons.add(b); flow.addView(b, lpM(-1,-2,0,0,0,8));
        }
    }
    String buildReflection(JSONObject d, String feeling, String ending, String context, String need) {
        StringBuilder sb = new StringBuilder();
        sb.append("Yang paling menonjol\n");
        if (!feeling.isEmpty()) sb.append("Perasaan terkuat yang kamu pilih adalah ").append(feeling.toLowerCase()).append(". ");
        if (!d.optString("symbols").isEmpty()) sb.append("Simbol yang kamu catat: ").append(d.optString("symbols")).append(". ");
        if (!d.optString("place").isEmpty()) sb.append("Tempatnya: ").append(d.optString("place")).append(". ");
        if (sb.toString().endsWith("menonjol\n")) sb.append("Catatan ini masih singkat, jadi temanya belum jelas. ");
        sb.append("\n\nTema yang mungkin terasa dekat\n");
        if (!ending.isEmpty()) sb.append("Akhir mimpi terasa ").append(ending.toLowerCase()).append(". Kalau ada urusan yang terasa belum selesai, bagian itu mungkin terasa dekat, tetapi tidak harus berarti apa-apa. ");
        if (!context.isEmpty() && !"Tidak ada".equals(context) && !"Tidak mau menjawab".equals(context))
            sb.append("Kamu mengaitkan suasananya dengan ").append(context.toLowerCase()).append(", jadi wajar bila mimpi ini terasa menempel setelah bangun. ");
        if (d.optBoolean("repeat")) sb.append("Karena mimpi ini berulang, pola perasaan dan tempatnya layak dicatat, tanpa perlu disimpulkan sebagai pertanda. ");
        sb.append("\n\nHal lain yang bisa ikut berpengaruh\n");
        sb.append("Mimpi juga bisa muncul dari ingatan, tontonan, badan lelah, atau tidur yang tidak nyenyak");
        if (!d.optString("sleepQuality").isEmpty()) sb.append(" (kualitas tidurmu: ").append(d.optString("sleepQuality").toLowerCase()).append(")");
        sb.append(". Tidak ada arti tunggal yang pasti.\n\nPertanyaan untuk direnungkan\n");
        sb.append("Bagian mana yang masih terasa tinggal setelah bangun?");
        if (!need.isEmpty()) sb.append("\nKamu bilang yang paling dibutuhkan adalah ").append(need.toLowerCase()).append(". Langkah kecil apa yang bisa membantu hari ini?");
        return sb.toString();
    }
    class DreamArtView extends View {
        final String style; final int seed; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        DreamArtView(String style, int seed) { super(MainActivity.this); this.style = style; this.seed = seed; }
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            int w = getWidth(), h = getHeight(); if (w == 0 || h == 0) return;
            java.util.Random rnd = new java.util.Random(seed);
            boolean sketch = "Sketsa pensil".equals(style);
            boolean water = "Cat air".equals(style);
            boolean collage = "Kolase simbol".equals(style);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sketch ? Color.parseColor("#F4EFE3") : water ? Color.parseColor("#DCE9F7") : Color.parseColor("#241E42"));
            cv.drawRoundRect(0, 0, w, h, dp(18), dp(18), paint);
            for (int i = 0; i < (water ? 14 : 26); i++) {
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h * 0.72f, r = dp(2) + rnd.nextFloat() * dp(water ? 34 : 5);
                paint.setColor(sketch ? Color.argb(90, 70, 64, 58) : water ? Color.argb(52, 120 + rnd.nextInt(90), 140 + rnd.nextInt(70), 210) : Color.argb(190, 255, 232, 170));
                if (sketch) { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.4f); }
                cv.drawCircle(x, y, r, paint); paint.setStyle(Paint.Style.FILL);
            }
            float mx = w * (0.66f + rnd.nextFloat() * 0.12f), my = h * 0.34f, mr = Math.min(w, h) * 0.20f;
            paint.setColor(sketch ? Color.TRANSPARENT : Color.parseColor("#FFD98A"));
            if (sketch) { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.4f); paint.setColor(Color.parseColor("#4A443C")); }
            cv.drawCircle(mx, my, mr, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(sketch ? Color.parseColor("#F4EFE3") : water ? Color.parseColor("#DCE9F7") : Color.parseColor("#241E42"));
            cv.drawCircle(mx + mr * 0.45f, my - mr * 0.28f, mr * 0.88f, paint);
            for (int layer = 0; layer < 3; layer++) {
                android.graphics.Path path = new android.graphics.Path();
                float baseY = h * (0.68f + layer * 0.10f);
                path.moveTo(0, h); path.lineTo(0, baseY);
                for (int x = 0; x <= w; x += Math.max(24, w / 8))
                    path.quadTo(x + w / 16f, baseY - dp(14) - rnd.nextInt(dp(18)), x + w / 8f, baseY);
                path.lineTo(w, h); path.close();
                if (sketch) { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2f); paint.setColor(Color.argb(170, 74, 68, 60)); }
                else { paint.setStyle(Paint.Style.FILL); paint.setColor(water ? Color.argb(90 + layer * 45, 92, 145, 190) : Color.argb(150 + layer * 35, 62, 48, 120)); }
                cv.drawPath(path, paint);
            }
            if (collage) {
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2));
                for (int i = 0; i < 5; i++) {
                    float x = w * (0.12f + i * 0.18f), y = h * (0.24f + (i % 2) * 0.18f), r = dp(13);
                    paint.setColor(Color.argb(220, 255, 217, 138));
                    cv.drawCircle(x, y, r, paint);
                    cv.drawLine(x - r, y, x + r, y, paint); cv.drawLine(x, y - r, x, y + r, paint);
                }
            }
        }
    }
    // ---------- background preset bawaan (vektor Canvas, tanpa emoji) ----------
    class PresetBgView extends View {
        int preset; boolean thumb; boolean selected;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        PresetBgView(int preset, boolean thumb) {
            super(MainActivity.this);
            this.preset = preset; this.thumb = thumb;
        }
        void setPreset(int p) { preset = p; invalidate(); }
        void setSelectedPreset(boolean sel) { selected = sel; setSelected(sel); invalidate(); }
        int col(String hex, int alpha) {
            int c = Color.parseColor(hex);
            return Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c));
        }
        void sparkle(Canvas cv, float x, float y, float r, int color) {
            Path path = new Path();
            path.moveTo(x, y - r);
            path.quadTo(x, y, x + r, y);
            path.quadTo(x, y, x, y + r);
            path.quadTo(x, y, x - r, y);
            path.quadTo(x, y, x, y - r);
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            cv.drawPath(path, paint);
        }
        void cloud(Canvas cv, float x, float y, float w, int color) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            float h = w * 0.34f;
            cv.drawRoundRect(new RectF(x, y + h * 0.35f, x + w, y + h), h / 2, h / 2, paint);
            cv.drawCircle(x + w * 0.30f, y + h * 0.42f, h * 0.42f, paint);
            cv.drawCircle(x + w * 0.58f, y + h * 0.30f, h * 0.52f, paint);
            cv.drawCircle(x + w * 0.80f, y + h * 0.45f, h * 0.36f, paint);
        }
        void crescent(Canvas cv, float x, float y, float r, int color) {
            Path moon = new Path();
            moon.addCircle(x, y, r, Path.Direction.CW);
            Path cut = new Path();
            cut.addCircle(x + r * 0.45f, y - r * 0.25f, r * 0.85f, Path.Direction.CW);
            moon.op(cut, Path.Op.DIFFERENCE);
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            cv.drawPath(moon, paint);
        }
        void heart(Canvas cv, float x, float y, float r, int color) {
            Path path = new Path();
            path.moveTo(x, y + r * 0.9f);
            path.cubicTo(x - r * 1.4f, y - r * 0.1f, x - r * 0.7f, y - r * 1.1f, x, y - r * 0.35f);
            path.cubicTo(x + r * 0.7f, y - r * 1.1f, x + r * 1.4f, y - r * 0.1f, x, y + r * 0.9f);
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            cv.drawPath(path, paint);
        }
        void wave(Canvas cv, float w, float baseY, float amp, int color) {
            Path path = new Path();
            path.moveTo(0, baseY);
            path.cubicTo(w * 0.25f, baseY - amp, w * 0.35f, baseY + amp, w * 0.55f, baseY);
            path.cubicTo(w * 0.75f, baseY - amp, w * 0.85f, baseY + amp, w, baseY);
            path.lineTo(w, getHeight()); path.lineTo(0, getHeight()); path.close();
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            cv.drawPath(path, paint);
        }
        void dots(Canvas cv, float w, float h, int color) {
            paint.setStyle(Paint.Style.FILL); paint.setColor(color);
            float[][] pts = {{0.12f,0.14f},{0.30f,0.30f},{0.55f,0.12f},{0.72f,0.34f},{0.88f,0.18f},{0.20f,0.52f},{0.64f,0.55f},{0.42f,0.68f},{0.85f,0.62f}};
            float r = Math.max(2f, Math.min(w, h) * 0.012f);
            for (float[] pt : pts) cv.drawCircle(w * pt[0], h * pt[1], r, paint);
        }
        @Override protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float u = Math.min(w, h);
            String[] cols = PRESET_COLORS[preset];
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{Color.parseColor(cols[0]), Color.parseColor(cols[1]), Color.parseColor(cols[2])},
                    null, Shader.TileMode.CLAMP));
            if (thumb) {
                float rad = dp(14);
                cv.drawRoundRect(new RectF(0, 0, w, h), rad, rad, paint);
                cv.save();
                Path clip = new Path();
                clip.addRoundRect(new RectF(0, 0, w, h), rad, rad, Path.Direction.CW);
                cv.clipPath(clip);
            } else cv.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            int white = Color.argb(235, 255, 255, 255);
            int softWhite = Color.argb(150, 255, 255, 255);
            switch (preset) {
                case 0:
                    crescent(cv, w * 0.78f, h * 0.18f, u * 0.16f, col("#FFD98A", 255));
                    sparkle(cv, w * 0.20f, h * 0.16f, u * 0.045f, white);
                    sparkle(cv, w * 0.45f, h * 0.30f, u * 0.035f, col("#FFD98A", 255));
                    sparkle(cv, w * 0.62f, h * 0.10f, u * 0.030f, white);
                    cloud(cv, -w * 0.10f, h * 0.82f, w * 0.75f, col("#B8A1FF", 170));
                    cloud(cv, w * 0.45f, h * 0.88f, w * 0.70f, col("#D9CCFF", 200));
                    break;
                case 1:
                    paint.setColor(col("#FFE29A", 255));
                    cv.drawCircle(w * 0.18f, h * 0.16f, u * 0.10f, paint);
                    cloud(cv, w * 0.08f, h * 0.30f, w * 0.62f, white);
                    cloud(cv, w * 0.42f, h * 0.52f, w * 0.66f, softWhite);
                    cloud(cv, -w * 0.05f, h * 0.78f, w * 0.80f, white);
                    cloud(cv, w * 0.50f, h * 0.86f, w * 0.62f, col("#FFD6E8", 220));
                    break;
                case 2:
                    dots(cv, w, h, col("#FFF3C4", 255));
                    sparkle(cv, w * 0.25f, h * 0.22f, u * 0.05f, white);
                    sparkle(cv, w * 0.70f, h * 0.40f, u * 0.04f, col("#FFF3C4", 255));
                    crescent(cv, w * 0.82f, h * 0.14f, u * 0.09f, col("#FFD98A", 255));
                    wave(cv, w, h * 0.88f, u * 0.05f, col("#100D2E", 190));
                    break;
                case 3:
                    dots(cv, w, h, Color.argb(120, 255, 255, 255));
                    wave(cv, w, h * 0.68f, u * 0.06f, col("#5EC8C0", 150));
                    wave(cv, w, h * 0.80f, u * 0.06f, col("#12809C", 190));
                    wave(cv, w, h * 0.92f, u * 0.05f, col("#0E4D64", 220));
                    sparkle(cv, w * 0.78f, h * 0.20f, u * 0.05f, col("#FFB4A2", 255));
                    break;
                case 4:
                    paint.setColor(col("#FFE29A", 255));
                    cv.drawCircle(w * 0.5f, h * 0.86f, u * 0.30f, paint);
                    cloud(cv, w * 0.05f, h * 0.30f, w * 0.55f, col("#FFB4D6", 190));
                    cloud(cv, w * 0.48f, h * 0.48f, w * 0.58f, col("#FFD6E8", 170));
                    sparkle(cv, w * 0.82f, h * 0.14f, u * 0.04f, white);
                    sparkle(cv, w * 0.16f, h * 0.12f, u * 0.03f, white);
                    break;
                case 5:
                    cloud(cv, w * 0.06f, h * 0.24f, w * 0.60f, white);
                    cloud(cv, w * 0.45f, h * 0.62f, w * 0.62f, softWhite);
                    heart(cv, w * 0.76f, h * 0.28f, u * 0.07f, col("#FFB4D6", 255));
                    heart(cv, w * 0.24f, h * 0.70f, u * 0.05f, col("#FFD98A", 255));
                    dots(cv, w, h, Color.argb(140, 255, 255, 255));
                    break;
                case 6:
                    paint.setColor(col("#FFF3C4", 240));
                    cv.drawCircle(w * 0.80f, h * 0.16f, u * 0.11f, paint);
                    for (int i = 0; i < 7; i++) {
                        float x = w * (0.12f + i * 0.12f), y = h * (0.18f + (i % 3) * 0.20f);
                        cv.save(); cv.rotate(30 + i * 18, x, y);
                        paint.setColor(col("#FFC7DE", 230));
                        cv.drawOval(new RectF(x - u * 0.045f, y - u * 0.025f, x + u * 0.045f, y + u * 0.025f), paint);
                        cv.restore();
                    }
                    sparkle(cv, w * 0.30f, h * 0.62f, u * 0.04f, white);
                    cloud(cv, -w * 0.05f, h * 0.86f, w * 0.75f, col("#D98CB3", 170));
                    break;
                case 7: {
                    String[] arc = {"#FFB4D6", "#FFD98A", "#9AD1C8", "#7DD3FC"};
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(u * 0.055f);
                    for (int i = 0; i < arc.length; i++) {
                        paint.setColor(col(arc[i], 235));
                        float r = u * (0.42f - i * 0.06f);
                        cv.drawArc(new RectF(w * 0.5f - r, h * 0.62f - r, w * 0.5f + r, h * 0.62f + r), 180, 180, false, paint);
                    }
                    paint.setStyle(Paint.Style.FILL);
                    cloud(cv, -w * 0.08f, h * 0.56f, w * 0.55f, white);
                    cloud(cv, w * 0.58f, h * 0.56f, w * 0.55f, white);
                    sparkle(cv, w * 0.50f, h * 0.14f, u * 0.04f, white);
                    break;
                }
                case 8:
                    dots(cv, w, h, col("#FFF3C4", 255));
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    paint.setStrokeWidth(Math.max(3f, u * 0.016f));
                    paint.setColor(col("#FFD98A", 230));
                    cv.drawLine(w * 0.18f, h * 0.34f, w * 0.42f, h * 0.14f, paint);
                    cv.drawLine(w * 0.52f, h * 0.58f, w * 0.78f, h * 0.36f, paint);
                    cv.drawLine(w * 0.24f, h * 0.78f, w * 0.46f, h * 0.60f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    sparkle(cv, w * 0.44f, h * 0.13f, u * 0.05f, white);
                    sparkle(cv, w * 0.80f, h * 0.35f, u * 0.045f, white);
                    sparkle(cv, w * 0.48f, h * 0.59f, u * 0.04f, col("#FFD98A", 255));
                    break;
                default:
                    cloud(cv, -w * 0.08f, h * 0.66f, w * 0.85f, col("#FFD6E8", 230));
                    cloud(cv, w * 0.42f, h * 0.82f, w * 0.72f, white);
                    heart(cv, w * 0.72f, h * 0.24f, u * 0.07f, white);
                    heart(cv, w * 0.26f, h * 0.40f, u * 0.05f, col("#FFD98A", 255));
                    sparkle(cv, w * 0.50f, h * 0.16f, u * 0.045f, white);
                    dots(cv, w, h, Color.argb(130, 255, 255, 255));
                    break;
            }
            if (thumb) {
                cv.restore();
                if (selected) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(dp(3));
                    paint.setColor(col("#FFD98A", 255));
                    float inset = dp(2);
                    cv.drawRoundRect(new RectF(inset, inset, w - inset, h - inset), dp(14), dp(14), paint);
                }
            }
        }
    }
}
