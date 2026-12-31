# Mina Cikal Hatchery Management System (Desktop)

Desktop application built with Java Swing, JDBC (MySQL/MariaDB), and JasperReports 7 to record catfish hatchery cycles for UMKM Mina Cikal (UI copy in Indonesian). Developed for the Desktop Programming course (`TINFCW242108`).

## Architecture & Project Structure

- `src/mina/cikal/MinaCikal.java` application entry point
- `src/mina/cikal/view/` presentation layer (10 NetBeans GUI Builder `JFrame` and `JPanel` forms, `.java` + `.form`, kept free of SQL queries)
- `src/mina/cikal/model/` entity and model classes
- `src/mina/cikal/dao/` data access layer using JDBC `PreparedStatement`
- `src/mina/cikal/util/` helpers for database connections (`KoneksiDB`), BCrypt password hashing (`PasswordUtil`), role sessions (`UserSession`), date pickers (`DatePickerUtil`), and JasperReports generation (`LaporanReportUtil`)
- `src/mina/cikal/report/` JasperReports 7.0.3 `.jrxml` templates for hatchery records, activity history, and sorting results
- `config/db.properties` database connection settings (supports 1-tier and 2-tier setups)
- `sql/db_mina_cikal.sql` DDL script with 7 normalized (3NF) tables, triggers, stored procedures, and seed data
- `lib/` bundled libraries (`mysql-connector-j`, `jbcrypt`, `LGoodDatePicker`, and JasperReports 7.0.3)

## Features

- BCrypt login/logout and role-based access control (Owner vs Staff)
- Master data CRUD for ponds and broodstock with auto-generated codes (`J001`/`B001`), search, filtering, and automatic rest status updates
- Transaction records for hatchery batches, breeding activities, and sorting results (tanks 1 to 10 with automatic totals)
- Live dashboard statistics
- Report preview (`JasperViewer`) and PDF export via JasperReports 7.0.3
- Staff account management restricted to Owner role

## Local Setup

1. Start **MySQL/MariaDB** (for example via XAMPP on port `3306`).
2. Import [sql/db_mina_cikal.sql](sql/db_mina_cikal.sql) into MySQL/MariaDB.
3. Adjust [config/db.properties](config/db.properties) if your host, port, username, or password differs.
4. Open the project in **Apache NetBeans** and press **Run (`F6`)**, or run `java -jar dist/mina-cikal.jar` after **Clean and Build (`Shift+F11`)**.

### Demo Accounts

| Role | Username | Password |
| :--- | :--- | :--- |
| Owner (`Pemilik`) | `pemilik` | `admin123` |
| Staff (`Petugas`) | `petugas1` | `petugas123` |

## Development Stages & Git Tags

Each milestone is tagged so you can inspect or roll back cleanly:

- `tahap1-database` project initialization and `db_mina_cikal.sql`
- `tahap1-desain-ui` 10 Java Swing form prototypes
- `tahap2-setup-koneksi` JAR dependencies, `config/db.properties`, `KoneksiDB`, and `PasswordUtil`
- `tahap2-modul1-login-rbac` BCrypt authentication and Owner/Staff RBAC
- `tahap2-modul2-master-data` pond and broodstock CRUD
- `tahap2-modul3-transaksi` hatchery cycles, activity logs, sorting results, and date pickers
- `tahap2-modul4-dashboard-laporan-akun` live dashboard, PDF reporting, and staff account management

```bash
git log --oneline --decorate
git tag -l
```

## License

MIT. See [LICENSE](./LICENSE).
