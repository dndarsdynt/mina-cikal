/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import com.github.lgooddatepicker.components.DatePicker;
import java.beans.Beans;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.AktivitasDAO;
import mina.cikal.dao.PembenihanDAO;
import mina.cikal.model.AktivitasPembenihan;
import mina.cikal.model.Pembenihan;
import mina.cikal.util.DatePickerUtil;

/**
 * AktivitasView - Form Pencatatan Aktivitas Harian Pembenihan
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class AktivitasView extends javax.swing.JPanel {

    private final PembenihanDAO pembenihanDAO = new PembenihanDAO();
    private final AktivitasDAO aktivitasDAO = new AktivitasDAO();
    private DatePicker dpTanggal;

    private List<Pembenihan> listPembenihan = new ArrayList<>();
    private List<AktivitasPembenihan> listAktivitas = new ArrayList<>();
    private int selectedIdAktivitas = -1;
    private boolean isPopulating = false;

    /**
     * Creates new form AktivitasView
     */
    public AktivitasView() {
        this(-1);
    }

    /**
     * Membuka form AktivitasView dengan siklus pembenihan tertentu terpilih secara awal.
     */
    public AktivitasView(int initialIdPembenihan) {
        initComponents();
        dpTanggal = DatePickerUtil.replaceTextField(pnlFormInput, txtTanggal, false);
        initEvents();

        if (!Beans.isDesignTime()) {
            loadPembenihanCombo(initialIdPembenihan);
            resetForm();
        }
    }

    private void initEvents() {
        cmbPembenihan.addActionListener(e -> {
            if (!isPopulating) {
                onPembenihanChanged();
            }
        });

        btnUbah.addActionListener(e -> ubahAktivitas());
        btnHapus.addActionListener(e -> hapusAktivitas());
        btnBersihkan.addActionListener(e -> resetForm());

        tblAktivitas.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isPopulating) {
                pilihBarisTabel();
            }
        });
    }

    private void loadPembenihanCombo(int initialIdPembenihan) {
        isPopulating = true;
        try {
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
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        } finally {
            isPopulating = false;
        }
        onPembenihanChanged();
    }

    private Pembenihan getSelectedPembenihan() {
        int idx = cmbPembenihan.getSelectedIndex();
        if (idx >= 0 && idx < listPembenihan.size()) {
            return listPembenihan.get(idx);
        }
        return null;
    }

    private void onPembenihanChanged() {
        Pembenihan p = getSelectedPembenihan();
        if (p == null) {
            lblInfoPasangan.setText("Belum ada siklus pembenihan yang tercatat.");
            ((DefaultTableModel) tblAktivitas.getModel()).setRowCount(0);
            listAktivitas.clear();
            return;
        }
        lblInfoPasangan.setText("Kolam: [" + p.getKodeKolam() + "]  |  Jantan: [" + p.getKodeJantan()
                + "]  |  Betina: [" + p.getKodeBetina() + "]  |  Strain: " + p.getStrainJantan());
        loadAktivitasTable();
        resetForm();
    }

    private void loadAktivitasTable() {
        DefaultTableModel model = (DefaultTableModel) tblAktivitas.getModel();
        model.setRowCount(0);
        Pembenihan p = getSelectedPembenihan();
        if (p == null) {
            listAktivitas = new ArrayList<>();
            return;
        }
        try {
            listAktivitas = aktivitasDAO.findByPembenihan(p.getIdPembenihan());
            int no = 1;
            for (AktivitasPembenihan a : listAktivitas) {
                model.addRow(new Object[]{
                    no++,
                    DatePickerUtil.formatTanggal(a.getTanggalAktivitas()),
                    a.getJenisAktivitas(),
                    a.getJenisPakan() != null ? a.getJenisPakan() : "-",
                    a.getKeterangan() != null ? a.getKeterangan() : "-"
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, AktivitasDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        selectedIdAktivitas = -1;
        tblAktivitas.clearSelection();
        if (dpTanggal != null) {
            dpTanggal.setDate(LocalDate.now());
        }
        cmbJenisAktivitas.setSelectedIndex(0);
        cmbJenisPakan.setSelectedIndex(0);
        cmbJenisPakan.setEnabled(false);
        txtKeterangan.setText("");
    }

    private void pilihBarisTabel() {
        int row = tblAktivitas.getSelectedRow();
        if (row < 0 || row >= listAktivitas.size()) {
            return;
        }
        AktivitasPembenihan a = listAktivitas.get(row);
        selectedIdAktivitas = a.getIdAktivitas();
        dpTanggal.setDate(a.getTanggalAktivitas() != null ? a.getTanggalAktivitas().toLocalDate() : null);
        cmbJenisAktivitas.setSelectedItem(a.getJenisAktivitas());
        boolean isPakan = "Pemberian Pakan".equals(a.getJenisAktivitas());
        cmbJenisPakan.setEnabled(isPakan);
        if (isPakan && a.getJenisPakan() != null) {
            cmbJenisPakan.setSelectedItem(a.getJenisPakan());
        }
        txtKeterangan.setText(a.getKeterangan() != null ? a.getKeterangan() : "");
    }

    private AktivitasPembenihan buildAndValidateInput() {
        Pembenihan p = getSelectedPembenihan();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Belum ada siklus pembenihan terpilih. Tambahkan data pembenihan terlebih dahulu.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        LocalDate tgl = DatePickerUtil.readValidatedDate(dpTanggal, "Tanggal aktivitas", true);
        if (tgl == null) {
            return null;
        }
        String jenisAktivitas = (String) cmbJenisAktivitas.getSelectedItem();
        String jenisPakan = "Pemberian Pakan".equals(jenisAktivitas)
                ? (String) cmbJenisPakan.getSelectedItem()
                : null;
        String ket = txtKeterangan.getText().trim();
        if (ket.length() > 255) {
            JOptionPane.showMessageDialog(this, "Keterangan maksimal 255 karakter.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtKeterangan.requestFocus();
            return null;
        }
        return new AktivitasPembenihan(
                selectedIdAktivitas,
                p.getIdPembenihan(),
                DatePickerUtil.toSqlDate(tgl),
                jenisAktivitas,
                jenisPakan,
                ket
        );
    }

    private void simpanAktivitas() {
        AktivitasPembenihan a = buildAndValidateInput();
        if (a == null) {
            return;
        }
        try {
            aktivitasDAO.insert(a);
            String msg = "Aktivitas pembenihan berhasil disimpan.";
            if ("Pemijahan".equals(a.getJenisAktivitas())) {
                msg += "\nStatus pasangan indukan otomatis masuk masa Istirahat (AB-12).";
            }
            JOptionPane.showMessageDialog(this, msg, "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadAktivitasTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, AktivitasDAO.formatError(ex),
                    "Gagal Menyimpan Aktivitas", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahAktivitas() {
        if (selectedIdAktivitas <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris riwayat aktivitas pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        AktivitasPembenihan a = buildAndValidateInput();
        if (a == null) {
            return;
        }
        try {
            aktivitasDAO.update(a);
            JOptionPane.showMessageDialog(this, "Data aktivitas berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadAktivitasTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, AktivitasDAO.formatError(ex),
                    "Gagal Mengubah Aktivitas", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusAktivitas() {
        if (selectedIdAktivitas <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris riwayat aktivitas pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus catatan aktivitas \"" + cmbJenisAktivitas.getSelectedItem() + "\"?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            aktivitasDAO.delete(selectedIdAktivitas);
            JOptionPane.showMessageDialog(this, "Data aktivitas berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadAktivitasTable();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, AktivitasDAO.formatError(ex),
                    "Gagal Menghapus Aktivitas", JOptionPane.ERROR_MESSAGE);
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
        lblInfoPasangan = new javax.swing.JLabel();
        lblTanggal = new javax.swing.JLabel();
        txtTanggal = new javax.swing.JTextField();
        lblJenisAktivitas = new javax.swing.JLabel();
        cmbJenisAktivitas = new javax.swing.JComboBox<>();
        lblJenisPakan = new javax.swing.JLabel();
        cmbJenisPakan = new javax.swing.JComboBox<>();
        lblKetPakan = new javax.swing.JLabel();
        lblKeterangan = new javax.swing.JLabel();
        txtKeterangan = new javax.swing.JTextField();
        btnSimpan = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        lblTabelRiwayat = new javax.swing.JLabel();
        scrollTabel = new javax.swing.JScrollPane();
        tblAktivitas = new javax.swing.JTable();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("AKTIVITAS PEMBENIHAN");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(0, 0, 0), 1, true));

        lblPilihPembenihan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPilihPembenihan.setForeground(new java.awt.Color(33, 37, 41));
        lblPilihPembenihan.setText("Kode pembenihan");

        cmbPembenihan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbPembenihan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "PB-202611-001", "PB-202611-002", "PB-202610-008" }));

        lblInfoPasangan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        lblInfoPasangan.setForeground(new java.awt.Color(73, 80, 87));
        lblInfoPasangan.setText("Kolam: [K01]  |  Jantan: [J001]  |  Betina: [B001]");

        lblTanggal.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTanggal.setForeground(new java.awt.Color(33, 37, 41));
        lblTanggal.setText("Tanggal aktivitas");

        txtTanggal.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTanggal.setText("02-11-2026");

        lblJenisAktivitas.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblJenisAktivitas.setForeground(new java.awt.Color(33, 37, 41));
        lblJenisAktivitas.setText("Jenis aktivitas");

        cmbJenisAktivitas.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbJenisAktivitas.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Pemijahan", "Penetasan", "Puasa", "Pemberian Pakan", "Penambahan Air" }));
        cmbJenisAktivitas.addActionListener(this::cmbJenisAktivitasActionPerformed);

        lblJenisPakan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblJenisPakan.setForeground(new java.awt.Color(33, 37, 41));
        lblJenisPakan.setText("Jenis pakan");

        cmbJenisPakan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbJenisPakan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Cacing Sutra", "Fengli 0", "PF 500", "PF 800", "PF 1000", "PF-1" }));

        lblKetPakan.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblKetPakan.setForeground(new java.awt.Color(108, 117, 125));
        lblKetPakan.setText("(aktif hanya bila jenis aktivitas = Pemberian Pakan)");

        lblKeterangan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKeterangan.setForeground(new java.awt.Color(33, 37, 41));
        lblKeterangan.setText("Keterangan");

        txtKeterangan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtKeterangan.setText("Pemberian pakan halus 3 kali sehari");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblPilihPembenihan)
                    .addComponent(lblTanggal)
                    .addComponent(lblJenisPakan)
                    .addComponent(lblKeterangan))
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(cmbPembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(lblInfoPasangan))
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(txtTanggal, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(40, 40, 40)
                        .addComponent(lblJenisAktivitas)
                        .addGap(18, 18, 18)
                        .addComponent(cmbJenisAktivitas, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(cmbJenisPakan, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addComponent(lblKetPakan))
                    .addComponent(txtKeterangan, javax.swing.GroupLayout.DEFAULT_SIZE, 600, Short.MAX_VALUE))
                .addGap(20, 20, 20))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPilihPembenihan)
                    .addComponent(cmbPembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblInfoPasangan))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTanggal)
                    .addComponent(txtTanggal, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblJenisAktivitas)
                    .addComponent(cmbJenisAktivitas, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblJenisPakan)
                    .addComponent(cmbJenisPakan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblKetPakan))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKeterangan)
                    .addComponent(txtKeterangan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(15, Short.MAX_VALUE))
        );

        btnSimpan.setBackground(new java.awt.Color(27, 73, 101));
        btnSimpan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSimpan.setForeground(new java.awt.Color(255, 255, 255));
        btnSimpan.setText("Simpan");
        btnSimpan.addActionListener(this::btnSimpanActionPerformed);

        btnUbah.setBackground(new java.awt.Color(230, 119, 0));
        btnUbah.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnUbah.setForeground(new java.awt.Color(255, 255, 255));
        btnUbah.setText("Ubah");

        btnHapus.setBackground(new java.awt.Color(201, 42, 42));
        btnHapus.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnHapus.setForeground(new java.awt.Color(255, 255, 255));
        btnHapus.setText("Hapus");

        btnBersihkan.setBackground(new java.awt.Color(233, 236, 239));
        btnBersihkan.setForeground(new java.awt.Color(33, 37, 41));
        btnBersihkan.setText("Bersihkan");

        lblTabelRiwayat.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblTabelRiwayat.setForeground(new java.awt.Color(33, 37, 41));
        lblTabelRiwayat.setText("Riwayat aktivitas siklus terpilih (urut tanggal)");

        tblAktivitas.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblAktivitas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"1", "01-11-2026", "Pemijahan", "-", "Indukan dipasangkan sore hari"},
                {"2", "02-11-2026", "Penetasan", "-", "Telur menetas merata"},
                {"3", "03-11-2026", "Puasa", "-", "Larva menyerap kantung kuning telur"},
                {"4", "05-11-2026", "Pemberian Pakan", "Cacing Sutra", "Pakan cacing sutra segar 3x sehari"},
                {"5", "07-11-2026", "Penambahan Air", "-", "Penambahan air kolam setinggi 5 cm"}
            },
            new String [] {
                "No", "Tanggal", "Jenis Aktivitas", "Jenis Pakan", "Keterangan"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAktivitas.setRowHeight(26);
        scrollTabel.setViewportView(tblAktivitas);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJudul)
                    .addComponent(pnlFormInput, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblTabelRiwayat)
                    .addComponent(scrollTabel)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnSimpan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
                .addComponent(lblTabelRiwayat)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cmbJenisAktivitasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbJenisAktivitasActionPerformed
        // Aturan AB-08 / KF-10: Pakan aktif hanya bila jenis aktivitas = Pemberian Pakan
        String selected = (String) cmbJenisAktivitas.getSelectedItem();
        boolean isPakan = "Pemberian Pakan".equals(selected);
        cmbJenisPakan.setEnabled(isPakan);
    }//GEN-LAST:event_cmbJenisAktivitasActionPerformed

    private void btnSimpanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSimpanActionPerformed
        simpanAktivitas();
    }//GEN-LAST:event_btnSimpanActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbJenisAktivitas;
    private javax.swing.JComboBox<String> cmbJenisPakan;
    private javax.swing.JComboBox<String> cmbPembenihan;
    private javax.swing.JLabel lblInfoPasangan;
    private javax.swing.JLabel lblJenisAktivitas;
    private javax.swing.JLabel lblJenisPakan;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKetPakan;
    private javax.swing.JLabel lblKeterangan;
    private javax.swing.JLabel lblPilihPembenihan;
    private javax.swing.JLabel lblTabelRiwayat;
    private javax.swing.JLabel lblTanggal;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblAktivitas;
    private javax.swing.JTextField txtKeterangan;
    private javax.swing.JTextField txtTanggal;
    // End of variables declaration//GEN-END:variables
}
