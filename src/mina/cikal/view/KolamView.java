/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import java.beans.Beans;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.KolamDAO;
import mina.cikal.model.Kolam;
import mina.cikal.util.UserSession;

/**
 * KolamView - Form Master Data Kolam
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class KolamView extends javax.swing.JPanel {

    private final KolamDAO kolamDAO = new KolamDAO();
    private List<Kolam> listKolam = new ArrayList<>();
    private int selectedId = -1;

    /**
     * Creates new form KolamView
     */
    public KolamView() {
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
        lblInfoPetugas.setVisible(!canEdit);
    }

    private void initEvents() {
        btnTambah.addActionListener(e -> tambahKolam());
        btnUbah.addActionListener(e -> ubahKolam());
        btnHapus.addActionListener(e -> hapusKolam());
        btnBersihkan.addActionListener(e -> resetForm());

        tblKolam.getSelectionModel().addListSelectionListener(e -> {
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

    public void loadData() {
        DefaultTableModel model = (DefaultTableModel) tblKolam.getModel();
        model.setRowCount(0);
        try {
            listKolam = kolamDAO.findAll(txtCari.getText());
            for (Kolam k : listKolam) {
                model.addRow(new Object[]{
                    k.getKodeKolam(),
                    k.getNamaKolam(),
                    k.getKeterangan() != null ? k.getKeterangan() : "-"
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KolamDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        selectedId = -1;
        txtKodeKolam.setText("");
        txtNamaKolam.setText("");
        txtKeterangan.setText("");
        tblKolam.clearSelection();
        txtKodeKolam.requestFocus();
    }

    private void pilihBarisTabel() {
        int row = tblKolam.getSelectedRow();
        if (row >= 0 && row < listKolam.size()) {
            Kolam k = listKolam.get(row);
            selectedId = k.getIdKolam();
            txtKodeKolam.setText(k.getKodeKolam());
            txtNamaKolam.setText(k.getNamaKolam());
            txtKeterangan.setText(k.getKeterangan() != null ? k.getKeterangan() : "");
        }
    }

    private Kolam buildAndValidateInput() {
        String kode = txtKodeKolam.getText().trim().toUpperCase();
        String nama = txtNamaKolam.getText().trim();
        String ket = txtKeterangan.getText().trim();

        if (kode.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kode kolam wajib diisi (contoh: K01).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtKodeKolam.requestFocus();
            return null;
        }
        if (kode.length() > 10) {
            JOptionPane.showMessageDialog(this, "Kode kolam maksimal 10 karakter.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtKodeKolam.requestFocus();
            return null;
        }
        if (nama.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama kolam wajib diisi (contoh: Kolam 1).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtNamaKolam.requestFocus();
            return null;
        }
        if (nama.length() > 50) {
            JOptionPane.showMessageDialog(this, "Nama kolam maksimal 50 karakter.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtNamaKolam.requestFocus();
            return null;
        }
        if (ket.length() > 255) {
            JOptionPane.showMessageDialog(this, "Keterangan maksimal 255 karakter.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtKeterangan.requestFocus();
            return null;
        }
        return new Kolam(selectedId, kode, nama, ket.isEmpty() ? null : ket);
    }

    private void tambahKolam() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat menambah data kolam.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Kolam kolam = buildAndValidateInput();
        if (kolam == null) {
            return;
        }
        try {
            kolamDAO.insert(kolam);
            JOptionPane.showMessageDialog(this, "Data kolam berhasil ditambahkan.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KolamDAO.formatError(ex),
                    "Gagal Menyimpan Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahKolam() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat mengubah data kolam.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris data kolam pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Kolam kolam = buildAndValidateInput();
        if (kolam == null) {
            return;
        }
        try {
            kolamDAO.update(kolam);
            JOptionPane.showMessageDialog(this, "Data kolam berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KolamDAO.formatError(ex),
                    "Gagal Mengubah Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusKolam() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat menghapus data kolam.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris data kolam pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus data kolam \"" + txtKodeKolam.getText().trim() + " - " + txtNamaKolam.getText().trim() + "\"?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            kolamDAO.delete(selectedId);
            JOptionPane.showMessageDialog(this, "Data kolam berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, KolamDAO.formatError(ex),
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

        lblJudul = new javax.swing.JLabel();
        pnlFormInput = new javax.swing.JPanel();
        lblKodeKolam = new javax.swing.JLabel();
        txtKodeKolam = new javax.swing.JTextField();
        lblNamaKolam = new javax.swing.JLabel();
        txtNamaKolam = new javax.swing.JTextField();
        lblKeterangan = new javax.swing.JLabel();
        txtKeterangan = new javax.swing.JTextField();
        btnTambah = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        lblCari = new javax.swing.JLabel();
        txtCari = new javax.swing.JTextField();
        scrollTabel = new javax.swing.JScrollPane();
        tblKolam = new javax.swing.JTable();
        lblInfoPetugas = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("DATA KOLAM");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(222, 226, 230), 1, true));

        lblKodeKolam.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKodeKolam.setForeground(new java.awt.Color(33, 37, 41));
        lblKodeKolam.setText("Kode kolam");

        txtKodeKolam.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtKodeKolam.setText("K01");

        lblNamaKolam.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblNamaKolam.setForeground(new java.awt.Color(33, 37, 41));
        lblNamaKolam.setText("Nama kolam");

        txtNamaKolam.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtNamaKolam.setText("Kolam 1");

        lblKeterangan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKeterangan.setForeground(new java.awt.Color(33, 37, 41));
        lblKeterangan.setText("Keterangan");

        txtKeterangan.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtKeterangan.setText("Kolam pemijahan utama terpal bundar d-3m");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblKodeKolam)
                    .addComponent(lblKeterangan))
                .addGap(24, 24, 24)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(txtKodeKolam, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(40, 40, 40)
                        .addComponent(lblNamaKolam)
                        .addGap(18, 18, 18)
                        .addComponent(txtNamaKolam))
                    .addComponent(txtKeterangan))
                .addGap(20, 20, 20))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKodeKolam)
                    .addComponent(txtKodeKolam, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblNamaKolam)
                    .addComponent(txtNamaKolam, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKeterangan)
                    .addComponent(txtKeterangan, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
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

        lblCari.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCari.setForeground(new java.awt.Color(33, 58, 73));
        lblCari.setText("Cari:");

        txtCari.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N

        tblKolam.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblKolam.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"K01", "Kolam 1", "Kolam pemijahan utama terpal bundar d-3m"},
                {"K02", "Kolam 2", "Kolam penetasan telur dan pemeliharaan larva"},
                {"K03", "Kolam 3", "Kolam pendederan 1"},
                {"K04", "Kolam 4", "Kolam karantina indukan"}
            },
            new String [] {
                "Kode", "Nama Kolam", "Keterangan"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblKolam.setRowHeight(26);
        scrollTabel.setViewportView(tblKolam);

        lblInfoPetugas.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblInfoPetugas.setForeground(new java.awt.Color(108, 117, 125));
        lblInfoPetugas.setText("Petugas: tombol Tambah, Ubah, Hapus dinonaktifkan (hanya melihat data).");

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
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 160, Short.MAX_VALUE)
                        .addComponent(lblCari)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(lblInfoPetugas))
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
                    .addComponent(lblCari))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 280, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblInfoPetugas)
                .addGap(15, 15, 15))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnTambah;
    private javax.swing.JButton btnUbah;
    private javax.swing.JLabel lblCari;
    private javax.swing.JLabel lblInfoPetugas;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKeterangan;
    private javax.swing.JLabel lblKodeKolam;
    private javax.swing.JLabel lblNamaKolam;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblKolam;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtKeterangan;
    private javax.swing.JTextField txtKodeKolam;
    private javax.swing.JTextField txtNamaKolam;
    // End of variables declaration//GEN-END:variables
}
