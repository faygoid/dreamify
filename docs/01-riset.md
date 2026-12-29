# Riset Dreamify — DreamApp dan Aplikasi Jurnal Mimpi Sejenis

Tanggal riset: 30 Desember 2026
Konteks produk: aplikasi Android pencatat mimpi untuk Faygo, Bahasa Indonesia, vivo Android 10, **tanpa akun, tanpa internet, tanpa iklan, tanpa paywall**, ringan dan privat.

> Catatan hak cipta: riset ini hanya mengambil pola fitur dan UX dari halaman publik. Tidak ada aset, ikon, tangkapan layar, atau teks pemasaran DreamApp/aplikasi lain yang disalin untuk dipakai di Dreamify. Semua nama fitur, label, dan kalimat di aplikasi harus ditulis sendiri.

---

## 1. Ringkasan temuan

Pasar aplikasi mimpi terbelah jadi tiga kubu:

1. **Kubu tafsir AI + langganan** — DreamApp, Dream Journal Ultimate, Dreamlusive, Elsewhere, DreamAI. Nilai jualnya analisis AI, gambar AI, kamus simbol, bahkan konsultasi psikolog dan komunitas berbagi mimpi. Jurnalnya sendiri sering hanya pintu masuk ke paywall. Kubu ini **tidak cocok** untuk Dreamify: butuh internet/akun, biaya, dan tafsir otomatis berisiko disajikan seolah pasti.
2. **Kubu jurnal privat offline** — Lucidity (mode bawaan di perangkat, tanpa akun, PIN, ekspor), Awoken (jurnal + PIN + pola kata, data lokal), Dream Records (offline-first, rekaman suara satu ketuk, kalender, ekspor ZIP). Kubu ini paling dekat dengan kebutuhan Dreamify.
3. **Kubu latihan lucid dream** — Lucidity, Oniri, Awoken: pengingat reality check, teknik MILD/WILD/WBTB/SSILD, alarm, suara pengantar tidur. Berguna, tapi bukan inti pencatat mimpi; layak ditunda.

Kesimpulan: Dreamify sebaiknya meniru **disiplin jurnalnya** kubu 2 (cepat, privat, bisa diekspor), bukan **mesin tafsirnya** kubu 1. Keunggulan yang bisa dijanjikan dengan jujur: buka langsung catat, semua gratis, semua di HP, tidak ada yang dikirim ke mana pun.

Pola yang muncul di hampir semua aplikasi yang dinilai baik:

- Catat dalam hitungan detik begitu bangun, sebelum ingatan hilang; suara/voice-to-text dan kata kunci fragmen sama-sama diakui sah.
- Emosi, orang, tempat, dan simbol ditandai (tag) agar pola berulang terlihat.
- Kalender + statistik sederhana (streak, tren, tag terbanyak) untuk melihat pengulangan — inilah cikal bakal "tanda mimpi" (dream sign).
- Kunci PIN/biometrik, pencarian, dan ekspor/backup adalah fitur kepercayaan; aplikasi yang mengunci ekspor di balik bayaran dikritik.
- Pengingat pagi yang lembut membantu kebiasaan, tapi tidak boleh mengganggu.

---

## 2. Perbandingan singkat aplikasi yang diriset

| Aplikasi | Fokus utama | Jurnal | Privasi/akun | Yang relevan untuk Dreamify | Yang ditolak untuk Dreamify |
|---|---|---|---|---|---|
| **DreamApp** | Tafsir AI personal, kamus simbol, chat AI, gambar AI, komunitas Explore, konsultasi psikolog | Ada, termasuk perasaan saat bangun | Akun + cloud, freemium/langganan | Urutan "bangun → catat perasaan → refleksi"; pengakuan bahwa makna mimpi tidak universal | AI, terapis, komunitas, paywall, ketergantungan internet |
| **Lucidity** | Jurnal privat + program lucid + tafsir AI | Gratis tanpa batas, ketik/suara-ke-teks, tag orang/tempat/emosi/simbol | Di perangkat secara bawaan, tanpa akun, offline, PIN/Face ID, ekspor; sync opsional | Model privasi terbaik; kalender, streak, statistik, pencarian/filter, tema gelap malam | Program lucid 7 modul, tafsir AI, roda emosi kompleks (versi sederhana cukup) |
| **Oniri** | Jurnal detail + audio malam + lucid | Tag manual emosi/simbol/konteks, widget layar utama, rekaman+transkripsi | Akun + sync terenkripsi, Premium untuk tafsir/suara | Widget catat cepat, pengingat pagi, ekspor PDF/CSV/TXT, kunci kode sandi | Akun, soundscape/binaural, alarm pintar, langganan |
| **Dream Journal Ultimate** | Jurnal + tafsir AI + dinding mimpi publik | Tag, pencarian, streak, pengingat pagi, PIN/sidik jari | Sync akun; ekspor dilaporkan berbayar | "Catat dalam hitungan detik", pola simbol/emosi berulang | Dream Wall publik, AI artwork, ekspor berbayar |
| **Awoken** | Alat lucid Android lama | Jurnal PIN, daftar bisa dicari, speech-to-text berkelanjutan, notifikasi pagi senyap | Data lokal, backup cloud opsional | Pola kata/hashtag terbanyak, PIN, pengingat pagi senyap, izin minimal | Reality check acak, totem sound, achievement, tema gelap berbayar |
| **Dreamlusive** | Analisis AI mendalam + laporan pola | Suara-ke-teks, backdate via kalender, skor recall, multi-bahasa | Premium untuk analisis/laporan | Backdate, skor kejelasan ingatan, laporan mingguan/bulanan (versi lokal sederhana) | Kartu koleksi, arketipe Jungian otomatis, visualisasi AI |
| **DreamAI** | Jurnal + kamus simbol + analisis AI + ahli | Orang/perasaan/warna/tag/tafsir sendiri, pencarian, favorit | Offline untuk jurnal, sync akun; tersedia Bahasa Indonesia | Ekspor PDF + backup/restore gratis, kunci kata sandi, statistik+kalender, baca-keras offline | Tafsir ahli berbayar, kamus simbol generik |
| **Dream Records** (proyek kecil) | Jurnal suara offline-first Android 10+ | Rekam satu ketuk tombol mikrofon besar, deteksi senyap, tag berwarna, kalender, ringkasan per malam | Lokal penuh, tanpa sync server, backup ZIP (audio+transkrip+tag YAML) | Bukti pola offline Android 10 realistis; ekspor ZIP; pengelompokan per malam | Transkripsi AI via API key pihak ketiga |

Pelajaran lintas aplikasi: yang membuat orang bertahan mencatat bukan tafsirnya, melainkan **kecepatan menangkap** dan **kemampuan melihat pola sendiri** dari catatan yang menumpuk.

---

## 3. Fitur wajib v1 (P0)

Prinsip pemotong: kalau fitur tidak membantu "menangkap mimpi sebelum hilang" atau "menemukan lagi mimpi lama", fitur itu bukan v1.

### 3.1 Menangkap mimpi
- [ ] Buka aplikasi langsung ke daftar mimpi dengan tombol **Catat Mimpi** besar yang selalu terlihat (FAB), atau langsung editor bila belum ada catatan hari ini. Tanpa onboarding berhalaman-halaman, tanpa login, tanpa splash lama.
- [ ] Editor satu kolom teks besar: tulis bebas, fragmen/kata kunci saja sah. Judul **opsional** (boleh dikosongkan; daftar menampilkan potongan isi).
- [ ] **Autosave draf**: setiap ketikan tersimpan otomatis (debounce singkat). Aplikasi ditutup/dibunuh sistem/HP mati → draf kembali utuh saat dibuka lagi. Ini fitur terpenting setelah editor itu sendiri.
- [ ] Tanggal mimpi terisi otomatis (tanggal bangun), bisa diubah (backdate) lewat pemilih tanggal sederhana. Jam bangun opsional.
- [ ] Banyak mimpi dalam satu malam = banyak entri pada tanggal yang sama, urut waktu catat. Jangan paksa satu entri per hari.
- [ ] Entri khusus **"Tidak ingat mimpi"** satu ketuk: tetap tercatat sebagai hari yang diisi (membantu kebiasaan dan statistik recall) tanpa memaksa mengarang.
- [ ] Mode fragmen: penanda "hanya fragmen" agar catatan sepotong tidak terasa gagal.

### 3.2 Mengelola dan menemukan lagi
- [ ] Daftar kronologis terbalik (terbaru di atas), dikelompokkan per tanggal, kartu ringkas: tanggal, judul/potongan isi, chip emosi/tag, penanda jenis (lucid/mimpi buruk/berulang).
- [ ] Detail entri: baca nyaman, edit, hapus (dengan konfirmasi + urungkan/undo sebentar bila memungkinkan), favorit/bintang.
- [ ] **Pencarian teks penuh** (judul + isi + tag) yang cepat dan offline.
- [ ] Filter sederhana: jenis mimpi, emosi, tag, favorit, rentang tanggal. Filter bisa digabung seperlunya, tapi UI-nya chip, bukan formulir rumit.

### 3.3 Penanda ringan (detail opsional, sesudah teks aman)
- [ ] Emosi multi-pilih dari chip Bahasa Indonesia (lihat §6).
- [ ] Jenis mimpi: Biasa / Sadar (lucid) / Mimpi buruk / Berulang / Fragmen / Tidak ingat.
- [ ] Kejelasan ingatan 1–5 (sangat samar → sangat jelas), satu ketuk.
- [ ] Tag bebas dengan saran otomatis dari tag yang pernah dipakai (autocomplete), agar ejaan konsisten ("ibu" vs "Ibu" tidak jadi dua tag).
- [ ] Semua detail ini **boleh dilewati**; tombol Simpan selalu aktif sejak ada satu karakter teks (atau entri "tidak ingat").

### 3.4 Kalender dan statistik dasar
- [ ] Kalender bulanan dengan titik/warna penanda hari berisi mimpi; ketuk hari → daftar mimpi hari itu; bisa geser bulan.
- [ ] Statistik ringkas: total mimpi, mimpi bulan ini, hari tercatat, streak saat ini, jumlah lucid/mimpi buruk, emosi terbanyak, tag terbanyak.
- [ ] Grafik batang sederhana 7/30 hari terakhir (jumlah entri per hari) — digambar sendiri, tanpa pustaka grafik berat.

### 3.5 Keamanan dan data
- [ ] Semua data lokal (SQLite/Room). **Tanpa izin INTERNET sama sekali** — ini janji privasi terkuat dan bisa dibuktikan dari daftar izin aplikasi.
- [ ] PIN opsional 4–6 digit untuk membuka aplikasi (lihat §9).
- [ ] Ekspor + impor/backup lokal (lihat §8). Tanpa ini, jurnal bertahun-tahun bisa hilang bersama HP.
- [ ] Tema gelap redup sebagai bawaan (dipakai tengah malam), ukuran huruf mengikuti pengaturan sistem, target sentuh besar.
- [ ] Bahasa Indonesia penuh, label jelas, tanpa istilah Inggris yang tidak perlu (lucid boleh ditulis "sadar (lucid)").

### 3.6 Pengingat (kecil, opsional)
- [ ] Pengingat pagi lokal opsional: satu notifikasi senyap pada jam pilihan "Sudah bangun? Catat mimpimu selagi ingat." Ketuk notifikasi → langsung editor. Bisa dimatikan total; bawaan mati atau ditanyakan sekali dengan sopan.
- [ ] Catatan vivo/Android 10: notifikasi terjadwal bisa dibunuh penghemat baterai OEM. Jangan jadikan pengingat fitur yang dijanjikan mutlak; tampilkan petunjuk singkat mengizinkan aplikasi berjalan di latar bila pengingat diaktifkan.

---

## 4. Fitur tunda (bukan v1)

Diurutkan dari yang paling mungkin naik kelas:

**v1.1 / berikutnya (nilai tinggi, usaha sedang):**
- Rekaman suara lokal satu ketuk (audio tersimpan di HP, diputar lagi, dilampirkan ke entri) — sangat membantu saat setengah tidur, tapi menambah izin mikrofon, pengelolaan berkas audio, dan ukuran backup. Speech-to-text bawaan Android di vivo Android 10 umumnya bergantung layanan Google/internet dan akurasi Bahasa Indonesia tidak terjamin; jangan janjikan transkripsi offline. Bila ditambah: rekam dulu, teks menyusul manual.
- Widget layar utama / pintasan aplikasi (app shortcut) "Catat mimpi" — pola Oniri; murah dan berguna, tapi sesudah alur inti stabil.
- Halaman per tag ("atlas pribadi"): berapa kali muncul, pertama/terakhir, mimpi terkait, tag yang sering muncul bersamaan. Inilah versi jujur dari "kamus mimpi pribadi" Lucidity/Temenos tanpa tafsir karangan.
- Tanda mimpi otomatis: tag yang muncul ≥3 kali ditandai sebagai tanda berulang; bisa disematkan manual.
- Lampiran gambar/sketsa sederhana per entri.
- Ekspor PDF rapi untuk dibaca/dicetak; ekspor Markdown per entri.
- Biometrik (sidik jari) sebagai pengganti ketik PIN, bila perangkat mendukung.
- Pengingat reality check siang hari (opsional, bisa dimatikan) bagi yang ingin latihan lucid.
- Laporan ringkas mingguan lokal: jumlah, emosi dominan, tag naik daun — dihitung di perangkat, tanpa AI.

**Tunda jauh / mungkin tidak pernah:**
- Tafsir AI, chat AI, gambar AI dari mimpi (butuh internet/biaya; risiko makna disajikan pasti).
- Kamus simbol generik ("ular artinya…") — bertabrakan dengan prinsip tidak mengarang makna; konteks pribadi jauh lebih jujur. Apalagi untuk Faygo, tafsir mimpi menyentuh wilayah agama; aplikasi tidak boleh berpura-pura tahu.
- Konsultasi psikolog/ahli, komunitas/dinding mimpi publik, berbagi ke feed.
- Program latihan lucid lengkap (MILD/WILD/WBTB/SSILD), alarm pintar, suara pengantar tidur/binaural, deteksi fase tidur.
- Akun, sinkronisasi cloud, multi-perangkat.
- Gamifikasi berat (lencana, kartu koleksi, level), fase bulan, pelacakan tidur sensor.
- Baca-keras (TTS) — murah sebenarnya karena memakai mesin perangkat, tapi bukan inti; naikkan hanya bila diminta.

---

## 5. Pola UX catat-cepat begitu bangun

Dasar perilakunya: ingatan mimpi memudar dalam hitungan menit; keadaan setengah sadar sesudah bangun (sleep inertia) membuat mengetik rapi itu berat. Literatur jurnal mimpi dan aplikasi terbaik sepakat: tangkap fragmen dulu, rapikan belakangan; konsistensi harian 1 menit mengalahkan sesi panjang sesekali; ingatan biasanya membaik dalam 2–3 minggu pencatatan rutin.

Pola yang diterjemahkan ke Dreamify:

1. **Nol penghalang.** Dari ikon ke kursor berkedip maksimal 2 ketukan. Tidak ada login, iklan pembuka, pop-up rating, atau pertanyaan "bagaimana tidurmu?" sebelum kolom teks. Bila PIN aktif, layar PIN adalah satu-satunya gerbang dan harus sangat cepat (pad angka besar, langsung terbuka pada digit terakhir yang benar).
2. **Satu kolom, langsung fokus.** Editor membuka dengan keyboard naik dan kursor di kolom isi. Placeholder menenangkan, misalnya: "Tulis apa pun yang kamu ingat — sepotong pun cukup."
3. **Fragmen itu sah.** Teks bantuan kecil: kata kunci, gambar, rasa, atau nama orang saja sudah cukup; bisa dilengkapi nanti. Tombol "Tidak ingat" setara martabatnya dengan tombol simpan.
4. **Simpan tidak pernah terkunci.** Tidak ada kolom wajib selain isi (atau pilihan tidak ingat). Judul, emosi, tag, kejelasan semuanya sesudahnya — pola "detail sebagai langkah kedua" (progressive disclosure): sesudah Simpan, tawarkan lembar detail opsional "Tambahkan penanda?" yang bisa ditutup dengan satu geseran/ketukan "Nanti saja".
5. **Autosave diam-diam.** Indikator kecil "Draf tersimpan" cukup; jangan ada dialog "buang perubahan?" yang membuat orang takut keluar. Keluar dari editor = draf aman.
6. **Gelap dan redup.** Latar gelap, kontras cukup tapi tidak menyilaukan, tidak ada animasi terang, tidak ada suara. Cocok dipakai jam 3 pagi tanpa membangunkan diri sepenuhnya.
7. **Target sentuh besar, teks besar.** Pengguna setengah tidur: tombol utama besar, chip emosi/tag mudah diketuk, tidak ada target kecil rapat-rapat.
8. **Tanggal pintar.** Entri dini hari (mis. 02.30) secara bawaan masuk tanggal bangun hari itu, tapi mudah digeser ke "malam tadi" dengan satu ketuk bila pengguna menganggapnya mimpi malam sebelumnya. Sediakan pilihan cepat: Hari ini / Kemarin, selain pemilih tanggal penuh.
9. **Jangan ganggu dengan pertanyaan analisis.** Tidak ada "menurutmu apa artinya?" yang wajib dijawab. Refleksi boleh ada sebagai kolom opsional "Catatan bangun" terpisah dari isi mimpi, agar cerita mimpi dan tafsiran pribadi tidak tercampur.
10. **Umpan balik tenang.** Sesudah simpan: kembali ke daftar dengan entri baru terlihat + pesan singkat "Tersimpan." Streak ditampilkan sebagai penyemangat, bukan hukuman: hari bolong tidak diwarnai merah menakutkan, tidak ada pesan rasa bersalah.
11. **Pintasan masa depan.** Widget/shortcut dan notifikasi pagi semuanya bermuara ke editor yang sama — satu pintu, tanpa cabang.

Anti-pola yang harus dihindari (ditemukan di kubu paywall): memaksa akun sebelum mencatat pertama kali, mengunci ekspor/PIN di balik langganan, iklan di antara bangun dan mencatat, tafsir otomatis yang tampil sebelum pengguna selesai menulis, dan formulir panjang (mood, kualitas tidur, fase bulan) yang menghalangi kolom cerita.

---

## 6. Emosi, tag, dan tanda mimpi

### 6.1 Emosi
- Chip multi-pilih Bahasa Indonesia, maksimal tampil ~12 agar tidak melelahkan: **Senang, Tenang, Kagum, Lucu, Cinta/sayang, Takut, Cemas, Sedih, Marah, Malu, Bingung, Aneh**. Boleh pilih lebih dari satu; mimpi sering campur aduk.
- Pisahkan dua hal yang sering dicampur aplikasi lain:
  - **Emosi dalam mimpi** (yang dirasakan di dalam cerita), dan
  - **Perasaan saat bangun** (mood sesudah membuka mata) — DreamApp menekankan yang kedua karena menentukan hari. Di v1 cukup satu set chip emosi mimpi + satu pilihan cepat perasaan bangun (mis. skala wajah/kata: Buruk–Biasa–Baik) yang opsional. Bila harus memilih satu, emosi dalam mimpi lebih berguna untuk pola jangka panjang.
- Intensitas emosi (1–5) tunda: menambah ketukan tanpa banyak nilai di awal.
- Roda emosi Plutchik (dipakai Lucidity) terlalu rumit untuk v1; chip datar + statistik emosi terbanyak sudah menjawab kebutuhan pola.

### 6.2 Tag
- Tag bebas ketik sendiri dengan autocomplete dari tag lama; normalisasi huruf kecil/spasi agar tidak dobel.
- Kategori tag opsional dan ringan: **Orang, Tempat, Benda/simbol, Tema**. Cara paling hemat: satu kolom tag, dan pengguna boleh memberi awalan kategori lewat chip kecil sebelum mengetik — atau tanpa kategori sama sekali di v1, kategori menyusul di halaman tag. Rekomendasi v1: tag datar dulu; kategori adalah v1.1 karena menambah kompleksitas skema dan UI.
- Saran tag dari kata yang sering muncul di isi mimpi (pola Awoken: kata/hashtag terbanyak) bisa jadi fitur statistik, bukan tag otomatis yang mengotori data.
- Ketuk tag di mana pun → daftar semua mimpi bertag itu. Ini navigasi pola yang paling sering dipakai.

### 6.3 Tanda mimpi (dream sign) dan jenis
- Jenis entri (satu pilihan): Biasa, Sadar (lucid), Mimpi buruk, Berulang, Fragmen, Tidak ingat. Warna/ikon kecil konsisten di daftar dan kalender.
- Tanda mimpi = orang/tempat/benda/tema yang berulang. Versi v1 cukup statistik "tag terbanyak"; penandaan otomatis ≥3 kali dan sematan manual adalah v1.1. Jangan mengklaim tanda ini "berarti" sesuatu — hanya "sering muncul".
- Kejelasan ingatan 1–5 dan (opsional) kualitas tidur 1–5: dua skala ketuk cepat untuk melihat tren recall. Kualitas tidur boleh ditunda bila layar detail terasa penuh.

### 6.4 Model data entri (usulan ringkas)
`id (UUID), tanggal_mimpi, waktu_catat, waktu_bangun?, judul?, isi, catatan_bangun?, jenis, kejelasan 1–5?, perasaan_bangun?, emosi[], tag[], favorit, dibuat_pada, diubah_pada, (nanti: berkas_audio?, gambar?)`

UUID sejak awal penting agar impor/backup bisa menggabungkan data tanpa tabrakan id.

---

## 7. Kalender dan statistik

Yang terbukti dipakai di aplikasi sejenis dan realistis dihitung lokal:

**Kalender**
- Tampilan bulan: titik penanda untuk hari berisi entri; warna titik mengikuti jenis dominan (mis. lucid dan mimpi buruk dibedakan), hari "tidak ingat" titik abu-abu.
- Ketuk hari → daftar entri hari itu; tombol "Catat untuk tanggal ini" untuk backdate.
- Penanda hari ini jelas; geser antarbulan; lompat ke bulan ini.

**Statistik (satu layar, tanpa grafik berat)**
- Ringkasan: total mimpi, total hari tercatat, bulan ini, streak berjalan & terpanjang.
- Komposisi: jumlah lucid, mimpi buruk, berulang, fragmen, tidak ingat; persentase hari ingat vs tidak ingat (recall rate sederhana).
- Terbanyak: 5 tag teratas, 5 emosi teratas (ketuk → filter daftar).
- Tren: batang entri per hari 7/30 hari; rata-rata kejelasan ingatan per minggu/bulan bila data cukup.
- Kata terbanyak dari isi (opsional, pola Awoken): saring kata umum Bahasa Indonesia (yang, dan, di, aku, …) agar hasilnya bermakna. Tunda bila daftar kata henti belum rapi — hasil berantakan lebih buruk daripada tidak ada.

Prinsip: statistik bersifat deskriptif ("tag 'rumah lama' muncul 6 kali"), tidak pernah diagnostik ("kamu cemas karena…"). Streak menyemangati, bukan menghukum; tidak ada target yang mengunci fitur.

---

## 8. Backup, restore, dan ekspor

Jurnal mimpi adalah data bertahun-tahun yang tidak bisa dibuat ulang; fitur ini wajib v1, bukan bonus. Pola terbaik dari riset: ekspor gratis tanpa batas (Lucidity, DreamAI), format terbuka (TXT/CSV/JSON/ZIP), impor dari berkas (Lucidity mengimpor CSV/TXT Oniri dengan tanggal terjaga).

Rekomendasi Dreamify:

1. **Ekspor backup (untuk restore): JSON satu berkas** berisi seluruh entri + skema versi (`"versi_skema": 1`, tanggal ekspor, nama aplikasi). JSON adalah format kanonis: lengkap, bisa dibaca manusia, mudah diimpor kembali.
2. **Ekspor bacaan (untuk manusia): TXT atau Markdown** — semua mimpi urut tanggal, judul/isi/emosi/tag terbaca rapi tanpa aplikasi. Ini jaminan anti-terkunci (lock-in) yang paling meyakinkan. CSV boleh menyusul; PDF tunda (tata letak berat untuk nilai kecil).
3. **Restore/impor JSON** dengan alur aman:
   - Pilih berkas lewat pemilih berkas sistem (Storage Access Framework) — tanpa izin penyimpanan luas, cocok Android 10.
   - Tampilkan pratinjau: jumlah entri di berkas, rentang tanggal, jumlah yang baru vs sudah ada.
   - Pilihan **Gabung** (bawaan, aman: entri ber-UUID sama diambil yang `diubah_pada` terbaru) atau **Ganti semua** (dengan konfirmasi keras).
   - Validasi berkas rusak/bukan backup Dreamify → pesan jelas, data lama tidak disentuh.
   - Buat backup otomatis internal sebelum restore "ganti semua", agar bisa dibatalkan.
4. **Berbagi berkas ekspor** lewat lembar berbagi Android (kirim ke Drive/WhatsApp/email oleh pengguna sendiri) — aplikasi tetap tanpa internet; pengguna yang memutuskan.
5. **Pengingat backup lembut** (opsional): bila sudah >30 hari dan ada entri baru sejak ekspor terakhir, tampilkan pengingat kecil di Pengaturan, bukan pop-up mengganggu.
6. Bila kelak ada audio/gambar: backup menjadi **ZIP** (JSON + folder media), pola Dream Records. Desain JSON v1 sebaiknya sudah menyisakan kolom media kosong agar migrasi mulus.
7. **Backup terenkripsi** (kata sandi untuk berkas ekspor): tunda. Menambah risiko lupa kata sandi = backup tidak bisa dibuka. PIN aplikasi ≠ enkripsi berkas; jangan campur adukkan janji ke pengguna.

Uji wajib: ekspor → hapus data aplikasi → impor → seluruh entri, tag, emosi, tanggal kembali persis. Dan impor berkas yang sama dua kali tidak menggandakan entri.

---

## 9. Privasi dan PIN

Posisi Dreamify harus lebih kuat dari rata-rata aplikasi mimpi, dan itu mudah karena tidak ada server:

- **Tanpa akun, tanpa internet, tanpa analitik, tanpa SDK iklan.** Jangan deklarasikan izin INTERNET. Data hanya di basis data lokal aplikasi. Ini bisa ditulis jujur di layar "Tentang/Privasi": "Mimpimu tidak pernah meninggalkan HP ini kecuali kamu sendiri yang mengekspornya."
- **PIN opsional** (bawaan mati, diaktifkan di Pengaturan):
  - 4–6 digit, pad angka besar, buka otomatis saat digit lengkap dan benar.
  - Simpan hanya hash bersalt (mis. SHA-256 + salt acak; lebih baik PBKDF2 bila ringan), tidak pernah PIN mentah.
  - Kunci lagi saat aplikasi ke latar lebih dari X menit (pilihan: langsung / 1 / 5 menit) dan saat layar mati.
  - Jeda percobaan sesudah beberapa kali salah (mis. 5× salah → tunggu 30 detik, naik bertahap) agar tidak bisa ditebak santai oleh orang yang memegang HP.
  - **Peringatan jujur saat mengaktifkan:** lupa PIN = tidak bisa membuka aplikasi dan tidak ada jalan pemulihan (karena tidak ada akun/server). Sarankan ekspor backup dulu sebelum mengaktifkan PIN. Jangan sediakan "pertanyaan keamanan" yang lemah.
  - PIN adalah gerbang antarmuka, bukan enkripsi basis data. Jangan klaim "terenkripsi" bila isinya tidak benar-benar dienkripsi. Enkripsi basis data penuh (mis. SQLCipher) menambah ukuran/kompleksitas dan risiko kerusakan data; untuk ancaman realistis (HP dipinjam orang dekat) PIN + kunci layar HP sudah memadai. Keputusan ini ditulis apa adanya.
- **Sembunyikan pratinjau di recent apps** (FLAG_SECURE atau layar kosong saat aplikasi ke latar) sebagai opsi privasi; berguna bila PIN aktif. Catatan: FLAG_SECURE juga memblokir tangkapan layar pengguna sendiri — jadikan opsi, bukan paksaan.
- **Izin seminimal mungkin:** notifikasi (hanya bila pengingat aktif; di Android 10 belum perlu izin runtime khusus), mikrofon hanya bila rekaman suara kelak ditambah dan hanya saat merekam. Tidak ada izin kontak/lokasi/penyimpanan luas.
- **Hapus semua data** tersedia di Pengaturan dengan konfirmasi berlapis (ketik/ tahan tombol), sesudah menawarkan ekspor. Pengguna berhak pergi dan membawa datanya.
- Biometrik: tunda ke v1.1; PIN yang benar dulu. Di vivo Android 10 ketersediaan API sidik jari bervariasi, jangan jadikan satu-satunya jalan masuk.

---

## 10. Rekomendasi prioritas realistis (offline, ringan, Android 10)

### P0 — v1 tidak boleh rilis tanpanya
1. Editor catat cepat + autosave draf + tanggal bisa diubah + entri "tidak ingat".
2. Daftar, detail, edit, hapus, favorit.
3. Emosi chip, jenis mimpi, kejelasan 1–5, tag bebas + autocomplete.
4. Pencarian + filter dasar.
5. Kalender bulanan + statistik ringkas.
6. Ekspor JSON + TXT/Markdown, impor JSON gabung/ganti dengan pratinjau.
7. PIN opsional + kunci saat ke latar.
8. Tema gelap redup, Bahasa Indonesia, tanpa izin INTERNET.

### P1 — v1.1 bila v1 sudah dipakai nyata
Rekaman suara lokal, widget/shortcut catat, halaman per tag + tanda berulang otomatis, pengingat pagi yang lebih pintar, biometrik, ekspor PDF/Markdown per entri, laporan mingguan lokal, lampiran gambar.

### P2 — hanya bila Faygo meminta
Reality check, kategori tag orang/tempat/benda/tema, kata terbanyak, baca-keras, backup terenkripsi, kamus pribadi dengan catatan makna sendiri per tag.

### Ditolak untuk produk ini
Akun/cloud sync, tafsir/chat/gambar AI, kamus simbol generik, komunitas publik, konsultasi ahli, iklan, paywall, analitik, program lucid berbayar, suara pengantar tidur, gamifikasi berat.

### Patokan kualitas yang bisa diuji
- Dari ketuk ikon sampai bisa mengetik: terasa seketika di vivo Android 10 (target kasar <1 detik sesudah aplikasi pernah dibuka; tanpa splash).
- Menulis lalu membunuh aplikasi dari recent apps → draf utuh.
- Mode pesawat total: semua fitur v1 berfungsi.
- Ekspor–hapus–impor memulihkan data persis; impor ganda tidak menggandakan.
- 1.000 entri contoh: daftar, pencarian, kalender, statistik tetap lancar; ukuran aplikasi tetap kecil (tanpa aset gambar besar/pustaka berat).
- Daftar izin aplikasi bisa ditunjukkan ke Faygo dan isinya nyaris kosong.

### Risiko yang perlu diingat tim
- **Speech-to-text tidak bisa dijanjikan offline** di perangkat target → suara = rekaman audio dulu, transkripsi bukan janji v1.
- **Notifikasi pengingat bisa dibunuh penghemat baterai vivo** → fitur pendukung, bukan tulang punggung; beri petunjuk pengaturan bila diaktifkan.
- **Lupa PIN tanpa pemulihan** → peringatan jelas + dorongan ekspor sebelum aktivasi.
- **Restore menimpa data** → pratinjau, gabung sebagai bawaan, backup otomatis sebelum ganti-semua.
- **Tanggal mimpi dini hari** ambigu → pilihan cepat Hari ini/Kemarin dan tanggal selalu bisa diubah.
- **Tafsir mimpi** menyentuh keyakinan → aplikasi mencatat dan menunjukkan pola, tidak menafsirkan. Bila kelak ada kolom makna, itu tulisan pengguna sendiri.

---

## 11. Sumber

Halaman publik yang dipakai dalam riset ini (diakses 30 Desember 2026):

DreamApp dan pembanding tafsir AI:
- https://apps.apple.com/ca/app/dreamapp-lucid-dream-journal/id1524421486
- https://www.stork.ai/en/dreamapp
- https://interpretmydream.app/pages/dreamapp-alternative/
- https://appshunter.io/ios/compare-apps/1524421486-6794933112/dreamapp-dream-interpretation-vs-afterdream
- https://appshunter.io/ios/compare-apps/1225560667-1524421486/dreams-your-dream-journal-vs-dreamapp-dream-interpretation

Perbandingan aplikasi jurnal mimpi:
- https://luciditydreams.com/compare/
- https://luciditydreams.com/compare/best-dream-journal-apps/
- https://oneironauts.io/blog/best-dream-journal-apps

Lucidity:
- https://luciditydreams.com/
- https://luciditydreams.com/compare/lucidity-vs-oniri/
- https://play.google.com/store/apps/details?id=ch.b3nz.lucidity&hl=en

Oniri:
- https://www.oniri.io/id

Dream Journal Ultimate:
- https://play.google.com/store/apps/details?id=dreamcapsule.com.dl.dreamjournalultimate&hl=en

Dreamlusive:
- https://play.google.com/store/apps/details?id=com.jasuplix.dreamlusive&hl=en-us&gl=us

DreamAI:
- https://trydreamai.app/en/

Awoken:
- https://play.google.com/store/apps/details?id=com.lucid_dreaming.awoken

Dream Records (offline-first, Android 10+):
- https://vislupus.github.io/en/projects/dream-records-android/

Praktik mencatat mimpi begitu bangun:
- https://dreamlens.blog/dream-journal/dream-journal-overcoming-morning-grogginess
- https://thekriyayogi.com/resources/journaling/dream-journal
- https://lunarveda.com/blog/how-to-keep-a-dream-journal
- https://sleepclinicdirectory.com/articles/dream-journaling
