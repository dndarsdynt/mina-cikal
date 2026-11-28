package mina.cikal.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mina.cikal.util.DatePickerUtil;
import mina.cikal.util.KoneksiDB;

/**
 * DAO kueri laporan Data Pembenihan, Riwayat Aktivitas, dan Hasil Sortir beserta ringkasan (KF-14, KF-15).
 */
public class LaporanDAO {

    private final DecimalFormat intFormat;

    public LaporanDAO() {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.of("id", "ID"));
        sym.setGroupingSeparator('.');
        this.intFormat = new DecimalFormat("#,##0", sym);
    }

    public static class PembenihanRow {

        private final String no;
        private final String kodePembenihan;
        private final String kolam;
        private final String indukanJantan;
        private final String indukanBetina;
        private final String tanggalMulai;
        private final String tanggalSelesai;
        private final String hasilBenih;
        private final String statusPembenihan;

        public PembenihanRow(String no, String kodePembenihan, String kolam, String indukanJantan,
                String indukanBetina, String tanggalMulai, String tanggalSelesai,
                String hasilBenih, String statusPembenihan) {
            this.no = no;
            this.kodePembenihan = kodePembenihan;
            this.kolam = kolam;
            this.indukanJantan = indukanJantan;
            this.indukanBetina = indukanBetina;
            this.tanggalMulai = tanggalMulai;
            this.tanggalSelesai = tanggalSelesai;
            this.hasilBenih = hasilBenih;
            this.statusPembenihan = statusPembenihan;
        }

        public String getNo() { return no; }
        public String getKodePembenihan() { return kodePembenihan; }
        public String getKolam() { return kolam; }
        public String getIndukanJantan() { return indukanJantan; }
        public String getIndukanBetina() { return indukanBetina; }
        public String getTanggalMulai() { return tanggalMulai; }
        public String getTanggalSelesai() { return tanggalSelesai; }
        public String getHasilBenih() { return hasilBenih; }
        public String getStatusPembenihan() { return statusPembenihan; }
    }

    public static class AktivitasRow {

        private final String no;
        private final String kodePembenihan;
        private final String kolam;
        private final String tanggalAktivitas;
        private final String jenisAktivitas;
        private final String jenisPakan;
        private final String keterangan;

        public AktivitasRow(String no, String kodePembenihan, String kolam, String tanggalAktivitas,
                String jenisAktivitas, String jenisPakan, String keterangan) {
            this.no = no;
            this.kodePembenihan = kodePembenihan;
            this.kolam = kolam;
            this.tanggalAktivitas = tanggalAktivitas;
            this.jenisAktivitas = jenisAktivitas;
            this.jenisPakan = jenisPakan;
            this.keterangan = keterangan;
        }

        public String getNo() { return no; }
        public String getKodePembenihan() { return kodePembenihan; }
        public String getKolam() { return kolam; }
        public String getTanggalAktivitas() { return tanggalAktivitas; }
        public String getJenisAktivitas() { return jenisAktivitas; }
        public String getJenisPakan() { return jenisPakan; }
        public String getKeterangan() { return keterangan; }
    }

    public static class SortirRow {

        private final String no;
        private final String kodePembenihan;
        private final String kolam;
        private final String tanggalSortir;
        private final String bakSortir;
        private final String ukuranRange;
        private final String diameterLubang;
        private final String jumlahBenih;

        public SortirRow(String no, String kodePembenihan, String kolam, String tanggalSortir,
                String bakSortir, String ukuranRange, String diameterLubang, String jumlahBenih) {
            this.no = no;
            this.kodePembenihan = kodePembenihan;
            this.kolam = kolam;
            this.tanggalSortir = tanggalSortir;
            this.bakSortir = bakSortir;
            this.ukuranRange = ukuranRange;
            this.diameterLubang = diameterLubang;
            this.jumlahBenih = jumlahBenih;
        }

        public String getNo() { return no; }
        public String getKodePembenihan() { return kodePembenihan; }
        public String getKolam() { return kolam; }
        public String getTanggalSortir() { return tanggalSortir; }
        public String getBakSortir() { return bakSortir; }
        public String getUkuranRange() { return ukuranRange; }
        public String getDiameterLubang() { return diameterLubang; }
        public String getJumlahBenih() { return jumlahBenih; }
    }

    public static class QueryResult<T> {

        private final List<T> rows;
        private final String summaryText;

        public QueryResult(List<T> rows, String summaryText) {
            this.rows = rows;
            this.summaryText = summaryText;
        }

        public List<T> getRows() {
            return rows;
        }

        public String getSummaryText() {
            return summaryText;
        }
    }

    /**
     * Laporan 1: Data Pembenihan berdasarkan rentang tanggal mulai dan kolam opsional.
     */
    public QueryResult<PembenihanRow> queryPembenihan(Date tglDari, Date tglSampai, Integer idKolam) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.kode_pembenihan, k.kode_kolam, k.nama_kolam, "
                + "ij.kode_indukan AS kode_jantan, ij.strain AS strain_jantan, "
                + "ib.kode_indukan AS kode_betina, ib.strain AS strain_betina, "
                + "p.tanggal_mulai, p.tanggal_selesai, p.status_pembenihan, "
                + "COALESCE(hs.total_benih, 0) AS total_benih "
                + "FROM pembenihan p "
                + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                + "JOIN indukan ij ON ij.id_indukan = p.id_indukan_jantan "
                + "JOIN indukan ib ON ib.id_indukan = p.id_indukan_betina "
                + "LEFT JOIN (SELECT id_pembenihan, SUM(jumlah_benih) AS total_benih "
                + "           FROM hasil_sortir GROUP BY id_pembenihan) hs ON hs.id_pembenihan = p.id_pembenihan "
                + "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "p.tanggal_mulai", tglDari, tglSampai);
        if (idKolam != null && idKolam > 0) {
            sql.append(" AND p.id_kolam = ?");
            params.add(idKolam);
        }
        sql.append(" ORDER BY p.tanggal_mulai DESC, p.id_pembenihan DESC");

        List<PembenihanRow> rows = new ArrayList<>();
        int berjalan = 0;
        int selesai = 0;
        long totalBenihAll = 0L;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = prepareWithParams(conn, sql.toString(), params);
             ResultSet rs = ps.executeQuery()) {
            int idx = 1;
            while (rs.next()) {
                String status = rs.getString("status_pembenihan");
                if ("Berjalan".equals(status)) {
                    berjalan++;
                } else if ("Selesai".equals(status)) {
                    selesai++;
                }
                long benih = rs.getLong("total_benih");
                totalBenihAll += benih;

                String benihText = benih > 0 ? intFormat.format(benih) + " ekor" : "-";
                rows.add(new PembenihanRow(
                        String.valueOf(idx++),
                        rs.getString("kode_pembenihan"),
                        rs.getString("kode_kolam") + " - " + rs.getString("nama_kolam"),
                        rs.getString("kode_jantan") + " (" + rs.getString("strain_jantan") + ")",
                        rs.getString("kode_betina") + " (" + rs.getString("strain_betina") + ")",
                        DatePickerUtil.formatTanggal(rs.getDate("tanggal_mulai")),
                        DatePickerUtil.formatTanggal(rs.getDate("tanggal_selesai")),
                        benihText,
                        status
                ));
            }
        }

        String summary = "Total Siklus: " + rows.size()
                + "  |  Berjalan: " + berjalan
                + "  |  Selesai: " + selesai
                + "  |  Total Benih Panen: " + intFormat.format(totalBenihAll) + " ekor";
        return new QueryResult<>(rows, summary);
    }

    /**
     * Laporan 2: Riwayat Aktivitas Pembenihan berdasarkan periode aktivitas dan kode pembenihan opsional.
     */
    public QueryResult<AktivitasRow> queryAktivitas(Date tglDari, Date tglSampai, Integer idPembenihan) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.kode_pembenihan, k.kode_kolam, k.nama_kolam, "
                + "a.tanggal_aktivitas, a.jenis_aktivitas, a.jenis_pakan, a.keterangan "
                + "FROM aktivitas_pembenihan a "
                + "JOIN pembenihan p ON p.id_pembenihan = a.id_pembenihan "
                + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                + "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "a.tanggal_aktivitas", tglDari, tglSampai);
        if (idPembenihan != null && idPembenihan > 0) {
            sql.append(" AND a.id_pembenihan = ?");
            params.add(idPembenihan);
        }
        sql.append(" ORDER BY a.tanggal_aktivitas DESC, a.id_aktivitas DESC");

        List<AktivitasRow> rows = new ArrayList<>();
        int pemijahan = 0;
        int pakan = 0;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = prepareWithParams(conn, sql.toString(), params);
             ResultSet rs = ps.executeQuery()) {
            int idx = 1;
            while (rs.next()) {
                String jenis = rs.getString("jenis_aktivitas");
                if ("Pemijahan".equals(jenis)) {
                    pemijahan++;
                } else if ("Pemberian Pakan".equals(jenis)) {
                    pakan++;
                }
                String jenisPakan = rs.getString("jenis_pakan");
                String ket = rs.getString("keterangan");
                rows.add(new AktivitasRow(
                        String.valueOf(idx++),
                        rs.getString("kode_pembenihan"),
                        rs.getString("kode_kolam") + " - " + rs.getString("nama_kolam"),
                        DatePickerUtil.formatTanggal(rs.getDate("tanggal_aktivitas")),
                        jenis,
                        jenisPakan != null && !jenisPakan.isBlank() ? jenisPakan : "-",
                        ket != null && !ket.isBlank() ? ket : "-"
                ));
            }
        }

        int lainnya = rows.size() - pemijahan - pakan;
        String summary = "Total Catatan: " + rows.size()
                + "  |  Pemijahan: " + pemijahan
                + "  |  Pemberian Pakan: " + pakan
                + "  |  Lainnya: " + lainnya;
        return new QueryResult<>(rows, summary);
    }

    /**
     * Laporan 3: Hasil Sortir berdasarkan periode sortir, kode pembenihan opsional, dan bak sortir opsional.
     */
    public QueryResult<SortirRow> queryHasilSortir(Date tglDari, Date tglSampai,
            Integer idPembenihan, Integer idBak) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.kode_pembenihan, k.kode_kolam, k.nama_kolam, h.tanggal_sortir, "
                + "b.nomor_bak, b.ukuran_min_cm, b.ukuran_max_cm, b.diameter_lubang_mm, h.jumlah_benih "
                + "FROM hasil_sortir h "
                + "JOIN pembenihan p ON p.id_pembenihan = h.id_pembenihan "
                + "JOIN kolam k ON k.id_kolam = p.id_kolam "
                + "JOIN bak_sortir b ON b.id_bak = h.id_bak "
                + "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendDateRange(sql, params, "h.tanggal_sortir", tglDari, tglSampai);
        if (idPembenihan != null && idPembenihan > 0) {
            sql.append(" AND h.id_pembenihan = ?");
            params.add(idPembenihan);
        }
        if (idBak != null && idBak > 0) {
            sql.append(" AND h.id_bak = ?");
            params.add(idBak);
        }
        sql.append(" ORDER BY h.tanggal_sortir DESC, p.kode_pembenihan ASC, b.nomor_bak ASC");

        List<SortirRow> rows = new ArrayList<>();
        long totalBenih = 0L;

        try (Connection conn = KoneksiDB.getConnection();
             PreparedStatement ps = prepareWithParams(conn, sql.toString(), params);
             ResultSet rs = ps.executeQuery()) {
            int idx = 1;
            while (rs.next()) {
                int jumlah = rs.getInt("jumlah_benih");
                totalBenih += jumlah;
                rows.add(new SortirRow(
                        String.valueOf(idx++),
                        rs.getString("kode_pembenihan"),
                        rs.getString("kode_kolam") + " - " + rs.getString("nama_kolam"),
                        DatePickerUtil.formatTanggal(rs.getDate("tanggal_sortir")),
                        "Bak " + rs.getInt("nomor_bak"),
                        rs.getInt("ukuran_min_cm") + "-" + rs.getInt("ukuran_max_cm") + " cm",
                        rs.getBigDecimal("diameter_lubang_mm").stripTrailingZeros().toPlainString() + " mm",
                        intFormat.format(jumlah) + " ekor"
                ));
            }
        }

        String summary = "Total Baris Sortir: " + rows.size()
                + "  |  Total Benih Hasil Sortir: " + intFormat.format(totalBenih) + " ekor";
        return new QueryResult<>(rows, summary);
    }

    private void appendDateRange(StringBuilder sql, List<Object> params, String col, Date dari, Date sampai) {
        if (dari != null) {
            sql.append(" AND ").append(col).append(" >= ?");
            params.add(dari);
        }
        if (sampai != null) {
            sql.append(" AND ").append(col).append(" <= ?");
            params.add(sampai);
        }
    }

    private PreparedStatement prepareWithParams(Connection conn, String sql, List<Object> params) throws SQLException {
        PreparedStatement ps = conn.prepareStatement(sql);
        for (int i = 0; i < params.size(); i++) {
            Object val = params.get(i);
            if (val instanceof Date d) {
                ps.setDate(i + 1, d);
            } else if (val instanceof Integer n) {
                ps.setInt(i + 1, n);
            } else {
                ps.setObject(i + 1, val);
            }
        }
        return ps;
    }
}
