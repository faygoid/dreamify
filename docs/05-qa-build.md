# Dreamify — QA + Kemampuan Build APK di VM (Sub-agent 5/5)

Dicek langsung 2026-12-30. Tidak ada yang diunduh/diinstall. Tidak ada file aplikasi yang diubah.

## 1. Toolchain yang BENAR-BENAR ada

Penting: **tidak ada satu pun di PATH / env bawaan** (`java`, `gradle`, `flutter`, `kotlinc`, `adb`, `ANDROID_HOME`, `JAVA_HOME` semuanya kosong/tidak ditemukan). Semua toolchain tersimpan manual di `~/workspace/tools/` dari proyek sebelumnya, jadi setiap perintah build WAJIB menyetel env sendiri (lihat §3).

| Komponen | Versi persis | Path persis | Status |
|---|---|---|---|
| JDK (Temurin) | OpenJDK **17.0.21+9** (`javac 17.0.21`, termasuk `keytool`) | `/home/hatch/workspace/tools/jdk-17.0.21+9` (319 MB) | Jalan, terverifikasi `java -version` |
| JDK salinan kedua | 17.0.21.1+2 | `/home/hatch/workspace/toolchain/jdk-17.0.21.1+2` (+ `jdk17.tar.gz`) | Cadangan, tidak perlu dipakai |
| Android SDK | platform **android-34** (+ android-34-ext12), build-tools **34.0.0**, platform-tools (adb 1.0.41 / 37.0.3-16887417), cmdline-tools/latest (sdkmanager, avdmanager, lint, apkanalyzer) | `/home/hatch/workspace/tools/android-sdk` (719 MB) | Jalan |
| Android SDK salinan kedua | platform android-34, build-tools 34.0.0, ada `licenses/` | `/home/hatch/workspace/android-sdk` (446 MB) | Cadangan |
| aapt2 | 2.19-10229193 | `.../tools/android-sdk/build-tools/34.0.0/aapt2` | Jalan |
| d8 | D8 8.2.2-dev | `.../build-tools/34.0.0/d8` | Jalan (butuh `java` di PATH) |
| apksigner | 0.9 | `.../build-tools/34.0.0/apksigner` | Jalan (butuh `java` di PATH) |
| zipalign | ada | `.../build-tools/34.0.0/zipalign` | Jalan |
| Gradle | **8.2** | `/home/hatch/workspace/tools/gradle-8.2/bin/gradle` (137 MB) | Jalan di JVM 17.0.21, terverifikasi `gradle -v` |
| Android Gradle Plugin | **8.2.2** | di mirror lokal (bawah) | Cocok dgn Gradle 8.2 + JDK 17 |
| Kotlin plugin | **1.9.22** (+ KSP 1.9.22-1.0.17) | di mirror lokal | Tidak ada `kotlinc` mandiri; Kotlin hanya lewat Gradle plugin |
| Flutter / Dart | — | — | **TIDAK ADA.** Jangan rencanakan Flutter. |
| Mirror Maven lokal | 911 MB | `/home/hatch/workspace/tools/local-maven-mirror/repo` (+ `resolve.py`) | Kunci build offline, lihat §2 |
| Debug keystore | — | `/home/hatch/workspace/tools/keystore/debug.keystore` | Ada; atau buat keystore Dreamify sendiri pakai `keytool` |
| Python / Node | 3.12.3 / v24.22.1 | `/usr/bin/python3`, `/usr/bin/node` | Untuk script bantu |

Sumber daya VM: disk bebas **99 GB**, RAM total ~8 GB tapi sedang ketat (sisa bebas kecil saat dicek) → build pakai `--no-daemon` dan batasi heap Gradle (`org.gradle.jvmargs=-Xmx1536m`) supaya tidak OOM/swap. CPU 4 core (shared 1.5).

Library yang sudah ada di mirror lokal (tidak perlu unduh): appcompat 1.6.1, core-ktx 1.12.0, material 1.11.0, recyclerview 1.3.2, room-runtime 2.6.1, lifecycle-viewmodel-ktx 2.7.0, kotlinx-coroutines-android 1.7.3, kotlin-stdlib 1.9.22. Cek versi persis sebelum menulis `build.gradle`: `ls ~/workspace/tools/local-maven-mirror/repo/<group-path>/<artefak>/`.

**Bukti jalur ini pernah berhasil:** `~/workspace/faydrive/app/build/outputs/apk/debug/app-debug.apk` (22 MB, 13 Des) dibangun dengan kombinasi persis ini (AGP 8.2.2, Kotlin 1.9.22, compileSdk 34, minSdk 26, targetSdk 34). Mitsunime-Android juga memakai wrapper Gradle 8.2 yang sama.

## 2. Jebakan jaringan (penting)

Catatan di `local-maven-mirror/resolve.py`: **jaringan dari proses Java terblokir di sandbox ini**, makanya mirror lokal dibuat — dependensi diunduh pakai `curl` lalu disajikan sebagai repo `file://`. `curl` ke `dl.google.com` hari ini menjawab HTTP 200, tapi itu tidak membuktikan Gradle (Java) bisa. Jadi:

1. `settings.gradle` arahkan `pluginManagement` + `dependencyResolutionManagement` ke `maven { url 'file:///home/hatch/workspace/tools/local-maven-mirror/repo' }` **lebih dulu**, baru `google()`/`mavenCentral()` sebagai cadangan.
2. Kalau ada dependensi yang belum ada di mirror, tambahkan seed-nya ke `resolve.py` dan jalankan dengan `curl` — jangan berharap Gradle mengunduh sendiri, dan jangan unduh SDK/JDK baru.
3. Pilih versi library yang SUDAH ada di mirror (daftar di §1) supaya nol unduhan.

## 3. Jalur build paling ringan yang bisa jalan

### Jalur A (utama, direkomendasikan): Gradle 8.2 + AGP 8.2.2 + Kotlin 1.9.22

```bash
export JAVA_HOME=/home/hatch/workspace/tools/jdk-17.0.21+9
export ANDROID_HOME=/home/hatch/workspace/tools/android-sdk
export PATH="$JAVA_HOME/bin:$PATH"
cd ~/workspace/dreamify
/home/hatch/workspace/tools/gradle-8.2/bin/gradle assembleDebug --no-daemon
# hasil: app/build/outputs/apk/debug/app-debug.apk
```

Catatan: jangan pakai `./gradlew` kecuali wrapper-nya disalin dari proyek lama (faydrive/mitsunime-android, distribusi 8.2) — wrapper akan mencoba mengunduh Gradle, padahal Gradle 8.2 sudah ada. Panggil binary Gradle langsung lebih ringan dan pasti. Untuk rilis yang dipasang Faygo: `assembleRelease` dengan signingConfig sendiri (keystore dibuat sekali pakai `keytool -genkeypair`, simpan di luar repo aplikasi, jangan commit sandinya), atau cukup debug-signed APK bila hanya untuk HP Faygo — tapi tandai jelas, karena ganti keystore nanti = harus uninstall dulu (data mimpi hilang bila belum backup). Keputusan keystore harus diambil sebelum versi pertama dipasang.

Verifikasi APK sebelum kirim (tanpa HP):
```bash
$ANDROID_HOME/build-tools/34.0.0/apksigner verify --print-certs app-debug.apk
$ANDROID_HOME/build-tools/34.0.0/aapt2 dump badging app-debug.apk | head -5   # package, versionCode, sdkVersion, targetSdkVersion
$ANDROID_HOME/build-tools/34.0.0/zipalign -c -v 4 app-debug.apk
```

### Jalur B (cadangan manual, tanpa Gradle): javac + aapt2 + d8 + apksigner

Bisa jalan dengan yang ada, cocok hanya bila aplikasi Java murni tanpa library AndroidX (tanpa Kotlin, tanpa Room/Material — semua itu butuh AAR yang hanya praktis lewat Gradle):

```bash
SDK=/home/hatch/workspace/tools/android-sdk; BT=$SDK/build-tools/34.0.0
$BT/aapt2 compile --dir res -o res.zip
$BT/aapt2 link -o unsigned.apk -I $SDK/platforms/android-34/android.jar \
  --manifest AndroidManifest.xml res.zip --java gen/
javac -source 17 -target 17 -bootclasspath $SDK/platforms/android-34/android.jar \
  -d classes $(find src gen -name '*.java')
$BT/d8 --lib $SDK/platforms/android-34/android.jar --min-api 26 \
  --output dex/ $(find classes -name '*.class')
cd dex && zip -j ../unsigned.apk classes.dex && cd ..
$BT/zipalign -f 4 unsigned.apk aligned.apk
$BT/apksigner sign --ks <keystore> --out dreamify.apk aligned.apk
```

Kesimpulan: **Jalur A adalah jalur nyata** (sudah terbukti di FayDrive, semua komponen + dependensi tersedia offline). Jalur B hanya darurat dan memaksa membuang Kotlin/AndroidX — tidak disarankan untuk Dreamify.

## 4. minSdk / targetSdk untuk vivo Android 10

Android 10 = **API 29**.

- **compileSdk 34** — satu-satunya platform yang terpasang; jangan unduh platform lain.
- **targetSdk 34** — aman di Android 10 (perubahan perilaku targetSdk hanya berlaku di OS yang lebih baru). Konsekuensi yang harus dipatuhi sejak awal: `android:exported` wajib eksplisit di activity ber-intent-filter; backup/ekspor pakai Storage Access Framework (`ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT`), jangan `WRITE_EXTERNAL_STORAGE`; tidak perlu izin notifikasi (API 33+) untuk fungsi inti.
- **minSdk 26** (Android 8.0) direkomendasikan, sama seperti FayDrive: mencakup HP Faygo (29) dengan margin, API modern cukup (java.time, adaptive icon, notification channel), dan tidak ada fitur Dreamify yang butuh API >26. minSdk 29 juga sah bila memang hanya untuk HP Faygo, tapi tidak memberi keuntungan apa pun dan menutup kemungkinan ganti HP lama/berbagi. Hindari API 29+ tanpa cek `Build.VERSION.SDK_INT` (mis. dark mode sistem `isSystemInDarkTheme` API 29, gesture nav inset) — atau bungkus dengan AppCompat.
- `versionCode` naik setiap APK yang dikirim ke Faygo, `versionName` semver (mis. 1.0.0). Nama file kiriman wajib berakhiran `.apk` (aturan Faygo), mis. `Dreamify-1.0.0.apk`.

## 5. Checklist QA Dreamify

Tandai tiap baris lulus/gagal + versi APK + tanggal. Uji di HP Faygo adalah penentu akhir; emulator tidak tersedia (tidak ada system image terpasang, jangan unduh).

### A. Catat / edit / hapus / cari
- [ ] Catat mimpi baru (judul, isi, tanggal, mood/tag/lucid bila ada) → tersimpan, muncul di daftar urut tanggal terbaru.
- [ ] Edit mimpi lama → perubahan tersimpan, tanggal asli tidak berubah kecuali memang diubah pengguna.
- [ ] Hapus mimpi → ada konfirmasi, hilang dari daftar/kalender/statistik, tidak muncul lagi setelah aplikasi ditutup-buka.
- [ ] Hapus semua / data kosong setelah hapus → tampilan kosong yang jelas, bukan layar blank/crash.
- [ ] Cari: kata di judul, kata di isi, huruf besar/kecil beda, kata sebagian, kata tidak ada (hasil kosong jelas), pencarian dikosongkan → daftar penuh kembali.
- [ ] Filter tag/mood/lucid (bila ada) dikombinasikan dengan pencarian.
- [ ] Mimpi sangat panjang (mis. 10.000+ karakter, banyak paragraf, emoji, tanda kutip, baris kosong) → tersimpan utuh, bisa di-scroll, tidak terpotong di daftar/detail/ekspor.
- [ ] Judul kosong / isi kosong / hanya spasi → ditolak dengan pesan jelas atau diberi judul bawaan, tidak crash, tidak tersimpan ganda.
- [ ] Dua mimpi di hari yang sama, mimpi tanggal lampau, mimpi tanggal besok (bila diizinkan/ditolak — perilakunya konsisten).

### B. Autosave draft
- [ ] Menulis lalu tekan Back tanpa simpan → draft tersimpan / ada prompt, tidak hilang diam-diam.
- [ ] Menulis lalu aplikasi di-kill dari recent apps / HP restart → draft muncul kembali saat dibuka.
- [ ] Draft yang sudah disimpan sebagai mimpi tidak muncul lagi sebagai draft (tidak dobel).
- [ ] Edit mimpi lama lalu keluar di tengah → jelas apakah perubahan tersimpan atau dibuang, tidak setengah-setengah.
- [ ] Draft kosong tidak menciptakan entri hantu.

### C. Kalender
- [ ] Hari berisi mimpi ditandai; ketuk hari → daftar mimpi hari itu saja.
- [ ] Pindah bulan maju/mundur, lintas tahun (Des→Jan), Februari tahun kabisat (29 Feb).
- [ ] Hari ini ditandai beda; mimpi yang diedit tanggalnya berpindah tanda kalendernya.
- [ ] Bulan tanpa mimpi sama sekali → kalender tetap tampil normal.

### D. Statistik
- [ ] Data kosong → statistik nol/kosong yang masuk akal, tidak NaN/crash/persen >100%.
- [ ] Satu mimpi saja; banyak mimpi lintas bulan/tahun.
- [ ] Total, rata-rata per minggu/bulan, streak hari beruntun (termasuk streak putus dan streak yang masih berjalan hari ini/kemarin).
- [ ] Persentase lucid/mood/tag jumlahnya cocok dengan hitungan manual dari daftar.
- [ ] Setelah hapus/edit, statistik ikut berubah (tidak basi).

### E. Backup / restore / ekspor
- [ ] Backup ke file lewat pemilih file sistem (SAF) → file benar-benar tertulis, ukuran >0.
- [ ] Restore dari backup itu di instalasi bersih → semua mimpi, tanggal, tag, mood kembali persis (termasuk emoji & mimpi panjang).
- [ ] Restore file rusak: file kosong, file teks acak, JSON terpotong, JSON valid tapi skema salah, backup versi aplikasi lebih baru → pesan error jelas, **data yang ada tidak hilang/tertulis sebagian** (restore gagal = data lama utuh).
- [ ] Restore menimpa vs menggabung: perilakunya sesuai yang dijanjikan UI, ada konfirmasi sebelum menimpa, tidak ada duplikat tak terduga.
- [ ] Ekspor TXT → terbaca rapi di aplikasi teks HP, urutan & tanggal jelas, UTF-8 (emoji/aksen tidak rusak), mimpi panjang utuh.
- [ ] Ekspor/backup saat data kosong → file kosong yang valid atau pesan jelas, bukan crash.
- [ ] Batal di pemilih file (back) → kembali normal, tidak ada file setengah jadi yang diklaim sukses.

### F. PIN / kunci aplikasi (bila ada)
- [ ] Pasang PIN, kunci, buka dengan PIN benar → masuk.
- [ ] PIN salah → ditolak, isi mimpi tidak bocor di layar/recent apps thumbnail.
- [ ] Salah berkali-kali → ada jeda/batas percobaan (bila dirancang), tidak bisa ditebak tanpa batas.
- [ ] Kembali dari background setelah beberapa saat → terkunci lagi sesuai pengaturan; rotasi layar tidak melewati kunci.
- [ ] Lupa PIN: jalur pemulihan sesuai desain (atau peringatan jujur bahwa data tidak bisa dibuka) — jangan sampai Faygo terkunci dari mimpinya sendiri tanpa peringatan di awal.
- [ ] Ganti/hapus PIN butuh PIN lama.

### G. Rotasi & tampilan
- [ ] Rotasi portrait↔landscape di daftar, detail, editor (teks yang sedang diketik tidak hilang), kalender, statistik.
- [ ] Ukuran font sistem diperbesar → teks tidak terpotong/tumpang tindih, tombol tetap bisa diketuk.
- [ ] Mode gelap/terang (sesuai desain) terbaca, kontras cukup.
- [ ] Keyboard muncul tidak menutupi tombol simpan; scroll editor tetap bisa.
- [ ] Daftar sangat banyak (mis. 200+ mimpi) tetap mulus di-scroll di vivo Android 10.

### H. Ketahanan data & siklus hidup
- [ ] Tutup-buka aplikasi, restart HP → data utuh.
- [ ] Update APK versi baru di atas versi lama (keystore sama) → data mimpi tidak hilang.
- [ ] Tanggal/jam HP diubah maju-mundur → urutan & kalender tidak kacau, tidak ada mimpi "dari masa depan" yang error.
- [ ] Storage hampir penuh saat simpan/backup → pesan error jelas, data lama tidak rusak.
- [ ] Izin ditolak (bila meminta izin apa pun) → aplikasi tetap jalan untuk fungsi inti.

### I. Rilis ke Faygo
- [ ] `apksigner verify` + `aapt2 dump badging` lolos; package/versionCode/minSdk/targetSdk sesuai §4.
- [ ] Nama file berakhiran `.apk` + nomor versi; ukuran file wajar untuk kuota/storage HP.
- [ ] Kimberly tes sendiri dulu, kirim hanya bila bersih; klaim "beres" hanya setelah terbukti di HP Faygo.
