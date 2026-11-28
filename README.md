# Sistem Informasi Pencatatan Pembenihan Ikan Lele — UMKM Mina Cikal

Aplikasi desktop berbasis **Java Swing**, **JDBC (MySQL/MariaDB)**, dan **JasperReports** untuk mendukung pencatatan siklus pembenihan ikan lele di UMKM Mina Cikal (Mata Kuliah Pemrograman Desktop `TINFCW242108`, Jalur A — SDGs).

## Struktur Proyek & Arsitektur Berlapis
- `src/mina/cikal/MinaCikal.java` — Entry point aplikasi.
- `src/mina/cikal/view/` — Lapisan Presentation (`JFrame Form` & `JPanel Form` NetBeans GUI Builder `.java` + `.form`, tanpa query SQL).
- `src/mina/cikal/model/` — Lapisan Model/Entity.
- `src/mina/cikal/dao/` — Lapisan Akses Data (DAO + JDBC `PreparedStatement`).
- `src/mina/cikal/util/` — Utilitas koneksi (`KoneksiDB`), keamanan kata sandi BCrypt (`PasswordUtil`), sesi hak akses (`UserSession`), pemilih tanggal (`DatePickerUtil`), dan laporan JasperReports (`LaporanReportUtil`).
- `src/mina/cikal/report/` — Templat `.jrxml` JasperReports 7.0.3 untuk Laporan Data Pembenihan, Riwayat Aktivitas, dan Hasil Sortir.
- `config/db.properties` — Konfigurasi koneksi server basis data (mendukung mode 1-tier maupun 2-tier).
- `sql/db_mina_cikal.sql` — Skrip DDL 7 tabel berelasi (3NF), trigger, stored procedure, dan data awal.
- `lib/` — Pustaka eksternal (`mysql-connector-j`, `jbcrypt`, `LGoodDatePicker`, dan `JasperReports 7.0.3`).

## Cara Menjalankan Proyek
1. Jalankan layanan **MySQL/MariaDB** pada XAMPP Control Panel (port `3306`).
2. Impor skrip [sql/db_mina_cikal.sql](sql/db_mina_cikal.sql) ke MySQL/MariaDB.
3. Sesuaikan pengaturan koneksi di [config/db.properties](config/db.properties) bila port/user/password berbeda.
4. Buka proyek di **Apache NetBeans**, lalu jalankan **Run (`F6`)** atau jalankan `java -jar dist/mina-cikal.jar` setelah **Clean and Build (`Shift+F11`)**.

### Akun Uji Awal
| Peran | Username | Kata Sandi |
|---|---|---|
| Pemilik | `pemilik` | `admin123` |
| Petugas | `petugas1` | `petugas123` |

## Riwayat Tahap & Cara Rollback di Git / GitHub
Setiap tahap pengembangan disimpan dalam commit terpisah beserta **Git Tag**:
- `tahap1-database` — Inisialisasi proyek dan skrip DDL basis data `db_mina_cikal.sql`.
- `tahap1-desain-ui` — Prototipe visual 10 form Java Swing (`.java` + `.form` NetBeans GUI Builder).
- `tahap2-setup-koneksi` — Penambahan pustaka JAR (`lib/`), `config/db.properties`, `KoneksiDB`, dan `PasswordUtil`.
- `tahap2-modul1-login-rbac` — Implementasi Login/Logout BCrypt, sesi pengguna, dan hak akses Pemilik vs Petugas.
- `tahap2-modul2-master-data` — Implementasi CRUD Data Kolam & Data Indukan (kode otomatis `J001`/`B001`, filter, pencarian, dan pembaruan status istirahat otomatis).
- `tahap2-modul3-transaksi` — Implementasi transaksi Data Pembenihan, Aktivitas Pembenihan, Hasil Sortir (bak 1–10 + total otomatis), dan pemilih tanggal `LGoodDatePicker`.
- `tahap2-modul4-dashboard-laporan-akun` — Implementasi Dashboard statistik langsung, Laporan + JasperViewer + ekspor PDF (`JasperReports 7.0.3`), dan Kelola Akun Petugas (BCrypt + RBAC Pemilik).

### Melihat Riwayat Commit & Tag
```bash
git log --oneline --decorate
git tag -l
```

### Cara Rollback ke Tahap Tertentu
1. **Memeriksa versi tahap lama tanpa mengubah riwayat:**
   ```bash
   git checkout <nama-tag-atau-commit-id>
   ```
   Untuk kembali ke cabang utama terbaru:
   ```bash
   git switch main
   ```
2. **Membatalkan perubahan commit terakhir dengan aman (membuat commit pembatalan baru):**
   ```bash
   git revert <commit-id>
   ```
3. **Menyelaraskan ulang basis data saat rollback:**
   Jalankan ulang skrip `sql/db_mina_cikal.sql` pada tag/commit tersebut ke MySQL/MariaDB (jika perlu mulai bersih, jalankan `DROP DATABASE IF EXISTS db_mina_cikal;` terlebih dahulu).
