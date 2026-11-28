/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import com.github.lgooddatepicker.components.DatePicker;
import java.beans.Beans;
import java.io.File;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.HasilSortirDAO;
import mina.cikal.dao.LaporanDAO;
import mina.cikal.dao.PembenihanDAO;
import mina.cikal.model.BakSortir;
import mina.cikal.model.Kolam;
import mina.cikal.model.Pembenihan;
import mina.cikal.util.DatePickerUtil;
import mina.cikal.util.KoneksiDB;
import mina.cikal.util.LaporanReportUtil;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperPrint;

/**
 * LaporanView - Form Pratinjau dan Ekspor Laporan
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal (KF-14, KF-15)
 * 
 * @author azlir
 */
public class LaporanView extends javax.swing.JPanel {

    private final LaporanDAO laporanDAO = new LaporanDAO();
    private final PembenihanDAO pembenihanDAO = new PembenihanDAO();
    private final HasilSortirDAO hasilSortirDAO = new HasilSortirDAO();

    private DatePicker dpDari;
    private DatePicker dpSampai;

    private List<Kolam> listKolam = new ArrayList<>();
    private List<Pembenihan> listPembenihan = new ArrayList<>();
    private List<BakSortir> listBak = new ArrayList<>();
    private boolean isPopulating = false;

    private int lastJenisIndex = 0;
    private String lastPeriode = "Semua Periode";
    private String lastFilterInfo = "Semua";
    private String lastRingkasan = "-";
    private List<?> lastRows = List.of();

    /**
     * Creates new form LaporanView
     */
    public LaporanView() {
        initComponents();
        dpDari = DatePickerUtil.replaceTextField(pnlFilter, txtTanggalDari, true);
        dpSampai = DatePickerUtil.replaceTextField(pnlFilter, txtTanggalSampai, true);

        if (!Beans.isDesignTime()) {
            loadReferensiFilter();
            initDefaultFilter();
            updateFilterVisibility();
            tampilkanLaporan();
        }
    }

    private void loadReferensiFilter() {
        isPopulating = true;
        try {
            listKolam = pembenihanDAO.findAllKolam();
            cmbKolam.removeAllItems();
            cmbKolam.addItem("Semua");
            for (Kolam k : listKolam) {
                cmbKolam.addItem(k.toString());
            }

            listPembenihan = pembenihanDAO.findAll();
            cmbPembenihan.removeAllItems();
            cmbPembenihan.addItem("Semua");
            for (Pembenihan p : listPembenihan) {
                cmbPembenihan.addItem(p.getKodePembenihan() + " (" + p.getKodeKolam() + ")");
            }

            listBak = hasilSortirDAO.findAllBakSortir();
            cmbBak.removeAllItems();
            cmbBak.addItem("Semua");
            for (BakSortir b : listBak) {
                cmbBak.addItem("Bak " + b.getNomorBak() + " (" + b.getUkuranMinCm() + "-" + b.getUkuranMaxCm() + " cm)");
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KoneksiDB.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        } finally {
            isPopulating = false;
        }
    }

    private void initDefaultFilter() {
        isPopulating = true;
        try {
            LocalDate now = LocalDate.now();
            cmbJenisLaporan.setSelectedIndex(0);
            dpDari.setDate(now.withDayOfMonth(1));
            dpSampai.setDate(now.withDayOfMonth(now.lengthOfMonth()));
            if (cmbKolam.getItemCount() > 0) {
                cmbKolam.setSelectedIndex(0);
            }
            if (cmbPembenihan.getItemCount() > 0) {
                cmbPembenihan.setSelectedIndex(0);
            }
            if (cmbBak.getItemCount() > 0) {
                cmbBak.setSelectedIndex(0);
            }
        } finally {
            isPopulating = false;
        }
    }

    private void updateFilterVisibility() {
        int idx = cmbJenisLaporan.getSelectedIndex();
        if (idx == 0) {
            cmbKolam.setEnabled(true);
            cmbPembenihan.setEnabled(false);
            cmbBak.setEnabled(false);
            lblKetFilter.setText("Filter aktif: periode tanggal mulai & Kolam (kosongkan tanggal untuk semua periode).");
            lblInfoPratinjau.setText("Data Laporan Pembenihan");
        } else if (idx == 1) {
            cmbKolam.setEnabled(false);
            cmbPembenihan.setEnabled(true);
            cmbBak.setEnabled(false);
            lblKetFilter.setText("Filter aktif: periode tanggal aktivitas & Kode pembenihan (kosongkan tanggal untuk semua periode).");
            lblInfoPratinjau.setText("Data Riwayat Aktivitas");
        } else {
            cmbKolam.setEnabled(false);
            cmbPembenihan.setEnabled(true);
            cmbBak.setEnabled(true);
            lblKetFilter.setText("Filter aktif: periode tanggal sortir, Kode pembenihan & Bak sortir (kosongkan tanggal untuk semua).");
            lblInfoPratinjau.setText("Data Hasil Sortir Benih");
        }
    }

    private boolean tampilkanLaporan() {
        LocalDate tglDari = DatePickerUtil.readValidatedDate(dpDari, "Tanggal dari", false);
        if (DatePickerUtil.hasInvalidRawText(dpDari)) {
            return false;
        }
        LocalDate tglSampai = DatePickerUtil.readValidatedDate(dpSampai, "Tanggal sampai", false);
        if (DatePickerUtil.hasInvalidRawText(dpSampai)) {
            return false;
        }
        if (tglDari != null && tglSampai != null && tglSampai.isBefore(tglDari)) {
            JOptionPane.showMessageDialog(this, "Tanggal sampai tidak boleh lebih awal dari tanggal dari.",
                    "Validasi Tanggal", JOptionPane.WARNING_MESSAGE);
            dpSampai.getComponentDateTextField().requestFocus();
            return false;
        }

        Date sqlDari = DatePickerUtil.toSqlDate(tglDari);
        Date sqlSampai = DatePickerUtil.toSqlDate(tglSampai);
        lastPeriode = formatPeriode(tglDari, tglSampai);
        lastJenisIndex = cmbJenisLaporan.getSelectedIndex();

        try {
            if (lastJenisIndex == 0) {
                Integer idKolam = getSelectedKolamId();
                lastFilterInfo = "Kolam: " + cmbKolam.getSelectedItem();
                LaporanDAO.QueryResult<LaporanDAO.PembenihanRow> res =
                        laporanDAO.queryPembenihan(sqlDari, sqlSampai, idKolam);
                applyPembenihanTable(res);
            } else if (lastJenisIndex == 1) {
                Integer idPembenihan = getSelectedPembenihanId();
                lastFilterInfo = "Siklus: " + cmbPembenihan.getSelectedItem();
                LaporanDAO.QueryResult<LaporanDAO.AktivitasRow> res =
                        laporanDAO.queryAktivitas(sqlDari, sqlSampai, idPembenihan);
                applyAktivitasTable(res);
            } else {
                Integer idPembenihan = getSelectedPembenihanId();
                Integer idBak = getSelectedBakId();
                lastFilterInfo = "Siklus: " + cmbPembenihan.getSelectedItem() + "  |  Bak: " + cmbBak.getSelectedItem();
                LaporanDAO.QueryResult<LaporanDAO.SortirRow> res =
                        laporanDAO.queryHasilSortir(sqlDari, sqlSampai, idPembenihan, idBak);
                applySortirTable(res);
            }
            return true;
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KoneksiDB.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private void applyPembenihanTable(LaporanDAO.QueryResult<LaporanDAO.PembenihanRow> res) {
        DefaultTableModel model = createReadOnlyModel(new String[]{
            "Kode PB", "Kolam", "Indukan Jantan", "Indukan Betina", "Tgl Mulai", "Tgl Selesai", "Hasil Benih", "Status"
        });
        for (LaporanDAO.PembenihanRow r : res.getRows()) {
            model.addRow(new Object[]{
                r.getKodePembenihan(), r.getKolam(), r.getIndukanJantan(), r.getIndukanBetina(),
                r.getTanggalMulai(), r.getTanggalSelesai(), r.getHasilBenih(), r.getStatusPembenihan()
            });
        }
        tblLaporan.setModel(model);
        lastRows = res.getRows();
        lastRingkasan = res.getSummaryText();
        lblRingkasan.setText(lastRingkasan);
        lblInfoPratinjau.setText("Pratinjau Data Pembenihan (" + res.getRows().size() + " baris)");
    }

    private void applyAktivitasTable(LaporanDAO.QueryResult<LaporanDAO.AktivitasRow> res) {
        DefaultTableModel model = createReadOnlyModel(new String[]{
            "Kode PB", "Kolam", "Tgl Aktivitas", "Jenis Aktivitas", "Jenis Pakan", "Keterangan"
        });
        for (LaporanDAO.AktivitasRow r : res.getRows()) {
            model.addRow(new Object[]{
                r.getKodePembenihan(), r.getKolam(), r.getTanggalAktivitas(),
                r.getJenisAktivitas(), r.getJenisPakan(), r.getKeterangan()
            });
        }
        tblLaporan.setModel(model);
        lastRows = res.getRows();
        lastRingkasan = res.getSummaryText();
        lblRingkasan.setText(lastRingkasan);
        lblInfoPratinjau.setText("Pratinjau Riwayat Aktivitas (" + res.getRows().size() + " baris)");
    }

    private void applySortirTable(LaporanDAO.QueryResult<LaporanDAO.SortirRow> res) {
        DefaultTableModel model = createReadOnlyModel(new String[]{
            "Kode PB", "Kolam", "Tgl Sortir", "Bak", "Ukuran", "Diameter", "Jumlah Benih"
        });
        for (LaporanDAO.SortirRow r : res.getRows()) {
            model.addRow(new Object[]{
                r.getKodePembenihan(), r.getKolam(), r.getTanggalSortir(),
                r.getBakSortir(), r.getUkuranRange(), r.getDiameterLubang(), r.getJumlahBenih()
            });
        }
        tblLaporan.setModel(model);
        lastRows = res.getRows();
        lastRingkasan = res.getSummaryText();
        lblRingkasan.setText(lastRingkasan);
        lblInfoPratinjau.setText("Pratinjau Hasil Sortir (" + res.getRows().size() + " baris)");
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(new Object[][]{}, cols) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
    }

    private Integer getSelectedKolamId() {
        int idx = cmbKolam.getSelectedIndex();
        return (idx > 0 && idx - 1 < listKolam.size()) ? listKolam.get(idx - 1).getIdKolam() : null;
    }

    private Integer getSelectedPembenihanId() {
        int idx = cmbPembenihan.getSelectedIndex();
        return (idx > 0 && idx - 1 < listPembenihan.size()) ? listPembenihan.get(idx - 1).getIdPembenihan() : null;
    }

    private Integer getSelectedBakId() {
        int idx = cmbBak.getSelectedIndex();
        return (idx > 0 && idx - 1 < listBak.size()) ? listBak.get(idx - 1).getIdBak() : null;
    }

    private String formatPeriode(LocalDate dari, LocalDate sampai) {
        if (dari != null && sampai != null) {
            return DatePickerUtil.formatTanggal(dari) + " s/d " + DatePickerUtil.formatTanggal(sampai);
        }
        if (dari != null) {
            return "Mulai " + DatePickerUtil.formatTanggal(dari);
        }
        if (sampai != null) {
            return "Sampai " + DatePickerUtil.formatTanggal(sampai);
        }
        return "Semua Periode";
    }

    private JasperPrint buildCurrentJasperPrint() throws JRException {
        if (!tampilkanLaporan()) {
            return null;
        }
        if (lastRows.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada data pada filter yang dipilih untuk dicetak atau diekspor.",
                    "Data Kosong", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        String template;
        String judul;
        if (lastJenisIndex == 0) {
            template = LaporanReportUtil.TEMPLATE_PEMBENIHAN;
            judul = "LAPORAN DATA PEMBENIHAN IKAN LELE";
        } else if (lastJenisIndex == 1) {
            template = LaporanReportUtil.TEMPLATE_AKTIVITAS;
            judul = "LAPORAN RIWAYAT AKTIVITAS PEMBENIHAN";
        } else {
            template = LaporanReportUtil.TEMPLATE_SORTIR;
            judul = "LAPORAN HASIL SORTIR BENIH IKAN LELE";
        }
        return LaporanReportUtil.buildPrint(template, judul, lastPeriode, lastFilterInfo, lastRingkasan, lastRows);
    }

    private String getDefaultPdfFilename() {
        String prefix = switch (lastJenisIndex) {
            case 1 -> "Laporan_Aktivitas_Pembenihan_";
            case 2 -> "Laporan_Hasil_Sortir_";
            default -> "Laporan_Data_Pembenihan_";
        };
        return prefix + DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDate.now()) + ".pdf";
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblJudul = new javax.swing.JLabel();
        pnlFilter = new javax.swing.JPanel();
        lblJenisLaporan = new javax.swing.JLabel();
        cmbJenisLaporan = new javax.swing.JComboBox<>();
        lblTanggalDari = new javax.swing.JLabel();
        txtTanggalDari = new javax.swing.JTextField();
        lblSampai = new javax.swing.JLabel();
        txtTanggalSampai = new javax.swing.JTextField();
        lblKolam = new javax.swing.JLabel();
        cmbKolam = new javax.swing.JComboBox<>();
        lblPembenihan = new javax.swing.JLabel();
        cmbPembenihan = new javax.swing.JComboBox<>();
        lblBak = new javax.swing.JLabel();
        cmbBak = new javax.swing.JComboBox<>();
        lblKetFilter = new javax.swing.JLabel();
        btnTampilkan = new javax.swing.JButton();
        btnPratinjauCetak = new javax.swing.JButton();
        btnEksporPdf = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();
        pnlPratinjau = new javax.swing.JPanel();
        scrollTabel = new javax.swing.JScrollPane();
        tblLaporan = new javax.swing.JTable();
        lblInfoPratinjau = new javax.swing.JLabel();
        lblRingkasan = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("LAPORAN PEMBENIHAN DAN HASIL SORTIR");

        pnlFilter.setBackground(new java.awt.Color(255, 255, 255));
        pnlFilter.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 1, true));

        lblJenisLaporan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblJenisLaporan.setForeground(new java.awt.Color(33, 37, 41));
        lblJenisLaporan.setText("Jenis laporan");

        cmbJenisLaporan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbJenisLaporan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "1. Laporan Data Pembenihan", "2. Laporan Riwayat Aktivitas", "3. Laporan Hasil Sortir" }));
        cmbJenisLaporan.addActionListener(this::cmbJenisLaporanActionPerformed);

        lblTanggalDari.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTanggalDari.setForeground(new java.awt.Color(33, 37, 41));
        lblTanggalDari.setText("Tanggal dari");

        txtTanggalDari.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTanggalDari.setText("01-11-2026");

        lblSampai.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblSampai.setForeground(new java.awt.Color(33, 37, 41));
        lblSampai.setText("sampai");

        txtTanggalSampai.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTanggalSampai.setText("30-11-2026");

        lblKolam.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKolam.setForeground(new java.awt.Color(33, 37, 41));
        lblKolam.setText("Kolam");

        cmbKolam.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbKolam.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Semua", "K01 - Kolam 1", "K02 - Kolam 2", "K03 - Kolam 3" }));

        lblPembenihan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPembenihan.setForeground(new java.awt.Color(33, 37, 41));
        lblPembenihan.setText("Kode pembenihan");

        cmbPembenihan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbPembenihan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Semua", "PB-202611-001", "PB-202611-002", "PB-202610-008" }));

        lblBak.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBak.setForeground(new java.awt.Color(33, 37, 41));
        lblBak.setText("Bak");

        cmbBak.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbBak.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Semua", "Bak 1 (1-2 cm)", "Bak 2 (2-3 cm)", "Bak 3 (3-4 cm)", "Bak 4 (4-5 cm)" }));

        lblKetFilter.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblKetFilter.setForeground(new java.awt.Color(92, 98, 108));

        btnTampilkan.setBackground(new java.awt.Color(27, 73, 101));
        btnTampilkan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnTampilkan.setForeground(new java.awt.Color(255, 255, 255));
        btnTampilkan.setText("Tampilkan");
        btnTampilkan.addActionListener(this::btnTampilkanActionPerformed);

        btnPratinjauCetak.setBackground(new java.awt.Color(44, 94, 138));
        btnPratinjauCetak.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnPratinjauCetak.setForeground(new java.awt.Color(255, 255, 255));
        btnPratinjauCetak.setText("Pratinjau Cetak");
        btnPratinjauCetak.addActionListener(this::btnPratinjauCetakActionPerformed);

        btnEksporPdf.setBackground(new java.awt.Color(43, 147, 72));
        btnEksporPdf.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnEksporPdf.setForeground(new java.awt.Color(255, 255, 255));
        btnEksporPdf.setText("Ekspor ke PDF");
        btnEksporPdf.addActionListener(this::btnEksporPdfActionPerformed);

        btnReset.setBackground(new java.awt.Color(233, 236, 239));
        btnReset.setForeground(new java.awt.Color(33, 37, 41));
        btnReset.setText("Reset Filter");
        btnReset.addActionListener(this::btnResetActionPerformed);

        javax.swing.GroupLayout pnlFilterLayout = new javax.swing.GroupLayout(pnlFilter);
        pnlFilter.setLayout(pnlFilterLayout);
        pnlFilterLayout.setHorizontalGroup(
            pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFilterLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblKetFilter)
                    .addGroup(pnlFilterLayout.createSequentialGroup()
                        .addComponent(btnTampilkan, javax.swing.GroupLayout.PREFERRED_SIZE, 115, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnPratinjauCetak, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnEksporPdf, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnReset, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(pnlFilterLayout.createSequentialGroup()
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblJenisLaporan)
                            .addComponent(lblKolam))
                        .addGap(18, 18, 18)
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(cmbKolam, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(cmbJenisLaporan, 0, 210, Short.MAX_VALUE))
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(pnlFilterLayout.createSequentialGroup()
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(lblTanggalDari))
                            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlFilterLayout.createSequentialGroup()
                                .addGap(8, 8, 8)
                                .addComponent(lblPembenihan)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(cmbPembenihan, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(txtTanggalDari, javax.swing.GroupLayout.DEFAULT_SIZE, 134, Short.MAX_VALUE))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblBak)
                            .addComponent(lblSampai))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtTanggalSampai, javax.swing.GroupLayout.DEFAULT_SIZE, 134, Short.MAX_VALUE)
                            .addComponent(cmbBak, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
                .addContainerGap(20, Short.MAX_VALUE))
        );
        pnlFilterLayout.setVerticalGroup(
            pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFilterLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblJenisLaporan)
                    .addComponent(cmbJenisLaporan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTanggalDari)
                    .addComponent(txtTanggalDari, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblSampai)
                    .addComponent(txtTanggalSampai, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKolam)
                    .addComponent(cmbKolam, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPembenihan)
                    .addComponent(cmbPembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblBak)
                    .addComponent(cmbBak, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblKetFilter)
                .addGap(18, 18, 18)
                .addGroup(pnlFilterLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnTampilkan, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPratinjauCetak, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEksporPdf, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReset, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(16, Short.MAX_VALUE))
        );

        pnlPratinjau.setBackground(new java.awt.Color(255, 255, 255));
        pnlPratinjau.setBorder(javax.swing.BorderFactory.createTitledBorder("Pratinjau Laporan (JasperViewer / Tabel Hasil Query)"));

        tblLaporan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblLaporan.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"PB-202611-001", "K01", "J001 (Mutiara)", "B001 (Mutiara)", "01-11-2026", "-", "-", "Berjalan"},
                {"PB-202611-002", "K02", "J002 (Masamo)", "B002 (Masamo)", "03-11-2026", "-", "-", "Berjalan"},
                {"PB-202610-008", "K03", "J003 (Mutiara)", "B003 (Mutiara)", "10-10-2026", "05-11-2026", "82.500 ekor", "Selesai"}
            },
            new String [] {
                "Kode PB", "Kolam", "Indukan Jantan", "Indukan Betina", "Tgl Mulai", "Tgl Selesai", "Hasil Benih", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class
            };
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblLaporan.setRowHeight(26);
        scrollTabel.setViewportView(tblLaporan);

        lblInfoPratinjau.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblInfoPratinjau.setForeground(new java.awt.Color(92, 98, 108));
        lblInfoPratinjau.setText("(contoh pratinjau untuk Laporan Data Pembenihan; kolom menyesuaikan jenis laporan)");

        lblRingkasan.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        lblRingkasan.setForeground(new java.awt.Color(27, 73, 101));
        lblRingkasan.setText("Total Siklus: 3  |  Siklus Berjalan: 2  |  Siklus Selesai: 1  |  Total Benih Panen: 82.500 ekor");

        javax.swing.GroupLayout pnlPratinjauLayout = new javax.swing.GroupLayout(pnlPratinjau);
        pnlPratinjau.setLayout(pnlPratinjauLayout);
        pnlPratinjauLayout.setHorizontalGroup(
            pnlPratinjauLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPratinjauLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(pnlPratinjauLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 880, Short.MAX_VALUE)
                    .addGroup(pnlPratinjauLayout.createSequentialGroup()
                        .addComponent(lblInfoPratinjau)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(lblRingkasan)))
                .addGap(15, 15, 15))
        );
        pnlPratinjauLayout.setVerticalGroup(
            pnlPratinjauLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPratinjauLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 281, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlPratinjauLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblInfoPratinjau)
                    .addComponent(lblRingkasan))
                .addGap(12, 12, 12))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJudul)
                    .addComponent(pnlFilter, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(pnlPratinjau, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(25, 25, 25))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblJudul)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(pnlFilter, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(pnlPratinjau, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cmbJenisLaporanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbJenisLaporanActionPerformed
        if (isPopulating) {
            return;
        }
        updateFilterVisibility();
        tampilkanLaporan();
    }//GEN-LAST:event_cmbJenisLaporanActionPerformed

    private void btnTampilkanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTampilkanActionPerformed
        tampilkanLaporan();
    }//GEN-LAST:event_btnTampilkanActionPerformed

    private void btnPratinjauCetakActionPerformed(java.awt.event.ActionEvent evt) {                                                  
        try {
            JasperPrint print = buildCurrentJasperPrint();
            if (print != null) {
                LaporanReportUtil.showPreview(print, "Pratinjau - " + cmbJenisLaporan.getSelectedItem());
            }
        } catch (JRException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal menyiapkan pratinjau JasperReports:\n" + ex.getMessage(),
                    "Kesalahan Laporan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void btnEksporPdfActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEksporPdfActionPerformed
        try {
            JasperPrint print = buildCurrentJasperPrint();
            if (print == null) {
                return;
            }
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Simpan Laporan ke PDF");
            chooser.setFileFilter(new FileNameExtensionFilter("Berkas PDF (*.pdf)", "pdf"));
            chooser.setSelectedFile(new File(getDefaultPdfFilename()));

            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            File target = chooser.getSelectedFile();
            if (!target.getName().toLowerCase().endsWith(".pdf")) {
                target = new File(target.getParentFile(), target.getName() + ".pdf");
            }
            if (target.exists()) {
                int replace = JOptionPane.showConfirmDialog(
                        this,
                        "Berkas \"" + target.getName() + "\" sudah ada. Timpa berkas ini?",
                        "Konfirmasi Simpan",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                );
                if (replace != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            LaporanReportUtil.exportToPdf(print, target.getAbsolutePath());
            JOptionPane.showMessageDialog(this,
                    "Laporan berhasil diekspor ke PDF:\n" + target.getAbsolutePath(),
                    "Ekspor PDF Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (JRException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal mengekspor laporan ke PDF:\n" + ex.getMessage(),
                    "Kesalahan Ekspor PDF", JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btnEksporPdfActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        loadReferensiFilter();
        initDefaultFilter();
        updateFilterVisibility();
        tampilkanLaporan();
    }//GEN-LAST:event_btnResetActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnEksporPdf;
    private javax.swing.JButton btnPratinjauCetak;
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnTampilkan;
    private javax.swing.JComboBox<String> cmbBak;
    private javax.swing.JComboBox<String> cmbJenisLaporan;
    private javax.swing.JComboBox<String> cmbKolam;
    private javax.swing.JComboBox<String> cmbPembenihan;
    private javax.swing.JLabel lblBak;
    private javax.swing.JLabel lblInfoPratinjau;
    private javax.swing.JLabel lblJenisLaporan;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKetFilter;
    private javax.swing.JLabel lblKolam;
    private javax.swing.JLabel lblPembenihan;
    private javax.swing.JLabel lblRingkasan;
    private javax.swing.JLabel lblSampai;
    private javax.swing.JLabel lblTanggalDari;
    private javax.swing.JPanel pnlFilter;
    private javax.swing.JPanel pnlPratinjau;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblLaporan;
    private javax.swing.JTextField txtTanggalDari;
    private javax.swing.JTextField txtTanggalSampai;
    // End of variables declaration//GEN-END:variables
}
