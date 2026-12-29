# Dreamify — Arsitektur & Data Lokal

Dokumen sub-agent 2/5. Cakupan: hanya arsitektur teknis dan data lokal.
Konteks pengguna: Faygo, HP vivo 1804 Android 10, penyimpanan sempit, aplikasi
pencatat mimpi Bahasa Indonesia, **offline penuh, tanpa akun, tanpa server**.

Status folder saat dokumen ini ditulis (2026-12-30): `~/workspace/dreamify/`
masih kosong kecuali `.work/ui-contoh/` (kosong). Belum ada file aplikasi,
jadi struktur di bawah adalah usulan dari nol, bukan penimpaan kode yang ada.

---

## 1. Pilihan teknologi: yang paling ringan

### 1.1 Keputusan utama

| Aspek | Pilihan | Alasan |
|---|---|---|
| Bahasa | **Java murni** (Java 8) | Tanpa runtime tambahan. Kotlin menambah `kotlin-stdlib` ±1–2 MB ke APK dan butuh plugin Kotlin saat build; untuk aplikasi sekecil ini tidak ada untungnya. |
| UI | **View bawaan Android** (`android.widget.*`), dibuat dari kode dan/atau XML layout sederhana | Tanpa AndroidX, tanpa Material Components, tanpa AppCompat. Tema pakai `android:Theme.Material.NoActionBar` bawaan sistem (tersedia sejak API 21), jadi tidak perlu library tema sama sekali. |
| Daftar | `ListView` + `BaseAdapter` | Pengganti `RecyclerView` (AndroidX). Untuk ratusan–ribuan mimpi, ListView dengan view-holder sudah cukup. |
| Navigasi | **Satu Activity**, layar diganti dengan `setContentView()` / tukar view di satu `FrameLayout` | Tanpa FragmentX, tanpa Navigation Component. Lihat §9. |
| Database | **SQLite bawaan Android** (`android.database.sqlite`) | Sudah ada di sistem, 0 byte tambahan. Lihat §4. |
| JSON | `org.json` bawaan Android | Untuk ekspor/impor/draft. 0 byte tambahan, tidak perlu Gson/Moshi. |
| Preferensi | `SharedPreferences` bawaan | Untuk pengaturan kecil (tema, urutan daftar). |
| Async | `ExecutorService` satu thread + `Handler` ke main thread | Tanpa coroutines/RxJava. Operasi DB kecil; ini hanya agar UI tidak macet saat pencarian/statistik. |
| Gambar/ikon | Ikon launcher PNG/adaptive-icon XML; ikon di dalam aplikasi pakai teks/karakter atau drawable XML (`<vector>`/`shape`) | Tanpa library gambar (Glide/Picasso tidak dibutuhkan; aplikasi tidak menampilkan foto). |
| Izin (permission) | **Tidak ada sama sekali** | Data di penyimpanan internal, ekspor/impor lewat pemilih file sistem (SAF) yang tidak butuh izin. Ini nilai jual privasi: halaman izin aplikasi kosong. |
| Internet | **Tidak ada** — jangan deklarasikan `INTERNET` di manifest | Bukti teknis aplikasi benar-benar offline; mimpi tidak mungkin terkirim ke mana pun. |

### 1.2 Versi Android

- `minSdkVersion 26` (Android 8.0) — cukup rendah untuk HP lain bila nanti
  dibagikan, tetap dapat API modern yang dibutuhkan (adaptive icon,
  `java.time` bila mau). HP Faygo Android 10 (API 29) jelas tercakup.
  Bila aplikasi murni untuk Faygo sendiri, `minSdk 29` juga sah dan sedikit
  menyederhanakan kode (mis. dark mode sistem `values-night` tanpa cek versi).
  Rekomendasi: **26**, selisih kodenya kecil.
- `targetSdkVersion 29` (Android 10) — disengaja tidak lebih tinggi: di atas
  29 mulai ada kewajiban tambahan (mis. `android:exported` eksplisit di
  target 31+, pembatasan alarm/notifikasi) yang tidak memberi manfaat untuk
  aplikasi offline sideload. Catatan: bila suatu hari mau masuk Play Store,
  target harus dinaikkan mengikuti aturan Play saat itu; kode tidak perlu
  berubah banyak karena tidak memakai API yang dibatasi.
- `compileSdkVersion 29` cukup; memakai `android.jar` API 29.

### 1.3 Ukuran APK perkiraan

Tanpa library apa pun, APK berisi hanya bytecode kelas sendiri + resource:

- Kode Java ±15–25 kelas kecil → DEX puluhan KB.
- Resource: beberapa XML layout/drawable + ikon launcher.
- **Total APK realistis: di bawah 300 KB**, terpasang di bawah 1 MB.
  Bandingkan aplikasi AndroidX+Material+Kotlin yang lazimnya 3–8 MB.
  Ini penting untuk penyimpanan Faygo yang sempit.

### 1.4 Cara build

Dua jalur, pilih satu (keputusan mandor/Faygo, bukan dokumen ini):

1. **Gradle + Android Gradle Plugin** — jalur standar, tapi unduhan pertama
   besar (Gradle + AGP + SDK ratusan MB di mesin build, bukan di HP).
   `build.gradle` tanpa dependensi sama sekali:
   `dependencies { }` kosong. Aktifkan `minifyEnabled true` +
   `shrinkResources true` untuk rilis (R8 bawaan AGP).
2. **Manual tanpa Gradle**: `aapt2 compile/link` → `javac` (classpath
   `android.jar`) → `d8` → `zipalign` → `apksigner`. Paling ringan dan
   transparan, cocok bila build dilakukan di VM/Termux dengan Android SDK
   command-line tools saja. Kekurangannya: skrip build harus dirawat sendiri.

Keduanya menghasilkan APK yang sama ringannya; bedanya hanya kenyamanan
mesin build. Yang penting: **tidak ada dependensi runtime**.

### 1.5 Yang sengaja TIDAK dipakai

- AndroidX (AppCompat, RecyclerView, Room, WorkManager, Navigation) — semua
  kebutuhan sudah dipenuhi API bawaan; Room khususnya hanya membungkus SQLite
  yang bisa ditulis langsung dalam ±200 baris.
- Kotlin/coroutines/Compose — Compose paling berat (runtime + compiler),
  berlawanan dengan tujuan ringan.
- SQLCipher / enkripsi database library — menambah beberapa MB native `.so`.
  Lihat §4.3 untuk alternatif enkripsi bawaan bila nanti dibutuhkan.
- Firebase/analytics/crash reporting — bertentangan dengan offline & privasi.

---

## 2. Model data mimpi

Satu catatan mimpi punya field berikut. Nama field di kode/JSON memakai
Bahasa Indonesia agar mudah dibaca Faygo bila membuka file ekspor; kode enum
memakai huruf kecil tanpa spasi agar stabil walau label tampilan berubah.

| Field | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `id` | integer (SQLite) / string UUID di JSON ekspor | ya | Lihat catatan id di bawah. |
| `judul` | teks | tidak | Boleh kosong; tampilan memakai potongan awal `cerita` bila judul kosong. Maks. ±120 karakter (dipotong di UI, bukan ditolak). |
| `cerita` | teks panjang | **ya** (minimal 1 karakter non-spasi untuk simpan final; draft boleh kosong) | Isi mimpi. Simpan apa adanya termasuk baris baru. |
| `tanggalMimpi` | epoch millis (integer) | ya | Waktu mimpi terjadi / bangun tidur. Default: sekarang saat editor dibuka. Bisa diubah pengguna (mimpi semalam dicatat pagi ini, atau mimpi lama). |
| `tanggalKey` | teks `yyyy-MM-dd` | ya (turunan) | Tanggal lokal dari `tanggalMimpi`, dihitung saat simpan. Kunci pengelompokan kalender & statistik per hari, bebas masalah zona waktu saat query. |
| `emosi` | kode enum teks | tidak | Emosi utama. Daftar kode §2.1. Kosong = belum dipilih. |
| `intensitasEmosi` | integer 1–5 | tidak | 0/null = tidak diisi. Skala: 1 samar … 5 sangat kuat. |
| `orang` | daftar teks | tidak | Nama orang yang muncul. Disimpan sebagai tag bertipe `orang` (§3). |
| `tempat` | daftar teks | tidak | Tempat/latar mimpi. Tag bertipe `tempat`. |
| `simbol` | daftar teks | tidak | Benda/simbol menonjol (mis. "gigi copot", "terbang"). Tag bertipe `simbol`. |
| `buruk` | boolean | ya (default false) | Mimpi buruk / nightmare. |
| `berulang` | boolean | ya (default false) | Mimpi yang pernah dialami sebelumnya / berulang. |
| `sadar` | boolean | ya (default false) | Lucid dream: sadar sedang bermimpi. |
| `dibuatPada` | epoch millis | ya | Pertama kali disimpan. Tidak pernah berubah. |
| `diubahPada` | epoch millis | ya | Terakhir diubah. Sama dengan `dibuatPada` saat baru. |

Catatan id: di SQLite cukup `INTEGER PRIMARY KEY AUTOINCREMENT` (ringan,
urut alami). Untuk ekspor JSON, id integer tidak aman bila file diimpor ke
perangkat lain yang sudah punya data (tabrakan). Solusi v1: JSON ekspor
menyertakan `id` integer apa adanya **hanya sebagai referensi**, dan saat
impor id selalu dibuat baru kecuali mode "timpa semua" (§8.3). Bila kelak
ada sinkronisasi (di luar cakupan sekarang), barulah UUID diperlukan;
menambahkannya sekarang hanya membesarkan data tanpa manfaat.

### 2.1 Kode emosi

Daftar tetap (kode → label Bahasa Indonesia). Simpan **kode**, bukan label,
supaya label boleh diperbaiki tanpa migrasi data:

| Kode | Label |
|---|---|
| `senang` | Senang |
| `tenang` | Tenang |
| `sedih` | Sedih |
| `takut` | Takut |
| `cemas` | Cemas |
| `marah` | Marah |
| `bingung` | Bingung |
| `malu` | Malu |
| `kagum` | Kagum / takjub |
| `rindu` | Rindu |
| `netral` | Netral / biasa saja |
| `campur` | Campur aduk |

Satu emosi utama per mimpi (bukan multi) agar statistik sederhana dan editor
cepat diisi tengah malam. Bila nanti terasa kurang, menambah tabel
`mimpi_emosi` adalah migrasi aditif yang mudah (§8).

### 2.2 Aturan normalisasi tag (orang/tempat/simbol)

- Potong spasi tepi, rapatkan spasi ganda di tengah.
- Simpan bentuk tampil sesuai ketikan pertama pengguna (mis. "Ibu"), dan
  kolom `nama_norm` huruf kecil untuk pencocokan ("ibu" = "Ibu" = " IBU ").
- Maks. ±40 karakter per tag, maks. ±20 tag per tipe per mimpi (batas UI,
  bukan batas database).
- Saran otomatis (autocomplete) dari tag yang pernah dipakai: query
  `SELECT DISTINCT nama FROM tag WHERE tipe=? AND nama_norm LIKE ?` —
  memakai `AutoCompleteTextView` bawaan.

---

## 3. Skema SQLite

Nama berkas: `dreamify.db` di folder database internal aplikasi
(`Context.getDatabasePath()` / `SQLiteOpenHelper` bawaan).

```sql
PRAGMA foreign_keys = ON;

CREATE TABLE mimpi (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    judul            TEXT    NOT NULL DEFAULT '',
    cerita           TEXT    NOT NULL,
    tanggal_mimpi    INTEGER NOT NULL,            -- epoch millis
    tanggal_key      TEXT    NOT NULL,            -- 'yyyy-MM-dd' lokal
    emosi            TEXT,                        -- kode §2.1, NULL = belum dipilih
    intensitas_emosi INTEGER CHECK (intensitas_emosi IS NULL
                                    OR intensitas_emosi BETWEEN 1 AND 5),
    buruk            INTEGER NOT NULL DEFAULT 0 CHECK (buruk   IN (0,1)),
    berulang         INTEGER NOT NULL DEFAULT 0 CHECK (berulang IN (0,1)),
    sadar            INTEGER NOT NULL DEFAULT 0 CHECK (sadar   IN (0,1)),
    dibuat_pada      INTEGER NOT NULL,            -- epoch millis
    diubah_pada      INTEGER NOT NULL,            -- epoch millis
    teks_cari        TEXT    NOT NULL DEFAULT ''  -- gabungan huruf kecil untuk pencarian, §5
);

CREATE INDEX idx_mimpi_tanggal   ON mimpi(tanggal_mimpi DESC);
CREATE INDEX idx_mimpi_key       ON mimpi(tanggal_key);
CREATE INDEX idx_mimpi_emosi     ON mimpi(emosi);

CREATE TABLE tag (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    mimpi_id  INTEGER NOT NULL REFERENCES mimpi(id) ON DELETE CASCADE,
    tipe      TEXT    NOT NULL CHECK (tipe IN ('orang','tempat','simbol')),
    nama      TEXT    NOT NULL,                   -- bentuk tampil
    nama_norm TEXT    NOT NULL,                   -- huruf kecil, untuk cocok/filter
    UNIQUE (mimpi_id, tipe, nama_norm)
);

CREATE INDEX idx_tag_cari ON tag(tipe, nama_norm);
CREATE INDEX idx_tag_mimpi ON tag(mimpi_id);

CREATE TABLE draft (
    id          INTEGER PRIMARY KEY CHECK (id = 1),  -- selalu satu baris
    mimpi_id    INTEGER,                             -- NULL = mimpi baru
    isi_json    TEXT    NOT NULL,                    -- seluruh isi editor, format §7
    disimpan_pada INTEGER NOT NULL
);
```

Keputusan desain skema:

- **Tag sebagai tabel terpisah**, bukan kolom JSON/teks koma: filter
  "semua mimpi ada Ibu", statistik simbol tersering, dan autocomplete jadi
  query SQL biasa yang cepat dan benar. `ON DELETE CASCADE` memastikan tag
  ikut terhapus bersama mimpinya (wajib `PRAGMA foreign_keys=ON` tiap koneksi
  dibuka — di `SQLiteOpenHelper.onConfigure()`).
- **`teks_cari`** adalah kolom denormalisasi: gabungan huruf kecil dari
  judul + cerita + semua nama tag, diperbarui setiap simpan. Pencarian cukup
  satu `LIKE` pada satu kolom (§5). Ukuran data mimpi kecil (teks), jadi
  duplikasi ini tidak berarti. Alternatif FTS4 bawaan Android tersedia,
  tetapi menambah tabel virtual + pemicu sinkronisasi; tidak sebanding untuk
  skala data ini. Bila suatu hari mimpi mencapai puluhan ribu, FTS adalah
  jalur naik kelasnya.
- **Boolean sebagai INTEGER 0/1** dengan `CHECK` — cara standar SQLite.
- **Waktu sebagai epoch millis INTEGER** + `tanggal_key` teks untuk
  pengelompokan hari. Jangan simpan tanggal sebagai teks bebas.
- Tidak ada tabel pengguna/akun — aplikasi satu pengguna, tanpa akun.

---

## 4. Penyimpanan lokal yang aman

### 4.1 Di mana data tinggal

- Database: penyimpanan internal aplikasi (`/data/data/<paket>/databases/`).
  Di Android 10, folder ini hanya bisa dibaca aplikasi itu sendiri
  (sandbox per aplikasi) — aplikasi lain tidak bisa mengintip, tanpa perlu
  izin apa pun.
- **Jangan** simpan di penyimpanan eksternal/`Download`/SD card: bisa dibaca
  aplikasi lain dan ikut terhapus/terlihat di galeri file.
- Manifest: `android:allowBackup="false"` agar isi database tidak ikut
  cadangan `adb backup`/Auto Backup ke cloud. Konsekuensi yang harus
  disampaikan ke Faygo: ganti HP/reset = data hilang **kecuali** ia ekspor
  manual (§4.4). Untuk catatan mimpi yang sangat pribadi, ini pilihan yang
  benar; ekspor manual adalah jalan cadangannya.
- Tidak ada izin, tidak ada `INTERNET` (§1.1) — permukaan serangan minimal.

### 4.2 Keutuhan data

- Setiap simpan mimpi + tag-nya dalam **satu transaksi**
  (`beginTransaction` … `setTransactionSuccessful` … `endTransaction`):
  tidak ada keadaan setengah tersimpan bila aplikasi mati di tengah.
- Mode jurnal: bawaan `DELETE` sudah aman. `WAL` boleh diaktifkan
  (`setWriteAheadLoggingEnabled(true)`) untuk baca-tulis bersamaan yang lebih
  mulus, tapi menambah berkas `-wal`/`-shm`; untuk satu pengguna, bawaan
  sudah cukup. Rekomendasi v1: **bawaan saja**, sederhana.
- `SQLiteOpenHelper` menangani pembuatan & peningkatan versi (§8).

### 4.3 Enkripsi: perlu atau tidak?

v1: **tidak mengenkripsi database**. Alasannya jujur:

- Sandbox Android + kunci layar HP adalah perlindungan utama; enkripsi
  database hanya menambah perlindungan bila HP sudah terbuka/dibobol.
- Library enkripsi (SQLCipher) menambah beberapa MB — melawan tujuan ringan.
- Enkripsi manual per kolom dengan AES-GCM + Android KeyStore memang bisa
  tanpa library (API bawaan sejak API 23), tetapi memutus pencarian `LIKE`,
  filter, dan statistik SQL (semua harus didekripsi di memori), serta risiko
  data hilang permanen bila kunci KeyStore rusak.

Jalan tengah bila Faygo nanti minta kunci aplikasi: **PIN/kunci layar
aplikasi** (gerbang UI, data tetap SQLite biasa) — murah, tidak merusak
query. Enkripsi sungguhan hanya bila ia secara eksplisit memintanya setelah
memahami konsekuensinya. Ini keputusan produk untuk Faygo, dicatat di sini
agar tidak diam-diam diputuskan agen.

### 4.4 Ekspor / impor (cadangan manual)

- Ekspor: tombol "Ekspor cadangan" → `Intent.ACTION_CREATE_DOCUMENT`
  (Storage Access Framework) → pengguna memilih lokasi/nama berkas
  `dreamify-cadangan-YYYYMMDD.json` → aplikasi menulis JSON format §7.
  Tanpa izin penyimpanan.
- Impor: `ACTION_OPEN_DOCUMENT` → baca JSON → validasi `versiSkema` →
  tawarkan dua mode: **Gabung** (semua jadi catatan baru, id dibuat ulang)
  atau **Timpa semua** (hapus isi lama dalam satu transaksi, lalu masukkan).
  Mode timpa wajib konfirmasi dua langkah.
- Berkas ekspor adalah teks JSON biasa (bisa dibaca manusia). Peringatkan di
  UI: berkas ini berisi seluruh mimpi, simpan di tempat aman. Enkripsi berkas
  ekspor dengan kata sandi bisa jadi fitur v2 (AES-GCM bawaan + PBKDF2),
  di luar v1.

---

## 5. Pencarian & filter

Satu fungsi query di lapisan data menerima objek `Filter` dan membangun SQL
berparameter (selalu `?` + `selectionArgs`, **tidak pernah** menggabung teks
pengguna ke string SQL):

```java
class Filter {
    String kataKunci;        // boleh null/kosong
    String emosi;            // kode §2.1, boleh null
    Boolean buruk, berulang, sadar;  // null = tidak difilter
    String tipeTag;          // 'orang'|'tempat'|'simbol', boleh null
    String namaTagNorm;      // pasangan tipeTag
    String dariKey, sampaiKey;       // 'yyyy-MM-dd', boleh null
    int urutan;              // TERBARU | TERLAMA | TERAKHIR_DIUBAH
}
```

- Kata kunci: pecah per kata, tiap kata wajib cocok (`AND`) di `teks_cari`:
  `teks_cari LIKE ? ESCAPE '\'` dengan pola `%kata%` huruf kecil; karakter
  `%`, `_`, `\` dari pengguna di-escape agar dicari harfiah. Karena
  `teks_cari` sudah memuat judul+cerita+tag, satu kolom mencakup semuanya.
- Filter tanda: `buruk = 1` dst. Filter emosi: `emosi = ?`.
- Filter tag: `EXISTS (SELECT 1 FROM tag WHERE tag.mimpi_id = mimpi.id
  AND tipe = ? AND nama_norm = ?)`.
- Rentang tanggal: `tanggal_key BETWEEN ? AND ?` (perbandingan teks
  `yyyy-MM-dd` sama dengan urutan tanggal).
- Urutan bawaan: `tanggal_mimpi DESC, id DESC` (mimpi terbaru di atas;
  mimpi yang dicatat terlambat tetap urut menurut tanggal mimpinya).
- UI: kotak cari di atas daftar, debounce ±300 ms sebelum query; chip/tombol
  filter (Emosi, Buruk, Berulang, Sadar, Bulan ini) membuka dialog pilihan
  bawaan (`AlertDialog`). Query dijalankan di executor latar, hasil
  dikembalikan ke UI lewat `Handler`. Untuk skala data ini query sebenarnya
  cukup cepat di main thread, tetapi pola latar ini mencegah jank dan siap
  bila data membesar.

---

## 6. Kalender & statistik

### 6.1 Kalender

- Layar kalender bulanan: grid 7×6 sel dibangun dari kode (`GridView` +
  adapter, atau `TableLayout` berisi `TextView`). Tanpa library kalender.
- Data satu bulan cukup satu query:
  `SELECT tanggal_key, COUNT(*) AS jml, MAX(buruk) AS ada_buruk
   FROM mimpi WHERE tanggal_key BETWEEN ? AND ? GROUP BY tanggal_key`
  Hasilnya peta `tanggal_key → jumlah`. Sel hari menampilkan titik/angka
  jumlah mimpi; hari dengan mimpi buruk boleh diberi penanda warna berbeda
  (keputusan UI).
- Ketuk hari → daftar mimpi hari itu (memakai `Filter.dariKey = sampaiKey =
  tanggal itu`, layar daftar yang sama). Geser/tombol ‹ › untuk ganti bulan;
  hitung ulang query per bulan (murah).
- Awal pekan Senin (kebiasaan Indonesia); nama bulan/hari Bahasa Indonesia
  dari `SimpleDateFormat("MMMM yyyy", new Locale("id","ID"))` atau array
  nama sendiri agar pasti, tidak tergantung data locale perangkat.

### 6.2 Statistik

Semua dari SQL agregat, tanpa library grafik. Grafik batang sederhana bisa
digambar dengan `View` kustom (`onDraw` + `Canvas.drawRect`) atau baris
`LinearLayout` dengan lebar proporsional — cukup dan ringan.

Query inti:

```sql
-- Total & rentang
SELECT COUNT(*), MIN(tanggal_key), MAX(tanggal_key) FROM mimpi;

-- Mimpi per bulan (12 bulan terakhir untuk grafik)
SELECT substr(tanggal_key,1,7) AS bulan, COUNT(*) AS jml
FROM mimpi GROUP BY bulan ORDER BY bulan DESC LIMIT 12;

-- Sebaran emosi
SELECT emosi, COUNT(*) AS jml FROM mimpi
WHERE emosi IS NOT NULL GROUP BY emosi ORDER BY jml DESC;

-- Tanda
SELECT SUM(buruk), SUM(berulang), SUM(sadar), COUNT(*) FROM mimpi;

-- Orang / tempat / simbol tersering
SELECT nama, COUNT(*) AS jml FROM tag WHERE tipe = ?
GROUP BY nama_norm ORDER BY jml DESC, nama LIMIT 10;

-- Hari berturut-turut mencatat (streak): ambil tanggal_key unik menurun,
-- hitung di kode Java sampai putus. Lebih mudah & benar daripada SQL rumit.
SELECT DISTINCT tanggal_key FROM mimpi ORDER BY tanggal_key DESC;
```

Statistik yang ditampilkan (usulan): total mimpi, mimpi bulan ini, streak
hari mencatat, emosi tersering, % mimpi buruk/berulang/sadar, 5 orang/
tempat/simbol tersering, grafik batang 12 bulan. Semua dihitung saat layar
dibuka; tidak ada tabel statistik terpisah yang harus disinkronkan.

---

## 7. Autosave draft

Masalah yang dicegah: Faygo menulis mimpi panjang tengah malam, aplikasi
tertutup/HP mati, tulisan hilang. Ini fitur kepercayaan utama aplikasi
pencatat.

Mekanisme:

1. Setiap perubahan di editor (teks, emosi, tag, tanda, tanggal) menandai
   draft "kotor" dan menjadwalkan simpan **debounce ±800 ms** setelah
   ketikan terakhir berhenti (satu `Handler.postDelayed` yang di-reset tiap
   perubahan).
2. Draft disimpan sebagai **satu baris** di tabel `draft` (§3): seluruh isi
   editor diserialisasi ke JSON (format sama dengan satu objek mimpi di §8,
   ditambah `mimpiId` bila sedang mengedit mimpi lama, `null` bila baru).
   Tulis dengan `INSERT OR REPLACE` dalam transaksi kecil. SQLite menjamin
   atomik — tidak perlu trik berkas sementara.
3. `onPause()` editor/Activity **memaksa flush** draft saat itu juga (tidak
   menunggu debounce), karena `onPause` adalah jaminan terakhir sebelum
   proses bisa dimatikan sistem.
4. Saat aplikasi dibuka dan ada draft dengan isi tidak kosong:
   - Bila draft untuk mimpi baru → tampilkan pemberitahuan di layar daftar
     ("Ada draf belum disimpan — Lanjutkan / Buang") atau langsung buka
     editor berisi draft (keputusan UI; rekomendasi: pemberitahuan, jangan
     membajak layar).
   - Bila draft untuk mimpi lama → sama, "Lanjutkan" membuka editor mimpi
     itu dengan isi draft (bukan isi lama di tabel `mimpi`).
5. Draft dihapus (`DELETE FROM draft`) hanya setelah: simpan final berhasil,
   atau pengguna memilih "Buang" secara eksplisit. Menekan tombol kembali
   dari editor **tidak** membuang draft.
6. Draft kosong total (semua field kosong) tidak disimpan/dianggap tidak ada,
   agar tidak muncul pemberitahuan hantu.

Catatan: hanya **satu** draft aktif. Untuk aplikasi satu pengguna ini cukup
dan jauh lebih sederhana daripada draft per mimpi; bila pengguna membuka
mimpi lain saat draft ada, UI memperingatkan dulu (simpan/buang draft lama).

---

## 8. Format JSON v1 & migrasi versi data

### 8.1 Contoh format JSON data v1 (ekspor/impor; draft memakai objek mimpi yang sama)

```json
{
  "aplikasi": "Dreamify",
  "versiSkema": 1,
  "dieksporPada": "2026-12-30T00:46:58+07:00",
  "jumlahMimpi": 2,
  "mimpi": [
    {
      "id": 17,
      "judul": "Terbang di atas Banda Neira",
      "cerita": "Aku terbang rendah di atas laut, airnya jernih sekali.\nIbu melambai dari dermaga.",
      "tanggalMimpi": "2026-12-29T05:12:00+07:00",
      "emosi": "kagum",
      "intensitasEmosi": 4,
      "orang": ["Ibu"],
      "tempat": ["Banda Neira", "dermaga"],
      "simbol": ["terbang", "laut jernih"],
      "buruk": false,
      "berulang": true,
      "sadar": true,
      "dibuatPada": "2026-12-29T05:20:31+07:00",
      "diubahPada": "2026-12-29T05:24:02+07:00"
    },
    {
      "id": 18,
      "judul": "",
      "cerita": "Gigi copot satu-satu di depan cermin, tapi tidak sakit.",
      "tanggalMimpi": "2026-12-30T03:40:00+07:00",
      "emosi": "cemas",
      "intensitasEmosi": 3,
      "orang": [],
      "tempat": ["kamar mandi"],
      "simbol": ["gigi copot", "cermin"],
      "buruk": true,
      "berulang": false,
      "sadar": false,
      "dibuatPada": "2026-12-30T03:45:10+07:00",
      "diubahPada": "2026-12-30T03:45:10+07:00"
    }
  ]
}
```

Aturan format:

- Waktu di JSON memakai ISO-8601 dengan offset zona (`+07:00`), **bukan**
  epoch millis: berkas cadangan harus bisa dibaca manusia dan tetap benar
  bila diimpor di zona waktu lain. Di database tetap epoch millis + 
  `tanggal_key`; konversi terjadi di lapisan ekspor/impor. `tanggal_key`
  tidak diekspor — dihitung ulang dari `tanggalMimpi` menurut zona perangkat
  tujuan. (Konsekuensi kecil: mimpi dekat tengah malam bisa bergeser hari
  bila zona tujuan beda; dapat diterima dan jujur secara waktu.)
  Format/parse dengan `SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX")`
  (tersedia sejak API 24; aman di minSdk 26).
- `emosi` boleh `null`; `intensitasEmosi` boleh `null`; daftar tag boleh
  kosong; `judul` boleh string kosong. Field tak dikenal saat impor
  **diabaikan** (toleran ke depan), field wajib yang hilang membuat berkas
  ditolak dengan pesan jelas, bukan crash.
- `versiSkema` adalah versi format JSON, terpisah dari versi database
  (§8.2) dan versi aplikasi. Impor menerima `versiSkema <= 1`; berkas dari
  masa depan (`> 1`) ditolak dengan pesan "cadangan dari versi aplikasi
  lebih baru".

### 8.2 Migrasi versi database

- Versi skema database = `SQLiteOpenHelper` version, mulai **1**, disimpan
  sistem di `PRAGMA user_version`.
- `onUpgrade(db, lama, baru)`: tangga migrasi berurutan, satu langkah per
  versi, semua dalam transaksi bawaan `SQLiteOpenHelper`:
  `if (lama < 2) { ... } if (lama < 3) { ... }` — tidak pernah melompat
  dengan menulis ulang skema dari nol.
- Aturan emas: **migrasi tidak boleh menghapus data pengguna**. Tambah
  kolom/tabel/indeks boleh; ubah arti kolom harus menyalin data lama ke
  bentuk baru. `DROP TABLE` hanya untuk tabel yang isinya sudah dipindahkan
  dan terverifikasi dalam transaksi yang sama.
- Sebelum migrasi berisiko (versi mayor), salin berkas database ke
  `dreamify.db.bak-v<lama>` di folder internal; hapus salinan setelah
  migrasi terbukti sukses dan aplikasi jalan normal. (Salinan ini tetap di
  sandbox internal, tidak mengurangi keamanan.)
- `onDowngrade`: jangan crash; biarkan apa adanya / tampilkan pesan.
  Turun versi aplikasi bukan skenario yang didukung, tapi tidak boleh
  menghapus data.
- Setiap migrasi wajib diuji dengan database versi lama berisi data contoh
  sebelum rilis (buat DB v1, isi, naikkan versi, periksa isi utuh).

### 8.3 Impor sebagai jalur migrasi antar-perangkat

Impor "Gabung" (§4.4) adalah cara pindah HP tanpa akun: ekspor di HP lama,
impor di HP baru. Karena id dibuat ulang saat gabung, tidak ada tabrakan;
duplikat bila berkas yang sama diimpor dua kali adalah tanggung jawab
pengguna (bisa dikurangi kelak dengan deteksi `dibuatPada`+`cerita` sama —
catatan v2, bukan v1).

---

## 9. Struktur kelas & file

### 9.1 Satu Activity vs beberapa Activity

Rekomendasi: **satu Activity** (`MainActivity`), layar-layar sebagai kelas
View/controller yang ditukar di dalam satu `FrameLayout`.

Alasan:

- Tanpa AndroidX, beberapa Activity memang bisa (API bawaan), tetapi data
  antar-Activity harus lewat `Intent` extras/Parcelable dan tiap Activity
  mengulang urusan tema/toolbar/tombol kembali. Untuk 5–6 layar sederhana,
  satu Activity lebih sedikit kode dan lebih sedikit peluang bug.
- Fragment bawaan (`android.app.Fragment`) sudah deprecated sejak API 28;
  jangan dipakai. FragmentX berarti AndroidX — ditolak di §1.
- Tukar view manual: `tampilkanLayar(View)` mengganti isi wadah, tumpukan
  kembali dikelola sendiri (daftar nama layar sederhana) dan ditangani di
  `onBackPressed()`.
- Keadaan layar yang harus selamat dari rotasi/proses dimatikan: draft
  editor sudah aman di SQLite (§7); layar aktif + filter + posisi gulir
  disimpan ringkas di `onSaveInstanceState(Bundle)`. Karena editor menulis
  draft terus-menerus, rotasi di tengah menulis tidak menghilangkan apa pun.

Alternatif beberapa Activity (Daftar/Detail/Editor/Kalender/Statistik)
tetap sah bila tim UI lebih nyaman begitu; lapisan data di bawah tidak
berubah sama sekali. Yang tidak boleh: mencampur keduanya setengah-setengah.

### 9.2 Paket & kelas yang disarankan

Nama paket usulan: `id.faygo.dreamify` (keputusan final Faygo/mandor;
sekali rilis jangan diganti, karena identitas aplikasi di Android).

```
app/src/main/
├── AndroidManifest.xml          (satu Activity, tanpa permission,
│                                 allowBackup=false, label "Dreamify")
├── java/id/faygo/dreamify/
│   ├── MainActivity.java        (wadah layar, tombol kembali, tema)
│   ├── model/
│   │   ├── Mimpi.java           (field §2, POJO biasa + daftar tag)
│   │   ├── Emosi.java           (kode + label §2.1, daftar tetap)
│   │   └── Filter.java          (parameter pencarian/filter §5)
│   ├── data/
│   │   ├── DbHelper.java        (SQLiteOpenHelper, skema §3, migrasi §8.2)
│   │   ├── MimpiRepo.java       (CRUD, pencarian, kalender, statistik,
│   │   │                         draft — semua SQL tinggal di sini)
│   │   └── JsonMimpi.java       (serialisasi/deserialisasi format §8.1,
│   │                             dipakai ekspor, impor, dan draft)
│   ├── layar/
│   │   ├── LayarDaftar.java     (list + cari + filter + pemberitahuan draft)
│   │   ├── LayarDetail.java     (baca satu mimpi, ubah/hapus)
│   │   ├── LayarEditor.java     (tulis/ubah, autosave draft §7)
│   │   ├── LayarKalender.java   (grid bulan §6.1)
│   │   ├── LayarStatistik.java  (angka + grafik batang §6.2)
│   │   └── LayarPengaturan.java (ekspor/impor, tentang, tema)
│   └── ui/
│       ├── AdapterMimpi.java    (BaseAdapter untuk ListView daftar)
│       ├── GrafikBatang.java    (View kustom onDraw untuk statistik)
│       └── Format.java          (tanggal Bahasa Indonesia, potong teks,
│                                 normalisasi tag, escape LIKE)
└── res/
    ├── layout/                  (XML per layar, atau bangun dari kode —
    │                             pilih satu gaya dan konsisten)
    ├── values/strings.xml       (semua teks Bahasa Indonesia di sini,
    │                             jangan hardcode di Java)
    ├── values/colors.xml, values/themes.xml (+ values-night/ untuk gelap)
    └── mipmap-*/ ic_launcher    (ikon; adaptive icon XML untuk API 26+)
```

Prinsip pembagian:

- **Semua SQL hanya di `MimpiRepo`**; layar tidak tahu nama tabel/kolom.
  Layar meminta `repo.cari(filter)`, `repo.statistik()`, dst.
- **`JsonMimpi` satu-satunya** yang tahu format JSON §8.1; ekspor, impor,
  dan draft berbagi kode yang sama sehingga format tidak bisa drift.
- Model `Mimpi` polos tanpa dependensi Android (kecuali mungkin tidak sama
  sekali) agar logika normalisasi/format bisa diuji di JVM biasa.
- Tidak ada lapisan "ViewModel/Repository pattern" formal ala AndroidX;
  `MimpiRepo` + executor latar sudah merupakan pola itu dalam bentuk
  paling ramping.

### 9.3 Tema & tampilan (batas dengan agen UI)

Dokumen ini hanya menetapkan kemampuan teknisnya: tema bawaan
`Theme.Material` dengan warna sendiri di `values/colors.xml`, mode gelap
lewat `values-night/` mengikuti pengaturan sistem (Android 10 punya dark
mode sistem) atau pilihan manual di Pengaturan yang disimpan di
`SharedPreferences`. Warna, tipografi, dan tata letak adalah wilayah
agen UI/UX; arsitektur ini tidak mengunci pilihan apa pun di sana.

---

## 10. Ringkasan keputusan & hal yang menunggu Faygo

Keputusan arsitektur (siap dieksekusi agen berikutnya):

1. Java murni, View bawaan, **tanpa AndroidX/library apa pun**, tanpa
   permission, tanpa `INTERNET`; APK target < 300 KB.
2. `minSdk 26`, `targetSdk 29`; satu Activity, layar ditukar manual.
3. SQLite internal (`dreamify.db`): tabel `mimpi`, `tag`
   (orang/tempat/simbol), `draft`; `allowBackup=false`.
4. Autosave draft satu baris, debounce 800 ms + flush di `onPause`.
5. Pencarian satu kolom `teks_cari` + filter berparameter; kalender &
   statistik dari query agregat; grafik digambar sendiri.
6. Ekspor/impor JSON v1 lewat pemilih file sistem; migrasi DB bertangga
   tanpa menghapus data.

Menunggu keputusan Faygo (jangan diputuskan diam-diam):

- Nama paket final (`id.faygo.dreamify` usulan) dan jalur build
  (Gradle vs manual §1.4) — keputusan mandor/Faygo sebelum kode ditulis.
- Kunci PIN aplikasi: tidak ada di v1 kecuali Faygo minta (§4.3).
- Perilaku draft saat aplikasi dibuka: pemberitahuan (rekomendasi) vs
  langsung membuka editor (§7).
- Satu Activity (rekomendasi §9.1) vs beberapa Activity bila agen UI
  keberatan — lapisan data tidak berubah either way.
