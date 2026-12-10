# Peta Proyek

## Identitas

- Nama Maven: `ifs25033-proyek-pbo2026-springboot-kepanitiaan`
- Paket Java: `org.delcom.ifs25033springbootkepanitiaan`
- Basis data utama: PostgreSQL `proyek_pbo2026_kepanitiaan`

## Konfigurasi database

- Nilai konfigurasi Spring mengikuti pola `${NAMA:cadangan}`: gunakan nilai dari environment jika tersedia, atau nilai cadangan setelah titik dua.
- Aplikasi utama memakai PostgreSQL. URL otomatis dirakit dari `DB_HOST`, `DB_PORT`, dan `DB_DATABASE`; `DB_URL` dan `DB_DRIVER` hanya dipakai jika ingin menimpa hasil rakitan.
- H2 dalam mode PostgreSQL hanya dipakai oleh tes melalui profil `test`, bukan sebagai cadangan aplikasi utama.

## Aturan password

- Password akun pengguna minimal 8 karakter saat registrasi dan perubahan profil.
- Password disimpan sebagai hash BCrypt. Password akun root wajib disediakan melalui `ROOT_PASSWORD` dan minimal 8 karakter; aplikasi gagal saat startup bila tidak terpenuhi.
- Domain mendefinisikan kontrak `PasswordHasher`; adapter `BCryptPasswordHasher` menyediakan implementasi BCrypt sehingga domain dan use case tidak bergantung pada Spring.

## Keamanan sesi

- Cookie login `kepanitiaan_uid` menyimpan token `v1` berisi ID pengguna, waktu kedaluwarsa, dan HMAC-SHA256. Server memverifikasi tanda tangan dengan perbandingan konstan waktu sebelum memulihkan pengguna dari database.
- Cookie ID polos mudah dimanipulasi dan dapat membuat klien mengaku sebagai pengguna lain; format lama otomatis ditolak. Cookie memakai `HttpOnly`, `SameSite=Lax`, path `/`, umur tujuh hari, dan `Secure` ketika koneksi HTTPS terdeteksi.
- `SESSION_SECRET` harus berisi sedikitnya 32 karakter dan bukan placeholder. Buat nilai acak di PowerShell dengan `[guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')`, lalu simpan sebagai secret environment. Jika tidak sah, aplikasi membuat rahasia acak saat startup dan memberi peringatan; token cookie tidak bertahan setelah restart.

## Peran kelas domain

- `Acara`, `Seksi`, dan `RundownItem` menyimpan data serta perubahan dasar entitas acara, seksi, rundown, dan persiapan.
- `KategoriItem`, `AcaraSortOption`, dan `RundownStatusFilter` menyediakan kategori, urutan, label, serta pencocokan filter.
- `AiGeneratedItem` membawa rancangan item AI sebelum disimpan.
- `RingkasanAcara` membawa total acara, seluruh item, item belum selesai, dan acara dalam rentang tujuh hari.
- `DomainException`, `ValidationException`, dan `EntityNotFoundException` mewakili kesalahan domain.
- `IRepository` dan `IAcaraRepository`, `ISeksiRepository`, `IRundownItemRepository`, `IAiRundownService` menentukan kontrak penyimpanan dan layanan AI; implementasinya berada di adapter.
- `PasswordHasher` adalah kontrak domain untuk hash password; BCrypt dijalankan oleh adapter.

## Repository

- `SchemaInitializer` membuat tabel `users`, `acara`, `seksi`, dan `rundown_item` sesuai urutan foreign key.
- Tabel `todos` tidak lagi dibuat. Inisialisasi skema juga tidak menghapus tabel lama yang mungkin masih ada di database.
- `JdbcAcaraRepository`, `JdbcSeksiRepository`, dan `JdbcRundownItemRepository` memakai JDBC ber-parameter untuk menyimpan data di PostgreSQL/H2.
- `InMemoryAcaraRepository`, `InMemorySeksiRepository`, dan `InMemoryRundownItemRepository` menyediakan penyimpanan sementara serta ID otomatis untuk pengujian use case.
- `ON DELETE CASCADE` pada relasi acara menghapus seksi dan item rundown miliknya. `ON DELETE SET NULL` pada relasi seksi menjaga item rundown tetap ada dan mengosongkan `seksi_id` jika seksinya dihapus.

## Pengujian repository

- Tes JDBC memakai H2 dalam mode PostgreSQL; tidak memerlukan server PostgreSQL atau API eksternal.
- Tes repository mencakup CRUD, hasil kosong/terisi, nilai nullable, generated key yang tidak tersedia, relasi foreign key, serta pembungkusan `SQLException`, termasuk kegagalan saat resource JDBC ditutup.
- `findById` menghitung hasil sementara di dalam blok `ResultSet`, menutup resource, lalu mengembalikan satu hasil. Bentuk ini menghindari jalur cleanup duplikat dari beberapa `return` di dalam `try-with-resources`.
- Tes InMemory digunakan untuk menguji use case secara deterministik tanpa I/O.

## Tes kategori autentikasi dan cakupan

- `DotEnvTests` memakai file sementara dan overload `load(Path)` untuk menguji format serta penanganan file; pengujian `load()` mengisolasi pemeriksaan file sehingga tidak membuka `.env` milik pengguna. Properti yang dibuat tes selalu dibersihkan.
- `AppMainTests` memock `DotEnv` dan `SpringApplication`, sehingga `App.main` diuji tanpa membaca file konfigurasi asli atau menyalakan konteks Spring.
- Tes `AuthUseCase` dan `UserUseCase` memakai repository InMemory serta BCrypt; tes mencakup validasi kredensial, autentikasi, profil, foto, dan akun root.
- `HmacSessionTokenServiceTests` memeriksa token valid, mutasi klaim/tanda tangan, kedaluwarsa, format salah, dan kunci berbeda. `AppConfigTests` memastikan rahasia konfigurasi dipakai hanya jika memenuhi syarat; selain itu dibuat rahasia acak dan peringatan tanpa mencatat nilainya.
- `JdbcUserRepositoryTests` memakai H2 mode PostgreSQL dan mencakup CRUD, username unik, foto nullable, generated key, serta pembungkusan kegagalan SQL dan penutupan resource.
- `DomainExceptionTests` dan `UserTests` menguji constructor, getter, perubahan state, role, dan kontrak checked exception/serializable.
- JaCoCo memeriksa counter INSTRUCTION, BRANCH, LINE, METHOD, dan CLASS dengan ambang 100%. Jangan menurunkan ambang atau menambah exclude; verifikasi rilis memakai `./mvnw -B clean verify -Pproduction`.

## Use case

- `AcaraUseCase` mencari dan mengurutkan acara pengguna, memvalidasi nama/tanggal, menghitung ringkasan dengan tanggal acuan dari pemanggil, serta menyediakan akses semua acara untuk admin.
- `SeksiUseCase` mengelola seksi dan memeriksa kepemilikan melalui acara induk.
- `RundownUseCase` mengelola item, filter kategori/status/pencarian, urutan waktu, validasi waktu selesai, dan hubungan seksi dengan acara.
- `RundownAiUseCase` meminta rancangan melalui kontrak layanan AI dan menyimpan item hanya setelah pengguna memilihnya.
- `OpenAiRundownService` mengirim nama acara, deskripsi, dan instruksi ke endpoint chat completions, lalu mengubah respons menjadi rancangan item.
- `InMemoryRundownAiService` memberi contoh rundown dan persiapan tanpa internet untuk pengembangan atau pengujian offline.
- Prompt AI meminta hanya JSON array berisi `kategori`, `judul`, `deskripsi`, `waktuMulai`, dan `waktuSelesai`; waktu memakai `HH:mm` atau string kosong. Item dengan kategori atau judul tidak valid dilewati, sedangkan respons tanpa item valid menjadi kesalahan domain.
- Tes layanan AI memakai mock `HttpClient` dan `HttpResponse`; tidak ada request jaringan nyata maupun penggunaan kunci API aktif.
- Setiap operasi yang ditujukan untuk pengguna mencari entitas terlebih dahulu: data yang tidak ada menghasilkan `EntityNotFoundException`, sedangkan data milik pengguna lain menghasilkan `ValidationException`. Operasi daftar admin tidak melakukan pemeriksaan kepemilikan.
- Pada operasi ubah, nilai `null` berarti field tidak diubah; flag `clearCover`, `clearSeksi`, dan `clearWaktu` digunakan untuk menghapus nilai yang dapat dikosongkan.
- Teks yang diberikan pengguna dipangkas dengan `trim`; deskripsi `null` menjadi teks kosong. Validasi bisnis melempar checked exception domain.

## Komposisi Spring dan data contoh

- `AppConfig` menjadi composition root: bean repository JDBC diekspos sebagai interface domain, lalu dirangkai ke use case.
- `IAcaraRepository`, `ISeksiRepository`, dan `IRundownItemRepository` memakai implementasi JDBC; `IAiRundownService` memakai `OpenAiRundownService` dengan konfigurasi endpoint, kunci, dan model dari environment.
- `AcaraUseCase`, `SeksiUseCase`, `RundownUseCase`, dan `RundownAiUseCase` disediakan sebagai bean untuk lapisan tampilan.
- Bean `schemaReady` menjalankan `SchemaInitializer` satu kali. Bean repository JDBC memiliki `@DependsOn("schemaReady")`, sehingga tabel users, acara, seksi, dan rundown_item selesai dibuat sebelum repository tersedia.
- `seedRootAdmin` dijalankan lebih dulu daripada `DataSeeder` melalui `@Order`. `DataSeeder` mencari akun admin terkonfigurasi dan menambahkan tiga acara contoh beserta seksi dan item melalui use case hanya jika admin ada dan daftar acara masih kosong.
- Bean `Clock.systemDefaultZone()` menyediakan tanggal relatif; tes seeder memakai `Clock.fixed` agar tanggal deterministik.
- Tes integrasi AppConfig memakai profil `test` dengan H2 mode PostgreSQL. Layanan AI hanya dibuat sebagai bean; tidak ada pemanggilan endpoint jaringan.

## Dashboard acara

- `AcaraView` adalah halaman utama pada route `/`: session menentukan pengguna, toolbar pencarian/pengurutan memanggil `AcaraUseCase`, dan ringkasan empat kartu memakai `Clock`.
- Grid menampilkan cover, nama, tanggal, lokasi, deskripsi ringkas, tombol detail, dan aksi ubah/hapus. `AcaraPresenter` memformat tanggal dalam bahasa Indonesia.
- Tombol simpan mengirim field acara ke `AcaraUseCase`, yang memvalidasi nama/tanggal dan menyimpan perubahan melalui `IAcaraRepository` JDBC. Validasi bisnis tidak diduplikasi di view; `DomainException` disampaikan lewat notifikasi.
- Cover opsional diperiksa sebagai gambar PNG/JPG/WEBP maksimal 2 MB, lalu ditaruh di `covers/acara` melalui `FileStorage` dengan nama acak. `FileStorage.resolve` menolak path kosong atau yang keluar dari direktori upload.
- Saat acara dihapus, use case menghapus data acara (beserta seksi dan item rundown melalui foreign key CASCADE); view kemudian menghapus berkas cover secara best-effort. Kegagalan hapus berkas dicatat tanpa membatalkan penghapusan data. Mengganti atau menghapus cover acara juga membersihkan berkas lama setelah perubahan data berhasil.
- `MainLayout` mengarahkan menu utama ke Acara Saya; login dan registrasi juga mengarahkan pengguna yang berhasil masuk ke halaman tersebut.
- Pengguna yang sudah masuk dan membuka `/login` atau `/register` diarahkan ke `/`. Pengguna yang belum masuk dan membuka `/` atau `/profile` diarahkan ke `/login` melalui penjagaan `MainLayout`.
- ID `login-username`, `login-password`, `register-fullname`, `register-username`, dan `register-password` dipasang pada elemen input native saat komponen terpasang, melalui JavaScript yang mengakses `inputElement` (atau mencari input di dalam komponen). ID tombol `login-submit` dan `register-submit` dipasang langsung pada tombol.

## Detail acara

- Tombol Detail pada dashboard membuka `/acara/{id}`. `AcaraDetailView` mengambil acara melalui `AcaraUseCase.getAcaraForUser`; acara yang tidak ditemukan atau bukan milik pengguna menampilkan notifikasi lalu diarahkan kembali ke daftar, tanpa merender datanya.
- Header detail menampilkan tanggal Indonesia, lokasi, deskripsi, cover, serta progres selesai dari seluruh item acara. Perubahan status item dan operasi tambah/ubah/hapus item memuat ulang progres.
- Tab Seksi mengelola seksi melalui `SeksiUseCase`. Menghapus seksi tidak menghapus item yang terkait; relasi `seksi_id` item menjadi kosong.
- Tab Rundown dan Persiapan memakai komponen daftar dan dialog item yang sama, dengan kategori ditentukan oleh tab. Pencarian/status dan perubahan data memanggil `RundownUseCase`; validasi waktu selesai tetap dilakukan di use case.
- Pilihan seksi kosong mengirim nilai `null`; label pilihan harus menanganinya tanpa unboxing. Runtime tak terduga saat aksi perubahan dicatat tanpa nilai form/isi exception dan ditampilkan sebagai notifikasi umum.
- Menghapus acara menghapus seksi dan item di dalamnya melalui foreign key `ON DELETE CASCADE`, sedangkan menghapus seksi hanya melepaskan kaitan item melalui `ON DELETE SET NULL`.
- Tombol "Buat dengan AI" meminta instruksi melalui dialog, lalu memanggil `RundownAiUseCase.generate` di `CompletableFuture` agar permintaan jaringan tidak membekukan tampilan. Selama menunggu, polling UI 400 ms memungkinkan indikator proses terlihat; hasil hanya menyentuh komponen melalui `ui.access`, dan polling dihentikan setelah respons.
- Hasil AI ditampilkan lebih dahulu pada grid multi-seleksi (semua item awalnya dipilih). Pengguna dapat memeriksa/mengubah pilihan sebelum `saveGenerated` menyimpan item terpilih melalui repository; rancangan yang belum disetujui tidak mengubah database.

## Halaman admin

- Pengguna dengan peran `ADMIN` dapat membuka menu Pengguna dan melihat daftar akun serta jumlah acara. Pengguna biasa hanya menggunakan halaman miliknya sendiri.
- Akses `/users` dan `/user-acara/{id}` dijaga dua lapis: `MainLayout` memeriksa login dan peran untuk route admin, lalu `UsersView` atau `UserAcaraView` memeriksa peran lagi sebelum memuat data. Ini mencegah akses langsung melalui alamat URL menampilkan data admin.
- `UserAcaraView` hanya-baca: admin dapat melihat ringkasan dan daftar acara pengguna, lalu membuka dialog seksi serta item. Halaman tidak menyediakan aksi simpan, ubah, atau hapus agar peninjauan data tidak mengubah kepemilikan atau isi acara.
## Status pengerjaan

- Fase 1: kerangka aplikasi dan autentikasi dari proyek acuan.
- Fase 2: model domain acara, seksi, rundown, dan kontrak repository.
- Pembaruan spesifikasi A-B: penamaan proyek dan penyimpanan password BCrypt.
- Fase 3: skema database serta repository JDBC dan InMemory.
- Fase 4: use case acara, seksi, rundown, dan AI beserta tes.
- Fase 5: integrasi AI rundown HTTP, implementasi InMemory, dan tes mock tanpa jaringan.
- Fase 6: perakitan bean Spring, urutan inisialisasi skema, dan data contoh yang hanya ditambahkan saat belum ada acara.
- Fase 7a: dashboard acara baca-saja pada route utama.
- Fase 7b: tambah, ubah, hapus acara serta unggah/pratinjau cover pada dashboard.
- Fase 7c: halaman detail acara dengan tab Seksi, Rundown, dan Persiapan.
- Fase 7d: permintaan rancangan AI asinkron, pratinjau hasil, dan penyimpanan pilihan pengguna.
- Fase 7e: daftar pengguna serta acara pengguna untuk admin dalam mode hanya-baca.
- Fase 7f: penghapusan modul daftar tugas bawaan acuan, pembersihan skema, dan penambahan ID pengujian login/registrasi.
