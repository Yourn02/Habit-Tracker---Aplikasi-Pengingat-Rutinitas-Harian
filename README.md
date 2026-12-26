# Daily Habit Tracker (Aplikasi Pengingat Rutinitas Harian)

Aplikasi mobile native Android berbasis Kotlin, XML Layouts, dan arsitektur MVVM untuk membantu pengguna membangun, mencatat, dan memantau konsistensi kebiasaan harian secara *offline-first*.

## Anggota Tim

1. **Gilang Dwiky Arvianto** (`[24020118]`)

2. **`[Bagas Rifanda]`** (`[240201025]`) 

3. **`[Mohamad Rafa Naresa]`** (`[240201022]`) 

4. **`[Rino Alzidhan Purnomo]`** (`[240201014]`) 

## Daftar Fitur

### Fitur Inti

* **CRUD Kebiasaan Harian:** Tambah, edit, lihat detail, dan hapus kebiasaan lengkap dengan kategori (*Belajar, Kesehatan, Ibadah, Produktivitas*), deskripsi target, dan jam pengingat.

* **Checklist Harian & Streak Otomatis:** Tandai kebiasaan selesai langsung dari layar utama; status harian otomatis ter-reset keesokan harinya tanpa menghapus riwayat, sekaligus menghitung *current streak* dan *best streak*.

* **Pengingat Latar Belakang (WorkManager):** Notifikasi pengingat terjadwal per kebiasaan yang tetap berjalan meski aplikasi ditutup, serta tombol uji cepat notifikasi 5 detik di layar Detail.

* **Filter & Ringkasan Progres:** Persentase progres harian serta filter cepat berdasarkan status (*Belum Selesai / Selesai*) atau kategori.

### Fitur Tambahan

* **Kutipan Motivasi Harian (API + Cache Room):** Mengambil kutipan dari API `zenquotes.io/api/today` menggunakan Retrofit dan menyimpannya ke Room agar tetap tampil saat *offline*.

* **Mode Terang / Gelap (Jetpack DataStore):** Menyimpan preferensi tema secara permanen.

* **Riwayat Konsistensi Mingguan:** Indikator visual 7 hari (Senin–Minggu) pada layar detail kebiasaan.

* **Unit Test Otomatis:** 7 skenario pengujian logika *streak* dan *cache offline* di `HabitRepositoryTest.kt`.

## Arsitektur & Teknologi

* **Bahasa & UI:** Kotlin, Layout XML, Material 3, ViewBinding, Navigation Component (`SafeArgs`)

* **Arsitektur:** MVVM + Repository Pattern (`HabitRepository`)

* **Data Lokal & Remote:** Room Database, Jetpack DataStore, Retrofit + Gson

* **Background Job & List:** WorkManager, RecyclerView dengan `ListAdapter` (`DiffUtil`)

## Penggunaan AI (Transparansi Pengembangan)

Proyek ini dikembangkan dengan bantuan **kecerdasan buatan (AI)** sebagai asisten pendukung dalam proses perancangan dan pengerjaan, meliputi:

* **Perancangan Arsitektur & Struktur Proyek:** Membantu memetakan kebutuhan teknis ke dalam struktur paket MVVM, skema Room Database, dan alur navigasi.
* **Pembuatan & Debugging Kode:** Membantu menyusun referensi kode Kotlin/XML, integrasi WorkManager, Retrofit, DataStore, serta membantu melacak dan memperbaiki *error*.
* **Pengujian & Dokumentasi:** Membantu menyusun skenario *Unit Test* (`HabitRepositoryTest.kt`), merapikan dokumentasi `README.md`, serta draf proposal proyek.

Seluruh implementasi kode, integrasi akhir, pengujian langsung di perangkat Android, dan penyesuaian terhadap ketentuan tugas tetap dilakukan, diverifikasi, dan dipahami oleh seluruh anggota tim.

## Cara Menjalankan Proyek

1. **Clone repository** ini atau download sebagai ZIP:

   ```bash
   git clone [URL_REPOSITORY_GITHUB_ANDA]
   ```

2. Buka folder proyek menggunakan **Android Studio** (disarankan versi terbaru).

3. Tunggu proses **Gradle Sync** hingga selesai.

4. Klik **Build → Rebuild Project** agar class `SafeArgs` dan `ViewBinding` ter-generate.

5. Hubungkan HP Android (USB Debugging aktif) atau jalankan Emulator (minimal Android 8.0 / API 26), lalu tekan **Run (▶)**.

6. *(Opsional)* Untuk memasang langsung tanpa Android Studio, download file **`DailyHabitTracker.apk`** pada bagian pengumpulan tugas/Releases dan instal di HP Android.