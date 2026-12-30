package id.faygo.dreamify;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewAnimationUtils;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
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
        return new AlertDialog.Builder(this, lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify);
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

    static final String[] SLEEP_OPTS = {"Sangat buruk", "Meh", "Normal", "Hebat", "Super duper"};
    static final String[] CLARITY_OPTS = {"Aku tidak bermimpi", "Berkabut", "Normal", "Jelas", "Super jelas"};
    static final String[] MOOD_OPTS = {"Sangat negatif", "Negatif", "Normal", "Menyenangkan", "Wah Wah"};
    static final String[] EMOTIONS = {"Tenang", "Senang", "Cemas", "Sedih", "Takut", "Bingung", "Marah", "Netral"};
    static final int REQ_BACKUP = 41, REQ_RESTORE = 42, REQ_EXPORT = 43, REQ_BACKUP_ENC = 44, REQ_BG = 45;
    static final long BG_MAX_SOURCE = 25L * 1024 * 1024;
    static final long BG_MAX_STORED = 5L * 1024 * 1024;
    static final int BG_MAX_EDGE = 1600;
    boolean bgBusy = false;
    String edBackground = "";
    String edPeople = "", edPlace = "", edSymbols = "";
    ImageView bgImageView; View bgOverlayView; LinearLayout screenWrap;
    String bgCacheName = null; Bitmap bgCacheBitmap = null;
    Button bgPickBtn, bgRemoveBtn; TextView bgMissingNote;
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
    Calendar calCursor = Calendar.getInstance();
    AlertDialog activeDialog;
    boolean externalActive = false;
    String storageNote = "";
    long lastDraftSync = 0;
    long dataSeq = 0;
    long readSeq = -1;
    JSONObject readDraft = null;
    boolean clickGuard() {
        long now = System.currentTimeMillis();
        if (now - lastGuardClick < 450) return true;
        lastGuardClick = now; return false;
    }
    AlertDialog track(AlertDialog d) {
        activeDialog = d;
        return d;
    }

    // editor state
    String editingId = null;
    String edEmotion = "";
    String edSleep = "", edClarity = "", edMood = "";
    boolean edBad, edRepeat, edLucid, edLucidSet;
    boolean savingEditor = false;
    int wizardStep = -1;
    long lastGuardClick = 0;
    int editorSession = 0;
    String currentDetailId = null;
    boolean resumeEditor = false;
    String keepTitle = "", keepStory = "";
    boolean editorFromDraft = false;
    long edDate = System.currentTimeMillis();
    boolean edTimeSet = false;
    String edZoneId = "";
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
        loadDreams();
        cleanupBackgroundOrphans();
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);
        if (hasPin()) showLock(); else { unlocked = true; showList(); }
    }

    @Override protected void onPause() { super.onPause(); pausedAt = System.currentTimeMillis(); lastDraftSync = 0; saveDraftIfEditing(); }
    @Override protected void onResume() {
        super.onResume();
        if (hasPin() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 60000) showLock();
    }
    @Override public void onBackPressed() {
        if ("list".equals(screen)) super.onBackPressed();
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
        d.put("date", prefs.getLong("draft_date", 0));
        d.put("timeSet", prefs.getBoolean("draft_time_set", false));
        d.put("zoneId", prefs.getString("draft_zone_id", ""));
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
            strictLong(d, "date", 0); strictLong(d, "updatedAt", 0);
            strictBool(d, "timeSet"); strictStr(d, "zoneId", 64);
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
            .putLong("draft_date", d.optLong("date"))
            .putBoolean("draft_time_set", d.optBoolean("timeSet"))
            .putString("draft_zone_id", safeZoneId(d.optString("zoneId")))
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
            d.put("dreamTimeSet", strictBool(src, "dreamTimeSet"));
            d.put("dreamZoneId", safeZoneId(strictStr(src, "dreamZoneId", 64)));
            long ua = strictLong(src, "updatedAt", dd);
            if (ua < 0 || ua > now) ua = Math.min(dd, now);
            d.put("updatedAt", ua);
            long ca = strictLong(src, "createdAt", now);
            if (ca <= 0 || ca > now) ca = dd;
            d.put("createdAt", ca);
            d.put("background", sanitizeBackground(src.opt("background")));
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
                int c = Long.compare(y.optLong("dreamDate"), x.optLong("dreamDate"));
                if (c != 0) return c;
                c = Long.compare(y.optLong("createdAt"), x.optLong("createdAt"));
                if (c != 0) return c;
                c = Long.compare(y.optLong("updatedAt"), x.optLong("updatedAt"));
                if (c != 0) return c;
                return x.optString("id").compareTo(y.optString("id"));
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
    String dayKey(long ms) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(ms));
    }
    String safeZoneId(String id) {
        if (id == null || id.trim().isEmpty() || id.length() > 64) return "";
        String z = id.trim();
        for (String known : java.util.TimeZone.getAvailableIDs()) if (known.equals(z)) return z;
        return "";
    }
    java.util.TimeZone zoneOf(String id) {
        String z = safeZoneId(id);
        return z.isEmpty() ? java.util.TimeZone.getDefault() : java.util.TimeZone.getTimeZone(z);
    }
    String fmtDateZone(long ms, String zoneId) {
        SimpleDateFormat f = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID"));
        f.setTimeZone(zoneOf(zoneId)); return f.format(new Date(ms));
    }
    String fmtShortZone(long ms, String zoneId) {
        SimpleDateFormat f = new SimpleDateFormat("d MMM yyyy", new Locale("id", "ID"));
        f.setTimeZone(zoneOf(zoneId)); return f.format(new Date(ms));
    }
    String fmtTimeZone(long ms, String zoneId) {
        SimpleDateFormat f = new SimpleDateFormat("HH.mm", Locale.US);
        f.setTimeZone(zoneOf(zoneId)); return f.format(new Date(ms));
    }
    String dreamDayKey(JSONObject d) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        if (d.optBoolean("dreamTimeSet")) f.setTimeZone(zoneOf(d.optString("dreamZoneId")));
        return f.format(new Date(d.optLong("dreamDate")));
    }
    Calendar dreamCalendar(JSONObject d) {
        Calendar c = d.optBoolean("dreamTimeSet")
                ? Calendar.getInstance(zoneOf(d.optString("dreamZoneId"))) : Calendar.getInstance();
        c.setTimeInMillis(d.optLong("dreamDate")); return c;
    }
    String dreamDateText(JSONObject d, boolean full) {
        long ms = d.optLong("dreamDate");
        if (!d.optBoolean("dreamTimeSet")) return full ? fmtDate(ms) : fmtShort(ms);
        String z = d.optString("dreamZoneId");
        return full ? fmtDateZone(ms, z) + " pukul " + fmtTimeZone(ms, z)
                : fmtShortZone(ms, z) + " \u2022 " + fmtTimeZone(ms, z);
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
        screen = name;
        root.removeAllViews();
        FrameLayout frame = new FrameLayout(this);
        bgImageView = new ImageView(this);
        bgImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImageView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bgImageView.setVisibility(View.GONE);
        frame.addView(bgImageView, new FrameLayout.LayoutParams(-1, -1));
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
    }
    boolean applyBackgroundLayer(String name) {
        boolean shown = false;
        if (validBackgroundName(name) && bgImageView != null) {
            Bitmap bmp = loadBackgroundBitmap(name);
            if (bmp != null) { bgImageView.setImageBitmap(bmp); shown = true; }
        }
        if (bgImageView != null) bgImageView.setVisibility(shown ? View.VISIBLE : View.GONE);
        if (bgOverlayView != null) bgOverlayView.setVisibility(shown ? View.VISIBLE : View.GONE);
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
                    track(dlg()
                        .setTitle("Hapus draf?")
                        .setMessage("Draf yang belum selesai akan dihapus. Mimpi yang sudah tersimpan tidak ikut terhapus.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus draf", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int w) { String bg = prefs.getString("draft_background", ""); clearDraft(); deleteBackgroundIfUnreferenced(bg); toast("Draf dihapus"); showList(); }
                        }).show());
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
        fillList(listBox);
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
    void fillList(LinearLayout box) {
        box.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        if (filterDate != null) {
            TextView f = tv("Menampilkan mimpi tanggal " + filterDate + "  (ketuk tab Awal untuk semua)", 13, MINT, false);
            box.addView(f, lpM(-1, -2, 0, 4, 0, 8));
        }
        for (final JSONObject d : dreams) {
            if (filterDate != null && !filterDate.equals(dreamDayKey(d))) continue;
            if (filterBad && !d.optBoolean("bad")) continue;
            if (filterRepeat && !d.optBoolean("repeat")) continue;
            if (filterLucid && !d.optBoolean("lucid")) continue;
            String timeHay = d.optBoolean("dreamTimeSet")
                    ? fmtTimeZone(d.optLong("dreamDate"), d.optString("dreamZoneId")) + " " + fmtTimeZone(d.optLong("dreamDate"), d.optString("dreamZoneId")).replace('.', ':') : "";
            String hay = (d.optString("title") + " " + d.optString("story") + " " + timeHay + " " + d.optString("people")
                    + " " + d.optString("place") + " " + d.optString("symbols") + " " + d.optString("emotion") + " " + d.optString("sleepQuality") + " " + d.optString("clarity") + " " + d.optString("mood"))
                    .toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !hay.contains(q)) continue;
            shown++;
            LinearLayout card = col();
            card.setBackground(round(CARD, 18, LINE));
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            String title = d.optString("title").trim();
            card.addView(tv(title.isEmpty() ? "Mimpi tanpa judul" : title, 17, TEXT, true));
            card.addView(tv(dreamDateText(d, false), 12, MUTED, false));
            String story = d.optString("story").trim().replace("\n", " ");
            if (story.length() > 110) story = story.substring(0, 110) + "...";
            TextView st = tv(story, 14, TEXT2, false);
            card.addView(st, lpM(-1, -2, 0, 6, 0, 0));
            String chips = chipLine(d);
            if (!chips.isEmpty()) card.addView(tv(chips, 12, ACCENT, false), lpM(-1, -2, 0, 8, 0, 0));
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showDetail(d.optString("id")); }
            });
            box.addView(card, lpM(-1, -2, 0, 0, 0, 12));
        }
        if (shown == 0) {
            LinearLayout empty = col(); empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(36), 0, dp(12));
            ImageView cloud = icon(R.drawable.ic_cloud, 64); cloud.setAlpha(0.7f);
            empty.addView(cloud);
            TextView t = tv(q.isEmpty() && filterDate == null && !filterBad && !filterRepeat && !filterLucid
                    ? "Belum ada mimpi tersimpan.\nBegitu bangun, ketuk tombol + di tengah bawah dan tulis apa pun yang masih kamu ingat."
                    : "Tidak ada mimpi yang cocok.", 15, TEXT2, false);
            t.setGravity(Gravity.CENTER);
            empty.addView(t, lpM(-1, -2, 12, 14, 12, 0));
            box.addView(empty);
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
        LinearLayout page = shell("Detail mimpi", dreamDateText(d, true));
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
        if (!d.optBoolean("dreamTimeSet")) addMeta(page, "Jam bangun", "Jam belum dicatat");
        addMeta(page, "Kualitas tidur", d.optString("sleepQuality"));
        addMeta(page, "Kejernihan mimpi", d.optString("clarity"));
        addMeta(page, "Suasana mimpi", d.optString("mood"));
        addMeta(page, "Orang yang muncul", d.optString("people"));
        addMeta(page, "Tempat", d.optString("place"));
        addMeta(page, "Simbol / benda", d.optString("symbols"));
        page.addView(backgroundSection(id));
        LinearLayout actions = row();
        Button edit = btn("Ubah", BTN, ON_BTN);
        edit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor(id); } });
        Button del = btn("Hapus", CARD2, CORAL);
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                track(dlg()
                    .setTitle("Hapus mimpi ini?")
                    .setMessage("Mimpi yang dihapus tidak bisa dikembalikan, kecuali kamu punya file cadangan.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface di, int w) {
                            String bgName = d.optString("background");
                            dreams.remove(d);
                            if (saveDreams()) {
                                if (id.equals(prefs.getString("draft_id", ""))) clearDraft();
                                deleteBackgroundIfUnreferenced(bgName); toast("Mimpi dihapus"); showList();
                            }
                            else { dreams.add(d); sortDreams(); }
                        }
                    }).show());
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
        if (d != null) {
            edTimeSet = d.optBoolean("dreamTimeSet");
            edZoneId = safeZoneId(d.optString("dreamZoneId"));
        } else if (fromDraft) {
            edTimeSet = prefs.getBoolean("draft_time_set", false);
            edZoneId = safeZoneId(prefs.getString("draft_zone_id", ""));
        } else {
            // Catatan baru: jam bangun awal adalah jam sekarang, dibulatkan ke menit.
            edTimeSet = true;
            edZoneId = java.util.TimeZone.getDefault().getID();
            edDate = (edDate / 60000L) * 60000L;
        }
        edPeople = d != null ? d.optString("people") : (fromDraft ? prefs.getString("draft_people", "") : "");
        edPlace = d != null ? d.optString("place") : (fromDraft ? prefs.getString("draft_place", "") : "");
        edSymbols = d != null ? d.optString("symbols") : (fromDraft ? prefs.getString("draft_symbols", "") : "");
        edBackground = d != null ? sanitizeBackground(d.opt("background"))
                : (fromDraft ? sanitizeBackground(prefs.getString("draft_background", "")) : "");
        }
        inPeople = null; inPlace = null; inSymbols = null; emotionRow = null; tagRow = null;

        LinearLayout page = col();
        page.setBackgroundColor(Color.TRANSPARENT);
        page.setPadding(dp(20), dp(8), dp(20), dp(16));
        page.addView(tv("Tanggal mimpi", 13, MUTED, true), lpM(-1, -2, 0, 10, 0, 6));
        edDateLabel = tv(edTimeSet ? fmtDateZone(edDate, edZoneId) : fmtDate(edDate), 16, ACCENT, true);
        edDateLabel.setBackground(round(CARD2, 14, LINE));
        edDateLabel.setPadding(dp(14), dp(14), dp(14), dp(14));
        edDateLabel.setMinHeight(dp(52));
        edDateLabel.setClickable(true); edDateLabel.setFocusable(true);
        edDateLabel.setContentDescription("Tanggal mimpi " + edDateLabel.getText() + ", ketuk untuk mengubah");
        edDateLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = Calendar.getInstance(zoneOf(edZoneId)); c.setTimeInMillis(edDate);
                DatePickerDialog dlg = new DatePickerDialog(MainActivity.this,
                        lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify,
                        new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(android.widget.DatePicker p, int y, int m, int day) {
                        if (lockedOut()) { showLock(); return; }
                        Calendar old = Calendar.getInstance(zoneOf(edZoneId)); old.setTimeInMillis(edDate);
                        Calendar n = Calendar.getInstance(zoneOf(edZoneId));
                        int hh = edTimeSet ? old.get(Calendar.HOUR_OF_DAY) : 6;
                        int mm = edTimeSet ? old.get(Calendar.MINUTE) : 0;
                        n.set(y, m, day, hh, mm, 0); n.set(Calendar.MILLISECOND, 0);
                        if (edTimeSet && n.getTimeInMillis() > System.currentTimeMillis()) {
                            toast("Tanggal dan jam bangun tidak boleh di masa depan. Ubah jamnya dulu atau pilih tanggal lain.");
                            return;
                        }
                        edDate = edTimeSet ? n.getTimeInMillis() : Math.min(n.getTimeInMillis(), System.currentTimeMillis());
                        edDateLabel.setText(edTimeSet ? fmtDateZone(edDate, edZoneId) : fmtDate(edDate));
                        edDateLabel.setContentDescription("Tanggal mimpi " + edDateLabel.getText() + ", ketuk untuk mengubah");
                        saveDraftIfEditing();
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
                dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
                track(dlg); dlg.show();
            }
        });
        page.addView(edDateLabel);
        page.addView(tv("Jam bangun", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        edTimeLabel = tv(edTimeSet ? fmtTimeZone(edDate, edZoneId) : "Jam belum dicatat", 16, ACCENT, true);
        edTimeLabel.setBackground(round(CARD2, 14, LINE));
        edTimeLabel.setPadding(dp(14), dp(14), dp(14), dp(14));
        edTimeLabel.setMinHeight(dp(52));
        edTimeLabel.setClickable(true); edTimeLabel.setFocusable(true);
        edTimeLabel.setContentDescription(edTimeSet
                ? "Jam bangun " + edTimeLabel.getText() + ", ketuk untuk mengubah"
                : "Jam bangun belum dicatat, ketuk untuk mengisi");
        edTimeLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = Calendar.getInstance(zoneOf(edZoneId));
                c.setTimeInMillis(edTimeSet ? edDate : System.currentTimeMillis());
                TimePickerDialog dlg = new TimePickerDialog(MainActivity.this,
                        lightTheme ? R.style.Theme_Dreamify_Light : R.style.Theme_Dreamify,
                        new TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(android.widget.TimePicker p, int hh, int mm) {
                        if (lockedOut()) { showLock(); return; }
                        Calendar n = Calendar.getInstance(zoneOf(edZoneId));
                        n.setTimeInMillis(edDate);
                        n.set(Calendar.HOUR_OF_DAY, hh); n.set(Calendar.MINUTE, mm);
                        n.set(Calendar.SECOND, 0); n.set(Calendar.MILLISECOND, 0);
                        if (n.getTimeInMillis() > System.currentTimeMillis()) {
                            toast("Jam bangun tidak boleh di masa depan untuk tanggal ini.");
                            return;
                        }
                        edDate = n.getTimeInMillis();
                        edTimeSet = true;
                        if (edZoneId.isEmpty()) edZoneId = java.util.TimeZone.getDefault().getID();
                        edTimeLabel.setText(fmtTimeZone(edDate, edZoneId));
                        edTimeLabel.setContentDescription("Jam bangun " + edTimeLabel.getText() + ", ketuk untuk mengubah");
                        edDateLabel.setText(fmtDateZone(edDate, edZoneId));
                        saveDraftIfEditing();
                    }
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true);
                track(dlg); dlg.show();
            }
        });
        LinearLayout timeRow = row();
        timeRow.addView(edTimeLabel, lp(0, -2));
        ((LinearLayout.LayoutParams) edTimeLabel.getLayoutParams()).weight = 1;
        Button clearTime = btn("Hapus jam", CARD2, CORAL);
        clearTime.setContentDescription("Hapus jam bangun, kembali ke tanggal saja");
        clearTime.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                edTimeSet = false;
                edTimeLabel.setText("Jam belum dicatat");
                edTimeLabel.setContentDescription("Jam bangun belum dicatat, ketuk untuk mengisi");
                saveDraftIfEditing();
            }
        });
        timeRow.addView(clearTime, lpM(-2, -2, 8, 0, 0, 0));
        page.addView(timeRow);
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
    Button chip(String label, boolean selected) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(selected ? ON_MOON : TEXT2);
        b.setBackground(round(selected ? MOON : CARD2, 999, selected ? 0 : LINE));
        b.setSelected(selected);
        b.setContentDescription(label + (selected ? ", terpilih" : ""));
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.setMinHeight(dp(48));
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
            .putLong("draft_date", edDate)
            .putBoolean("draft_time_set", edTimeSet)
            .putString("draft_zone_id", edZoneId)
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
            .remove("draft_bad").remove("draft_repeat").remove("draft_lucid").remove("draft_lucid_set").remove("draft_background").remove("draft_date").remove("draft_time_set").remove("draft_zone_id")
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
            inPeople = input("Contoh: Ibu, Glenn", false);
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
            if (edTimeSet && edDate > now) {
                savingEditor = false;
                toast("Tanggal dan jam bangun tidak boleh di masa depan.");
                return;
            }
            if (!edTimeSet) edDate = Math.min(edDate, now);
            d.put("dreamDate", edDate);
            d.put("dreamTimeSet", edTimeSet);
            d.put("dreamZoneId", edTimeSet ? safeZoneId(edZoneId) : "");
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
            String k = dreamDayKey(d);
            counts.put(k, counts.containsKey(k) ? counts.get(k) + 1 : 1);
        }
        LinearLayout head = row();
        Button prev = btn("", CARD2, TEXT); prev.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_back, 0, 0, 0); prev.setContentDescription("Bulan sebelumnya");
        if (prev.getCompoundDrawables()[0] != null) prev.getCompoundDrawables()[0].mutate().setColorFilter(TEXT, android.graphics.PorterDuff.Mode.SRC_IN);
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { calCursor.add(Calendar.MONTH, -1); showCalendar(); } });
        Button next = btn("", CARD2, TEXT); next.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_chevron, 0); next.setContentDescription("Bulan berikutnya");
        if (next.getCompoundDrawables()[2] != null) next.getCompoundDrawables()[2].mutate().setColorFilter(TEXT, android.graphics.PorterDuff.Mode.SRC_IN);
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { calCursor.add(Calendar.MONTH, 1); showCalendar(); } });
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
            Calendar c = dreamCalendar(d);
            if (c.get(Calendar.YEAR) == now.get(Calendar.YEAR) && c.get(Calendar.MONTH) == now.get(Calendar.MONTH)) thisMonth++;
            days.add(dreamDayKey(d));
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
                Calendar c = dreamCalendar(d);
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
                "Dilindungi kata sandi pilihanmu, paling aman untuk disimpan di luar HP. Draf dan background gambar tidak ikut.",
                "Disarankan", MOON_TEXT,
                new View.OnClickListener() { public void onClick(View v) { backupPasswordDialog(); } });
        settingDivider(data);
        settingRow(data, R.drawable.ic_backup, "Cadangan JSON",
                "Tanpa enkripsi, mudah dipulihkan di HP ini atau HP lain. Draf dan background gambar tidak ikut.",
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
                        track(dlg()
                            .setTitle("Apa yang Baru - versi " + appVersion())
                            .setMessage("Editor kini tanggal, jam bangun, judul, dan cerita. Catatan lama tanpa jam tampil Jam belum dicatat, jam 06.00 lama tidak dikarang jadi jam pasti. Perasaan, tanda, orang, tempat, dan simbol pindah ke halaman Berikutnya dengan ikon mimpi. Catatan bisa diberi background gambar pilihanmu. Screenshot tidak lagi dilarang dan jendela aplikasi tampil normal. Ada mode gelap dan terang dengan animasi.")
                            .setPositiveButton("Mengerti", null).show());
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_help, "FAQ",
                "Jawaban soal data lokal, PIN, dan cadangan.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        track(dlg()
                            .setTitle("FAQ")
                            .setMessage("Di mana mimpi saya tersimpan? Di HP ini, di file data utama. Dreamify tanpa akun, tanpa cloud, dan tanpa internet.\n\nBagaimana cara backup? Buat Cadangan terenkripsi atau Cadangan JSON, simpan filenya di luar folder aplikasi, misalnya Download.\n\nBagaimana cara restore? Pilih Pulihkan cadangan lalu pilih file cadangan. Gabungkan menambah dan memperbarui yang sama, Timpa mengganti semua termasuk draf.\n\nLupa PIN? PIN tidak bisa direset tanpa akun. Hapus data lalu pulihkan dari cadangan terpisah di luar folder aplikasi, karena file data utama ikut terhapus.\n\nLupa kata sandi cadangan terenkripsi? File itu tidak bisa dibuka lagi.\n\nEkspor TXT bisa dipulihkan? Tidak, TXT hanya untuk dibaca.\n\nUninstall? File data utama ikut terhapus, buat cadangan terpisah dulu.\n\nBackground gambar ikut cadangan? Tidak. Gambar disimpan di folder backgrounds HP ini. Restore di HP lain mengembalikan catatan, background perlu dipilih lagi, atau salin folder backgrounds manual lewat file manager.")
                            .setPositiveButton("Mengerti", null).show());
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_book, "Cara backup dan restore",
                "Salin file data utama, atau buat cadangan, lalu pulihkan dari file itu.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        track(dlg()
                            .setTitle("Cara backup dan restore")
                            .setMessage("Semua mimpi dan draf ada di satu file:\n" + mainPathText()
                                + "\n\nBackup lewat HP: buka file manager, salin file dreamify.json itu ke folder lain, misalnya Download.\n\nRestore: di Pengaturan pilih Pulihkan cadangan, lalu pilih file salinan tadi. File data utama juga bisa langsung dipilih.\n\nUntuk keamanan lebih, buat Cadangan terenkripsi dan simpan kata sandinya baik-baik.")
                            .setPositiveButton("Mengerti", null).show());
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
                        track(dlg()
                            .setTitle("Hapus semua mimpi?")
                            .setMessage(dreams.size() + " mimpi dan draf akan dihapus dari file data utama. Sebelum dihapus, snapshot disimpan sebagai dreamify-sebelum-hapus-semua.json di folder data aplikasi dan bisa dipulihkan lewat Pulihkan cadangan. Snapshot itu tidak terenkripsi, sama seperti file data utama. Gambar background juga ikut terhapus; snapshot hanya menyimpan teks catatan.")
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
                            }).show());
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
            sb.append(dreamDateText(d, true)).append("\n");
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
        if (req == REQ_BG) {
            if (result == RESULT_OK && data != null && data.getData() != null && !lockedOut()
                    && !(hasPin() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 60000)) {
                handleBackgroundResult(data.getData());
            } else {
                if (hasPin() && pausedAt > 0 && System.currentTimeMillis() - pausedAt > 60000) { toast("Dreamify terkunci, buka PIN dulu lalu ulangi"); showLock(); }
                prefs.edit().remove("bg_pick_editor").remove("bg_pick_target").commit();
            }
            return;
        }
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
        track(dlg()
            .setTitle("Pulihkan cadangan?")
            .setMessage("File berisi " + incoming.size() + " mimpi. Data sekarang " + dreams.size()
                    + " mimpi, " + dup + " di antaranya sudah ada.\n\nGabungkan: mimpi baru ditambah, yang sama memakai versi terakhir diubah.\nTimpa: semua data sekarang diganti isi file."
                    + (incomingBg > 0 ? "\n\n" + incomingBg + " catatan menyebut background gambar. File cadangan tidak membawa gambarnya; background hanya tampil bila file gambarnya ada di folder backgrounds HP ini, selain itu perlu dipilih lagi." : ""))
            .setNegativeButton("Batal", null)
            .setNeutralButton("Timpa", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    if (!snapshotBeforeRestore()) { toast("Snapshot gagal, restore dibatalkan"); return; }
                    List<JSONObject> old = new ArrayList<>(dreams);
                    dreams.clear(); dreams.addAll(incoming); sortDreams();
                    if (saveDreams()) { if (incomingDraft != null) { forceApplyDraft(incomingDraft); saveDreamsQuiet(); } else clearDraft(); filterDate = null; query = ""; toast("Data ditimpa dari cadangan"); showList(); }
                    else { dreams.clear(); dreams.addAll(old); sortDreams(); }
                }
            })
            .setPositiveButton("Gabungkan", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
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
                                if ((inBg == null || !inBg.exists()) && oldBg != null && oldBg.exists())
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
            }).show());
    }


    // ---------- background catatan ----------
    boolean validBackgroundName(String name) {
        return name != null && name.matches("bg-[0-9a-fA-F-]{36}\\.jpg");
    }
    String sanitizeBackground(Object v) {
        return (v instanceof String && validBackgroundName((String) v)) ? (String) v : "";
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
    void launchBackgroundPicker(String dreamId) {
        if (lockedOut()) { showLock(); return; }
        if (bgBusy) { toast("Gambar sebelumnya masih diproses, tunggu sebentar"); return; }
        if (dreamId == null) saveDraftIfEditing();
        prefs.edit().putBoolean("bg_pick_editor", dreamId == null)
                .putInt("bg_pick_session", editorSession)
                .putString("bg_pick_target", dreamId == null ? "" : dreamId).commit();
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try { startActivityForResult(i, REQ_BG); }
        catch (Exception e) {
            prefs.edit().remove("bg_pick_editor").remove("bg_pick_target").commit();
            toast("Pemilih gambar tidak tersedia di HP ini");
        }
    }
    void handleBackgroundResult(final Uri uri) {
        final boolean forEditor = prefs.getBoolean("bg_pick_editor", true);
        final String targetId = prefs.getString("bg_pick_target", "");
        final int pickSession = prefs.getInt("bg_pick_session", -1);
        prefs.edit().remove("bg_pick_editor").remove("bg_pick_target").commit();
        if (bgBusy) return;
        bgBusy = true;
        refreshBackgroundSection();
        toast("Memproses gambar...");
        new Thread(new Runnable() {
            public void run() {
                String name = null, error = null;
                try { name = importBackground(uri); }
                catch (OutOfMemoryError e) { error = "Gambar terlalu besar untuk diproses di HP ini"; }
                catch (Exception e) { error = e.getMessage(); }
                final String fName = name, fError = error;
                runOnUiThread(new Runnable() {
                    public void run() {
                        bgBusy = false;
                        if (isFinishing() || isDestroyed() || lockedOut()) {
                            if (fName != null) { String keep = edBackground; edBackground = ""; deleteBackgroundIfUnreferenced(fName); edBackground = keep; }
                            if (lockedOut()) toast("Background dibatalkan karena Dreamify terkunci");
                            return;
                        }
                        if (fName == null) {
                            toast(fError == null ? "Gambar tidak bisa dipakai" : fError);
                            refreshBackgroundSection();
                            return;
                        }
                        if (forEditor) {
                            if (!"editor".equals(screen) || pickSession != editorSession) {
                                String keep = edBackground; edBackground = ""; deleteBackgroundIfUnreferenced(fName); edBackground = keep;
                                toast("Background dibatalkan karena catatan sudah berganti");
                                refreshBackgroundSection(); return;
                            }
                            String prevBg = edBackground;
                            edBackground = fName;
                            if (!prevBg.equals(fName)) deleteBackgroundIfUnreferenced(prevBg);
                            if (canSaveDraft()) prefs.edit().putString("draft_background", fName).commit();
                            if ("editor".equals(screen)) applyBackgroundLayer(edBackground);
                            toast("Background dipilih, tersimpan saat mimpi disimpan");
                        } else {
                            JSONObject d = findDream(targetId);
                            if (d == null) {
                                deleteBackgroundIfUnreferenced(fName);
                                toast("Catatan sudah tidak ada, background dibatalkan");
                            } else {
                                String old = d.optString("background");
                                try {
                                    d.put("background", fName); d.put("updatedAt", System.currentTimeMillis());
                                    if (saveDreams()) {
                                        if (!old.equals(fName)) deleteBackgroundIfUnreferenced(old);
                                        if ("detail".equals(screen) && targetId.equals(currentDetailId)) applyBackgroundLayer(fName);
                                        toast("Background dipasang");
                                    } else {
                                        d.put("background", old);
                                        deleteBackgroundIfUnreferenced(fName);
                                    }
                                } catch (Exception e) {
                                    deleteBackgroundIfUnreferenced(fName);
                                    toast("Gagal memasang background");
                                }
                            }
                        }
                        refreshBackgroundSection();
                    }
                });
            }
        }).start();
    }
    String importBackground(Uri uri) throws Exception {
        File dir = backgroundsDir();
        if (dir == null) throw new Exception("Folder data aplikasi belum bisa ditulis, background belum bisa dipasang");
        if (dir.getUsableSpace() < 10L * 1024 * 1024) throw new Exception("Ruang penyimpanan hampir penuh");
        File src = new File(getCacheDir(), "tmp-" + UUID.randomUUID().toString() + ".src");
        File outTmp = null;
        Bitmap bmp = null;
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("Gambar tidak bisa dibuka");
            FileOutputStream fos = new FileOutputStream(src);
            byte[] chunk = new byte[8192]; int n; long total = 0;
            while ((n = in.read(chunk)) != -1) {
                total += n;
                if (total > BG_MAX_SOURCE) {
                    in.close(); fos.close();
                    throw new Exception("Gambar terlalu besar (maks 25 MB), pilih yang lebih kecil");
                }
                fos.write(chunk, 0, n);
            }
            in.close(); fos.getFD().sync(); fos.close();
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(src.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0
                    || bounds.outMimeType == null || !bounds.outMimeType.startsWith("image/"))
                throw new Exception("File itu bukan gambar yang didukung");
            if (bounds.outWidth > 20000 || bounds.outHeight > 20000
                    || (long) bounds.outWidth * bounds.outHeight > 100L * 1000 * 1000)
                throw new Exception("Resolusi gambar terlalu besar");
            int sample = 1;
            while (sample < 64 && (bounds.outWidth / (sample * 2) >= BG_MAX_EDGE
                    || bounds.outHeight / (sample * 2) >= BG_MAX_EDGE)) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            bmp = BitmapFactory.decodeFile(src.getAbsolutePath(), opts);
            if (bmp == null) throw new Exception("Format gambar tidak didukung di HP ini");
            try {
                int ori = new ExifInterface(src.getAbsolutePath())
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                Matrix m = new Matrix();
                switch (ori) {
                    case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.setScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_180: m.setRotate(180); break;
                    case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.setRotate(180); m.postScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_TRANSPOSE: m.setRotate(90); m.postScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_90: m.setRotate(90); break;
                    case ExifInterface.ORIENTATION_TRANSVERSE: m.setRotate(270); m.postScale(-1, 1); break;
                    case ExifInterface.ORIENTATION_ROTATE_270: m.setRotate(270); break;
                    default: m = null;
                }
                if (m != null) {
                    Bitmap rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                    if (rotated != bmp) { bmp.recycle(); bmp = rotated; }
                }
            } catch (Exception ignored) {}
            int longest = Math.max(bmp.getWidth(), bmp.getHeight());
            if (longest > BG_MAX_EDGE) {
                float scale = (float) BG_MAX_EDGE / longest;
                Bitmap scaled = Bitmap.createScaledBitmap(bmp,
                        Math.max(1, Math.round(bmp.getWidth() * scale)),
                        Math.max(1, Math.round(bmp.getHeight() * scale)), true);
                if (scaled != bmp) { bmp.recycle(); bmp = scaled; }
            }
            if (bmp.hasAlpha()) {
                Bitmap flat = Bitmap.createBitmap(bmp.getWidth(), bmp.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(flat);
                c.drawColor(BG);
                c.drawBitmap(bmp, 0, 0, null);
                bmp.recycle(); bmp = flat;
            }
            String name = "bg-" + UUID.randomUUID().toString() + ".jpg";
            outTmp = new File(dir, name + ".tmp");
            int[] qualities = {82, 68, 54};
            boolean ok = false;
            for (int q : qualities) {
                FileOutputStream out = new FileOutputStream(outTmp);
                boolean encoded = bmp.compress(Bitmap.CompressFormat.JPEG, q, out);
                out.getFD().sync(); out.close();
                if (encoded && outTmp.length() > 0 && outTmp.length() <= BG_MAX_STORED) { ok = true; break; }
            }
            if (!ok) throw new Exception("Gambar hasil proses masih terlalu besar");
            File dest = new File(dir, name);
            if (!outTmp.renameTo(dest)) throw new Exception("Gagal menyimpan gambar background");
            outTmp = null;
            return name;
        } finally {
            if (bmp != null) bmp.recycle();
            if (src.exists()) src.delete();
            if (outTmp != null && outTmp.exists()) outTmp.delete();
        }
    }
    LinearLayout backgroundSection(final String dreamId) {
        bgSectionDreamId = dreamId;
        LinearLayout box = col();
        box.addView(tv("Background catatan", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        LinearLayout actions = row();
        bgPickBtn = btn("Pilih background", CARD2, ACCENT);
        bgPickBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { launchBackgroundPicker(dreamId); }
        });
        bgRemoveBtn = btn("Hapus background", CARD2, CORAL);
        bgRemoveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { removeBackground(dreamId); }
        });
        actions.addView(bgPickBtn, lpM(0, -2, 0, 0, 6, 0));
        ((LinearLayout.LayoutParams) actions.getChildAt(0).getLayoutParams()).weight = 1;
        actions.addView(bgRemoveBtn, lpM(0, -2, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) actions.getChildAt(1).getLayoutParams()).weight = 1;
        box.addView(actions);
        bgMissingNote = tv("Background tidak ditemukan di HP ini. Gambar background tidak ikut file cadangan, jadi setelah restore di HP lain background perlu dipilih lagi.", 12, CORAL, false);
        box.addView(bgMissingNote, lpM(-1, -2, 0, 8, 0, 0));
        box.addView(tv("Gambar disimpan di folder aplikasi HP ini (Android/data/id.faygo.dreamify/files/backgrounds) dan tidak ikut cadangan JSON maupun cadangan terenkripsi.", 12, MUTED, false), lpM(-1, -2, 0, 8, 0, 0));
        refreshBackgroundSection();
        return box;
    }
    String currentSectionBackground() {
        if (bgSectionDreamId == null) return edBackground;
        JSONObject d = findDream(bgSectionDreamId);
        return d == null ? "" : d.optString("background");
    }
    void refreshBackgroundSection() {
        if (bgPickBtn == null || bgRemoveBtn == null || bgMissingNote == null) return;
        String name = currentSectionBackground();
        boolean has = validBackgroundName(name);
        bgPickBtn.setText(bgBusy ? "Memproses..." : (has ? "Ganti background" : "Pilih background"));
        bgPickBtn.setEnabled(!bgBusy);
        bgRemoveBtn.setVisibility(has ? View.VISIBLE : View.GONE);
        File f = has ? backgroundFile(name) : null;
        bgMissingNote.setVisibility(has && (f == null || !f.exists()) ? View.VISIBLE : View.GONE);
    }
    void removeBackground(final String dreamId) {
        if (dreamId == null) {
            edBackground = "";
            if (canSaveDraft()) prefs.edit().putString("draft_background", "").commit();
            applyBackgroundLayer("");
            refreshBackgroundSection();
            toast("Background akan dihapus saat mimpi disimpan");
            return;
        }
        final JSONObject d = findDream(dreamId);
        if (d == null) return;
        track(dlg()
            .setTitle("Hapus background?")
            .setMessage("Gambar background catatan ini dihapus dari HP ini. Catatan mimpinya tetap tersimpan.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus background", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    String old = d.optString("background");
                    try {
                        d.put("background", ""); d.put("updatedAt", System.currentTimeMillis());
                        if (saveDreams()) {
                            deleteBackgroundIfUnreferenced(old);
                            applyBackgroundLayer("");
                            refreshBackgroundSection();
                            toast("Background dihapus");
                        } else d.put("background", old);
                    } catch (Exception e) { toast("Gagal menghapus background"); }
                }
            }).show());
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
            .putLong("draft_date", d.optLong("date"))
            .putBoolean("draft_time_set", d.optBoolean("timeSet"))
            .putString("draft_zone_id", safeZoneId(d.optString("zoneId")))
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
                else if (validBackgroundName(n)) {
                    boolean used = n.equals(prefs.getString("draft_background", ""));
                    if (!used) for (JSONObject d : dreams) if (n.equals(d.optString("background"))) { used = true; break; }
                    if (!used) f.delete();
                }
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
        track(dlg()
            .setTitle("Cadangan terenkripsi")
            .setMessage("Kata sandi ini tidak disimpan. Lupa kata sandi berarti file cadangan tidak bisa dibuka lagi.")
            .setView(box).setNegativeButton("Batal", null)
            .setPositiveButton("Lanjut", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
                    String a = pw.getText().toString();
                    if (a.length() < 8) { toast("Kata sandi minimal 8 karakter"); return; }
                    if (!a.equals(pw2.getText().toString())) { toast("Ulangi kata sandi tidak sama"); return; }
                    pendingBackupPassword = a;
                    if (!startCreate("dreamify-cadangan-terenkripsi.json", "application/json", REQ_BACKUP_ENC))
                        pendingBackupPassword = null;
                }
            }).show());
    }
    void restorePasswordDialog(final JSONObject probe) {
        LinearLayout box = col(); box.setPadding(dp(20), dp(8), dp(20), 0);
        final EditText pw = input("Kata sandi cadangan", false);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(pw);
        track(dlg()
            .setTitle("Cadangan terenkripsi")
            .setMessage("Masukkan kata sandi file cadangan ini.")
            .setView(box).setNegativeButton("Batal", null)
            .setPositiveButton("Buka", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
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
            }).show());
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
        track(dlg()
            .setTitle(hasPin() ? "Ganti atau matikan PIN" : "Aktifkan PIN")
            .setMessage("PIN hanya mengunci aplikasi, bukan mengenkripsi file cadangan. Lupa PIN berarti data harus dihapus lalu dipulihkan dari cadangan.")
            .setView(box)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) {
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
            }).show());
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
}
