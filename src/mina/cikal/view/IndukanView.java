/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import java.beans.Beans;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.IndukanDAO;
import mina.cikal.model.Indukan;
import mina.cikal.util.UserSession;

/**
 * IndukanView - Form Master Data Indukan (Jantan & Betina)
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class IndukanView extends javax.swing.JPanel {

    private final IndukanDAO indukanDAO = new IndukanDAO();
    private List<Indukan> listIndukan = new ArrayList<>();
    private int selectedId = -1;
    private String selectedOriginalGender = null;
    private String selectedOriginalKode = null;
    private final DecimalFormat beratFormat;

    /**
     * Creates new form IndukanView
     */
    public IndukanView() {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.of("id", "ID"));
        sym.setGroupingSeparator('.');
        sym.setDecimalSeparator(',');
        this.beratFormat = new DecimalFormat("#,##0.##", sym);

        initComponents();
        applyAccessControl();
        initEvents();
        if (!Beans.isDesignTime()) {
            loadData();
            resetForm();
        }
    }

    /**
     * Menonaktifkan tombol tambah, ubah, dan hapus bagi Petugas (KNF-02).
     */
    private void applyAccessControl() {
        boolean canEdit = !UserSession.isLoggedIn() || UserSession.isPemilik();
        btnTambah.setEnabled(canEdit);
        btnUbah.setEnabled(canEdit);
        btnHapus.setEnabled(canEdit);
    }

    private void initEvents() {
        rbJantan.addActionListener(e -> updateKodeByGender());
        rbBetina.addActionListener(e -> updateKodeByGender());

        btnTambah.addActionListener(e -> tambahIndukan());
        btnUbah.addActionListener(e -> ubahIndukan());
        btnHapus.addActionListener(e -> hapusIndukan());
        btnBersihkan.addActionListener(e -> resetForm());

        cmbFilter.addActionListener(e -> loadData());

        tblIndukan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                pilihBarisTabel();
            }
        });

        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                loadData();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                loadData();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                loadData();
            }
        });
    }

    private String getSelectedJenisKelamin() {
        return rbBetina.isSelected() ? "Betina" : "Jantan";
    }

    private void updateKodeByGender() {
        String jk = getSelectedJenisKelamin();
        if (selectedId > 0 && jk.equals(selectedOriginalGender) && selectedOriginalKode != null) {
            txtKodeIndukan.setText(selectedOriginalKode);
            return;
        }
        try {
            txtKodeIndukan.setText(indukanDAO.generateNextKode(jk));
        } catch (SQLException ex) {
            txtKodeIndukan.setText("Betina".equals(jk) ? "B001" : "J001");
        }
    }

    public void loadData() {
        DefaultTableModel model = (DefaultTableModel) tblIndukan.getModel();
        model.setRowCount(0);
        try {
            String filter = (String) cmbFilter.getSelectedItem();
            listIndukan = indukanDAO.findAll(filter, txtCari.getText());
            for (Indukan ind : listIndukan) {
                model.addRow(new Object[]{
                    ind.getKodeIndukan(),
                    ind.getJenisKelamin(),
                    ind.getStrain(),
                    beratFormat.format(ind.getBeratGram()),
                    ind.getStatusIndukan()
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, IndukanDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        selectedId = -1;
        selectedOriginalGender = null;
        selectedOriginalKode = null;
        tblIndukan.clearSelection();
        rbJantan.setSelected(true);
        cmbStrain.setSelectedIndex(0);
        cmbStatus.setSelectedItem("Tersedia");
        txtBerat.setText("");
        updateKodeByGender();
        txtBerat.requestFocus();
    }

    private void pilihBarisTabel() {
        int row = tblIndukan.getSelectedRow();
        if (row >= 0 && row < listIndukan.size()) {
            Indukan ind = listIndukan.get(row);
            selectedId = ind.getIdIndukan();
            selectedOriginalGender = ind.getJenisKelamin();
            selectedOriginalKode = ind.getKodeIndukan();

            txtKodeIndukan.setText(ind.getKodeIndukan());
            if ("Betina".equalsIgnoreCase(ind.getJenisKelamin())) {
                rbBetina.setSelected(true);
            } else {
                rbJantan.setSelected(true);
            }
            cmbStrain.setSelectedItem(ind.getStrain());
            cmbStatus.setSelectedItem(ind.getStatusIndukan());
            txtBerat.setText(ind.getBeratGram().stripTrailingZeros().toPlainString());
        }
    }

    private Indukan buildAndValidateInput(boolean isInsert) {
        String jk = getSelectedJenisKelamin();
        String kode = txtKodeIndukan.getText().trim().toUpperCase();
        if (isInsert) {
            try {
                kode = indukanDAO.generateNextKode(jk);
                txtKodeIndukan.setText(kode);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, IndukanDAO.formatError(ex),
                        "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
                return null;
            }
        }

        String beratStr = txtBerat.getText().trim().replace(",", ".");
        if (beratStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Berat indukan (gram) wajib diisi.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtBerat.requestFocus();
            return null;
        }
        BigDecimal berat;
        try {
            berat = new BigDecimal(beratStr);
            if (berat.compareTo(BigDecimal.ZERO) <= 0 || berat.compareTo(new BigDecimal("999999.99")) > 0) {
                JOptionPane.showMessageDialog(this, "Berat indukan harus lebih dari 0 dan maksimal 999.999,99 gram.",
                        "Validasi Input", JOptionPane.WARNING_MESSAGE);
                txtBerat.requestFocus();
                return null;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Berat indukan harus berupa angka yang valid (contoh: 1850).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtBerat.requestFocus();
            return null;
        }

        String strain = (String) cmbStrain.getSelectedItem();
        String status = (String) cmbStatus.getSelectedItem();
        return new Indukan(selectedId, kode, jk, strain, berat, status);
    }

    private void tambahIndukan() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat menambah data indukan.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Indukan ind = buildAndValidateInput(true);
        if (ind == null) {
            return;
        }
        try {
            indukanDAO.insert(ind);
            JOptionPane.showMessageDialog(this, "Data indukan " + ind.getKodeIndukan() + " berhasil ditambahkan.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, IndukanDAO.formatError(ex),
                    "Gagal Menyimpan Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahIndukan() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat mengubah data indukan.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris data indukan pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Indukan ind = buildAndValidateInput(false);
        if (ind == null) {
            return;
        }
        try {
            indukanDAO.update(ind);
            JOptionPane.showMessageDialog(this, "Data indukan " + ind.getKodeIndukan() + " berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, IndukanDAO.formatError(ex),
                    "Gagal Mengubah Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusIndukan() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat menghapus data indukan.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris data indukan pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus data indukan \"" + txtKodeIndukan.getText().trim() + "\"?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            indukanDAO.delete(selectedId);
            JOptionPane.showMessageDialog(this, "Data indukan berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, IndukanDAO.formatError(ex),
                    "Gagal Menghapus Data", JOptionPane.ERROR_MESSAGE);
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

        bgJenisKelamin = new javax.swing.ButtonGroup();
        lblJudul = new javax.swing.JLabel();
        pnlFormInput = new javax.swing.JPanel();
        lblKodeIndukan = new javax.swing.JLabel();
        txtKodeIndukan = new javax.swing.JTextField();
        lblStrain = new javax.swing.JLabel();
        cmbStrain = new javax.swing.JComboBox<>();
        lblStatus = new javax.swing.JLabel();
        cmbStatus = new javax.swing.JComboBox<>();
        lblJenisKelamin = new javax.swing.JLabel();
        rbJantan = new javax.swing.JRadioButton();
        rbBetina = new javax.swing.JRadioButton();
        lblBerat = new javax.swing.JLabel();
        txtBerat = new javax.swing.JTextField();
        btnTambah = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        lblFilter = new javax.swing.JLabel();
        cmbFilter = new javax.swing.JComboBox<>();
        txtCari = new javax.swing.JTextField();
        scrollTabel = new javax.swing.JScrollPane();
        tblIndukan = new javax.swing.JTable();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("DATA INDUKAN");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(222, 226, 230), 1, true));

        lblKodeIndukan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKodeIndukan.setForeground(new java.awt.Color(33, 37, 41));
        lblKodeIndukan.setText("Kode indukan");

        txtKodeIndukan.setEditable(false);
        txtKodeIndukan.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtKodeIndukan.setText("J001");

        lblStrain.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStrain.setForeground(new java.awt.Color(33, 37, 41));
        lblStrain.setText("Strain");

        cmbStrain.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        cmbStrain.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Mutiara", "Masamo" }));

        lblStatus.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(33, 37, 41));
        lblStatus.setText("Status");

        cmbStatus.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Tersedia", "Digunakan", "Istirahat", "Tidak Aktif" }));

        lblJenisKelamin.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblJenisKelamin.setForeground(new java.awt.Color(33, 37, 41));
        lblJenisKelamin.setText("Jenis kelamin");

        bgJenisKelamin.add(rbJantan);
        rbJantan.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        rbJantan.setSelected(true);
        rbJantan.setText("Jantan");

        bgJenisKelamin.add(rbBetina);
        rbBetina.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        rbBetina.setText("Betina");

        lblBerat.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblBerat.setForeground(new java.awt.Color(33, 37, 41));
        lblBerat.setText("Berat (gram)");

        txtBerat.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtBerat.setText("1850");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblKodeIndukan)
                    .addComponent(lblStrain)
                    .addComponent(lblStatus))
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(txtKodeIndukan, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
                    .addComponent(cmbStrain, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(cmbStatus, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(45, 45, 45)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJenisKelamin)
                    .addComponent(lblBerat))
                .addGap(18, 18, 18)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(rbJantan)
                        .addGap(18, 18, 18)
                        .addComponent(rbBetina))
                    .addComponent(txtBerat, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKodeIndukan)
                    .addComponent(txtKodeIndukan, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJenisKelamin)
                    .addComponent(rbJantan)
                    .addComponent(rbBetina))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStrain)
                    .addComponent(cmbStrain, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblBerat)
                    .addComponent(txtBerat, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStatus)
                    .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(16, Short.MAX_VALUE))
        );

        btnTambah.setBackground(new java.awt.Color(27, 73, 101));
        btnTambah.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnTambah.setForeground(new java.awt.Color(255, 255, 255));
        btnTambah.setText("Tambah");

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

        lblFilter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblFilter.setForeground(new java.awt.Color(33, 58, 73));
        lblFilter.setText("Filter:");

        cmbFilter.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Semua", "Jantan", "Betina", "Tersedia", "Digunakan", "Istirahat", "Tidak Aktif" }));

        txtCari.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N

        tblIndukan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblIndukan.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"J001", "Jantan", "Mutiara", "1.850", "Tersedia"},
                {"J002", "Jantan", "Masamo", "2.100", "Digunakan"},
                {"B001", "Betina", "Mutiara", "1.700", "Digunakan"},
                {"B002", "Betina", "Masamo", "2.250", "Istirahat"},
                {"B003", "Betina", "Mutiara", "1.900", "Tersedia"}
            },
            new String [] {
                "Kode", "Jenis Kelamin", "Strain", "Berat (g)", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblIndukan.setRowHeight(26);
        scrollTabel.setViewportView(tblIndukan);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJudul)
                    .addComponent(pnlFormInput, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(scrollTabel)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnTambah, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 70, Short.MAX_VALUE)
                        .addComponent(lblFilter)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(cmbFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
                    .addComponent(btnTambah, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblFilter))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 270, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup bgJenisKelamin;
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnTambah;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbFilter;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JComboBox<String> cmbStrain;
    private javax.swing.JLabel lblBerat;
    private javax.swing.JLabel lblFilter;
    private javax.swing.JLabel lblJenisKelamin;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKodeIndukan;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblStrain;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JRadioButton rbBetina;
    private javax.swing.JRadioButton rbJantan;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblIndukan;
    private javax.swing.JTextField txtBerat;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtKodeIndukan;
    // End of variables declaration//GEN-END:variables
}
