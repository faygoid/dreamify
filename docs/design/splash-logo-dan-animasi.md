# Splash Logo dan Sistem Animasi Dreamify

Desain dokumen saja. MainActivity tidak diubah oleh dokumen ini. Tanpa emoji di aplikasi, kode, atau UI. Logo dan ikon SVG/VectorDrawable. Android native View/XML dan Java manual tanpa Gradle, tanpa memaksa Compose atau library berat.

## Splash logo

Masuk aplikasi tidak langsung menu. Cold start menampilkan splash layar penuh di tengah: logo bulan sabit memeluk awan SVG 144x144 dp (maksimum 176 dp tablet), dua bintang kecil, nama Dreamify 32 sp semibold, tagline Jurnal mimpi yang tenang 15 sp. Tanpa progress bar, teks memuat, iklan, atau versi.

Tema benar sejak frame pertama tanpa kedip berlawanan. Gelap latar #12101F, bulan #F5C97B, awan #EDEAF6. Terang latar #F7F4FF, bulan #E8A93D, awan #7C6BB5. Sistem mengikuti tema sistem.

Urutan cold start: 0 ms latar tema benar dan data dimuat sejajar; 0-450 ms logo fade naik 12 dp skala 0,96 ke 1,00; 180-480 ms bintang; 220-620 ms nama; 380-680 ms tagline; 680-1050 ms diam terbaca; 1050 ms ke PIN atau menu; batas mutlak 1400 ms. Splash tidak menunggu data atau jaringan.

Satu ketukan melewati splash tepat satu kali sejak frame pertama, tanpa navigasi ganda. TalkBack aksi Lewati pembuka, logo dekoratif, nama diumumkan satu kali lalu fokus judul PIN atau menu.

Cold splash penuh lalu PIN atau menu. Warm tanpa splash penuh langsung layar terakhir atau PIN. Hot tanpa splash. Process death cold singkat ke PIN atau keadaan pulih aman. Rotasi sisa durasi tetap, animasi tidak diulang.

PIN selalu setelah splash dan sebelum isi atau menu, tidak dilewati rotasi, warm start, process death, notifikasi, atau tautan.

Kurangi gerakan logo dan teks diam langsung, cold maksimum 600 ms, tanpa geser skala kedip. Skala animator sistem 0 tanpa gerakan.

## Animasi klik semua komponen

Setiap elemen klik memberi respons visual segera, tidak memblokir ketukan, klik pada ACTION_UP, animator lama dibatalkan, anti-dobel hanya logika simpan atau hapus.

- Tombol utama skala 0,97 ripple putih 18 persen, tekan 90 ms lepas 140 ms.
- Tombol sekunder skala 0,98 tint 10 persen ripple aksen 14 persen, 90/140 ms.
- Kartu mimpi skala 0,985 translationZ +2 dp gambar 1,02 terpotong sudut, 90/160 ms.
- Chip skala 0,96 crossfade aksen centang SVG 0,6 ke 1, 140 ms.
- Navbar ikon tekan 0,92 aktif 1,12 pil indikator geser label fade, 90/240 ms.
- FAB plus skala 0,92 overshoot lembut rotasi 45 derajat bila membuka menu, 90/200 ms.
- Switch thumb geser skala 1,08 track ikon crossfade, 200 ms.
- Baris pengaturan tint 8 persen chevron geser 2 dp ripple selebar baris, 90/140 ms.
- Ikon skala 0,90 ripple borderless 40 dp area sentuh 48 dp, 90/140 ms.
- Kalender sel 0,92 lingkaran terpilih 0,6 ke 1 bulan geser 24 dp fade, 140/280 ms.
- Dialog scrim 0 ke 0,48 panel 0,92 ke 1 naik 16 dp, masuk 220 ms keluar 160 ms, destruktif tanpa pantulan.
- Bottom sheet naik seret 1:1 snap kecepatan jari, masuk 320 ms keluar 240 ms.
- Radio dot 0 ke 1 overshoot lembut cincin crossfade, 160 ms.

State pressed skala ripple, focused cincin 2 dp, disabled alpha 0,38 tanpa ripple tetap terbaca TalkBack, selected warna plus centang SVG garis atau label bukan warna saja.

Ripple bounded mask radius sama sudut, borderless radius 24 dp ikon, alpha 10-20 persen. Haptic mati bawaan, bila pengguna aktifkan hanya tab switch FAB simpan berhasil konfirmasi destruktif.

## Transisi antar layar

Empat bahasa gerak: lateral tab sejajar 32 dp fade 220 ms arah indeks; maju detail Berikutnya pengaturan dari end 260 ms kembali 200 ms; modal catat baru bottom sheet dari bawah 300/280 ms turun 200 ms; fade-through tema periode statistik hasil simpan deep link 180 ms.

Maju kembali berpasangan, pengecualian Simpan Lewati menutup alur Catat. Tab Beranda 0 Jurnal 1 Kalender 2 Statistik 3. Pengaturan dari end. Catat baru modal bawah, edit detail dari end. Berikutnya maju end kembali kebalikannya. RTL start end. Tanpa bounce overshoot layar putaran, skala maksimum 1,02, keluar lebih cepat, transisi layar maksimum 350 ms, satu transisi satu waktu, kembali tengah membalik posisi saat ini, rotasi pemulihan deep link tanpa animasi masuk.

Splash ke Beranda logo ke app bar fade 320 ms pertama saja. Kartu ke Detail membesar kepala Detail isi naik 16 dp 320 ms shared element latar thumbnail judul tanggal transitionName unik, batal fade-through bila kartu hilang kurangi gerakan perangkat lemah API bawah 21, isi mimpi tidak morph. Catat modal 300 ms fokus isi. Editor ke Berikutnya keyboard turun dulu lalu end 260 ms. Simpan Lewati fade-through 240 ms umumkan Mimpi tersimpan. Hapus fade daftar kartu menyusut 200 ms snackbar naik 16 dp. Pencarian kolom mengembang ikon 180 ms. Filter sheet 280/200 ms fokus pulang. Kalender bulan geser 48 dp 220 ms daftar fade 180 ms. Statistik angka fade 180 ms batang maksimum 300 ms. Tema fade-through 180 ms tanpa kilat fokus sama.

Keyboard adjustResize batang bawah inset, turun sebelum Berikutnya Simpan Lewati Buang.

## Token gerak

Durasi instant 0, micro 90, fast 140, standard 220, enter 280, exit 180, emphasized 360, stagger 32 maksimum 5 item, ambient bintang opsional 6000 mati kurangi gerakan.

Easing standard cubic-bezier(0.2,0,0,1), enter (0.05,0.7,0.1,1), exit (0.3,0,0.8,0.15), press Decelerate, pop Overshoot 1,4 hanya FAB ikon terpilih, linear ambient. XML pathInterpolator API 21+, fallback framework.

Skala tekan tombol chip 0,97 kartu 0,985 FAB 0,92 masuk 0,96 dialog 0,94 terpilih 1,08 akhir 1,0. Alpha masuk 0 ke 1 keluar 1 ke 0 disabled 0,38 sekunder 0,72 scrim gelap 0,32 terang 0,24 ripple putih 16 persen gelap ungu tua 12 persen terang. Translasi masuk +12 dp keluar +8 stagger +8 sheet +24 layar plus minus 24 snackbar +16.

Nama token motion.duration.enter, resource dreamify_motion_duration_enter, Java MotionTokens.DURATION_ENTER_MS, interpolator res/interpolator/motion_easing_*.xml, animator res/animator/motion_*, transisi res/anim/motion_activity_*, ripple ripple_*, AVD avd_*.

Implementasi native satu MotionTokens.java cermin motion_tokens.xml, helper Motion.java fadeSlideIn pressScale return false popSelected sheetIn sheetOut crossfadeBackground cancelAndReset, ObjectAnimator View.ALPHA, AnimatorSet, ValueAnimator warna indikator, AnimatedVectorDrawable morph path identik selain itu rotasi alpha, overridePendingTransition dan overrideActivityTransition API 34+, shared element PR terpisah, jangan AndroidX hanya transisi.

Urutan PR kecil implementasi: token interpolator ripple ids; helper FAB navbar; kartu empty; editor Berikutnya chip; dialog PIN preset; crossfade mode preset AVD; indikator streak kurangi gerakan pembatalan. Tiap PR satu maksud revert sendiri, tidak merge tanpa kata Kimberly.

## Aksesibilitas dan performa

Pengaturan Gerakan Ikuti sistem bawaan, Dikurangi, Penuh. Hormati ANIMATOR_DURATION_SCALE, 0 tanpa gerakan, bawah 1 sebanding, atas 1 tidak melewati batas Dreamify. Kurangi gerakan mematikan geser skala putaran pantulan zoom parallax morph batang, pengganti fade maksimum 100 ms atau langsung, fokus urutan tetap.

TalkBack fokus judul layar baru, pulang elemen pembuka id, hilang fokus judul pengumuman sopan, dialog sheet kurung fokus, stateDescription terpilih aktif tanggal, sentuh minimum 48 dp jarak 8 dp, fokus tanpa skala, kembali prediktif sistem.

Kontras teks normal 4,5:1, besar ikon batas fokus 3:1, gambar gradien 4,5:1 titik terburuk, uji terang gelap normal ditekan dipilih fokus nonaktif. Teks 200 persen tidak potong penting, wadah tinggi atau gulir vertikal.

RAM 2-3 GB hanya alpha translation satu lapisan tanpa blur crossfade latar penuh stagger daftar batang statistik, vektor bitmap dekat ukuran tampil, frame tertahan maksimum 100 ms, data dekode tulis bukan utas utama, animator batal layar ditinggalkan berhenti onStop, tanpa wake lock sensor polling animator tak berujung.

## Jangan dilakukan

Jangan langsung menu cold start, splash di atas 1400 ms menunggu data jaringan, tunda muat data, PIN sebelum splash, emoji logo raster buram animasi berulang pantulan kedip strobo parallax denyut latar bergerak, abaikan kurangi gerakan, TalkBack berulang fokus hilang, kedip tema, kunci galat, klik blokir, bounce skala di atas 1,02 transisi di atas 350 ms, morph isi, dialog atas sheet, paksa Compose Lottie AndroidX, ubah MainActivity dari dokumen ini.

## Checklist uji

Cold warm hot process death rotasi splash transisi; splash 1050 batas 1400 ketukan lewati satu kali; PIN setelah splash; tema tanpa kedip; semua komponen animasi klik; klik cepat tidak ditelan navigasi ganda; arah tab maju modal fade kembali RTL; keyboard turun Berikutnya; TalkBack splash fokus state; skala animator 0 0,5 2 Dikurangi Penuh; font 100 130 200; RAM 2-3 GB hemat baterai penyimpanan penuh jaringan mati; frame maksimum 100 ms; haptic mati bawaan; build manual resource terdaftar tanpa emoji.
