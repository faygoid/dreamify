# Dreamify

Dreamify adalah aplikasi Android pencatat mimpi pribadi untuk Faygo. Begitu bangun, catat mimpimu sebelum hilang, lalu baca lagi kapan pun. Semua data tersimpan hanya di HP: tanpa akun, tanpa internet, tanpa iklan, tanpa pembayaran.

## Fitur

- Catat mimpi cepat: cerita, judul, tanggal, perasaan saat bangun (Tenang, Senang, Cemas, Sedih, Takut, Bingung, Marah, Netral), tanda mimpi buruk / berulang / sadar, orang yang muncul, tempat, dan simbol atau benda yang menonjol.
- Draf tersimpan otomatis saat menulis, jadi catatan tidak hilang kalau aplikasi tertutup.
- Daftar mimpi dengan pencarian judul, cerita, orang, tempat, simbol, dan perasaan, plus saringan tanda Tidak nyaman, Berulang, dan Sadar yang bisa digabung.
- Detail mimpi, ubah, dan hapus dengan konfirmasi.
- Editor berisi tanggal dan jam mimpi (paling atas, berdampingan), judul di bawahnya, lalu cerita mimpi di bawah judul. Jam mimpi bisa diatur lewat pemilih jam 24 jam dan dikosongkan dengan tekan lama. Daftar dan detail menampilkan jam mimpi serta tanggal dan jam dicatatnya. Jam mimpi ikut cadangan JSON/terenkripsi beserta penanda jam terpilih dan zona waktu asalnya, jadi jam dindingnya tidak bergeser saat pindah zona waktu; catatan lama tanpa jam tidak dikarang jamnya.
- Tombol Berikutnya membuka 7 langkah berikon mimpi: bagaimana tidurmu, seberapa jelas mimpimu, bagaimana suasana mimpimu, apakah mimpi ini sadar (lucid), perasaan saat bangun, tanda mimpi, lalu detail orang/tempat/simbol. Lewati mengosongkan jawaban langkah itu, pilihan terpilih bisa diketuk lagi untuk dibatalkan.
- Tiap catatan bisa diberi background preset bawaan (10 preset gradien ber-motif bulan, awan, bintang, gelombang, dan lain-lain, digambar vektor di aplikasi) dari editor atau detail; preset ikut cadangan JSON/terenkripsi dan langsung tampil di HP lain. Pilihan gambar dari galeri sudah dihapus. Background gambar galeri dari versi lama tetap tampil dan bisa diganti preset atau dihapus, tetapi berkasnya di Android/data/id.faygo.dreamify/files/backgrounds tidak ikut cadangan.
- Screenshot tidak dilarang dan pratinjau jendela aplikasi (recent apps) tampil normal.
- Mode gelap dan terang di Pengaturan > Preferensi, berganti dengan animasi circular reveal, pilihan tersimpan.
- Streak di tab Tren (saat ini, terpanjang, 7 hari terakhir) dihitung dari hari mencatat, bukan tanggal mimpi, jadi mengubah tanggal mimpi tidak menaikkan streak.
- Pengaturan berkategori Jurnal, Preferensi, Keamanan, Data, Dukungan & Umpan Balik (Apa yang Baru, FAQ, cara backup/restore, Bagikan info aplikasi, Tentang, Versi), dan Zona Berbahaya. Hapus semua mimpi menyimpan snapshot `dreamify-sebelum-hapus-semua.json` dulu sebelum menghapus.
- Kalender mimpi: tanggal berwarna berarti ada mimpi, ketuk untuk melihatnya.
- Tab Pola: total mimpi, rata-rata per minggu, mimpi bulan ini, hari tercatat, jumlah dan persentase mimpi tidak nyaman/berulang/sadar, tren 6 bulan terakhir, serta perasaan, simbol, orang, dan tempat yang paling sering muncul. Bila catatan di bawah 10, aplikasi mengingatkan polanya belum tentu jelas.
- Satu file data utama di `Android/data/id.faygo.dreamify/files/dreamify.json` berisi semua mimpi dan draf. Salin file itu lewat file manager untuk backup, dan file yang sama bisa dipulihkan lagi. PIN tidak masuk file itu.
- Cadangan terenkripsi kata sandi (AES-GCM) dan cadangan JSON ke file pilihanmu. Draf belum selesai tidak ikut cadangan JSON/terenkripsi; draf hanya ada di file data utama. dan pemulihan dari file cadangan, dengan pilihan Gabungkan atau Timpa. File yang rusak atau bukan cadangan Dreamify ditolak tanpa mengubah data sekarang.
- Ekspor semua mimpi sebagai file TXT yang enak dibaca (bukan untuk pemulihan), termasuk analisis bila ada.
- Analisis mimpiku di detail mimpi: tiga pertanyaan reflektif singkat yang semua boleh dilewati (perasaan terkuat, bagian paling menonjol, kaitan dengan hidup sekarang), layar Sedang menganalisis, lalu hasil bahan refleksi Bahasa Indonesia yang disusun lokal di HP dari isi mimpi, simbol, orang, tempat, emosi, suasana, tanda, dan jawabanmu. Gratis, offline, tanpa akun/API/paywall. Hasil tersimpan bersama mimpi, ikut cadangan JSON/terenkripsi, bisa dibuat ulang, dan bisa dihapus tanpa menghapus mimpi; cadangan lama tetap terbaca.
- Visualisasi mimpi opsional sesudah analisis (atau dari detail): pilih 1 dari 4 gaya Sketsa, Cat air, Anime, Realistis. Gambar digambar prosedural di dalam aplikasi dari kata kunci adegan ceritamu (terbang, jatuh, gurun, laut, hutan, kota, rumah, bulan, hujan, gunung, sungai, sawah, atau langit malam berbintang), bukan AI cloud dan bukan foto. Tampil di detail, bisa ganti gaya, hapus, dan jadikan background catatan. Berkas JPEG tersimpan di Android/data/id.faygo.dreamify/files/visualisasi dan tidak ikut cadangan, tetapi data adegan/gaya/seed ikut cadangan sehingga gambar bisa dibuat lagi persis sama di HP lain.
- Label suasana dan kualitas tidur diperhalus (Sangat menyenangkan, Kurang nyenyak, Nyenyak, Sangat nyenyak); data lama dengan label sebelumnya otomatis terbaca sebagai label baru.
- Kunci PIN opsional 4-6 digit, tersimpan sebagai hash PBKDF2 + salt, bukan PIN asli. Aplikasi terkunci saat dibuka dan setelah lebih dari 1 menit di latar belakang.
- Desain malam lembut ungu/biru gelap dengan ikon vektor bulan dan awan, ramah mata saat baru bangun. Tanpa emoji, semua ikon gambar vektor.
- Saat dibuka, logo Dreamify tampil dulu sebentar (splash) sebelum menu atau layar PIN; ketuk untuk melewati. Tombol, kartu, chip, tab navbar, dan tombol + tengah beranimasi saat ditekan, layar dan dialog berpindah dengan transisi halus. Bila skala animasi sistem dimatikan, logo splash tetap tampil statis sebentar dan animasi lain jadi minimal. Animasi klik, dialog, dan perpindahan layar dibuat lebih pelan agar terasa. Dialog tampil sebagai kartu membulat di tengah layar, bukan memenuhi halaman.

## Cara pasang

1. Unduh `Dreamify.apk`.
2. Ketuk file-nya di HP, izinkan pemasangan dari sumber ini bila diminta Android.
3. Buka Dreamify, ketuk tombol + Catat di tengah navbar bawah.

Syarat: Android 6.0 (API 23) ke atas, termasuk vivo Android 10. Catatan: PIN dan cadangan terenkripsi butuh Android 8.0 (API 26) ke atas.

## Cadangan dan pemulihan

- Cara paling gampang: salin `Android/data/id.faygo.dreamify/files/dreamify.json` lewat file manager ke folder lain. Atau buka tab Atur, ketuk "Cadangan JSON", pilih folder tujuan. Simpan file itu di tempat aman, misalnya folder unduhan, kartu memori, atau kirim ke penyimpanan awanmu sendiri.
- Untuk memulihkan: tab Atur, "Pulihkan cadangan", pilih file JSON-nya, lalu pilih Gabungkan (disarankan) atau Timpa.
- Cadangan JSON dan file data utama tidak terenkripsi dan bisa dibaca siapa pun yang memegang file-nya. PIN hanya mengunci aplikasi, bukan file. Cadangan terenkripsi hanya bisa dibuka dengan kata sandinya. Snapshot sebelum hapus semua juga tidak terenkripsi.
- PIN yang lupa tidak bisa direset karena tidak ada akun. Jalan satu-satunya adalah menghapus data aplikasi lalu memulihkan dari file cadangan. Karena itu buat cadangan sebelum mengaktifkan PIN.

## Membangun dari kode sumber

Teknologi: Java native Android tanpa AndroidX dan tanpa Gradle, satu Activity, satu file data JSON di Android/data/id.faygo.dreamify/files/dreamify.json, dengan cermin internal sebagai jaring pengaman.

Butuh JDK 17 dan Android SDK (platform android-34, build-tools 34.0.0), lalu:

```bash
export ANDROID_HOME="$HOME/workspace/tools/android-sdk"  # sesuaikan
export DREAMIFY_KS_PASS="kata sandi keystore lokalmu"
./build.sh
```

Hasilnya `Dreamify.apk` di folder proyek, ditandatangani kunci lokal `dreamify-debug.keystore` yang dibuat otomatis bila belum ada dan TIDAK ikut dibagikan dalam ZIP/repo (simpan kunci itu baik-baik, update berikutnya harus memakai kunci yang sama; hanya untuk pemasangan pribadi, bukan rilis Play Store).

## Struktur proyek

- `app/src/main/java/id/faygo/dreamify/MainActivity.java` - seluruh aplikasi
- `app/src/main/java/id/faygo/dreamify/DreamArt.java` - mesin visualisasi mimpi prosedural 4 gaya
- `app/src/main/AndroidManifest.xml` - identitas aplikasi `id.faygo.dreamify`, versi 1.5.0
- `app/src/main/res/drawable/` - ikon vektor (bulan, awan, kalender, grafik, kunci, dan lain-lain)
- `app/src/main/res/values/styles.xml` - tema malam
- `build.sh` - skrip build APK

## Catatan jujur

- Analisis mimpi adalah bahan refleksi yang disusun lokal di HP dari catatanmu dan jawaban pertanyaan reflektif, bukan ramalan, bukan diagnosis, dan bukan tafsir pasti. Arti mimpi bersifat pribadi; tab Pola hanya merangkum catatanmu sendiri.
- File data utama bisa dibaca lewat file manager tanpa PIN dan ikut terhapus saat aplikasi di-uninstall atau datanya dibersihkan, jadi tetap buat cadangan terpisah.
- Data hanya ada di HP ini. Kalau HP hilang atau aplikasi dihapus tanpa file cadangan, mimpi ikut hilang.
- APK ini ditandatangani kunci debug untuk pemasangan pribadi, belum diuji di Play Store.

## Kontributor

[![Kimberly](https://github.com/faygoid.png?size=64)](https://github.com/faygoid)
[![Glenn](https://github.com/jettfay.png?size=64)](https://github.com/jettfay)
[![Wazowski](https://github.com/fayvoid.png?size=64)](https://github.com/fayvoid)

- [Kimberly (faygoid)](https://github.com/faygoid) - fondasi aplikasi, data, backup/restore, QA, build
- [Glenn (jettfay)](https://github.com/jettfay) - fitur saring tanda mimpi, statistik pola, jam mimpi catatan v1.4, splash logo, dan animasi klik
- [Wazowski (fayvoid)](https://github.com/fayvoid) - riset dan desain Dreamify
