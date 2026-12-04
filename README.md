KULIAHMATE - Android Kotlin starter

Cara menggunakan:
1. Ekstrak ZIP.
2. Android Studio > Open > pilih folder KuliahMate.
3. Tunggu Gradle Sync selesai.
4. Jalankan pada emulator atau HP Android.
5. Jika Android Studio meminta SDK 35, izinkan instalasi SDK tersebut.

Package: com.example.kuliahmate

Fitur versi awal:
- Beranda: ringkasan jumlah jadwal dan tugas, jadwal hari ini, 3 tugas terdekat.
- Jadwal: tambah jadwal mata kuliah, hari, jam, ruangan, dan hapus jadwal.
- Tugas: tambah tugas, mata kuliah, deskripsi, deadline tanggal/jam, tandai selesai/belum selesai, hapus tugas.
- Pengingat: notifikasi otomatis 1 jam sebelum deadline (jika deadline masih lebih dari 1 jam saat tugas disimpan).
- Data disimpan lokal menggunakan SharedPreferences dalam format JSON.

Catatan:
- Izinkan notifikasi saat aplikasi meminta izin.
- Android dapat membatasi notifikasi karena pengaturan baterai/perangkat.
- Versi awal ini belum memakai database server/API atau login.
- Untuk repository: buat repo GitHub kosong bernama KuliahMate, lalu upload seluruh isi folder hasil ekstrak.
