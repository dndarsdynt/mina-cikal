-- =====================================================================
-- Sistem Informasi Pencatatan Pembenihan Ikan Lele pada UMKM Mina Cikal
-- Skrip DDL MySQL 8.4 LTS / MariaDB 10.4+ (InnoDB, utf8mb4)
-- Disusun berdasarkan Laporan Tahap 1 Subbab 3.4
-- =====================================================================

CREATE DATABASE IF NOT EXISTS db_mina_cikal
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_mina_cikal;

-- 1. Tabel users ------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id_user       INT           NOT NULL AUTO_INCREMENT,
    username      VARCHAR(30)   NOT NULL,
    password_hash VARCHAR(100)  NOT NULL,
    nama_lengkap  VARCHAR(100)  NOT NULL,
    peran         ENUM('Pemilik','Petugas') NOT NULL,
    status_aktif  TINYINT(1)    NOT NULL DEFAULT 1,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_user),
    UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB;

-- 2. Tabel kolam ------------------------------------------------------
CREATE TABLE IF NOT EXISTS kolam (
    id_kolam    INT           NOT NULL AUTO_INCREMENT,
    kode_kolam  VARCHAR(10)   NOT NULL,
    nama_kolam  VARCHAR(50)   NOT NULL,
    keterangan  VARCHAR(255)  NULL,
    PRIMARY KEY (id_kolam),
    UNIQUE KEY uq_kolam_kode (kode_kolam)
) ENGINE=InnoDB;

-- 3. Tabel indukan ----------------------------------------------------
CREATE TABLE IF NOT EXISTS indukan (
    id_indukan     INT           NOT NULL AUTO_INCREMENT,
    kode_indukan   VARCHAR(10)   NOT NULL,
    jenis_kelamin  ENUM('Jantan','Betina') NOT NULL,
    strain         ENUM('Mutiara','Masamo') NOT NULL,
    berat_gram     DECIMAL(8,2)  NOT NULL,
    status_indukan ENUM('Tersedia','Digunakan','Istirahat','Tidak Aktif')
                                 NOT NULL DEFAULT 'Tersedia',
    PRIMARY KEY (id_indukan),
    UNIQUE KEY uq_indukan_kode (kode_indukan),
    CONSTRAINT chk_indukan_berat CHECK (berat_gram > 0),
    CONSTRAINT chk_indukan_kode CHECK (
        (jenis_kelamin = 'Jantan' AND kode_indukan LIKE 'J%') OR
        (jenis_kelamin = 'Betina' AND kode_indukan LIKE 'B%'))
) ENGINE=InnoDB;

-- 4. Tabel bak_sortir -------------------------------------------------
CREATE TABLE IF NOT EXISTS bak_sortir (
    id_bak             INT              NOT NULL AUTO_INCREMENT,
    nomor_bak          TINYINT UNSIGNED NOT NULL,
    ukuran_min_cm      TINYINT UNSIGNED NOT NULL,
    ukuran_max_cm      TINYINT UNSIGNED NOT NULL,
    diameter_lubang_mm DECIMAL(4,1)     NOT NULL,
    PRIMARY KEY (id_bak),
    UNIQUE KEY uq_bak_nomor (nomor_bak),
    CONSTRAINT chk_bak_nomor CHECK (nomor_bak BETWEEN 1 AND 10),
    CONSTRAINT chk_bak_ukuran CHECK (ukuran_min_cm < ukuran_max_cm)
) ENGINE=InnoDB;

-- 5. Tabel pembenihan -------------------------------------------------
-- id_kolam_aktif: kolom virtual penegak AB-11 (satu kolam hanya satu siklus Berjalan)
CREATE TABLE IF NOT EXISTS pembenihan (
    id_pembenihan          INT           NOT NULL AUTO_INCREMENT,
    kode_pembenihan        VARCHAR(20)   NOT NULL,
    id_kolam               INT           NOT NULL,
    id_indukan_jantan      INT           NOT NULL,
    id_indukan_betina      INT           NOT NULL,
    id_user                INT           NOT NULL,
    tanggal_mulai          DATE          NOT NULL,
    tanggal_selesai        DATE          NULL,
    perkiraan_jumlah_telur INT UNSIGNED  NULL,
    status_pembenihan      ENUM('Berjalan','Selesai','Dibatalkan')
                                         NOT NULL DEFAULT 'Berjalan',
    catatan                VARCHAR(255)  NULL,
    id_kolam_aktif         INT GENERATED ALWAYS AS (
        CASE WHEN status_pembenihan = 'Berjalan' THEN id_kolam END) VIRTUAL,
    PRIMARY KEY (id_pembenihan),
    UNIQUE KEY uq_pembenihan_kode (kode_pembenihan),
    UNIQUE KEY uq_pembenihan_kolam_aktif (id_kolam_aktif),
    CONSTRAINT chk_pembenihan_tanggal
        CHECK (tanggal_selesai IS NULL OR tanggal_selesai >= tanggal_mulai),
    CONSTRAINT fk_pembenihan_kolam FOREIGN KEY (id_kolam)
        REFERENCES kolam (id_kolam) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pembenihan_jantan FOREIGN KEY (id_indukan_jantan)
        REFERENCES indukan (id_indukan) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pembenihan_betina FOREIGN KEY (id_indukan_betina)
        REFERENCES indukan (id_indukan) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pembenihan_user FOREIGN KEY (id_user)
        REFERENCES users (id_user) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 6. Tabel aktivitas_pembenihan ---------------------------------------
CREATE TABLE IF NOT EXISTS aktivitas_pembenihan (
    id_aktivitas      INT          NOT NULL AUTO_INCREMENT,
    id_pembenihan     INT          NOT NULL,
    tanggal_aktivitas DATE         NOT NULL,
    jenis_aktivitas   ENUM('Pemijahan','Penetasan','Puasa',
                           'Pemberian Pakan','Penambahan Air') NOT NULL,
    jenis_pakan       ENUM('Cacing Sutra','Fengli 0','PF 500',
                           'PF 800','PF 1000','PF-1') NULL,
    keterangan        VARCHAR(255) NULL,
    PRIMARY KEY (id_aktivitas),
    KEY idx_aktivitas_tanggal (id_pembenihan, tanggal_aktivitas),
    CONSTRAINT chk_aktivitas_pakan CHECK (
        (jenis_aktivitas = 'Pemberian Pakan' AND jenis_pakan IS NOT NULL) OR
        (jenis_aktivitas <> 'Pemberian Pakan' AND jenis_pakan IS NULL)),
    CONSTRAINT fk_aktivitas_pembenihan FOREIGN KEY (id_pembenihan)
        REFERENCES pembenihan (id_pembenihan) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 7. Tabel hasil_sortir -----------------------------------------------
CREATE TABLE IF NOT EXISTS hasil_sortir (
    id_hasil      INT          NOT NULL AUTO_INCREMENT,
    id_pembenihan INT          NOT NULL,
    id_bak        INT          NOT NULL,
    tanggal_sortir DATE        NOT NULL,
    jumlah_benih  INT UNSIGNED NOT NULL,
    PRIMARY KEY (id_hasil),
    UNIQUE KEY uq_hasil_pembenihan_bak (id_pembenihan, id_bak),
    CONSTRAINT fk_hasil_pembenihan FOREIGN KEY (id_pembenihan)
        REFERENCES pembenihan (id_pembenihan) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_hasil_bak FOREIGN KEY (id_bak)
        REFERENCES bak_sortir (id_bak) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 8. Prosedur dan Trigger Validasi ------------------------------------
DROP PROCEDURE IF EXISTS sp_validasi_pasangan_indukan;
DROP PROCEDURE IF EXISTS sp_perbarui_status_istirahat;
DROP TRIGGER IF EXISTS trg_pembenihan_bi;
DROP TRIGGER IF EXISTS trg_pembenihan_bu;
DROP TRIGGER IF EXISTS trg_pembenihan_ai;
DROP TRIGGER IF EXISTS trg_aktivitas_ai;
DROP TRIGGER IF EXISTS trg_pembenihan_ad;

DELIMITER //

CREATE PROCEDURE sp_validasi_pasangan_indukan(
    IN p_jantan INT, IN p_betina INT, IN p_cek_status TINYINT(1))
BEGIN
    DECLARE v_jk_j, v_st_j, v_status_j VARCHAR(12);
    DECLARE v_jk_b, v_st_b, v_status_b VARCHAR(12);

    SELECT jenis_kelamin, strain, status_indukan
      INTO v_jk_j, v_st_j, v_status_j
      FROM indukan WHERE id_indukan = p_jantan;

    SELECT jenis_kelamin, strain, status_indukan
      INTO v_jk_b, v_st_b, v_status_b
      FROM indukan WHERE id_indukan = p_betina;

    IF v_jk_j <> 'Jantan' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Indukan jantan harus berjenis Jantan.';
    END IF;
    IF v_jk_b <> 'Betina' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Indukan betina harus berjenis Betina.';
    END IF;
    IF v_st_j <> v_st_b THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Strain indukan jantan dan betina harus sama.';
    END IF;
    IF p_cek_status = 1
       AND (v_status_j <> 'Tersedia' OR v_status_b <> 'Tersedia') THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Kedua indukan harus berstatus Tersedia.';
    END IF;
END//

CREATE TRIGGER trg_pembenihan_bi BEFORE INSERT ON pembenihan
FOR EACH ROW
BEGIN
    CALL sp_validasi_pasangan_indukan(
        NEW.id_indukan_jantan, NEW.id_indukan_betina, 1);
END//

CREATE TRIGGER trg_pembenihan_bu BEFORE UPDATE ON pembenihan
FOR EACH ROW
BEGIN
    CALL sp_validasi_pasangan_indukan(
        NEW.id_indukan_jantan, NEW.id_indukan_betina, 0);
END//

CREATE TRIGGER trg_pembenihan_ai AFTER INSERT ON pembenihan
FOR EACH ROW
BEGIN
    IF NEW.status_pembenihan = 'Berjalan' THEN
        UPDATE indukan SET status_indukan = 'Digunakan'
         WHERE id_indukan IN (NEW.id_indukan_jantan, NEW.id_indukan_betina);
    END IF;
END//

CREATE TRIGGER trg_aktivitas_ai AFTER INSERT ON aktivitas_pembenihan
FOR EACH ROW
BEGIN
    IF NEW.jenis_aktivitas = 'Pemijahan' THEN
        UPDATE indukan SET status_indukan = 'Istirahat'
         WHERE id_indukan IN (
            SELECT id FROM (
                SELECT id_indukan_jantan AS id FROM pembenihan
                 WHERE id_pembenihan = NEW.id_pembenihan
                UNION ALL
                SELECT id_indukan_betina FROM pembenihan
                 WHERE id_pembenihan = NEW.id_pembenihan
            ) AS pasangan);
    END IF;
END//

CREATE TRIGGER trg_pembenihan_ad AFTER DELETE ON pembenihan
FOR EACH ROW
BEGIN
    UPDATE indukan SET status_indukan = 'Tersedia'
     WHERE id_indukan IN (OLD.id_indukan_jantan, OLD.id_indukan_betina)
       AND status_indukan = 'Digunakan';
END//

CREATE PROCEDURE sp_perbarui_status_istirahat()
BEGIN
    UPDATE indukan i
    JOIN (
        SELECT pasangan.id_indukan,
               MAX(ap.tanggal_aktivitas) AS tgl_pemijahan_terakhir
          FROM aktivitas_pembenihan ap
          JOIN (
              SELECT id_pembenihan, id_indukan_jantan AS id_indukan FROM pembenihan
              UNION ALL
              SELECT id_pembenihan, id_indukan_betina FROM pembenihan
          ) AS pasangan ON pasangan.id_pembenihan = ap.id_pembenihan
         WHERE ap.jenis_aktivitas = 'Pemijahan'
         GROUP BY pasangan.id_indukan
    ) AS t ON t.id_indukan = i.id_indukan
       SET i.status_indukan = 'Tersedia'
     WHERE i.status_indukan = 'Istirahat'
       AND t.tgl_pemijahan_terakhir <= DATE_SUB(CURDATE(), INTERVAL 1 MONTH);
END//

DELIMITER ;

-- 9. Data Awal --------------------------------------------------------
INSERT IGNORE INTO bak_sortir
    (nomor_bak, ukuran_min_cm, ukuran_max_cm, diameter_lubang_mm) VALUES
    (1, 1, 2, 4.0), (2, 2, 3, 5.0), (3, 3, 4, 6.0), (4, 4, 5, 8.0),
    (5, 5, 6, 9.0), (6, 6, 7, 11.0), (7, 7, 8, 12.0), (8, 8, 9, 14.0),
    (9, 9, 10, 16.0), (10, 10, 11, 19.0);

-- Akun awal Pemilik (username: pemilik, kata sandi: admin123)
INSERT IGNORE INTO users (username, password_hash, nama_lengkap, peran, status_aktif)
VALUES ('pemilik',
        '$2a$10$eie5a9COX7UrI8skTsRXgeQAlTcgsRbKMmoo7zljcho1aPB.8/VYa',
        'Pemilik UMKM Mina Cikal', 'Pemilik', 1);

-- Akun awal Petugas (username: petugas1, kata sandi: petugas123)
INSERT IGNORE INTO users (username, password_hash, nama_lengkap, peran, status_aktif)
VALUES ('petugas1',
        '$2a$10$NDGPCY/6bUGMjGVW0mZas.ZeaVZ4/ayUx.ziOEOrwLKrAJcAlaT96',
        'Dinda Dwi Rosdiyanti', 'Petugas', 1);
