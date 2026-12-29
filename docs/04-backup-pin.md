# Dreamify — Desain Backup / Restore / Ekspor / Kunci PIN

> Sub-agent 4/5. Aplikasi Android pencatat mimpi Faygo: **offline, Android 10 (API 29), Bahasa Indonesia.**
> Dokumen ini hanya membahas backup, restore, ekspor TXT, dan kunci PIN. Skema database internal, UI daftar/detail, dan arsitektur umum dibahas dokumen lain — di sini diasumsikan ada entitas mimpi dengan minimal: `id` (UUID string), `title`, `content`, `dreamDate` (tanggal mimpi), `createdAt`, `updatedAt`, `mood` (opsional), `tags[]` (opsional), `isLucid` (opsional).

Prinsip utama:

1. **Data milik user, file milik user.** Backup/ekspor selalu lewat pemilih file sistem (Storage Access Framework). Aplikasi tidak menulis diam-diam ke folder publik, tidak butuh izin storage luas.
2. **Backup ≠ ekspor.** Backup JSON untuk dipulihkan ke Dreamify (mesin-ke-mesin). Ekspor TXT untuk dibaca manusia (tidak bisa di-restore).
3. **PIN adalah kunci layar aplikasi, bukan enkripsi data.** Harus jujur soal ini ke user (lihat §7 dan §9). Jangan mengklaim PIN mengenkripsi mimpi kalau memang tidak.
4. **Tidak ada akun, tidak ada server, tidak ada reset PIN jarak jauh.** Semua konsekuensinya dijelaskan apa adanya di UI.

---

## 1. Format Backup JSON (Berversi)

### 1.1 Nama file yang disarankan

```
dreamify-backup-2026-12-30.json
```

Tanggal lokal saat ekspor (`yyyy-MM-dd`). User bebas mengganti nama di dialog sistem.

### 1.2 Struktur

```json
{
  "app": "Dreamify",
  "version": 1,
  "exportedAt": "2026-12-30T00:46:57+07:00",
  "dreams": [
    {
      "id": "3f9c1e2a-7b4d-4a1f-9e2c-1a2b3c4d5e6f",
      "title": "Terbang di atas Banda Neira",
      "content": "Aku terbang pelan di atas laut, airnya jernih sekali...",
      "dreamDate": "2026-12-29",
      "mood": "senang",
      "tags": ["terbang", "laut"],
      "isLucid": true,
      "createdAt": "2026-12-29T06:15:00+07:00",
      "updatedAt": "2026-12-29T06:20:00+07:00"
    }
  ]
}
```

### 1.3 Aturan field

| Field | Tipe | Wajib | Keterangan |
|---|---|---|---|
| `app` | string | ya | Harus persis `"Dreamify"`. Penanda file ini memang backup Dreamify. |
| `version` | integer | ya | Versi **format backup**, bukan versi aplikasi. Mulai dari `1`. Naik hanya kalau struktur berubah tidak kompatibel. |
| `exportedAt` | string ISO-8601 dengan offset | ya | Waktu ekspor. Untuk info di layar konfirmasi restore, bukan untuk logika. |
| `dreams` | array | ya | Boleh kosong `[]` (backup dari aplikasi yang belum ada isinya tetap valid). |
| `dreams[].id` | string UUID | ya | Stabil seumur mimpi. Kunci deteksi duplikat saat restore. Jangan pernah digenerate ulang saat edit. |
| `dreams[].title` | string | ya | Boleh string kosong kalau user tidak memberi judul. |
| `dreams[].content` | string | ya | Isi mimpi. Boleh kosong secara teknis, tapi UI sebaiknya mencegah mimpi tanpa isi. |
| `dreams[].dreamDate` | string `yyyy-MM-dd` | ya | Tanggal mimpi terjadi (bukan tanggal dicatat). |
| `dreams[].mood` | string \| null | tidak | Nilai bebas dari daftar mood aplikasi, mis. `"senang"`, `"takut"`, `"biasa"`. Restore menerima nilai tak dikenal apa adanya (jangan gagal hanya karena mood baru). |
| `dreams[].tags` | array string | tidak | Default `[]` bila tidak ada. |
| `dreams[].isLucid` | boolean | tidak | Default `false` bila tidak ada. |
| `dreams[].createdAt` | string ISO-8601 + offset | ya | Waktu catatan dibuat. |
| `dreams[].updatedAt` | string ISO-8601 + offset | ya | Waktu terakhir diubah. Dipakai untuk keputusan konflik (lihat §3.3). |

Aturan kompatibilitas:

- **Field tak dikenal diabaikan** (forward-compatible). Versi aplikasi lebih baru boleh menambah field opsional tanpa menaikkan `version`, selama aplikasi lama tetap bisa membaca sisanya dengan aman.
- **`version` lebih tinggi dari yang dikenal aplikasi → restore ditolak** dengan pesan jelas (lihat §3.1), bukan dibaca paksa. Contoh: file `version: 2` dibuka aplikasi yang hanya paham `1`.
- **Yang TIDAK masuk backup:** PIN / hash PIN, pengaturan aplikasi, status kunci. Alasan: backup boleh dipindah ke HP lain; PIN adalah pengaturan perangkat ini, bukan data mimpi. Restore tidak boleh mengubah/menimpa PIN yang sedang aktif. Ini juga mencegah orang yang memegang file backup ikut membawa kredensial kunci.
- Encoding **UTF-8**, tanpa BOM. Tulis dengan indentasi 2 spasi agar tetap bisa dibaca/dicek manusia bila perlu (ukuran file mimpi teks kecil, tidak masalah).
- Batas wajar saat membaca: tolak file > **20 MB** sebelum parsing (mimpi teks tidak akan sebesar itu; file lebih besar hampir pasti salah file / rusak). Angka ini konstanta, mudah diubah.

### 1.4 Contoh Java — menulis backup

```java
JSONObject root = new JSONObject();
root.put("app", "Dreamify");
root.put("version", 1);
root.put("exportedAt", OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));

JSONArray arr = new JSONArray();
for (Dream d : dreams) {
    JSONObject o = new JSONObject();
    o.put("id", d.id);
    o.put("title", d.title);
    o.put("content", d.content);
    o.put("dreamDate", d.dreamDate);              // "yyyy-MM-dd"
    o.put("mood", d.mood == null ? JSONObject.NULL : d.mood);
    o.put("tags", new JSONArray(d.tags));
    o.put("isLucid", d.isLucid);
    o.put("createdAt", d.createdAt);
    o.put("updatedAt", d.updatedAt);
    arr.put(o);
}
root.put("dreams", arr);
String json = root.toString(2); // indent 2 spasi
// tulis 'json' ke OutputStream dari SAF (lihat §5)
```

Catatan: `org.json` sudah bawaan Android, tidak perlu library tambahan — cocok untuk aplikasi offline ringan. Alternatif (Gson/Moshi) boleh, tapi format di atas yang jadi kontraknya, bukan library-nya.

---

## 2. Ekspor TXT (Terbaca Manusia)

Tujuan: dibaca, dibagikan, atau dicetak. **Bukan** untuk restore — dan UI harus menyebut itu agar user tidak mengira TXT bisa dipulihkan.

Nama file disarankan: `dreamify-ekspor-2026-12-30.txt`

Format:

```text
Dreamify — Ekspor Catatan Mimpi
Diekspor: 30 Desember 2026, 00.46 WIB
Jumlah mimpi: 2

==================================================

Terbang di atas Banda Neira
Tanggal mimpi: 29 Desember 2026
Suasana: senang · Lucid dream: ya
Tag: terbang, laut

Aku terbang pelan di atas laut, airnya jernih sekali...

--------------------------------------------------

[Mimpi tanpa judul]
Tanggal mimpi: 27 Desember 2026

Isi mimpi berikutnya...

==================================================
Akhir ekspor Dreamify.
File ini untuk dibaca. Untuk memulihkan data ke aplikasi, gunakan file backup (.json).
```

Aturan:

- Urutan: **terbaru dulu** mengikuti urutan daftar di aplikasi (berdasarkan `dreamDate`, lalu `createdAt`), supaya yang paling baru mudah ditemukan di atas.
- Tanggal ditulis format Indonesia (`d MMMM yyyy`, locale `id-ID`), bukan ISO — ini file untuk manusia.
- Baris `Suasana / Lucid dream / Tag` hanya muncul bila datanya ada. Jangan menulis `null` atau baris kosong menggantung.
- Judul kosong → `[Mimpi tanpa judul]`.
- Isi mimpi ditulis apa adanya, termasuk baris baru dari user. Jangan memotong / meringkas.
- Encoding UTF-8. Pemisah baris `\n` (pembaca teks Android/Windows modern menanganinya; bila ingin ekstra aman untuk Notepad lama bisa `\r\n`, tapi `\n` cukup dan lebih bersih).
- Ekspor semua mimpi. (Ekspor per-mimpi / per-rentang tanggal: fitur lanjutan, tidak wajib v1. Bila ditambah nanti, format per-mimpi di atas dipakai ulang.)

---

## 3. Restore: Validasi dan Perilaku

Alur: user memilih file (§5) → aplikasi membaca & memvalidasi **seluruhnya dulu** → menampilkan ringkasan + pilihan mode → user konfirmasi → baru data ditulis, dalam **satu transaksi database** (semua berhasil atau tidak sama sekali).

### 3.1 Validasi file (sebelum menyentuh database)

Periksa berurutan, berhenti di kegagalan pertama, tampilkan pesan Bahasa Indonesia yang spesifik — jangan pesan generik "terjadi kesalahan":

| # | Pemeriksaan | Pesan ke user bila gagal |
|---|---|---|
| 1 | File bisa dibaca, ukuran ≤ 20 MB | "File terlalu besar untuk backup Dreamify. Pastikan file yang dipilih benar." |
| 2 | Isi adalah JSON valid (parse tidak error) | "File ini rusak atau bukan file backup. Isinya tidak bisa dibaca." |
| 3 | Root adalah object, `app == "Dreamify"` | "File ini bukan backup Dreamify." |
| 4 | `version` ada, integer, `1 ≤ version ≤ versi maksimum yang dikenal` | Bila lebih tinggi: "Backup ini dibuat aplikasi Dreamify yang lebih baru. Perbarui aplikasi dulu, lalu coba lagi." Bila tidak ada/bukan angka: "File backup tidak lengkap (versi format tidak ditemukan)." |
| 5 | `dreams` ada dan berupa array | "File backup tidak lengkap (daftar mimpi tidak ditemukan)." |
| 6 | Setiap item: `id` string non-kosong, `title`/`content` string, `dreamDate`/`createdAt`/`updatedAt` bisa di-parse | "Ada data mimpi yang rusak di dalam file (item ke-N). Restore dibatalkan, data kamu tidak berubah." |
| 7 | Tidak ada `id` ganda **di dalam file itu sendiri** | "File backup berisi data ganda yang tidak wajar. Restore dibatalkan." (atau: ambil yang `updatedAt` paling baru — pilih satu perilaku dan konsisten; rekomendasi: tolak, karena file seperti ini tidak dihasilkan Dreamify normal) |

Prinsip: **satu item rusak = seluruh restore batal.** Jangan restore sebagian diam-diam; user tidak akan tahu mana yang hilang. Pesan selalu menegaskan data saat ini tidak berubah.

Field opsional yang hilang (`mood`, `tags`, `isLucid`) **bukan** kegagalan — pakai default (§1.3). Field tak dikenal diabaikan.

### 3.2 Layar konfirmasi (wajib, sebelum menulis apa pun)

Setelah validasi lolos, tampilkan ringkasan dan **minta pilihan mode**. Contoh isi layar/dialog:

```text
Pulihkan backup?

File: dreamify-backup-2026-12-30.json
Diekspor: 30 Desember 2026, 00.46
Isi file: 42 mimpi
Data di aplikasi sekarang: 10 mimpi
Sudah ada di aplikasi (id sama): 8 mimpi
Baru dari file: 34 mimpi

(•) Gabungkan — tambah yang baru, data sekarang tetap ada
( ) Timpa semua — hapus 10 mimpi sekarang, ganti isi file

[ Batal ]  [ Pulihkan ]
```

- Pilihan bawaan (default terpilih): **Gabungkan**. Mode timpa tidak pernah jadi default.
- Tombol "Pulihkan" untuk mode timpa sebaiknya berwarna peringatan dan/atau meminta konfirmasi kedua: "Yakin? 10 mimpi di aplikasi akan dihapus permanen dan diganti 42 mimpi dari file. Tindakan ini tidak bisa dibatalkan." [Batal] [Ya, timpa]
- Angka-angka di atas dihitung dari perbandingan `id` file vs database — tampilkan apa adanya agar user bisa menilai masuk akal atau tidak sebelum menekan tombol.

### 3.3 Mode Gabung (merge) — perilaku duplikat

Untuk tiap mimpi di file, berdasarkan `id`:

| Kondisi | Tindakan |
|---|---|
| `id` belum ada di database | **Tambah** sebagai mimpi baru. |
| `id` sudah ada, isi identik | Lewati (tidak ada perubahan). |
| `id` sudah ada, isi berbeda, `updatedAt` file **lebih baru** | **Perbarui** data di aplikasi dengan isi file. |
| `id` sudah ada, isi berbeda, `updatedAt` file **lebih lama / sama** | **Pertahankan** data di aplikasi (dianggap lebih baru). Jangan menimpa edit terbaru user dengan backup lama. |

Alasan aturan `updatedAt`: skenario nyata user — backup minggu lalu di-restore ke HP yang sudah berisi edit terbaru; gabung tidak boleh memundurkan data. Aturan ini harus disebutkan singkat di UI, mis. keterangan kecil: "Mimpi yang sama akan memakai versi yang terakhir diubah."

Keterbatasan yang diakui: penghapusan tidak menyebar lewat gabung. Mimpi yang sudah dihapus di aplikasi tapi masih ada di file backup akan **muncul lagi** saat gabung. Ini perilaku wajar untuk format tanpa penanda hapus (tombstone); sebutkan di bantuan/FAQ dalam aplikasi bila ada. (Menambah tombstone = perubahan format, pertimbangan `version: 2` nanti, bukan v1.)

### 3.4 Mode Timpa (replace)

- Hapus **semua** mimpi di database, lalu masukkan seluruh isi file. Dalam satu transaksi: bila di tengah jalan gagal, database kembali seperti sebelum restore.
- PIN dan pengaturan **tidak** ikut tertimpa (§1.3).
- Hanya lewat konfirmasi eksplisit dua tahap (§3.2). Tidak ada jalan pintas.

### 3.5 Setelah restore

Pesan hasil yang jujur dan terhitung, contoh:

- Gabung: "Selesai. 34 mimpi ditambahkan, 5 diperbarui, 3 dilewati karena sudah sama."
- Timpa: "Selesai. Data diganti dengan 42 mimpi dari file backup."

Lalu kembali ke daftar mimpi yang sudah ter-refresh.

### 3.6 Pseudocode restore

```java
// 1) Baca & validasi penuh — belum menyentuh DB
BackupData data = parseAndValidate(inputStream); // lempar RestoreException(pesanID) bila gagal
if (data.version > MAX_KNOWN_VERSION) throw new RestoreException("Backup dari aplikasi lebih baru...");

// 2) Hitung ringkasan untuk layar konfirmasi
Summary s = summarize(data.dreams, db.getAllIds());

// 3) User memilih mode + konfirmasi (UI) — baru eksekusi, satu transaksi
db.runInTransaction(() -> {
    if (mode == REPLACE) {
        db.deleteAllDreams();
        for (Dream d : data.dreams) db.insert(d);
    } else { // MERGE
        for (Dream d : data.dreams) {
            Dream existing = db.getById(d.id);
            if (existing == null) db.insert(d);
            else if (d.updatedAt.isAfter(existing.updatedAt)) db.update(d);
            // selain itu: lewati
        }
    }
});
```

---

## 4. (Cadangan) Enkripsi Backup — Di Luar Cakupan v1

Backup JSON v1 **tidak terenkripsi**: siapa pun yang memegang file bisa membaca isi mimpi. Ini harus disampaikan ke user saat ekspor pertama kali / di keterangan menu, contoh: "File backup berisi catatan mimpimu dalam bentuk yang bisa dibaca. Simpan di tempat aman."

Enkripsi backup dengan kata sandi (mis. AES-GCM, kunci dari PBKDF2) adalah peningkatan yang masuk akal untuk versi berikutnya, tapi menambah risiko nyata: lupa kata sandi backup = backup tidak bisa dibuka selamanya. Jangan ditambahkan setengah-setengah di v1; bila nanti ditambah, naikkan `version` format dan rancang UX-nya tersendiri. Dokumen ini tidak mengklaim backup aman dari pembaca file.

---

## 5. Storage Access Framework (SAF)

Semua baca/tulis file user lewat SAF. Keuntungan di Android 10: **tanpa izin** `READ/WRITE_EXTERNAL_STORAGE`, user memilih sendiri lokasi (Penyimpanan internal, folder Download, Drive, kartu SD, dll.), dan aplikasi hanya mendapat akses ke file yang dipilih itu.

### 5.1 Membuat file (backup JSON & ekspor TXT)

Intent: `ACTION_CREATE_DOCUMENT`

```java
Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
intent.addCategory(Intent.CATEGORY_OPENABLE);
intent.setType("application/json");               // TXT: "text/plain"
intent.putExtra(Intent.EXTRA_TITLE, "dreamify-backup-2026-12-30.json");
startActivityForResult(intent, REQ_CREATE_BACKUP);
```

Di `onActivityResult` / Activity Result API, ambil `Uri` hasil, lalu:

```java
try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
    out.write(json.getBytes(StandardCharsets.UTF_8));
}
```

Catatan:

- Mode `"wt"` (write + truncate) agar bila user memilih file yang sudah ada, isinya diganti bersih, bukan ditempel.
- `EXTRA_TITLE` hanya nama usulan; user bisa mengubah nama & lokasi. Jangan mengasumsikan nama akhir sama.
- User membatalkan dialog (`RESULT_CANCELED`) = tidak melakukan apa-apa, tanpa pesan error. Itu bukan kegagalan.
- Sukses → pesan singkat: "Backup tersimpan." (Nama/lokasi persis dari `Uri` bisa ditampilkan bila mudah diambil via `OpenableColumns.DISPLAY_NAME`, tapi tidak wajib.)
- Gagal menulis (storage penuh, dsb.) → pesan jelas: "Backup gagal disimpan. Coba lagi atau pilih lokasi lain." Jangan menampilkan stack trace ke user.

### 5.2 Membuka file (restore)

Intent: `ACTION_OPEN_DOCUMENT`

```java
Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
intent.addCategory(Intent.CATEGORY_OPENABLE);
intent.setType("application/json");
// Sebagian file manager memberi MIME tidak akurat untuk .json;
// bila file backup tidak muncul di pemilih, longgarkan:
// intent.setType("*/*"); lalu validasi §3.1 yang menyaring.
startActivityForResult(intent, REQ_OPEN_BACKUP);
```

Rekomendasi praktis: mulai dengan `application/json`; bila dari pengujian di HP Faygo file `.json` tidak terpilih/tidak muncul, pakai `*/*` dan andalkan validasi §3.1 (pesan "bukan backup Dreamify" sudah menangani salah pilih file, termasuk bila user memilih file TXT hasil ekspor).

Membaca:

```java
try (InputStream in = getContentResolver().openInputStream(uri)) {
    // baca dengan batas 20 MB (§1.3) — jangan readAllBytes tanpa batas
    String text = readUtf8WithLimit(in, 20 * 1024 * 1024);
    // lanjut validasi §3.1
}
```

- **Tidak perlu** `takePersistableUriPermission` untuk alur sekali pakai ini. Izin persisten hanya bila aplikasi perlu membuka file yang sama lagi nanti tanpa meminta user memilih ulang — tidak dibutuhkan di v1, jangan diambil.
- Jangan menyimpan `Uri` backup sebagai "lokasi backup otomatis". Tidak ada backup otomatis terjadwal di v1; setiap backup adalah tindakan sadar user memilih lokasi. (Ini juga menghindari janji backup yang diam-diam gagal.)

### 5.3 Yang tidak dipakai

- Tidak menulis langsung ke `/sdcard/Download` dsb. (scoped storage Android 10 + rapuh antar-perangkat).
- Tidak meminta izin storage luas.
- Tidak memakai MediaStore untuk file backup/ekspor — itu untuk media, bukan dokumen user.

---

## 6. Kunci PIN

### 6.1 Aturan PIN

- Panjang **4–6 digit**, hanya angka `0–9`.
- Opsional: aplikasi berfungsi penuh tanpa PIN. Mengaktifkan PIN adalah pilihan user di Pengaturan.
- Saat membuat/mengubah PIN: masukkan PIN baru → masukkan ulang untuk konfirmasi → baru disimpan. Ketidakcocokan = ulangi, jangan simpan setengah.
- Mengubah/menonaktifkan PIN **wajib memasukkan PIN lama dulu**.
- Tolak PIN yang terlalu mudah ditebak? Minimal beri peringatan (bukan larangan keras) untuk pola jelas: `1234`, `0000`, `1111`, tanggal lahir tidak bisa dideteksi aplikasi. Rekomendasi v1: peringatan lembut "PIN ini mudah ditebak. Tetap pakai?" [Ganti] [Tetap pakai]. Keputusan akhir user.

### 6.2 Penyimpanan: hash + salt, bukan plaintext

PIN **tidak pernah** disimpan apa adanya, tidak di database mimpi, tidak di backup (§1.3), tidak di log.

Yang disimpan (di `SharedPreferences` khusus / penyimpanan pengaturan aplikasi, mode privat):

| Kunci | Isi |
|---|---|
| `pin_salt` | Salt acak 16 byte (Base64), dibuat baru setiap PIN dibuat/diubah. |
| `pin_hash` | Hasil PBKDF2-HMAC-SHA256 dari PIN + salt (Base64). |
| `pin_iterations` | Jumlah iterasi yang dipakai (agar bisa dinaikkan di versi depan tanpa merusak PIN lama). |
| `pin_enabled` | boolean. |

Parameter rekomendasi:

- Algoritma: **PBKDF2WithHmacSHA256** (tersedia di Android sejak API 26; aman untuk Android 10 / API 29).
- Iterasi: **100.000** (seimbang: terasa instan di HP kelas Faygo, tapi memperlambat tebakan massal bila file pengaturan bocor). Ukur di perangkat nyata; bila membuka kunci terasa lambat > ~0,5 detik, turunkan ke 60.000 dan catat — jangan turun di bawah itu tanpa alasan.
- Panjang kunci turunan: 256 bit.
- Salt: `SecureRandom`, 16 byte, unik per PIN. Salt bukan rahasia; tugasnya membuat hash PIN yang sama berbeda antar-perangkat dan menggagalkan tabel tebakan siap pakai.

Jujur soal batasnya: ruang PIN 4 digit hanya 10.000 kemungkinan. Hash+salt+PBKDF2 melindungi dari pembacaan langsung dan memperlambat tebakan offline, tapi **tidak** membuat PIN 4 digit tak bisa dipecahkan oleh penyerang yang memegang file pengaturan dan punya waktu. PIN 6 digit jauh lebih kuat. Sampaikan ini di UI secara sederhana saat user memilih 4 digit, mis.: "PIN 6 digit lebih aman daripada 4 digit." Jangan menakut-nakuti, jangan pula mengklaim aman mutlak.

### 6.3 Contoh Java — buat & verifikasi PIN

```java
private static final int PIN_ITERATIONS = 100_000;
private static final int PIN_KEY_BITS = 256;

byte[] hashPin(char[] pin, byte[] salt, int iterations) throws Exception {
    PBEKeySpec spec = new PBEKeySpec(pin, salt, iterations, PIN_KEY_BITS);
    SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
    byte[] hash = f.generateSecret(spec).getEncoded();
    spec.clearPassword();
    return hash;
}

// Membuat / mengubah PIN
byte[] salt = new byte[16];
new SecureRandom().nextBytes(salt);
byte[] hash = hashPin(pinChars, salt, PIN_ITERATIONS);
prefs.edit()
     .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
     .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
     .putInt("pin_iterations", PIN_ITERATIONS)
     .putBoolean("pin_enabled", true)
     .apply();
Arrays.fill(pinChars, '\0'); // bersihkan dari memori sebisanya

// Memverifikasi PIN yang dimasukkan
byte[] salt2 = Base64.decode(prefs.getString("pin_salt", ""), Base64.NO_WRAP);
byte[] expected = Base64.decode(prefs.getString("pin_hash", ""), Base64.NO_WRAP);
int iter = prefs.getInt("pin_iterations", PIN_ITERATIONS);
byte[] actual = hashPin(enteredPinChars, salt2, iter);
boolean ok = MessageDigest.isEqual(expected, actual); // perbandingan constant-time
Arrays.fill(enteredPinChars, '\0');
```

Catatan:

- `MessageDigest.isEqual` untuk perbandingan hash (menghindari kebocoran lewat waktu perbandingan).
- PIN ditangani sebagai `char[]` dan dibersihkan setelah dipakai, bukan `String` yang menetap di memori. (Di praktik Android ini usaha terbaik, bukan jaminan — tetap lakukan.)
- Jangan mencatat PIN, hash, atau salt ke log/analytics/crash report. Aplikasi offline: tidak ada analytics, dan log debug harus bersih dari ketiganya.

### 6.4 Pembatasan percobaan (anti tebak-tebakan di layar)

- Salah PIN: pesan "PIN salah." + getar singkat bila diizinkan. Jangan memberi petunjuk digit mana yang benar (memang tidak bisa dari hash).
- Setelah **5 kali salah berturut-turut**: kunci masukan selama **30 detik**, tampilkan hitung mundur. Percobaan salah berikutnya setelah itu: jeda berlipat (30 → 60 → 120 detik, maks 5 menit).
- Hitungan salah & waktu jeda disimpan persisten (bukan hanya di memori), agar menutup-membuka aplikasi tidak mereset jeda. Simpan `pin_failed_count` dan `pin_locked_until` (epoch millis). Perhatikan: jam perangkat bisa diubah user — ini penghalang kasual di layar, bukan keamanan mutlak; cukup untuk tujuan v1.
- PIN benar → reset hitungan salah ke 0.

---

## 7. Perilaku Kunci

### 7.1 Kapan layar PIN muncul

| Kejadian | Perilaku |
|---|---|
| Aplikasi dibuka dari keadaan tertutup (proses baru) dan PIN aktif | Layar PIN dulu, sebelum daftar mimpi terlihat. |
| Aplikasi kembali dari latar belakang setelah **> 1 menit** | Minta PIN lagi. |
| Aplikasi kembali dari latar belakang **≤ 1 menit** (mis. baru saja pindah sebentar) | Tidak minta PIN, langsung lanjut. Menghindari mengganggu user yang cuma cek notifikasi. |
| Rotasi layar / perubahan konfigurasi | Bukan kejadian kunci. Jangan meminta PIN ulang hanya karena layar diputar. |
| Kembali dari dialog SAF (pilih file backup/restore) | Bukan kejadian kunci, selama masih dalam batas 1 menit di atas. Alur backup tidak boleh terputus layar PIN di tengah jalan. |
| Layar perangkat mati lalu dinyalakan, aplikasi masih di depan | Perlakukan sebagai kembali dari latar: aturan 1 menit berlaku sejak aplikasi berhenti terlihat. |

Angka 1 menit adalah bawaan; boleh dijadikan pilihan di Pengaturan nanti ("Minta PIN: langsung / setelah 1 menit / setelah 5 menit"). v1 cukup satu perilaku yang jelas dan konsisten.

Implementasi ringkas: catat waktu saat aplikasi masuk latar (`onStop` level aplikasi / `ProcessLifecycleOwner`), bandingkan saat kembali (`onStart`). Status "sudah terbuka" hanya di memori proses — proses mati = terkunci lagi.

### 7.2 Selama terkunci

- Isi mimpi tidak ditampilkan di balik layar PIN (jangan render daftar lalu menutupinya; tampilkan layar PIN sebagai layar pertama).
- Sembunyikan dari layar aplikasi terakhir (recent apps): set `FLAG_SECURE` pada window saat PIN aktif, atau minimal pada layar PIN dan layar detail mimpi. Efek samping yang harus diketahui: `FLAG_SECURE` juga memblokir screenshot oleh user sendiri. Rekomendasi: aktifkan hanya bila PIN aktif, dan sebutkan di Pengaturan ("Saat PIN aktif, tangkapan layar dimatikan demi privasi."). Bila Faygo keberatan, ini keputusan produk — tapi jangan diam-diam.
- Notifikasi: aplikasi pencatat mimpi offline tidak perlu notifikasi berisi isi mimpi. Jangan pernah menaruh judul/isi mimpi di notifikasi.
- Tombol Kembali di layar PIN saat aplikasi baru dibuka = keluar aplikasi, bukan masuk tanpa PIN.

### 7.3 PIN bukan enkripsi (wajib jujur di UI)

Teks keterangan di Pengaturan, contoh:

> PIN mengunci aplikasi agar orang lain tidak bisa membuka Dreamify di HP ini. PIN tidak mengenkripsi data: file backup tetap bisa dibaca siapa pun yang memegangnya, jadi simpan file backup di tempat aman.

Alasan tidak mengenkripsi database di v1: enkripsi sungguhan (kunci dari PIN / Android Keystore + SQLCipher dsb.) menambah kompleksitas dan risiko kehilangan data permanen bila kunci hilang, untuk ancaman yang di v1 terutama adalah "orang lain membuka aplikasi di HP yang sedang tidak terkunci". Bila kebutuhan naik, itu proyek tersendiri dengan desain pemulihan yang dipikirkan matang — bukan tempelan. Dokumen ini tidak menjanjikannya.

---

## 8. Lupa PIN

Kebenaran yang harus disampaikan **sebelum** user mengaktifkan PIN, bukan sesudah lupa:

> Dreamify tidak memakai akun dan tidak terhubung ke internet. Kalau kamu lupa PIN, tidak ada cara meresetnya — kami pun tidak bisa membukanya untukmu. Satu-satunya jalan adalah menghapus data aplikasi, dan semua catatan mimpi di HP ini akan hilang. Buat backup (.json) secara berkala dan simpan di tempat aman.

Di layar PIN, tautan "Lupa PIN?" membuka penjelasan yang sama + pilihan:

1. **Coba ingat lagi** — kembali ke masukan PIN (dengan jeda §6.4 tetap berlaku).
2. **Hapus data & mulai dari awal** — konfirmasi dua tahap, menyebut akibatnya persis: "Semua mimpi di aplikasi ini akan dihapus permanen. File backup yang pernah kamu simpan di luar aplikasi tidak ikut terhapus dan bisa dipulihkan setelahnya." [Batal] [Ya, hapus semua]

Perilaku hapus data dari dalam aplikasi:

- Hapus seluruh database mimpi + hash/salt PIN + pengaturan, kembali ke keadaan seperti baru dipasang, PIN nonaktif.
- Setelah itu user bisa restore dari file backup JSON yang ia punya (§3) — inilah jalur pemulihan yang sesungguhnya, dan alasan pengingat backup berkala penting.
- User juga selalu bisa menghapus data lewat Pengaturan Android (Aplikasi → Dreamify → Penyimpanan → Hapus data). Aplikasi tidak bisa dan tidak perlu mencegah itu; konsekuensinya sama.

Yang **tidak** disediakan (dan jangan dijanjikan):

- Pertanyaan keamanan ("nama hewan peliharaan?") — lemah, mudah ditebak orang dekat, dan jawabannya ikut tersimpan sebagai rahasia baru.
- Kode pemulihan / PIN cadangan — menambah permukaan serangan dan beban UX; jalur backup file sudah menjadi pemulihan data.
- Reset lewat email/akun — tidak ada akun, aplikasi offline.

Pengingat backup: bila PIN diaktifkan dan belum pernah backup (atau backup terakhir > 30 hari, berdasarkan tanggal backup sukses terakhir yang disimpan lokal), tampilkan pengingat lembut di Pengaturan/beranda: "Kamu memakai PIN. Sudah backup bulan ini?" dengan tombol langsung ke alur backup. Jangan menghalangi pemakaian aplikasi karenanya.

---

## 9. Checklist Keamanan

### Data & file

- [ ] Backup JSON berversi (`app`, `version`, `exportedAt`, `dreams[]`), UTF-8, tanpa PIN/pengaturan di dalamnya.
- [ ] Restore memvalidasi penuh sebelum menulis; satu item rusak = batal total, data lama utuh.
- [ ] Restore selalu lewat layar ringkasan + pilihan Gabung/Timpa; default Gabung; Timpa konfirmasi dua tahap.
- [ ] Gabung memakai `id` + `updatedAt` (versi terakhir diubah yang menang); tidak memundurkan edit terbaru.
- [ ] Tulis restore dalam satu transaksi database.
- [ ] Batas ukuran file restore 20 MB sebelum parsing.
- [ ] Ekspor TXT jelas dilabeli "untuk dibaca, tidak bisa dipulihkan"; backup JSON jelas dilabeli "bisa dibaca siapa pun yang memegang file-nya".
- [ ] Semua file lewat SAF (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`); tanpa izin storage luas; tanpa izin persisten yang tidak perlu; tanpa menulis diam-diam ke folder publik.

### PIN

- [ ] PIN 4–6 digit, opsional, konfirmasi dua kali saat dibuat; ubah/nonaktifkan wajib PIN lama.
- [ ] Disimpan hanya sebagai hash PBKDF2-HMAC-SHA256 + salt acak 16 byte + jumlah iterasi; tidak pernah plaintext.
- [ ] Perbandingan hash constant-time (`MessageDigest.isEqual`); PIN di `char[]` lalu dibersihkan.
- [ ] Jeda percobaan setelah 5× salah, berlipat, persisten antar-buka-tutup aplikasi.
- [ ] Layar PIN sebelum isi terlihat; kunci lagi setelah > 1 menit di latar; proses mati = terkunci.
- [ ] `FLAG_SECURE` saat PIN aktif (dengan keterangan jujur soal screenshot), atau keputusan produk tercatat bila tidak dipakai.
- [ ] Tidak ada judul/isi mimpi di notifikasi, log, atau layar recent apps saat terkunci.
- [ ] UI jujur: PIN = kunci aplikasi, bukan enkripsi; lupa PIN = tidak bisa reset, hanya hapus data; backup berkala adalah jalur pemulihan.

### Umum

- [ ] Tidak ada jaringan: tidak ada akun, sinkronisasi, analytics, atau pengiriman data ke mana pun dalam alur backup/restore/PIN.
- [ ] Pesan error Bahasa Indonesia, spesifik, tanpa stack trace / istilah teknis mentah ke user.
- [ ] Membatalkan dialog file / dialog konfirmasi tidak mengubah data apa pun dan tidak menampilkan error.
- [ ] Diuji di HP Faygo (vivo, Android 10): backup → hapus satu mimpi → restore gabung; restore timpa; file rusak; file bukan backup; file TXT dipilih saat restore; PIN benar/salah/jeda; lupa PIN → hapus data → restore dari backup.

---

## 10. Ringkasan Keputusan

| Topik | Keputusan v1 |
|---|---|
| Format backup | JSON UTF-8, `app`/`version: 1`/`exportedAt`/`dreams[]`, `id` UUID stabil |
| Isi backup | Hanya mimpi. Tanpa PIN, tanpa pengaturan |
| Restore | Validasi penuh → ringkasan → Gabung (default, `updatedAt` menang) / Timpa (konfirmasi 2 tahap) → satu transaksi |
| Ekspor | TXT Bahasa Indonesia terbaca manusia, bukan untuk restore |
| Akses file | SAF saja, user memilih lokasi, tanpa izin storage |
| Enkripsi backup | Tidak di v1; disampaikan jujur; kandidat versi format berikutnya |
| PIN | Opsional, 4–6 digit, PBKDF2-HMAC-SHA256 + salt 16 byte, 100k iterasi |
| Kunci | Saat dibuka + kembali dari latar > 1 menit; jeda setelah 5× salah |
| Lupa PIN | Tidak bisa reset (tanpa akun). Hapus data → restore dari backup file |
