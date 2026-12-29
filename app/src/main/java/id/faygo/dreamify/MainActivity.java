package id.faygo.dreamify;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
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
import android.view.ViewOutlineProvider;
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
    static final int BG = Color.parseColor("#17142B");
    static final int BG2 = Color.parseColor("#100D20");
    static final int CARD = Color.parseColor("#241E42");
    static final int CARD2 = Color.parseColor("#2E2654");
    static final int LINE = Color.parseColor("#3D3470");
    static final int TEXT = Color.parseColor("#F2EFFF");
    static final int TEXT2 = Color.parseColor("#C9C2E8");
    static final int MUTED = Color.parseColor("#C2B9EA");
    static final int ACCENT = Color.parseColor("#CDBFFF");
    static final int BTN = Color.parseColor("#6D5BD0");
    static final int MOON = Color.parseColor("#FFD98A");
    static final int MINT = Color.parseColor("#9AD1C8");
    static final int CORAL = Color.parseColor("#FFB4A2");
    static final int FAB1 = Color.parseColor("#9D8CFF");
    static final int FAB2 = Color.parseColor("#7A4FD0");

    static final String[] SLEEP_OPTS = {"Sangat buruk", "Meh", "Normal", "Hebat", "Super duper"};
    static final String[] CLARITY_OPTS = {"Aku tidak bermimpi", "Berkabut", "Normal", "Jelas", "Super jelas"};
    static final String[] MOOD_OPTS = {"Sangat negatif", "Negatif", "Normal", "Menyenangkan", "Wah Wah"};
    static final String[] EMOTIONS = {"Tenang", "Senang", "Cemas", "Sedih", "Takut", "Bingung", "Marah", "Netral"};
    static final int REQ_BACKUP = 41, REQ_RESTORE = 42, REQ_EXPORT = 43, REQ_BACKUP_ENC = 44;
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
    AlertDialog track(AlertDialog d) {
        activeDialog = d;
        try { if (d.getWindow() != null) d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); } catch (Exception ignored) {}
        return d;
    }

    // editor state
    String editingId = null;
    String edEmotion = "";
    String edSleep = "", edClarity = "", edMood = "";
    boolean edBad, edRepeat, edLucid, edLucidSet;
    boolean savingEditor = false;
    boolean editorFromDraft = false;
    long edDate = System.currentTimeMillis();
    EditText inTitle, inStory, inPeople, inPlace, inSymbols;
    TextView edDateLabel;
    LinearLayout emotionRow, tagRow;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("dreamify", MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lpw = getWindow().getAttributes();
            lpw.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER;
            getWindow().setAttributes(lpw);
        }
        loadDreams();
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
            .putString("draft_emotion", d.optString("emotion"))
            .putString("draft_sleep", d.optString("sleepQuality"))
            .putString("draft_clarity", d.optString("clarity"))
            .putString("draft_mood", d.optString("mood"))
            .putBoolean("draft_bad", d.optBoolean("bad"))
            .putBoolean("draft_repeat", d.optBoolean("repeat"))
            .putBoolean("draft_lucid", d.optBoolean("lucid"))
            .putBoolean("draft_lucid_set", d.optBoolean("lucidSet"))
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
                    java.nio.file.Files.copy(target.toPath(), gen.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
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
            long ua = strictLong(src, "updatedAt", dd);
            if (ua < 0 || ua > now) ua = Math.min(dd, now);
            d.put("updatedAt", ua);
            long ca = strictLong(src, "createdAt", now);
            if (ca <= 0 || ca > now) ca = now;
            d.put("createdAt", ca);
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
            else if (intList != null && intSeq < extSeq) quarantine(internal, "dreams-konflik-");
            try { writeAtomic(internal, mainJson().getBytes(StandardCharsets.UTF_8)); } catch (Exception ignored) {}
        } else if (intList != null) {
            dreams.addAll(intList);
            dataSeq = Math.max(intSeq, prefs.getLong("data_seq", 0));
            if (intDraft != null) applyDraft(intDraft);
            if (ext != null && ext.exists() && extList == null) quarantine(ext, "dreamify-rusak-");
            else if (extList != null && extSeq < intSeq) quarantine(ext, "dreamify-konflik-");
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
                return Long.compare(y.optLong("dreamDate"), x.optLong("dreamDate"));
            }
        });
    }
    boolean saveDreams() {
        dataSeq++;
        prefs.edit().putLong("data_seq", dataSeq).commit();
        byte[] bytes;
        try { bytes = mainJson().getBytes(StandardCharsets.UTF_8); }
        catch (Exception e) { toast("Gagal menyimpan data"); return false; }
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

    LinearLayout shell(String title, String subtitle) {
        LinearLayout page = col();
        page.setBackgroundColor(BG);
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
        screen = name;
        root.removeAllViews();
        LinearLayout wrap = col();
        wrap.setBackgroundColor(BG);
        View body = scrollContent ? scroll(content) : content;
        wrap.addView(body, lp(-1, 0));
        ((LinearLayout.LayoutParams) body.getLayoutParams()).weight = 1;
        wrap.setClipChildren(false);
        if (nav) wrap.addView(bottomNav(), lp(-1, dp(96)));
        root.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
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
            fill.setColor(Color.parseColor("#171E3D")); fill.setStyle(Paint.Style.FILL);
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
        if (prefs.getString("draft_story", "").length() > 0 || prefs.getString("draft_title", "").length() > 0) {
            Button draft = btn("Lanjutkan draf yang belum selesai", CARD2, ACCENT);
            draft.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor("draft"); } });
            page.addView(draft, lpM(-1, -2, 0, 18, 0, 4));
            Button delDraft = btn("Hapus draf", CARD2, CORAL);
            delDraft.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    track(new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Hapus draf?")
                        .setMessage("Draf yang belum selesai akan dihapus. Mimpi yang sudah tersimpan tidak ikut terhapus.")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus draf", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int w) { clearDraft(); toast("Draf dihapus"); showList(); }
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
            TextView f = tv("Menampilkan mimpi tanggal " + filterDate + "  (ketuk tab Mimpi untuk semua)", 13, MINT, false);
            box.addView(f, lpM(-1, -2, 0, 4, 0, 8));
        }
        for (final JSONObject d : dreams) {
            if (filterDate != null && !filterDate.equals(dayKey(d.optLong("dreamDate")))) continue;
            if (filterBad && !d.optBoolean("bad")) continue;
            if (filterRepeat && !d.optBoolean("repeat")) continue;
            if (filterLucid && !d.optBoolean("lucid")) continue;
            String hay = (d.optString("title") + " " + d.optString("story") + " " + d.optString("people")
                    + " " + d.optString("place") + " " + d.optString("symbols") + " " + d.optString("emotion"))
                    .toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !hay.contains(q)) continue;
            shown++;
            LinearLayout card = col();
            card.setBackground(round(CARD, 18, LINE));
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            String title = d.optString("title").trim();
            card.addView(tv(title.isEmpty() ? "Mimpi tanpa judul" : title, 17, TEXT, true));
            card.addView(tv(fmtShort(d.optLong("dreamDate")), 12, MUTED, false));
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
        final JSONObject d = findDream(id);
        if (d == null) { showList(); return; }
        LinearLayout page = shell("Detail mimpi", fmtDate(d.optLong("dreamDate")));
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
        addMeta(page, "Kualitas tidur", d.optString("sleepQuality"));
        addMeta(page, "Kejernihan mimpi", d.optString("clarity"));
        addMeta(page, "Suasana mimpi", d.optString("mood"));
        addMeta(page, "Orang yang muncul", d.optString("people"));
        addMeta(page, "Tempat", d.optString("place"));
        addMeta(page, "Simbol / benda", d.optString("symbols"));
        LinearLayout actions = row();
        Button edit = btn("Ubah", BTN, TEXT);
        edit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEditor(id); } });
        Button del = btn("Hapus", CARD2, CORAL);
        del.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                track(new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Hapus mimpi ini?")
                    .setMessage("Mimpi yang dihapus tidak bisa dikembalikan, kecuali kamu punya file cadangan.")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus", new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface di, int w) {
                            dreams.remove(d);
                            if (saveDreams()) { toast("Mimpi dihapus"); showList(); }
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
        setScreen("detail", page, true);
    }
    void addMeta(LinearLayout page, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        page.addView(tv(label, 12, MUTED, true), lpM(-1, -2, 0, 14, 0, 2));
        page.addView(tv(value.trim(), 16, TEXT, false));
    }

    // ---------- editor ----------
    void openEditor(String id) {
        if (lockedOut()) { showLock(); return; }
        savingEditor = false;
        boolean fromDraft = "draft".equals(id);
        editingId = fromDraft ? (prefs.getString("draft_id", "").isEmpty() ? null : prefs.getString("draft_id", "")) : id;
        JSONObject d = editingId == null ? null : findDream(editingId);
        if (!fromDraft && editingId != null && editingId.equals(prefs.getString("draft_id", ""))
                && (prefs.getString("draft_story", "").length() > 0 || prefs.getString("draft_title", "").length() > 0)) fromDraft = true;
        if (fromDraft) d = null;
        editorFromDraft = fromDraft;
        boolean draftFull = prefs.getString("draft_story", "").length() > 0 || prefs.getString("draft_title", "").length() > 0;
        if (draftFull && !fromDraft && (editingId == null || !prefs.getString("draft_id", "").equals(editingId)))
            toast("Draf lama dipertahankan dan tidak ditimpa. Selesaikan atau hapus draf itu dari Beranda agar catatan ini ikut tersimpan otomatis.");
        edEmotion = d != null ? d.optString("emotion") : (fromDraft ? prefs.getString("draft_emotion", "") : "");
        edSleep = d != null ? d.optString("sleepQuality") : (fromDraft ? prefs.getString("draft_sleep", "") : "");
        edClarity = d != null ? d.optString("clarity") : (fromDraft ? prefs.getString("draft_clarity", "") : "");
        edMood = d != null ? d.optString("mood") : (fromDraft ? prefs.getString("draft_mood", "") : "");
        edBad = d != null ? d.optBoolean("bad") : (fromDraft && prefs.getBoolean("draft_bad", false));
        edRepeat = d != null ? d.optBoolean("repeat") : (fromDraft && prefs.getBoolean("draft_repeat", false));
        edLucid = d != null ? d.optBoolean("lucid") : (fromDraft && prefs.getBoolean("draft_lucid", false));
        edLucidSet = d != null ? (d.optBoolean("lucidSet") || edLucid) : (fromDraft && prefs.getBoolean("draft_lucid_set", false));
        edDate = d != null ? d.optLong("dreamDate", System.currentTimeMillis())
                : (fromDraft ? prefs.getLong("draft_date", System.currentTimeMillis()) : System.currentTimeMillis());

        LinearLayout page = col();
        page.setBackgroundColor(BG);
        page.setPadding(dp(20), dp(8), dp(20), dp(16));
        page.addView(tv(d == null ? "Catat mimpi" : "Ubah mimpi", 26, TEXT, true));
        page.addView(tv("Tulis dulu yang paling kamu ingat, sisanya menyusul", 13, MUTED, false), lpM(-1, -2, 0, 4, 0, 0));
        page.addView(tv("Cerita mimpi", 13, MUTED, true), lpM(-1, -2, 0, 18, 0, 6));
        inStory = input("Semalam aku bermimpi...", true);
        inStory.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        inStory.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100000)});
        inStory.setText(d != null ? d.optString("story") : (fromDraft ? prefs.getString("draft_story", "") : ""));
        page.addView(inStory);
        page.addView(tv("Judul (boleh kosong)", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        inTitle = input("Contoh: Terbang di atas sawah", false);
        inTitle.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        inTitle.setText(d != null ? d.optString("title") : (fromDraft ? prefs.getString("draft_title", "") : ""));
        page.addView(inTitle);

        page.addView(tv("Tanggal mimpi", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        edDateLabel = tv(fmtDate(edDate), 16, ACCENT, true);
        edDateLabel.setBackground(round(CARD2, 14, LINE));
        edDateLabel.setPadding(dp(14), dp(14), dp(14), dp(14));
        edDateLabel.setMinHeight(dp(52));
        edDateLabel.setClickable(true); edDateLabel.setFocusable(true);
        edDateLabel.setContentDescription("Tanggal mimpi, ketuk untuk mengubah");
        edDateLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Calendar c = Calendar.getInstance(); c.setTimeInMillis(edDate);
                DatePickerDialog dlg = new DatePickerDialog(MainActivity.this, new DatePickerDialog.OnDateSetListener() {
                    public void onDateSet(android.widget.DatePicker p, int y, int m, int day) {
                        if (lockedOut()) { showLock(); return; }
                        Calendar n = Calendar.getInstance(); n.set(y, m, day, 6, 0, 0);
                        edDate = n.getTimeInMillis();
                        edDateLabel.setText(fmtDate(edDate));
                        saveDraftIfEditing();
                    }
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
                dlg.getDatePicker().setMaxDate(System.currentTimeMillis());
                dlg.show();
            }
        });
        page.addView(edDateLabel);

        page.addView(tv("Perasaan saat bangun", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        emotionRow = row();
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(emotionRow);
        page.addView(hs);
        refreshEmotions();

        page.addView(tv("Tanda mimpi", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        tagRow = row();
        HorizontalScrollView ths = new HorizontalScrollView(this);
        ths.setHorizontalScrollBarEnabled(false);
        ths.addView(tagRow);
        page.addView(ths);
        refreshTags();

        page.addView(tv("Orang yang muncul", 13, MUTED, true), lpM(-1, -2, 0, 16, 0, 6));
        inPeople = input("Contoh: Ibu, Glenn", false);
        inPeople.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
        inPeople.setText(d != null ? d.optString("people") : (fromDraft ? prefs.getString("draft_people", "") : ""));
        page.addView(inPeople);
        page.addView(tv("Tempat", 13, MUTED, true), lpM(-1, -2, 0, 14, 0, 6));
        inPlace = input("Contoh: rumah lama, pantai", false);
        inPlace.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
        inPlace.setText(d != null ? d.optString("place") : (fromDraft ? prefs.getString("draft_place", "") : ""));
        page.addView(inPlace);
        page.addView(tv("Simbol / benda yang menonjol", 13, MUTED, true), lpM(-1, -2, 0, 14, 0, 6));
        inSymbols = input("Contoh: bulan, kunci, air", false);
        inSymbols.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
        inSymbols.setText(d != null ? d.optString("symbols") : (fromDraft ? prefs.getString("draft_symbols", "") : ""));
        page.addView(inSymbols);

        TextView auto = tv("Draf tersimpan otomatis saat kamu menulis.", 12, MUTED, false);
        page.addView(auto, lpM(-1, -2, 0, 12, 0, 0));
        Button save = btn("Simpan mimpi", MOON, BG);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { saveEditor(); } });
        page.addView(save, lpM(-1, -2, 0, 14, 0, 6));
        Button cancel = btn("Keluar (draf tersimpan)", CARD2, TEXT2);
        cancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showList(); }
        });
        page.addView(cancel, lpM(-1, -2, 0, 0, 0, 12));

        TextWatcher tw = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { saveDraftIfEditing(); }
            public void afterTextChanged(Editable s) {}
        };
        inStory.addTextChangedListener(tw); inTitle.addTextChangedListener(tw);
        inPeople.addTextChangedListener(tw); inPlace.addTextChangedListener(tw); inSymbols.addTextChangedListener(tw);
        LinearLayout top = row();
        top.setBackgroundColor(BG);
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
        for (int i = 0; i < 5; i++) {
            View dot = new View(this);
            dot.setBackground(round(i == 0 ? ACCENT : LINE, 999, 0));
            dots.addView(dot, lpM(dp(8), dp(8), 3, 0, 3, 0));
        }
        LinearLayout.LayoutParams dotsLp = lp(0, -2); dotsLp.weight = 1;
        top.addView(dots, dotsLp);
        Button next = btn("Berikutnya", MOON, BG);
        next.setTypeface(Typeface.DEFAULT_BOLD);
        next.setTextSize(16);
        next.setMinWidth(dp(112));
        next.setMinHeight(dp(52));
        next.setPadding(dp(20), dp(12), dp(20), dp(12));
        StateListDrawable nextBg = new StateListDrawable();
        nextBg.addState(new int[]{android.R.attr.state_pressed}, round(Color.parseColor("#E8BE6B"), 999, 0));
        nextBg.addState(new int[]{}, round(MOON, 999, 0));
        next.setBackground(nextBg);
        next.setElevation(dp(4));
        next.setContentDescription("Berikutnya");
        next.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (inStory.getText().toString().trim().isEmpty()) { inStory.setError("Tulis dulu cerita mimpinya, walau cuma sebaris"); inStory.requestFocus(); toast("Tulis dulu cerita mimpinya, walau cuma sebaris"); return; }
                saveDraftIfEditing(); showWizard(0);
            }
        });
        top.addView(next, lp(-2, -2));
        LinearLayout editorRoot = col();
        editorRoot.setBackgroundColor(BG);
        editorRoot.addView(top, lp(-1, -2));
        LinearLayout.LayoutParams fieldLp = lp(-1, 0); fieldLp.weight = 1;
        editorRoot.addView(scroll(page), fieldLp);
        setScreen("editor", editorRoot, false, false);
        inStory.requestFocus();
    }
    Button chip(String label, boolean selected) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(selected ? BG : TEXT2);
        b.setBackground(round(selected ? MOON : CARD2, 999, selected ? 0 : LINE));
        b.setSelected(selected);
        b.setContentDescription(label + (selected ? ", terpilih" : ""));
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        b.setMinHeight(dp(48));
        return b;
    }
    void refreshEmotions() {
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
        tagRow.removeAllViews();
        String[] labels = {"Mimpi buruk", "Berulang", "Sadar"};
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
    void saveDraftIfEditing() {
        if (!"editor".equals(screen) || inStory == null) return;
        boolean empty = inStory.getText().toString().trim().isEmpty() && inTitle.getText().toString().trim().isEmpty();
        boolean draftFull = prefs.getString("draft_story", "").length() > 0 || prefs.getString("draft_title", "").length() > 0;
        if (empty && draftFull) return;
        if (draftFull && !editorFromDraft
                && (editingId == null || !prefs.getString("draft_id", "").equals(editingId))) return;
        prefs.edit()
            .putString("draft_id", editingId == null ? "" : editingId)
            .putString("draft_title", inTitle.getText().toString())
            .putString("draft_story", inStory.getText().toString())
            .putString("draft_people", inPeople.getText().toString())
            .putString("draft_place", inPlace.getText().toString())
            .putString("draft_symbols", inSymbols.getText().toString())
            .putString("draft_emotion", edEmotion)
            .putString("draft_sleep", edSleep).putString("draft_clarity", edClarity).putString("draft_mood", edMood)
            .putBoolean("draft_bad", edBad).putBoolean("draft_repeat", edRepeat).putBoolean("draft_lucid", edLucid)
            .putBoolean("draft_lucid_set", edLucidSet)
            .putLong("draft_date", edDate)
            .putLong("draft_updated", System.currentTimeMillis())
            .commit();
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastDraftSync > 2000) { lastDraftSync = nowMs; saveDreamsQuiet(); }
    }
    void saveDreamsQuiet() {
        try {
            byte[] bytes = mainJson().getBytes(StandardCharsets.UTF_8);
            File ext = mainFile();
            if (ext != null) writeAtomic(ext, bytes);
            writeAtomic(internalFile(), bytes);
        } catch (Exception ignored) {}
    }
    void clearDraft() {
        prefs.edit().remove("draft_id").remove("draft_title").remove("draft_story").remove("draft_people")
            .remove("draft_place").remove("draft_symbols").remove("draft_emotion")
            .remove("draft_sleep").remove("draft_clarity").remove("draft_mood")
            .remove("draft_bad").remove("draft_repeat").remove("draft_lucid").remove("draft_lucid_set").remove("draft_date")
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
    void showWizard(final int step) {
        if (lockedOut()) { showLock(); return; }
        hideKeyboard();
        String[] questions = {"Bagaimana tidurmu?", "Seberapa jelas mimpimu?", "Bagaimana suasana mimpimu?", "Apakah mimpi ini sadar (lucid)?"};
        String[][] opts = {SLEEP_OPTS, CLARITY_OPTS, MOOD_OPTS, {"Tidak sadar", "Sadar"}};
        int[] icons = {R.drawable.ic_moon, R.drawable.ic_star, R.drawable.ic_flame, R.drawable.ic_cloud};
        String current = step == 0 ? edSleep : step == 1 ? edClarity : step == 2 ? edMood : (edLucidSet ? (edLucid ? "Sadar" : "Tidak sadar") : "");
        LinearLayout page = col();
        page.setBackgroundColor(BG);
        page.setPadding(dp(20), dp(28), dp(20), dp(16));
        LinearLayout top = row();
        ImageView back = icon(R.drawable.ic_back, 24);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setBackground(round(CARD2, 999, LINE));
        back.setClickable(true); back.setFocusable(true);
        back.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        back.setContentDescription("Kembali");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { if (step > 0) showWizard(step - 1); else openEditor("draft"); }
        });
        top.addView(back, lp(dp(48), dp(48)));
        LinearLayout dots = row(); dots.setGravity(Gravity.CENTER);
        dots.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < 4; i++) {
            View dot = new View(this);
            dot.setBackground(round(i <= step ? ACCENT : LINE, 999, 0));
            dots.addView(dot, lpM(dp(8), dp(8), 3, 0, 3, 0));
        }
        LinearLayout.LayoutParams dlp = lp(0, -2); dlp.weight = 1;
        top.addView(dots, dlp);
        Button skip = btn("Lewati", CARD2, TEXT2);
        skip.setMinHeight(dp(48)); skip.setMinWidth(dp(88));
        skip.setContentDescription("Lewati, kosongkan jawaban langkah ini");
        skip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (step == 0) edSleep = ""; else if (step == 1) edClarity = "";
                else if (step == 2) edMood = ""; else { edLucid = false; edLucidSet = false; }
                saveDraftIfEditing();
                if (step < 3) showWizard(step + 1); else saveEditor();
            }
        });
        top.addView(skip, lp(-2, -2));
        page.addView(top);
        LinearLayout q = col(); q.setGravity(Gravity.CENTER_HORIZONTAL);
        q.setPadding(0, dp(28), 0, dp(8));
        q.addView(icon(icons[step], 44));
        TextView qt = tv(questions[step], 24, TEXT, true);
        qt.setGravity(Gravity.CENTER);
        q.addView(qt, lpM(-1, -2, 0, 14, 0, 4));
        TextView sub = tv("Langkah " + (step + 1) + " dari 4. Lewati mengosongkan jawaban ini. Ketuk pilihan terpilih lagi untuk membatalkannya.", 13, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        q.addView(sub);
        page.addView(q);
        for (final String o : opts[step]) {
            boolean sel = o.equals(current);
            Button b = btn(o, sel ? MOON : CARD, sel ? BG : TEXT);
            b.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            b.setMinHeight(dp(56));
            b.setContentDescription(o + (sel ? ", terpilih" : ""));
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (sel) {
                        if (step == 0) edSleep = ""; else if (step == 1) edClarity = "";
                        else if (step == 2) edMood = ""; else { edLucid = false; edLucidSet = false; }
                        saveDraftIfEditing(); showWizard(step); return;
                    }
                    if (step == 0) edSleep = o; else if (step == 1) edClarity = o;
                    else if (step == 2) edMood = o; else { edLucid = "Sadar".equals(o); edLucidSet = true; }
                    saveDraftIfEditing();
                    if (step < 3) showWizard(step + 1); else saveEditor();
                }
            });
            page.addView(b, lpM(-1, -2, 0, 10, 0, 0));
        }
        Button save = btn("Simpan", MOON, BG);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setMinHeight(dp(52));
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { saveEditor(); }
        });
        page.addView(save, lpM(-1, -2, 0, 20, 0, 12));
        setScreen("editor", page, false);
    }
    void saveEditor() {
        if (lockedOut()) { showLock(); return; }
        if (savingEditor) return;
        String story = inStory.getText().toString().trim();
        if (story.isEmpty()) { toast("Tulis dulu cerita mimpinya, walau cuma sebaris"); return; }
        savingEditor = true;
        try {
            JSONObject found = editingId == null ? null : findDream(editingId);
            String beforeEdit = found == null ? null : found.toString();
            JSONObject d = found == null ? new JSONObject() : found;
            long now = System.currentTimeMillis();
            if (!d.has("id")) {
                String newId = UUID.randomUUID().toString();
                d.put("id", newId); d.put("createdAt", now);
                editingId = newId;
                prefs.edit().putString("draft_id", newId).commit();
            }
            d.put("title", inTitle.getText().toString().trim());
            d.put("story", story);
            edDate = Math.min(edDate, now);
            d.put("dreamDate", edDate);
            d.put("emotion", edEmotion);
            d.put("people", inPeople.getText().toString().trim());
            d.put("place", inPlace.getText().toString().trim());
            d.put("symbols", inSymbols.getText().toString().trim());
            d.put("sleepQuality", edSleep); d.put("clarity", edClarity); d.put("mood", edMood);
            d.put("bad", edBad); d.put("repeat", edRepeat); d.put("lucid", edLucid); d.put("lucidSet", edLucidSet);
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
            clearDraft(); filterDate = null; query = "";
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
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { calCursor.add(Calendar.MONTH, -1); showCalendar(); } });
        Button next = btn("", CARD2, TEXT); next.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_chevron, 0); next.setContentDescription("Bulan berikutnya");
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
            box.setBackground(round(n > 0 ? CARD2 : BG, 12, key.equals(today) ? MOON : 0));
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
            cell.addView(tv(v[0], 24, MOON, true));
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
        card.addView(tv(value, 20, MOON, true));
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
        card.setBackground(round(Color.parseColor("#171E3D"), 20, LINE));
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
        settingRow(pref, R.drawable.ic_moon, "Tema",
                "Tampilan gelap ungu malam Dreamify.",
                "Gelap", TEXT2, null);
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
                hasPin() ? "Aktif" : "Belum aktif", hasPin() ? MOON : MUTED,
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
                "Dilindungi kata sandi pilihanmu, paling aman untuk disimpan di luar HP. Draf belum selesai tidak ikut.",
                "Disarankan", MOON,
                new View.OnClickListener() { public void onClick(View v) { backupPasswordDialog(); } });
        settingDivider(data);
        settingRow(data, R.drawable.ic_backup, "Cadangan JSON",
                "Tanpa enkripsi, mudah dipulihkan di HP ini atau HP lain. Draf belum selesai tidak ikut.",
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
                        track(new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Apa yang Baru - versi " + appVersion())
                            .setMessage("Pengaturan kini dikelompokkan menjadi Jurnal, Preferensi, Keamanan, Data, serta Dukungan & Umpan Balik. Ditambah FAQ dan Bagikan aplikasi. Editor punya tombol Berikutnya yang jelas di kanan atas. Tab Tren punya streak saat ini, terpanjang, dan 7 hari terakhir.")
                            .setPositiveButton("Mengerti", null).show());
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_help, "FAQ",
                "Jawaban soal data lokal, PIN, dan cadangan.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        track(new AlertDialog.Builder(MainActivity.this)
                            .setTitle("FAQ")
                            .setMessage("Di mana mimpi saya tersimpan? Di HP ini, di file data utama. Dreamify tanpa akun, tanpa cloud, dan tanpa internet.\n\nBagaimana cara backup? Buat Cadangan terenkripsi atau Cadangan JSON, simpan filenya di luar folder aplikasi, misalnya Download.\n\nBagaimana cara restore? Pilih Pulihkan cadangan lalu pilih file cadangan. Gabungkan menambah dan memperbarui yang sama, Timpa mengganti semua termasuk draf.\n\nLupa PIN? PIN tidak bisa direset tanpa akun. Hapus data lalu pulihkan dari cadangan terpisah di luar folder aplikasi, karena file data utama ikut terhapus.\n\nLupa kata sandi cadangan terenkripsi? File itu tidak bisa dibuka lagi.\n\nEkspor TXT bisa dipulihkan? Tidak, TXT hanya untuk dibaca.\n\nUninstall? File data utama ikut terhapus, buat cadangan terpisah dulu.")
                            .setPositiveButton("Mengerti", null).show());
                    }
                });
        settingDivider(help);
        settingRow(help, R.drawable.ic_book, "Cara backup dan restore",
                "Salin file data utama, atau buat cadangan, lalu pulihkan dari file itu.",
                null, MUTED,
                new View.OnClickListener() {
                    public void onClick(View v) {
                        track(new AlertDialog.Builder(MainActivity.this)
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
                        track(new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Hapus semua mimpi?")
                            .setMessage(dreams.size() + " mimpi dan draf akan dihapus dari file data utama. Sebelum dihapus, snapshot disimpan sebagai dreamify-sebelum-hapus-semua.json di folder data aplikasi dan bisa dipulihkan lewat Pulihkan cadangan. Snapshot itu tidak terenkripsi, sama seperti file data utama.")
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
            sb.append(fmtDate(d.optLong("dreamDate"))).append("\n");
            String chips = chipLine(d);
            if (!chips.isEmpty()) sb.append(chips).append("\n");
            sb.append("\n").append(d.optString("story")).append("\n");
            if (!d.optString("people").isEmpty()) sb.append("Orang: ").append(d.optString("people")).append("\n");
            if (!d.optString("place").isEmpty()) sb.append("Tempat: ").append(d.optString("place")).append("\n");
            if (!d.optString("symbols").isEmpty()) sb.append("Simbol: ").append(d.optString("symbols")).append("\n");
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
        if (incoming.isEmpty() && !dreams.isEmpty()) { toast("File cadangan kosong, data sekarang tidak ditimpa"); return; }
        int dup = 0;
        for (JSONObject d : incoming) if (findDream(d.optString("id")) != null) dup++;
        track(new AlertDialog.Builder(this)
            .setTitle("Pulihkan cadangan?")
            .setMessage("File berisi " + incoming.size() + " mimpi. Data sekarang " + dreams.size()
                    + " mimpi, " + dup + " di antaranya sudah ada.\n\nGabungkan: mimpi baru ditambah, yang sama memakai versi terakhir diubah.\nTimpa: semua data sekarang diganti isi file.")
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
                    if (dreams.size() + incoming.size() > 5000) { toast("Hasil gabungan terlalu banyak, restore dibatalkan"); return; }
                    List<JSONObject> beforeMerge = new ArrayList<>(dreams);
                    int added = 0, updated = 0;
                    for (JSONObject d : incoming) {
                        JSONObject old = findDream(d.optString("id"));
                        if (old == null) { dreams.add(d); added++; }
                        else if (d.optLong("updatedAt") > old.optLong("updatedAt")) {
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
            .putString("draft_emotion", d.optString("emotion"))
            .putString("draft_sleep", d.optString("sleepQuality"))
            .putString("draft_clarity", d.optString("clarity"))
            .putString("draft_mood", d.optString("mood"))
            .putBoolean("draft_bad", d.optBoolean("bad"))
            .putBoolean("draft_repeat", d.optBoolean("repeat"))
            .putBoolean("draft_lucid", d.optBoolean("lucid"))
            .putBoolean("draft_lucid_set", d.optBoolean("lucidSet"))
            .putLong("draft_date", d.optLong("date"))
            .putLong("draft_updated", System.currentTimeMillis())
            .commit();
    }
    void cleanupAfterDeleteAll() {
        File[] dirs = {externalDir(), getFilesDir()};
        String[] prefixes = {"dreamify-konflik-", "dreamify-rusak-", "dreams-konflik-", "dreams-rusak-"};
        String[] names = {"dreamify.json.bak", "dreams.json.bak",
                "cadangan-sebelum-restore.json", "cadangan-sebelum-restore.json.bak",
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
        byte[] enc = cipher.doFinal(mainJson().getBytes(StandardCharsets.UTF_8));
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
        track(new AlertDialog.Builder(this)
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
        track(new AlertDialog.Builder(this)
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
            if (ok) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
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
        track(new AlertDialog.Builder(this)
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
        if (hasPin()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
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
        Button open = btn("Buka", MOON, BG);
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
