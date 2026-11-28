/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import com.github.lgooddatepicker.components.DatePicker;
import java.beans.Beans;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.HasilSortirDAO;
import mina.cikal.dao.PembenihanDAO;
import mina.cikal.model.BakSortir;
import mina.cikal.model.HasilSortir;
import mina.cikal.model.Pembenihan;
import mina.cikal.util.DatePickerUtil;

/**
 * HasilSortirView - Form Pencatatan Hasil Sortir Benih per Bak (1-10)
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class HasilSortirView extends javax.swing.JPanel {

    private final PembenihanDAO pembenihanDAO = new PembenihanDAO();
    private final HasilSortirDAO hasilSortirDAO = new HasilSortirDAO();
    private DatePicker dpTanggalSortir;

    private List<Pembenihan> listPembenihan = new ArrayList<>();
    private List<BakSortir> listBak = new ArrayList<>();
    private List<HasilSortir> listHasil = new ArrayList<>();
    private int selectedIdHasil = -1;
    private boolean isPopulating = false;
    private final DecimalFormat intFormat;

    /**
     * Creates new form HasilSortirView
     */
    public HasilSortirView() {
        this(-1);
    }

    /**
     * Membuka form HasilSortirView dengan siklus pembenihan tertentu terpilih secara awal.
     */
    public HasilSortirView(int initialIdPembenihan) {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.of("id", "ID"));
        sym.setGroupingSeparator('.');
        this.intFormat = new DecimalFormat("#,##0", sym);

        initComponents();
        dpTanggalSortir = DatePickerUtil.replaceTextField(pnlFormInput, txtTanggalSortir, false);
        initEvents();

        if (!Beans.isDesignTime()) {
            loadReferensi(initialIdPembenihan);
            resetForm();
        }
    }

    private void initEvents() {
        cmbPembenihan.addActionListener(e -> {
            if (!isPopulating) {
                loadHasilSortirTable();
                resetForm();
            }
        });

        cmbBakSortir.addActionListener(e -> {
            if (!isPopulating) {
                updateInfoBak();
            }
        });

        btnSimpan.addActionListener(e -> simpanHasilSortir());
        btnUbah.addActionListener(e -> ubahHasilSortir());
        btnHapus.addActionListener(e -> hapusHasilSortir());
        btnBersihkan.addActionListener(e -> resetForm());

        tblHasilSortir.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isPopulating) {
                pilihBarisTabel();
            }
        });
    }

    private void loadReferensi(int initialIdPembenihan) {
        isPopulating = true;
        try {
            cmbBakSortir.removeAllItems();
            listBak = hasilSortirDAO.findAllBakSortir();
            for (BakSortir b : listBak) {
                cmbBakSortir.addItem(b.toString());
            }
            if (!listBak.isEmpty()) {
                cmbBakSortir.setSelectedIndex(0);
            }

            cmbPembenihan.removeAllItems();
            listPembenihan = pembenihanDAO.findAll();
            int selectIdx = 0;
            for (int i = 0; i < listPembenihan.size(); i++) {
                Pembenihan p = listPembenihan.get(i);
                cmbPembenihan.addItem(p.toString());
                if (initialIdPembenihan > 0 && p.getIdPembenihan() == initialIdPembenihan) {
                    selectIdx = i;
                }
            }
            if (!listPembenihan.isEmpty()) {
                cmbPembenihan.setSelectedIndex(selectIdx);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, HasilSortirDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        } finally {
            isPopulating = false;
        }
        updateInfoBak();
        loadHasilSortirTable();
    }

    private Pembenihan getSelectedPembenihan() {
        int idx = cmbPembenihan.getSelectedIndex();
        return (idx >= 0 && idx < listPembenihan.size()) ? listPembenihan.get(idx) : null;
    }

    private BakSortir getSelectedBak() {
        int idx = cmbBakSortir.getSelectedIndex();
        return (idx >= 0 && idx < listBak.size()) ? listBak.get(idx) : null;
    }

    private void updateInfoBak() {
        BakSortir b = getSelectedBak();
        lblInfoBak.setText(b != null ? b.formatInfo() : "Info bak sortir belum tersedia.");
    }

    private void loadHasilSortirTable() {
        DefaultTableModel model = (DefaultTableModel) tblHasilSortir.getModel();
        model.setRowCount(0);
        Pembenihan p = getSelectedPembenihan();
        if (p == null) {
            listHasil = new ArrayList<>();
            lblTotalBenih.setText("Total benih hasil sortir siklus ini: 0 ekor (dihitung otomatis, tidak disimpan)");
            return;
        }
        try {
            listHasil = hasilSortirDAO.findByPembenihan(p.getIdPembenihan());
            for (HasilSortir hs : listHasil) {
                String diam = hs.getDiameterLubangMm() != null
                        ? hs.getDiameterLubangMm().stripTrailingZeros().toPlainString() + " mm"
                        : "-";
                model.addRow(new Object[]{
                    "Bak " + hs.getNomorBak(),
                    hs.getUkuranMinCm() + "-" + hs.getUkuranMaxCm() + " cm",
                    diam,
                    DatePickerUtil.formatTanggal(hs.getTanggalSortir()),
                    intFormat.format(hs.getJumlahBenih())
                });
            }
            long total = hasilSortirDAO.hitungTotalBenih(p.getIdPembenihan());
            lblTotalBenih.setText("Total benih hasil sortir siklus ini: " + intFormat.format(total)
                    + " ekor (dihitung otomatis, tidak disimpan)");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, HasilSortirDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        selectedIdHasil = -1;
        tblHasilSortir.clearSelection();
        if (!listBak.isEmpty()) {
            cmbBakSortir.setSelectedIndex(0);
        }
        if (dpTanggalSortir != null) {
            dpTanggalSortir.setDate(LocalDate.now());
        }
        txtJumlahBenih.setText("");
        updateInfoBak();
    }

    private void pilihBarisTabel() {
        int row = tblHasilSortir.getSelectedRow();
        if (row < 0 || row >= listHasil.size()) {
            return;
        }
        HasilSortir hs = listHasil.get(row);
        selectedIdHasil = hs.getIdHasil();
        isPopulating = true;
        try {
            for (int i = 0; i < listBak.size(); i++) {
                if (listBak.get(i).getIdBak() == hs.getIdBak()) {
                    cmbBakSortir.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            isPopulating = false;
        }
        updateInfoBak();
        dpTanggalSortir.setDate(hs.getTanggalSortir() != null ? hs.getTanggalSortir().toLocalDate() : null);
        txtJumlahBenih.setText(String.valueOf(hs.getJumlahBenih()));
    }

    private HasilSortir buildAndValidateInput() {
        Pembenihan p = getSelectedPembenihan();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Belum ada siklus pembenihan terpilih. Tambahkan data pembenihan terlebih dahulu.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        BakSortir b = getSelectedBak();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Pilih bak sortir terlebih dahulu.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        LocalDate tglSortir = DatePickerUtil.readValidatedDate(dpTanggalSortir, "Tanggal sortir", true);
        if (tglSortir == null) {
            return null;
        }

        String jmlStr = txtJumlahBenih.getText().trim().replace(".", "").replace(",", "");
        if (jmlStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Jumlah benih (ekor) wajib diisi.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtJumlahBenih.requestFocus();
            return null;
        }
        int jumlahBenih;
        try {
            jumlahBenih = Integer.parseInt(jmlStr);
            if (jumlahBenih < 0) {
                JOptionPane.showMessageDialog(this, "Jumlah benih tidak boleh bernilai negatif.",
                        "Validasi Input", JOptionPane.WARNING_MESSAGE);
                txtJumlahBenih.requestFocus();
                return null;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Jumlah benih harus berupa angka bulat positif (contoh: 18500).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtJumlahBenih.requestFocus();
            return null;
        }

        HasilSortir hs = new HasilSortir();
        hs.setIdHasil(selectedIdHasil);
        hs.setIdPembenihan(p.getIdPembenihan());
        hs.setIdBak(b.getIdBak());
        hs.setTanggalSortir(DatePickerUtil.toSqlDate(tglSortir));
        hs.setJumlahBenih(jumlahBenih);
        return hs;
    }

    private void simpanHasilSortir() {
        HasilSortir hs = buildAndValidateInput();
        if (hs == null) {
            return;
        }
        try {
            hasilSortirDAO.insert(hs);
            JOptionPane.showMessageDialog(this, "Hasil sortir berhasil disimpan.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadHasilSortirTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, HasilSortirDAO.formatError(ex),
                    "Gagal Menyimpan Hasil Sortir", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahHasilSortir() {
        if (selectedIdHasil <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris hasil sortir pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        HasilSortir hs = buildAndValidateInput();
        if (hs == null) {
            return;
        }
        try {
            hasilSortirDAO.update(hs);
            JOptionPane.showMessageDialog(this, "Hasil sortir berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadHasilSortirTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, HasilSortirDAO.formatError(ex),
                    "Gagal Mengubah Hasil Sortir", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusHasilSortir() {
        if (selectedIdHasil <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris hasil sortir pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus catatan hasil sortir untuk \"" + cmbBakSortir.getSelectedItem() + "\"?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            hasilSortirDAO.delete(selectedIdHasil);
            JOptionPane.showMessageDialog(this, "Hasil sortir berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadHasilSortirTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, HasilSortirDAO.formatError(ex),
                    "Gagal Menghapus Hasil Sortir", JOptionPane.ERROR_MESSAGE);
        }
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
        pnlFormInput = new javax.swing.JPanel();
        lblPilihPembenihan = new javax.swing.JLabel();
        cmbPembenihan = new javax.swing.JComboBox<>();
        lblBakSortir = new javax.swing.JLabel();
        cmbBakSortir = new javax.swing.JComboBox<>();
        lblInfoBak = new javax.swing.JLabel();
        lblTanggalSortir = new javax.swing.JLabel();
        txtTanggalSortir = new javax.swing.JTextField();
        lblJumlahBenih = new javax.swing.JLabel();
        txtJumlahBenih = new javax.swing.JTextField();
        btnSimpan = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        lblSubJudul = new javax.swing.JLabel();
        scrollTabel = new javax.swing.JScrollPane();
        tblHasilSortir = new javax.swing.JTable();
        lblTotalBenih = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("HASIL SORTIR (HASIL AKHIR PER SIKLUS)");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(222, 226, 230), 1, true));

        lblPilihPembenihan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPilihPembenihan.setForeground(new java.awt.Color(33, 37, 41));
        lblPilihPembenihan.setText("Kode pembenihan");

        cmbPembenihan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbPembenihan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "PB-202611-001", "PB-202611-002", "PB-202610-008" }));

        lblBakSortir.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBakSortir.setForeground(new java.awt.Color(33, 37, 41));
        lblBakSortir.setText("Bak sortir");

        cmbBakSortir.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbBakSortir.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Bak 1 (1-2 cm)", "Bak 2 (2-3 cm)", "Bak 3 (3-4 cm)", "Bak 4 (4-5 cm)", "Bak 5 (5-6 cm)", "Bak 6 (6-7 cm)", "Bak 7 (7-8 cm)", "Bak 8 (8-9 cm)", "Bak 9 (9-10 cm)", "Bak 10 (10-11 cm)" }));

        lblInfoBak.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblInfoBak.setForeground(new java.awt.Color(73, 80, 87));
        lblInfoBak.setText("Info: ukuran [1-2 cm]  |  lubang [4 mm] (dari tabel bak_sortir)");

        lblTanggalSortir.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTanggalSortir.setForeground(new java.awt.Color(33, 37, 41));
        lblTanggalSortir.setText("Tanggal sortir");

        txtTanggalSortir.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTanggalSortir.setText("20-11-2026");

        lblJumlahBenih.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblJumlahBenih.setForeground(new java.awt.Color(33, 37, 41));
        lblJumlahBenih.setText("Jumlah benih (ekor)");

        txtJumlahBenih.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtJumlahBenih.setText("18500");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblPilihPembenihan)
                    .addComponent(lblBakSortir)
                    .addComponent(lblTanggalSortir))
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbPembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(cmbBakSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(lblInfoBak))
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(txtTanggalSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(40, 40, 40)
                        .addComponent(lblJumlahBenih)
                        .addGap(18, 18, 18)
                        .addComponent(txtJumlahBenih, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(160, Short.MAX_VALUE))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPilihPembenihan)
                    .addComponent(cmbPembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblBakSortir)
                    .addComponent(cmbBakSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblInfoBak))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTanggalSortir)
                    .addComponent(txtTanggalSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJumlahBenih)
                    .addComponent(txtJumlahBenih, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(15, Short.MAX_VALUE))
        );

        btnSimpan.setBackground(new java.awt.Color(27, 73, 101));
        btnSimpan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSimpan.setForeground(new java.awt.Color(255, 255, 255));
        btnSimpan.setText("Simpan");

        btnUbah.setBackground(new java.awt.Color(230, 119, 0));
        btnUbah.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnUbah.setForeground(new java.awt.Color(255, 255, 255));
        btnUbah.setText("Ubah");

        btnHapus.setBackground(new java.awt.Color(201, 42, 42));
        btnHapus.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHapus.setForeground(new java.awt.Color(255, 255, 255));
        btnHapus.setText("Hapus");

        btnBersihkan.setBackground(new java.awt.Color(233, 236, 239));
        btnBersihkan.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        btnBersihkan.setForeground(new java.awt.Color(33, 37, 41));
        btnBersihkan.setText("Bersihkan");

        lblSubJudul.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblSubJudul.setForeground(new java.awt.Color(33, 37, 41));
        lblSubJudul.setText("Hasil sortir siklus terpilih");

        tblHasilSortir.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblHasilSortir.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"Bak 1", "1-2 cm", "4 mm", "20-11-2026", "18.500"},
                {"Bak 2", "2-3 cm", "5 mm", "20-11-2026", "24.200"},
                {"Bak 3", "3-4 cm", "6 mm", "20-11-2026", "21.800"},
                {"Bak 4", "4-5 cm", "8 mm", "20-11-2026", "10.000"}
            },
            new String [] {
                "Bak", "Perkiraan Ukuran", "Diameter Lubang", "Tgl Sortir", "Jumlah Benih (ekor)"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblHasilSortir.setRowHeight(26);
        scrollTabel.setViewportView(tblHasilSortir);

        lblTotalBenih.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTotalBenih.setForeground(new java.awt.Color(27, 73, 101));
        lblTotalBenih.setText("Total benih hasil sortir siklus ini: 74.500 ekor (dihitung otomatis, tidak disimpan)");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJudul)
                    .addComponent(pnlFormInput, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblSubJudul)
                    .addComponent(scrollTabel)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnSimpan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(lblTotalBenih))
                .addGap(25, 25, 25))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblJudul)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(pnlFormInput, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSimpan, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addComponent(lblSubJudul)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblTotalBenih)
                .addGap(15, 15, 15))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbBakSortir;
    private javax.swing.JComboBox<String> cmbPembenihan;
    private javax.swing.JLabel lblBakSortir;
    private javax.swing.JLabel lblInfoBak;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblJumlahBenih;
    private javax.swing.JLabel lblPilihPembenihan;
    private javax.swing.JLabel lblSubJudul;
    private javax.swing.JLabel lblTanggalSortir;
    private javax.swing.JLabel lblTotalBenih;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblHasilSortir;
    private javax.swing.JTextField txtJumlahBenih;
    private javax.swing.JTextField txtTanggalSortir;
    // End of variables declaration//GEN-END:variables
}
