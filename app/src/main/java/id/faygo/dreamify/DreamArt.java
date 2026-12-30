package id.faygo.dreamify;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Visualisasi mimpi prosedural Dreamify v1.5.0.
 *
 * Gambar digambar langsung di HP dengan Canvas/vektor dari kata kunci adegan
 * di cerita mimpi. Ini BUKAN AI cloud, bukan foto, dan tidak ada data yang
 * keluar dari HP. Hasilnya ilustrasi berlapis sederhana (langit, lapisan
 * jauh/tengah/dekat, satu elemen fokus) yang digambar ulang dengan empat
 * gaya: Sketsa, Cat air, Anime, Realistis.
 *
 * Deterministik: scene + style + seed + modifiers + moodShift yang sama
 * selalu menghasilkan gambar yang sama (java.util.Random algoritmanya
 * tetap), jadi berkas gambar tidak wajib ikut cadangan; cukup simpan
 * artStyle/artScene/artSeed/artModifiers di catatan dan gambar bisa dibuat
 * lagi persis sama di HP lain.
 *
 * Anggaran operasi per render 1080x1440 dijaga kecil untuk HP kelas bawah
 * (vivo Android 10): bintang <= 220, garis hujan <= 260, titik grain satu
 * panggilan drawPoints <= 4000 titik, tanpa BlurMaskFilter, tanpa alokasi
 * di dalam loop panas. Panggil render() + saveJpeg() dari thread latar.
 */
public final class DreamArt {

    private DreamArt() {}

    // ---------- gaya ----------
    public static final String[] STYLES = {"sketsa", "catair", "anime", "realistis"};
    public static final String[] STYLE_NAMES = {"Sketsa", "Cat air", "Anime", "Realistis"};
    public static final String[] STYLE_DESCS = {
        "Tinta di kertas krem, garis ganda dan arsiran",
        "Warna pastel transparan berlapis, tepi lembut",
        "Warna datar cerah dengan garis tepi tegas",
        "Warna alami redup, kabut dan tekstur halus"
    };
    static final int S_SKETSA = 0, S_CATAIR = 1, S_ANIME = 2, S_REAL = 3;

    public static int styleIndex(String style) {
        if (style == null) return -1;
        for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(style)) return i;
        return -1;
    }
    public static String sanitizeStyle(Object v) {
        return (v instanceof String && styleIndex((String) v) >= 0) ? (String) v : "";
    }

    // ---------- adegan ----------
    public static final String[] SCENES = {
        "terbang", "jatuh", "gurun", "laut", "hutan", "kota", "rumah",
        "bulan", "hujan", "gunung", "sungai", "sawah", "malam"
    };
    public static final String[] SCENE_NAMES = {
        "Terbang", "Jatuh", "Gurun", "Laut", "Hutan", "Kota", "Rumah",
        "Bulan", "Hujan", "Gunung", "Sungai", "Sawah", "Langit malam"
    };
    /** Kata kunci per adegan (akar kata Bahasa Indonesia + sedikit Inggris).
     *  Pencocokan: token cerita mengandung akar kata, jadi "terjatuh",
     *  "terbanglah", "pegunungan" ikut kena. */
    static final String[] SCENE_KEYS = {
        "terbang melayang sayap burung angkasa fly flying wing",
        "jatuh terjatuh jurang tebing meluncur falling cliff",
        "gurun pasir unta kaktus oasis desert camel",
        "laut pantai ombak kapal perahu pulau samudra nelayan sea ocean beach boat",
        "hutan pohon rimba daun pinus forest tree jungle",
        "kota gedung menara jalanraya perkotaan city building tower",
        "rumah kamar pintu atap kampung desa dapur home house village",
        "bulan bintang purnama moon star",
        "hujan badai petir mendung gerimis rain storm thunder",
        "gunung bukit lembah puncak kawah mountain hill peak",
        "sungai danau terjun telaga river lake waterfall",
        "sawah ladang padi kebun petani rice field farm",
        "" // malam = fallback, tanpa kata kunci
    };
    /** Pengubah suasana yang digambar sebagai lapisan tambahan di adegan apa pun. */
    public static final String[] MODIFIERS = {"hujan", "bintang", "bulan", "senja", "salju", "pelangi", "api"};
    static final String[] MODIFIER_KEYS = {
        "hujan gerimis badai petir",
        "bintang",
        "bulan purnama",
        "senja matahari terbenam sore jingga sunset",
        "salju membeku dingin snow",
        "pelangi rainbow",
        "api kebakaran terbakar menyala fire flame"
    };

    public static int sceneIndex(String scene) {
        if (scene == null) return -1;
        for (int i = 0; i < SCENES.length; i++) if (SCENES[i].equals(scene)) return i;
        return -1;
    }
    public static String sanitizeScene(Object v) {
        return (v instanceof String && sceneIndex((String) v) >= 0) ? (String) v : "";
    }
    /** Hanya slug pengubah yang dikenal yang lolos, urutan tetap, tanpa duplikat. */
    public static String sanitizeModifiers(Object v) {
        if (!(v instanceof String)) return "";
        String in = "," + ((String) v).toLowerCase(Locale.US) + ",";
        StringBuilder out = new StringBuilder();
        for (String m : MODIFIERS) {
            if (in.contains("," + m + ",")) {
                if (out.length() > 0) out.append(',');
                out.append(m);
            }
        }
        return out.toString();
    }

    public static final class Detection {
        public String scene = "malam";
        public String modifiers = "";
        public String label = "Langit malam berbintang";
        public boolean fallback = true;
    }

    /**
     * Deteksi adegan dari teks catatan. Bobot: tempat/simbol 3 (diisi sadar
     * oleh pengguna), judul 2, cerita 1; tiap akar kata dihitung maks 3 kali
     * per bidang agar pengulangan tidak mendominasi. Seri dimenangkan adegan
     * yang kata kuncinya muncul paling awal di cerita. Tanpa kecocokan sama
     * sekali hasilnya fallback "malam". Negasi ("tidak terbang") tidak
     * dipahami; itu keterbatasan jujur metode kata kunci.
     */
    public static Detection detect(String title, String story, String place, String symbols) {
        Detection det = new Detection();
        String[][] fields = {
            tokens(place), tokens(symbols), tokens(title), tokens(story)
        };
        int[] weights = {3, 3, 2, 1};
        int best = -1, bestScore = 0, bestFirstPos = Integer.MAX_VALUE;
        for (int s = 0; s < SCENES.length - 1; s++) {
            String[] keys = SCENE_KEYS[s].split(" ");
            int score = 0;
            for (int f = 0; f < fields.length; f++) {
                for (String key : keys) {
                    int hit = 0;
                    for (String tok : fields[f]) if (tok.contains(key)) hit++;
                    score += weights[f] * Math.min(hit, 3);
                }
            }
            int firstPos = Integer.MAX_VALUE;
            String[] storyToks = fields[3];
            for (int i = 0; i < storyToks.length && firstPos == Integer.MAX_VALUE; i++) {
                for (String key : keys) if (storyToks[i].contains(key)) { firstPos = i; break; }
            }
            if (score > bestScore || (score == bestScore && score > 0 && firstPos < bestFirstPos)) {
                best = s; bestScore = score; bestFirstPos = firstPos;
            }
        }
        List<String> mods = new ArrayList<>();
        String all = " " + safe(title) + " " + safe(story) + " " + safe(place) + " " + safe(symbols) + " ";
        String[] allToks = tokens(all);
        for (int m = 0; m < MODIFIERS.length; m++) {
            for (String key : MODIFIER_KEYS[m].split(" ")) {
                boolean hit = false;
                for (String tok : allToks) if (tok.contains(key)) { hit = true; break; }
                if (hit) { mods.add(MODIFIERS[m]); break; }
            }
        }
        if (best >= 0 && bestScore > 0) {
            det.scene = SCENES[best];
            det.fallback = false;
            det.label = SCENE_NAMES[best];
        }
        // Pengubah yang sama dengan adegan utama tidak perlu disebut dua kali.
        mods.remove(det.scene);
        StringBuilder mb = new StringBuilder();
        for (String m : mods) { if (mb.length() > 0) mb.append(','); mb.append(m); }
        det.modifiers = mb.toString();
        if (!mods.isEmpty()) det.label = det.label + " + " + joinId(mods);
        return det;
    }

    static String joinId(List<String> items) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) b.append(i == items.size() - 1 ? " dan " : ", ");
            b.append(items.get(i));
        }
        return b.toString();
    }
    static String safe(String s) { return s == null ? "" : s.toLowerCase(Locale.US); }
    static String[] tokens(String s) {
        String t = safe(s).replaceAll("[^a-z0-9]+", " ").trim();
        return t.isEmpty() ? new String[0] : t.split(" ");
    }

    // ---------- berkas ----------
    /** Nama berkas hanya bentuk persis ini; tidak ada nama dari pengguna. */
    public static boolean validArtName(String name) {
        return name != null && name.matches(
            "art-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.jpg");
    }
    public static File artDir(File externalBase) {
        if (externalBase == null) return null;
        File dir = new File(externalBase, "visualisasi");
        if (!dir.exists() && !dir.mkdirs()) return null;
        try {
            File nm = new File(dir, ".nomedia");
            if (!nm.exists()) nm.createNewFile();
        } catch (Exception ignored) {}
        return dir;
    }
    /** Anti path traversal: nama harus lolos pola DAN induk kanonisnya folder visualisasi. */
    public static File artFile(File externalBase, String name) {
        if (!validArtName(name)) return null;
        File dir = artDir(externalBase);
        if (dir == null) return null;
        try {
            File f = new File(dir, name);
            if (!dir.getCanonicalPath().equals(f.getCanonicalFile().getParent())) return null;
            return f;
        } catch (Exception e) { return null; }
    }
    /**
     * Simpan JPEG kualitas 85 lewat berkas sementara lalu rename, supaya
     * berkas setengah jadi tidak pernah tampil sebagai gambar utuh.
     * Mengembalikan nama berkas baru, atau null bila gagal (sementara
     * dibersihkan, gambar lama tidak disentuh).
     */
    public static String saveJpeg(File externalBase, Bitmap bmp) {
        if (bmp == null) return null;
        File dir = artDir(externalBase);
        if (dir == null) return null;
        String name = "art-" + UUID.randomUUID().toString() + ".jpg";
        File tmp = new File(dir, name + ".tmp");
        File dst = new File(dir, name);
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(tmp);
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)) throw new Exception("compress");
            out.flush();
            out.getFD().sync();
            out.close(); out = null;
            if (!tmp.renameTo(dst)) throw new Exception("rename");
            return name;
        } catch (Exception e) {
            try { if (out != null) out.close(); } catch (Exception ignored) {}
            try { if (tmp.exists()) tmp.delete(); } catch (Exception ignored) {}
            return null;
        }
    }
    /** Hapus hanya dipanggil dari jalur eksplisit berkonfirmasi di UI. */
    public static boolean deleteArt(File externalBase, String name) {
        File f = artFile(externalBase, name);
        return f != null && (!f.exists() || f.delete());
    }

    // ---------- palet dasar per adegan ----------
    // langit atas, langit tengah, langit bawah, jauh, tengah, dekat, aksen, benda langit, malam?
    static final int[][] PALETTES = {
        {0x2B3A8F,0x5B7FE0,0xB8D4F5, 0x7E9BD8,0x4A6BB5,0x2E4A86, 0xFFD98A,0xFFF3C4, 1}, // terbang
        {0x3A2B5E,0x7B5EA7,0xD8B8E8, 0x8A76B8,0x5E4A8A,0x38285E, 0xFFB4A2,0xFFE8D6, 1}, // jatuh
        {0xF2A65A,0xF7C873,0xFBE3B0, 0xE8B06A,0xD98E3F,0xB56A28, 0x7A4A1E,0xFFF0C0, 0}, // gurun
        {0x1E3A6E,0x3E7CB1,0xA8D8EA, 0x5E9CC4,0x2E6E9E,0x14486E, 0xFFD98A,0xFFF3C4, 1}, // laut
        {0x10281E,0x1E4A38,0x4A7A5E, 0x2E5E46,0x1C4230,0x0E2A1E, 0xFFE29A,0xF2F7E8, 1}, // hutan
        {0x141433,0x33256E,0x6D5BD0, 0x4A3E8A,0x2E2660,0x181238, 0xFFD98A,0xFFF3C4, 1}, // kota
        {0x1B2450,0x3E4A8A,0x8A9BD8, 0x54649E,0x38466E,0x1E2A4A, 0xFFC46B,0xFFF3C4, 1}, // rumah
        {0x0D1030,0x232A5E,0x4A5A9E, 0x3A4680,0x262F5C,0x141A3E, 0xFFD98A,0xFFF6D8, 1}, // bulan
        {0x2E3A4A,0x54687E,0x93A8BC, 0x6B8098,0x46586C,0x28364A, 0xFFD98A,0xD8E4F0, 0}, // hujan
        {0x3E6EA8,0x7FB2E0,0xD8ECFA, 0x8AA8C8,0x54749E,0x2E4A6E, 0xFFB37E,0xFFF3C4, 0}, // gunung
        {0x2E5E7A,0x6EA8BC,0xC8E8E0, 0x5E8A7A,0x38604E,0x1C3E32, 0xFFE29A,0xFFF3C4, 0}, // sungai
        {0xF7B267,0xFBD38D,0xFEF3C7, 0xA8C686,0x6FA85E,0x3E7A3A, 0xFFF3C4,0xFFF0C0, 0}, // sawah
        {0x100D2E,0x2A2560,0x55489E, 0x403878,0x2A2260,0x161238, 0xFFD98A,0xFFF3C4, 1}  // malam
    };

    /**
     * Render satu gambar. Ukuran disarankan 1080x1440 (3:4) untuk detail dan
     * background; pratinjau pilihan gaya cukup 270x360. moodShift: -1 lebih
     * gelap/redup (mimpi buruk/takut/cemas), 0 netral, 1 lebih hangat/terang
     * (senang/tenang). Mengembalikan null bila parameter tidak sah.
     * Panggil dari thread latar; bitmap hasil milik pemanggil.
     */
    public static Bitmap render(String scene, String style, long seed,
                                String modifiers, int moodShift, int w, int h) {
        int si = sceneIndex(scene), st = styleIndex(style);
        if (si < 0 || st < 0 || w < 64 || h < 64 || w > 2160 || h > 2160) return null;
        try {
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            new Painter(cv, w, h, si, st, seed, sanitizeModifiers(modifiers),
                    Math.max(-1, Math.min(1, moodShift))).paintScene();
            return bmp;
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    // ---------- mesin gambar ----------
    static final class Painter {
        final Canvas cv; final float w, h, u; // u = satuan skala (min(w,h)/540)
        final int scene, style, mood;
        final int[] pal;
        final Random rnd;
        final String mods;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        static final int INK = 0xFF3A2E28, PAPER = 0xFFF3EAD8, OUTLINE = 0xFF1E1B33;

        Painter(Canvas cv, int w, int h, int scene, int style, long seed, String mods, int mood) {
            this.cv = cv; this.w = w; this.h = h; this.u = Math.min(w, h) / 540f;
            this.scene = scene; this.style = style; this.mood = mood;
            this.pal = PALETTES[scene]; this.mods = "," + mods + ",";
            this.rnd = new Random(seed * 31L + scene * 1000003L);
            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setStrokeCap(Paint.Cap.ROUND);
            linePaint.setStrokeJoin(Paint.Join.ROUND);
        }
        boolean mod(String m) { return mods.contains("," + m + ","); }

        // --- transformasi warna per gaya: inilah yang membuat 4 gaya beda di semua adegan ---
        int col(int rgb, int alpha) {
            int c = 0xFF000000 | rgb;
            if (style == S_SKETSA) {
                float lum = (0.299f * Color.red(c) + 0.587f * Color.green(c)
                        + 0.114f * Color.blue(c)) / 255f;
                c = mix(PAPER, INK, clamp01((1f - lum) * 0.85f));
            } else if (style == S_CATAIR) {
                c = hsv(mix(c, 0xFFFFFAF0, 0.38f), -0.08f, 0.06f);
            } else if (style == S_ANIME) {
                c = hsv(c, 0.22f, 0.05f);
            } else {
                c = hsv(c, -0.12f, -0.02f);
            }
            if (mood < 0) c = hsv(c, -0.10f, -0.10f);
            else if (mood > 0) c = hsv(mix(c, 0xFFFFE0B0, 0.10f), 0.05f, 0.04f);
            return Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c));
        }
        static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
        static int mix(int a, int b, float t) {
            return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
        }
        static int hsv(int c, float ds, float dv) {
            float[] v = new float[3];
            Color.colorToHSV(c, v);
            v[1] = clamp01(v[1] + ds); v[2] = clamp01(v[2] + dv);
            return Color.HSVToColor(v);
        }
        static int shade(int rgb, float f) {
            return Color.rgb(Math.min(255, (int) (Color.red(0xFF000000 | rgb) * f)),
                    Math.min(255, (int) (Color.green(0xFF000000 | rgb) * f)),
                    Math.min(255, (int) (Color.blue(0xFF000000 | rgb) * f)));
        }

        // --- primitif per gaya ---
        void shape(Path p, int rgb, boolean outline) {
            if (style == S_SKETSA) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(col(rgb, 110));
                paint.setShader(null);
                cv.drawPath(p, paint);
                hatch(p, rgb);
                strokeJitter(p, 2.2f * u, 200);
            } else if (style == S_CATAIR) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(null);
                for (int i = 0; i < 3; i++) {
                    cv.save();
                    cv.translate((rnd.nextFloat() - 0.5f) * 10f * u, (rnd.nextFloat() - 0.5f) * 8f * u);
                    paint.setColor(col(rgb, 88));
                    cv.drawPath(p, paint);
                    cv.restore();
                }
                linePaint.setColor(col(shade(rgb, 0.75f), 90));
                linePaint.setStrokeWidth(3f * u);
                cv.drawPath(p, linePaint);
            } else if (style == S_ANIME) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(null);
                paint.setColor(col(rgb, 255));
                cv.drawPath(p, paint);
                if (outline) {
                    linePaint.setColor(OUTLINE);
                    linePaint.setStrokeWidth(4f * u);
                    cv.drawPath(p, linePaint);
                }
            } else {
                paint.setStyle(Paint.Style.FILL);
                RectF b = new RectF();
                p.computeBounds(b, true);
                int top = col(shade(rgb, 1.12f), 255), bot = col(shade(rgb, 0.78f), 255);
                paint.setShader(new LinearGradient(0, b.top, 0, Math.max(b.bottom, b.top + 1),
                        top, bot, Shader.TileMode.CLAMP));
                cv.drawPath(p, paint);
                paint.setShader(null);
            }
        }
        void hatch(Path p, int rgb) {
            RectF b = new RectF();
            p.computeBounds(b, true);
            float lum = (Color.red(0xFF000000 | rgb) + Color.green(0xFF000000 | rgb)
                    + Color.blue(0xFF000000 | rgb)) / 3f;
            float gap = (lum < 110 ? 7f : 13f) * u;
            cv.save();
            cv.clipPath(p);
            linePaint.setColor(Color.argb(64, 58, 46, 40));
            linePaint.setStrokeWidth(1f * u);
            for (float x = b.left - b.height(); x < b.right; x += gap) {
                cv.drawLine(x, b.bottom, x + b.height(), b.top, linePaint);
            }
            cv.restore();
        }
        void strokeJitter(Path p, float width, int alpha) {
            linePaint.setColor(Color.argb(alpha, 58, 46, 40));
            linePaint.setStrokeWidth(width);
            cv.drawPath(p, linePaint);
            cv.save();
            cv.translate(1.5f * u, 1f * u);
            linePaint.setColor(Color.argb(alpha / 2, 58, 46, 40));
            cv.drawPath(p, linePaint);
            cv.restore();
        }
        void line(float x1, float y1, float x2, float y2, int rgb, float width) {
            Path p = new Path();
            p.moveTo(x1, y1); p.lineTo(x2, y2);
            linePath(p, rgb, width);
        }
        void linePath(Path p, int rgb, float width) {
            if (style == S_SKETSA) {
                strokeJitter(p, Math.max(1f, width - 1f) * u, 210);
            } else if (style == S_CATAIR) {
                linePaint.setColor(col(rgb, 110));
                linePaint.setStrokeWidth((width + 3f) * u);
                cv.drawPath(p, linePaint);
                linePaint.setColor(col(rgb, 150));
                linePaint.setStrokeWidth(width * u);
                cv.drawPath(p, linePaint);
            } else if (style == S_ANIME) {
                linePaint.setColor(OUTLINE);
                linePaint.setStrokeWidth((width + 3f) * u);
                cv.drawPath(p, linePaint);
                linePaint.setColor(col(rgb, 255));
                linePaint.setStrokeWidth(width * u);
                cv.drawPath(p, linePaint);
            } else {
                linePaint.setColor(col(rgb, 235));
                linePaint.setStrokeWidth(width * u);
                cv.drawPath(p, linePaint);
            }
        }
        Path poly(float... pts) {
            Path p = new Path();
            p.moveTo(pts[0], pts[1]);
            for (int i = 2; i + 1 < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
            p.close();
            return p;
        }
        Path circlePath(float cx, float cy, float r) {
            Path p = new Path();
            p.addCircle(cx, cy, r, Path.Direction.CW);
            return p;
        }
        void dot(float x, float y, float r, int argb) {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(argb);
            cv.drawCircle(x, y, r, paint);
        }

        // --- elemen bersama ---
        void sky() {
            int top = col(pal[0], 255), mid = col(pal[1], 255), bot = col(pal[2], 255);
            if (style == S_SKETSA) { top = PAPER; mid = mix(PAPER, 0xFFFFFFFF, 0.4f); bot = 0xFFFAF6EC; }
            if (mod("senja") && style != S_SKETSA) {
                top = mix(top, 0xFF5B2A6E, 0.45f); mid = mix(mid, 0xFFC65D7B, 0.45f);
                bot = mix(bot, 0xFFFFB37E, 0.55f);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{top, mid, bot}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
            if (style == S_CATAIR) {
                for (int i = 0; i < 26; i++) {
                    float cx = rnd.nextFloat() * w, cy = rnd.nextFloat() * h * 0.75f;
                    blob(cx, cy, (40f + rnd.nextFloat() * 110f) * u,
                            mix(top, bot, cy / h) & 0xFFFFFF, 26);
                }
            }
        }
        void blob(float cx, float cy, float r, int rgb, int alpha) {
            Path p = new Path();
            for (int i = 0; i < 14; i++) {
                double a = i / 14.0 * Math.PI * 2;
                float rr = r * (0.72f + rnd.nextFloat() * 0.43f);
                float x = cx + (float) Math.cos(a) * rr;
                float y = cy + (float) Math.sin(a) * rr * 0.62f;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(col(rgb, alpha));
            cv.drawPath(p, paint);
        }
        void stars(int n) {
            for (int i = 0; i < n; i++) {
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h * 0.62f;
                float r = (0.8f + rnd.nextFloat() * 1.6f) * u;
                int a = 90 + rnd.nextInt(166);
                if (style == S_ANIME && rnd.nextFloat() < 0.18f) {
                    float s = r * 4f;
                    Path p = new Path();
                    p.moveTo(x, y - s); p.quadTo(x, y, x + s, y);
                    p.quadTo(x, y, x, y + s); p.quadTo(x, y, x - s, y);
                    p.quadTo(x, y, x, y - s); p.close();
                    paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                    paint.setColor(Color.argb(a, 255, 246, 216));
                    cv.drawPath(p, paint);
                } else {
                    dot(x, y, r, style == S_SKETSA
                            ? Color.argb(a, 58, 46, 40) : Color.argb(a, 255, 246, 216));
                }
            }
        }
        void moon(float cx, float cy, float r, boolean crescent) {
            if (style == S_REAL || style == S_CATAIR) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new RadialGradient(cx, cy, r * 2.6f,
                        Color.argb(90, 255, 243, 196), Color.argb(0, 255, 243, 196),
                        Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, r * 2.6f, paint);
                paint.setShader(null);
            }
            Path m = circlePath(cx, cy, r);
            if (crescent) {
                // Potong sungguhan (bukan ditimpa warna langit) agar tidak
                // tampak seperti gerhana di atas gradasi.
                Path cut = circlePath(cx + r * 0.45f, cy - r * 0.22f, r * 0.86f);
                m.op(cut, Path.Op.DIFFERENCE);
            }
            shape(m, pal[7], true);
        }
        void sun(float cx, float cy, float r) {
            if (style == S_REAL || style == S_CATAIR) {
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new RadialGradient(cx, cy, r * 2.8f,
                        Color.argb(110, 255, 214, 140), Color.argb(0, 255, 214, 140),
                        Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, r * 2.8f, paint);
                paint.setShader(null);
            }
            shape(circlePath(cx, cy, r), pal[7], true);
        }
        void cloud(float cx, float cy, float cw, int rgb) {
            if (style == S_CATAIR) {
                for (int i = 0; i < 4; i++) {
                    blob(cx + (rnd.nextFloat() - 0.5f) * cw * 0.5f,
                            cy + (rnd.nextFloat() - 0.5f) * 12f * u, cw * 0.3f, rgb, 80);
                }
                return;
            }
            float ch = cw * 0.34f;
            Path p = new Path();
            for (int i = 0; i < 22; i++) {
                double a = i / 22.0 * Math.PI * 2;
                float rr = 1f + 0.18f * (float) Math.sin(a * 3 + cx);
                float x = cx + (float) Math.cos(a) * cw / 2f * rr;
                float y = cy + (float) Math.sin(a) * ch / 2f * rr;
                if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            p.close();
            shape(p, rgb, true);
            if (style == S_ANIME) {
                // Bayangan cel hanya di bagian bawah awan, terpotong bentuk awan.
                cv.save();
                cv.clipPath(p);
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                paint.setColor(col(0xB8C6F0, 255));
                cv.drawOval(new RectF(cx - cw * 0.42f, cy + ch * 0.05f,
                        cx + cw * 0.42f, cy + ch * 0.62f), paint);
                cv.restore();
            }
        }
        void hills(float baseY, float amp, int rgb, float seedOff) {
            Path p = new Path();
            p.moveTo(-10, h + 10);
            for (float x = -10; x <= w + 10; x += 18f * u) {
                float y = baseY
                        + (float) Math.sin((x + seedOff) / w * Math.PI * 2.2) * amp
                        + (float) Math.sin((x + seedOff) / w * Math.PI * 5.1) * amp * 0.35f;
                p.lineTo(x, y);
            }
            p.lineTo(w + 10, h + 10);
            p.close();
            shape(p, rgb, false);
        }
        void pine(float cx, float baseY, float ph, int rgb) {
            float pw = ph * 0.34f;
            shape(poly(cx - pw / 2, baseY, cx, baseY - ph, cx + pw / 2, baseY), rgb, true);
            shape(poly(cx - pw * 0.36f, baseY - ph * 0.42f, cx, baseY - ph * 1.18f,
                    cx + pw * 0.36f, baseY - ph * 0.42f), rgb, true);
            line(cx, baseY, cx, baseY + ph * 0.08f, 0x3A2A1E, 4f);
        }
        /** Sosok siluet satu bentuk: kepala + badan + lengan terbuka. */
        void figure(float cx, float cy, float s, float angleDeg, int rgb) {
            cv.save();
            cv.translate(cx, cy);
            cv.rotate(angleDeg);
            cv.scale(s * u, s * u);
            Path body = new Path();
            body.moveTo(-8, -24);
            body.lineTo(-36, -34); body.lineTo(-33, -24); body.lineTo(-9, -12);
            body.lineTo(-6, 16); body.lineTo(-15, 46); body.lineTo(-5, 48);
            body.lineTo(0, 24); body.lineTo(6, 48); body.lineTo(15, 46);
            body.lineTo(6, 16); body.lineTo(9, -12);
            body.lineTo(33, -24); body.lineTo(36, -34); body.lineTo(8, -24);
            body.close();
            shape(body, rgb, style == S_ANIME);
            shape(circlePath(0, -36, 11), rgb, style == S_ANIME);
            cv.restore();
        }
        void birds(int n, float maxY, int rgb) {
            for (int i = 0; i < n; i++) {
                float x = (40f + rnd.nextFloat() * (w / u - 80f)) * u;
                float y = (60f + rnd.nextFloat() * maxY) * u;
                float s = (7f + rnd.nextFloat() * 6f) * u;
                Path p = new Path();
                p.moveTo(x - s, y); p.quadTo(x - s * 0.4f, y - s * 0.6f, x, y - s * 0.2f);
                p.quadTo(x + s * 0.4f, y - s * 0.6f, x + s, y);
                linePath(p, rgb, 3f);
            }
        }
        void rain(int n) {
            for (int i = 0; i < n; i++) {
                float x = rnd.nextFloat() * w;
                float y = h * 0.14f + rnd.nextFloat() * h * 0.78f;
                float ln = (22f + rnd.nextFloat() * 22f) * u;
                line(x, y, x - ln * 0.28f, y + ln, 0xDCEAF5, 2f);
            }
        }
        void finish() {
            if (style == S_SKETSA) {
                float[] pts = new float[2600 * 2];
                for (int i = 0; i < pts.length; i += 2) {
                    pts[i] = rnd.nextFloat() * w;
                    pts[i + 1] = rnd.nextFloat() * h;
                }
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                paint.setColor(Color.argb(42, 120, 100, 80));
                paint.setStrokeWidth(1.4f * u);
                cv.drawPoints(pts, paint);
            } else if (style == S_CATAIR) {
                for (int i = 0; i < 90; i++) {
                    float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
                    float r = (1f + rnd.nextFloat() * 3f) * u;
                    dot(x, y, r, col(pal[4], 40 + rnd.nextInt(71)));
                }
            } else if (style == S_REAL) {
                // Kabut bawah + grain satu panggilan + vignette gradasi radial.
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(0, h * 0.7f, 0, h,
                        Color.argb(0, 220, 228, 245), Color.argb(52, 220, 228, 245),
                        Shader.TileMode.CLAMP));
                cv.drawRect(0, h * 0.7f, w, h, paint);
                float[] pts = new float[4000 * 2];
                for (int i = 0; i < pts.length; i += 2) {
                    pts[i] = rnd.nextFloat() * w;
                    pts[i + 1] = rnd.nextFloat() * h;
                }
                paint.setShader(null);
                paint.setColor(Color.argb(20, 255, 255, 255));
                paint.setStrokeWidth(1.2f * u);
                cv.drawPoints(pts, paint);
                paint.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.72f,
                        Color.argb(0, 8, 8, 24), Color.argb(96, 8, 8, 24),
                        Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, paint);
                paint.setShader(null);
            }
        }

        // --- komposisi per adegan ---
        void paintScene() {
            sky();
            boolean night = pal[8] == 1 || mod("bintang") || mod("bulan");
            if (night) stars(style == S_SKETSA ? 90 : 170);
            if (mod("pelangi") && scene != 8) rainbow();
            switch (scene) {
                case 0: sceneTerbang(); break;
                case 1: sceneJatuh(); break;
                case 2: sceneGurun(); break;
                case 3: sceneLaut(); break;
                case 4: sceneHutan(); break;
                case 5: sceneKota(); break;
                case 6: sceneRumah(); break;
                case 7: sceneBulan(); break;
                case 8: sceneHujan(); break;
                case 9: sceneGunung(); break;
                case 10: sceneSungai(); break;
                case 11: sceneSawah(); break;
                default: sceneMalam(); break;
            }
            if (mod("hujan") && scene != 8) rain(150);
            if (mod("salju")) snow();
            if (mod("api")) fireGlow();
            finish();
        }
        void rainbow() {
            int[] cols = {0xE85D5D, 0xF2A65A, 0xF7D154, 0x6FBF73, 0x5B8DEF, 0x9B6BD6};
            for (int i = 0; i < cols.length; i++) {
                linePaint.setColor(col(cols[i], style == S_CATAIR ? 90 : 150));
                linePaint.setStrokeWidth(13f * u);
                float r = w * (0.62f - i * 0.028f);
                cv.drawArc(new RectF(w / 2f - r, h * 0.72f - r, w / 2f + r, h * 0.72f + r),
                        180, 180, false, linePaint);
            }
        }
        void snow() {
            for (int i = 0; i < 220; i++) {
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h;
                float r = (1.4f + rnd.nextFloat() * 2.6f) * u;
                dot(x, y, r, style == S_SKETSA
                        ? Color.argb(150, 58, 46, 40) : Color.argb(210, 255, 255, 255));
            }
            hills(h * 0.94f, 12f * u, 0xF4F8FC, 70f * u);
        }
        void fireGlow() {
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, h * 0.62f, 0, h,
                    Color.argb(0, 255, 140, 60), Color.argb(120, 255, 110, 40),
                    Shader.TileMode.CLAMP));
            cv.drawRect(0, h * 0.62f, w, h, paint);
            paint.setShader(null);
            for (int i = 0; i < 60; i++) {
                float x = rnd.nextFloat() * w;
                float y = h * 0.66f + rnd.nextFloat() * h * 0.32f;
                dot(x, y, (1.4f + rnd.nextFloat() * 2.4f) * u,
                        Color.argb(140 + rnd.nextInt(116), 255, 180, 90));
            }
        }
        void sceneTerbang() {
            moon(w * 0.8f, h * 0.16f, 44f * u, true);
            float[][] cl = {{120,150,190},{400,250,230},{90,360,160},{430,470,200},{180,540,240}};
            for (float[] c : cl) cloud(c[0] * u, c[1] * u, c[2] * u, 0xFFFFFF);
            hills(h * 0.93f, 16f * u, pal[5], 40f * u);
            birds(7, 240f, pal[5]);
            for (int i = 0; i < 5; i++) {
                float y = (210f + i * 52f) * u;
                line(60f * u, y, 190f * u, y - 14f * u, 0xFFFFFF, 3f);
            }
            figure(w * 0.5f, h * 0.42f, 1.25f, -7f, 0x1B2450);
        }
        void sceneJatuh() {
            moon(w * 0.18f, h * 0.14f, 38f * u, true);
            shape(poly(0, h * 0.3f, w * 0.52f, h * 0.52f, w * 0.4f, h, 0, h), pal[4], true);
            shape(poly(w, h * 0.62f, w, h, w * 0.55f, h), pal[5], true);
            cloud(w * 0.72f, h * 0.3f, 190f * u, 0xFFFFFF);
            cloud(w * 0.3f, h * 0.78f, 220f * u, 0xE8E0F5);
            for (int i = 0; i < 8; i++) {
                float x = (270f + i * 26f) * u;
                line(x, 190f * u, x - 16f * u, 330f * u, 0xFFFFFF, 3f);
            }
            figure(w * 0.62f, h * 0.44f, 1.15f, 40f, 0x241238);
        }
        void sceneGurun() {
            sun(w * 0.72f, h * 0.24f, 58f * u);
            hills(h * 0.55f, 42f * u, pal[3], 10f * u);
            hills(h * 0.68f, 48f * u, pal[4], 190f * u);
            hills(h * 0.84f, 36f * u, pal[5], 330f * u);
            cactus(105f * u, h * 0.8f, 1f);
            cactus(440f * u, h * 0.88f, 0.75f);
            for (int i = 0; i < 9; i++) {
                float x = (210f + i * 17f) * u, y = h * 0.9f - i * 7f * u;
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                paint.setColor(col(pal[6], 150));
                cv.drawOval(new RectF(x - 5f * u, y - 3f * u, x + 5f * u, y + 3f * u), paint);
            }
        }
        void cactus(float x, float y, float s) {
            line(x, y, x, y - 86f * s * u, 0x2E6E46, 17f * s);
            Path l = new Path();
            l.moveTo(x, y - 48f * s * u); l.lineTo(x - 30f * s * u, y - 48f * s * u);
            l.lineTo(x - 30f * s * u, y - 76f * s * u);
            linePath(l, 0x2E6E46, 12f * s);
            Path r = new Path();
            r.moveTo(x, y - 62f * s * u); r.lineTo(x + 30f * s * u, y - 62f * s * u);
            r.lineTo(x + 30f * s * u, y - 92f * s * u);
            linePath(r, 0x2E6E46, 12f * s);
        }
        void sceneLaut() {
            moon(w * 0.76f, h * 0.17f, 46f * u, false);
            float[] ys = {0.56f, 0.65f, 0.75f, 0.86f};
            int[] cols = {pal[3], pal[4], pal[4], pal[5]};
            for (int i = 0; i < ys.length; i++) {
                hills(h * ys[i], (15f + i * 4f) * u, cols[i], i * 140f * u);
            }
            for (int i = 0; i < 22; i++) { // pantulan bulan, memendek dan memudar
                float y = h * 0.58f + i * 12f * u;
                float wdt = (16f + rnd.nextFloat() * 34f) * u * (1f - i / 44f);
                float cx = w * 0.76f + (rnd.nextFloat() - 0.5f) * 16f * u;
                linePaint.setColor(col(pal[6], 190 - i * 6));
                linePaint.setStrokeWidth(3f * u);
                cv.drawLine(cx - wdt / 2, y, cx + wdt / 2, y, linePaint);
            }
            float bx = w * 0.34f, by = h * 0.66f;
            shape(poly(bx - 52f * u, by, bx + 52f * u, by, bx + 34f * u, by + 24f * u,
                    bx - 34f * u, by + 24f * u), 0x5E3A24, true);
            line(bx, by, bx, by - 104f * u, 0x3A2A1E, 5f);
            shape(poly(bx + 4f * u, by - 100f * u, bx + 4f * u, by - 8f * u,
                    bx + 48f * u, by - 8f * u), 0xFFF6E8, true);
            shape(poly(bx - 4f * u, by - 88f * u, bx - 4f * u, by - 8f * u,
                    bx - 38f * u, by - 8f * u), 0xFFB4A2, true);
            birds(5, 160f, pal[5]);
        }
        void sceneHutan() {
            moon(w * 0.5f, h * 0.15f, 40f * u, true);
            hills(h * 0.6f, 30f * u, pal[3], 60f * u);
            hills(h * 0.74f, 26f * u, pal[4], 240f * u);
            hills(h * 0.9f, 20f * u, pal[5], 420f * u);
            for (int i = 0; i < 16; i++) {
                pine(rnd.nextFloat() * w, h * (0.62f + rnd.nextFloat() * 0.18f),
                        (60f + rnd.nextFloat() * 50f) * u, pal[4]);
            }
            for (int i = 0; i < 9; i++) {
                pine(rnd.nextFloat() * w, h * (0.92f + rnd.nextFloat() * 0.08f),
                        (120f + rnd.nextFloat() * 70f) * u, pal[5]);
            }
            for (int i = 0; i < 46; i++) {
                float x = rnd.nextFloat() * w;
                float y = h * (0.55f + rnd.nextFloat() * 0.4f);
                dot(x, y, (1.6f + rnd.nextFloat() * 1.8f) * u,
                        Color.argb(120 + rnd.nextInt(136), 255, 226, 138));
            }
        }
        void sceneKota() {
            moon(w * 0.82f, h * 0.14f, 40f * u, true);
            buildings(h * 0.78f, pal[3], 190f * u);
            buildings(h, pal[5], 260f * u);
            line(70f * u, h, 70f * u, h * 0.8f, pal[5], 6f);
            shape(circlePath(70f * u, h * 0.79f, 10f * u), pal[6], true);
        }
        void buildings(float base, int rgb, float maxH) {
            float x = -10f * u;
            while (x < w) {
                float bw = (44f + rnd.nextFloat() * 42f) * u;
                float bh = maxH * (0.45f + rnd.nextFloat() * 0.55f);
                shape(poly(x, base - bh, x + bw, base - bh, x + bw, base, x, base),
                        rgb, style == S_ANIME);
                paint.setStyle(Paint.Style.FILL); paint.setShader(null);
                for (float wy = base - bh + 14f * u; wy < base - 12f * u; wy += 22f * u) {
                    for (float wx = x + 9f * u; wx < x + bw - 9f * u; wx += 17f * u) {
                        if (rnd.nextFloat() < 0.42f) {
                            paint.setColor(col(pal[6], 150 + rnd.nextInt(106)));
                            cv.drawRect(wx, wy, wx + 8f * u, wy + 11f * u, paint);
                        }
                    }
                }
                x += bw + (2f + rnd.nextFloat() * 10f) * u;
            }
        }
        void sceneRumah() {
            moon(w * 0.16f, h * 0.15f, 40f * u, true);
            hills(h * 0.66f, 26f * u, pal[3], 80f * u);
            hills(h * 0.86f, 20f * u, pal[5], 300f * u);
            float hx = w * 0.3f, hy = h * 0.58f, hw = w * 0.42f, hh = h * 0.26f;
            shape(poly(hx, hy, hx + hw, hy, hx + hw, hy + hh, hx, hy + hh), 0xE8DCC8, true);
            shape(poly(hx - 26f * u, hy + 6f * u, hx + hw / 2, hy - hh * 0.62f,
                    hx + hw + 26f * u, hy + 6f * u), 0x8A4A3A, true);
            shape(poly(hx + hw * 0.68f, hy - hh * 0.52f, hx + hw * 0.8f, hy - hh * 0.52f,
                    hx + hw * 0.8f, hy - hh * 0.18f, hx + hw * 0.68f, hy - hh * 0.18f),
                    0x6E5A4A, true);
            for (int i = 0; i < 4; i++) {
                cloud(hx + hw * 0.74f + i * 16f * u, hy - hh * 0.62f - i * 24f * u,
                        (44f + i * 12f) * u, 0xD8DCE8);
            }
            shape(poly(hx + hw * 0.42f, hy + hh * 0.38f, hx + hw * 0.58f, hy + hh * 0.38f,
                    hx + hw * 0.58f, hy + hh, hx + hw * 0.42f, hy + hh), 0x5E3A24, true);
            float[] wins = {hx + hw * 0.12f, hx + hw * 0.7f};
            for (float wx : wins) {
                shape(poly(wx, hy + hh * 0.3f, wx + hw * 0.16f, hy + hh * 0.3f,
                        wx + hw * 0.16f, hy + hh * 0.58f, wx, hy + hh * 0.58f), pal[6], true);
                line(wx + hw * 0.08f, hy + hh * 0.3f, wx + hw * 0.08f, hy + hh * 0.58f,
                        0x5E3A24, 3f);
            }
            pine(w * 0.86f, h * 0.9f, 170f * u, pal[5]);
            pine(w * 0.1f, h * 0.94f, 140f * u, pal[5]);
            shape(poly(w * 0.46f, h, w * 0.54f, h, w * 0.52f, hy + hh, w * 0.48f, hy + hh),
                    0xC8B898, false);
        }
        void sceneBulan() {
            moon(w * 0.5f, h * 0.34f, 105f * u, true);
            for (int i = 0; i < 3; i++) {
                float x = (60f + rnd.nextFloat() * (w / u - 220f)) * u;
                float y = (60f + rnd.nextFloat() * 180f) * u;
                line(x, y, x + 90f * u, y + 44f * u, 0xFFF3C4, 3f);
                dot(x + 94f * u, y + 46f * u, 4f * u, col(0xFFF3C4, 255));
            }
            hills(h * 0.74f, 34f * u, pal[4], 120f * u);
            hills(h * 0.9f, 24f * u, pal[5], 360f * u);
            pine(w * 0.16f, h * 0.94f, 150f * u, pal[5]);
            figure(w * 0.62f, h * 0.82f, 0.62f, 0f, 0x0D1030);
        }
        void sceneHujan() {
            cloud(130f * u, 86f * u, 300f * u, 0x5A6B80);
            cloud(390f * u, 70f * u, 320f * u, 0x5A6B80);
            cloud(260f * u, 140f * u, 340f * u, 0x5A6B80);
            hills(h * 0.84f, 18f * u, pal[5], 200f * u);
            rain(190);
            for (int i = 0; i < 9; i++) {
                float x = (40f + rnd.nextFloat() * (w / u - 80f)) * u;
                float y = h * (0.87f + rnd.nextFloat() * 0.1f);
                float rw = (26f + rnd.nextFloat() * 38f) * u;
                linePaint.setColor(col(0xB8D4EA, 200));
                linePaint.setStrokeWidth(2f * u);
                cv.drawOval(new RectF(x - rw, y - 7f * u, x + rw, y + 7f * u), linePaint);
                linePaint.setColor(col(0xB8D4EA, 140));
                cv.drawOval(new RectF(x - rw * 0.55f, y - 4f * u, x + rw * 0.55f, y + 4f * u),
                        linePaint);
            }
            float ux = w * 0.5f, uy = h * 0.66f;
            Path umb = new Path();
            umb.moveTo(ux - 104f * u, uy);
            umb.arcTo(new RectF(ux - 104f * u, uy - 62f * u, ux + 104f * u, uy + 62f * u),
                    180, 180, false);
            umb.close();
            shape(umb, 0xC65D7B, true);
            line(ux, uy - 58f * u, ux, uy + 64f * u, 0x2E2A3A, 5f);
            figure(ux, uy + 88f * u, 0.95f, 0f, 0x1E2A3A);
        }
        void sceneGunung() {
            sun(w * 0.2f, h * 0.18f, 46f * u);
            shape(poly(-20f * u, h * 0.72f, w * 0.3f, h * 0.3f, w * 0.58f, h * 0.72f), pal[3], true);
            shape(poly(w * 0.34f, h * 0.76f, w * 0.68f, h * 0.24f, w + 20f * u, h * 0.76f), pal[4], true);
            shape(poly(w * 0.68f, h * 0.24f, w * 0.6f, h * 0.36f, w * 0.66f, h * 0.33f,
                    w * 0.71f, h * 0.38f, w * 0.77f, h * 0.35f), 0xFFFFFF, true);
            shape(poly(w * 0.3f, h * 0.3f, w * 0.24f, h * 0.4f, w * 0.3f, h * 0.37f,
                    w * 0.35f, h * 0.42f), 0xFFFFFF, true);
            hills(h * 0.86f, 22f * u, pal[5], 160f * u);
            Path river = new Path();
            river.moveTo(w * 0.52f, h * 0.72f);
            river.cubicTo(w * 0.44f, h * 0.8f, w * 0.58f, h * 0.86f, w * 0.5f, h);
            linePath(river, 0xA8D8EA, 13f);
            for (int i = 0; i < 10; i++) {
                pine(rnd.nextFloat() * w, h * (0.9f + rnd.nextFloat() * 0.1f),
                        (56f + rnd.nextFloat() * 40f) * u, pal[5]);
            }
        }
        void sceneSungai() {
            sun(w * 0.8f, h * 0.16f, 42f * u);
            hills(h * 0.58f, 26f * u, pal[3], 40f * u);
            hills(h * 0.98f, 16f * u, pal[5], 280f * u);
            Path river = new Path();
            river.moveTo(w * 0.46f, h * 0.56f);
            river.cubicTo(w * 0.62f, h * 0.66f, w * 0.34f, h * 0.78f, w * 0.52f, h);
            linePath(river, 0x7FC4DC, 64f);
            linePath(river, 0xB8E4F2, 34f);
            for (int i = 0; i < 12; i++) {
                float x = rnd.nextBoolean() ? rnd.nextFloat() * w * 0.3f
                        : w * 0.68f + rnd.nextFloat() * w * 0.3f;
                pine(x, h * (0.66f + rnd.nextFloat() * 0.32f),
                        (70f + rnd.nextFloat() * 70f) * u,
                        rnd.nextBoolean() ? pal[4] : pal[5]);
            }
        }
        void sceneSawah() {
            sun(w * 0.5f, h * 0.3f, 64f * u);
            float[] ys = {0.56f, 0.66f, 0.77f, 0.89f};
            int[] cols = {pal[3], pal[4], pal[4], pal[5]};
            for (int i = 0; i < ys.length; i++) {
                hills(h * ys[i], 20f * u, cols[i], i * 170f * u);
                for (int j = 0; j < 30; j++) {
                    float x = rnd.nextFloat() * w;
                    float y = h * ys[i] + (6f + rnd.nextFloat() * 38f) * u;
                    line(x, y, x - 4f * u, y - 13f * u, 0xD8E8A8, 2f);
                    line(x, y, x + 4f * u, y - 13f * u, 0xD8E8A8, 2f);
                }
            }
            float gx = w * 0.74f, gy = h * 0.7f;
            shape(poly(gx - 34f * u, gy, gx + 34f * u, gy, gx + 26f * u, gy + 34f * u,
                    gx - 26f * u, gy + 34f * u), 0xC8A878, true);
            shape(poly(gx - 44f * u, gy + 2f * u, gx, gy - 34f * u, gx + 44f * u, gy + 2f * u),
                    0x8A6A3A, true);
        }
        void sceneMalam() {
            moon(w * 0.74f, h * 0.2f, 56f * u, true);
            hills(h * 0.72f, 36f * u, pal[4], 90f * u);
            hills(h * 0.9f, 24f * u, pal[5], 330f * u);
            pine(w * 0.2f, h * 0.96f, 190f * u, pal[5]);
            for (int i = 0; i < 30; i++) {
                float x = rnd.nextFloat() * w;
                float y = h * (0.6f + rnd.nextFloat() * 0.35f);
                dot(x, y, (1.4f + rnd.nextFloat() * 1.6f) * u,
                        Color.argb(100 + rnd.nextInt(141), 255, 226, 138));
            }
        }
    }
}
