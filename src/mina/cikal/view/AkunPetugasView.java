/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import java.beans.Beans;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.UserDAO;
import mina.cikal.model.User;
import mina.cikal.util.UserSession;

/**
 * AkunPetugasView - Form Kelola Akun Petugas (Khusus Pemilik, KF-13, KNF-01, KNF-02)
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class AkunPetugasView extends javax.swing.JPanel {

    private static final int MIN_PASSWORD_LENGTH = 6;
    private final UserDAO userDAO = new UserDAO();
    private List<User> listPetugas = new ArrayList<>();
    private int selectedUserId = -1;

    /**
     * Creates new form AkunPetugasView
     */
    public AkunPetugasView() {
        initComponents();
        applyAccessControl();
        initEvents();
        if (!Beans.isDesignTime()) {
            resetForm();
            if (UserSession.isPemilik()) {
                loadData();
            } else {
                ((DefaultTableModel) tblPetugas.getModel()).setRowCount(0);
            }
        }
    }

    private void applyAccessControl() {
        boolean isPemilik = UserSession.isPemilik();
        btnTambah.setEnabled(isPemilik);
        btnUbah.setEnabled(isPemilik);
        btnHapus.setEnabled(isPemilik);
    }

    private void initEvents() {
        btnTambah.addActionListener(e -> tambahPetugas());
        btnUbah.addActionListener(e -> ubahPetugas());
        btnHapus.addActionListener(e -> hapusPetugas());
        btnBersihkan.addActionListener(e -> resetForm());

        tblPetugas.getSelectionModel().addListSelectionListener(e -> {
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
        DefaultTableModel model = (DefaultTableModel) tblPetugas.getModel();
        model.setRowCount(0);
        try {
            listPetugas = userDAO.findAllPetugas(txtCari.getText());
            for (User u : listPetugas) {
                model.addRow(new Object[]{
                    u.getUsername(),
                    u.getNamaLengkap(),
                    u.getPeran(),
                    u.isStatusAktif() ? "Aktif" : "Nonaktif"
                });
            }
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, UserDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetForm() {
        selectedUserId = -1;
        tblPetugas.clearSelection();
        txtUsername.setText("");
        txtNamaLengkap.setText("");
        txtKataSandi.setText("");
        txtKonfirmasiSandi.setText("");
        chkAkunAktif.setSelected(true);
        txtUsername.requestFocus();
    }

    private void pilihBarisTabel() {
        int row = tblPetugas.getSelectedRow();
        if (row >= 0 && row < listPetugas.size()) {
            User u = listPetugas.get(row);
            selectedUserId = u.getIdUser();
            txtUsername.setText(u.getUsername());
            txtNamaLengkap.setText(u.getNamaLengkap());
            chkAkunAktif.setSelected(u.isStatusAktif());
            txtKataSandi.setText("");
            txtKonfirmasiSandi.setText("");
        }
    }

    private String[] validateAndExtractInput(boolean isInsert) {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat mengelola akun Petugas.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        String username = txtUsername.getText().trim();
        if (!username.matches("^[a-zA-Z0-9._-]{3,30}$")) {
            JOptionPane.showMessageDialog(this,
                    "Username wajib diisi (3-30 karakter, hanya huruf, angka, titik, garis bawah, atau tanda hubung tanpa spasi).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtUsername.requestFocus();
            return null;
        }
        String nama = txtNamaLengkap.getText().trim();
        if (nama.isEmpty() || nama.length() > 100) {
            JOptionPane.showMessageDialog(this, "Nama lengkap wajib diisi (maksimal 100 karakter).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            txtNamaLengkap.requestFocus();
            return null;
        }

        char[] pwChars = txtKataSandi.getPassword();
        char[] konfChars = txtKonfirmasiSandi.getPassword();
        try {
            String pw = new String(pwChars);
            String konf = new String(konfChars);
            if (isInsert) {
                if (pw.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Kata sandi wajib diisi untuk akun petugas baru.",
                            "Validasi Input", JOptionPane.WARNING_MESSAGE);
                    txtKataSandi.requestFocus();
                    return null;
                }
            }
            if (!pw.isEmpty() || !konf.isEmpty()) {
                if (pw.length() < MIN_PASSWORD_LENGTH) {
                    JOptionPane.showMessageDialog(this,
                            "Kata sandi minimal " + MIN_PASSWORD_LENGTH + " karakter.",
                            "Validasi Input", JOptionPane.WARNING_MESSAGE);
                    txtKataSandi.requestFocus();
                    return null;
                }
                if (!pw.equals(konf)) {
                    JOptionPane.showMessageDialog(this,
                            "Kata sandi dan konfirmasi kata sandi tidak cocok.",
                            "Validasi Input", JOptionPane.WARNING_MESSAGE);
                    txtKonfirmasiSandi.requestFocus();
                    return null;
                }
                return new String[]{username, nama, pw};
            }
            return new String[]{username, nama, null};
        } finally {
            Arrays.fill(pwChars, '\0');
            Arrays.fill(konfChars, '\0');
        }
    }

    private void tambahPetugas() {
        String[] data = validateAndExtractInput(true);
        if (data == null) {
            return;
        }
        try {
            userDAO.insertPetugas(data[0], data[1], data[2], chkAkunAktif.isSelected());
            JOptionPane.showMessageDialog(this, "Akun petugas \"" + data[0] + "\" berhasil ditambahkan.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, UserDAO.formatError(ex),
                    "Gagal Menyimpan Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahPetugas() {
        if (selectedUserId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris akun petugas pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] data = validateAndExtractInput(false);
        if (data == null) {
            return;
        }
        try {
            userDAO.updatePetugas(selectedUserId, data[0], data[1], data[2], chkAkunAktif.isSelected());
            JOptionPane.showMessageDialog(this, "Data akun petugas \"" + data[0] + "\" berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, UserDAO.formatError(ex),
                    "Gagal Mengubah Akun", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusPetugas() {
        if (!UserSession.isPemilik()) {
            JOptionPane.showMessageDialog(this, "Akses ditolak: hanya Pemilik yang dapat menghapus akun Petugas.",
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selectedUserId <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris akun petugas pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus akun petugas \"" + txtUsername.getText().trim() + "\"?",
                "Konfirmasi Hapus Akun",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            userDAO.deletePetugas(selectedUserId);
            JOptionPane.showMessageDialog(this, "Akun petugas berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadData();
            resetForm();
        } catch (SecurityException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Akses Ditolak", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, UserDAO.formatError(ex),
                    "Gagal Menghapus Akun", JOptionPane.ERROR_MESSAGE);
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
        lblUsername = new javax.swing.JLabel();
        txtUsername = new javax.swing.JTextField();
        lblNamaLengkap = new javax.swing.JLabel();
        txtNamaLengkap = new javax.swing.JTextField();
        lblKataSandi = new javax.swing.JLabel();
        txtKataSandi = new javax.swing.JPasswordField();
        lblKonfirmasiSandi = new javax.swing.JLabel();
        txtKonfirmasiSandi = new javax.swing.JPasswordField();
        chkAkunAktif = new javax.swing.JCheckBox();
        lblKetSandi = new javax.swing.JLabel();
        btnTambah = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        lblCari = new javax.swing.JLabel();
        txtCari = new javax.swing.JTextField();
        lblDaftarAkun = new javax.swing.JLabel();
        scrollTabel = new javax.swing.JScrollPane();
        tblPetugas = new javax.swing.JTable();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("KELOLA AKUN PETUGAS (HANYA PEMILIK)");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(222, 226, 230), 1, true));

        lblUsername.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblUsername.setForeground(new java.awt.Color(33, 37, 41));
        lblUsername.setText("Username");

        txtUsername.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtUsername.setText("petugas1");

        lblNamaLengkap.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblNamaLengkap.setForeground(new java.awt.Color(33, 37, 41));
        lblNamaLengkap.setText("Nama lengkap");

        txtNamaLengkap.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtNamaLengkap.setText("Dinda Dwi Rosdiyanti");

        lblKataSandi.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKataSandi.setForeground(new java.awt.Color(33, 37, 41));
        lblKataSandi.setText("Kata sandi");

        txtKataSandi.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtKataSandi.setText("password123");

        lblKonfirmasiSandi.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKonfirmasiSandi.setForeground(new java.awt.Color(33, 37, 41));
        lblKonfirmasiSandi.setText("Konfirmasi sandi");

        txtKonfirmasiSandi.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtKonfirmasiSandi.setText("password123");

        chkAkunAktif.setBackground(new java.awt.Color(255, 255, 255));
        chkAkunAktif.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        chkAkunAktif.setForeground(new java.awt.Color(33, 37, 41));
        chkAkunAktif.setSelected(true);
        chkAkunAktif.setText("Akun aktif");

        lblKetSandi.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblKetSandi.setForeground(new java.awt.Color(92, 98, 108));
        lblKetSandi.setText("(kosongkan kata sandi saat ubah bila tidak diganti)");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblUsername)
                    .addComponent(lblKataSandi)
                    .addComponent(chkAkunAktif))
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(txtUsername, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(40, 40, 40)
                        .addComponent(lblNamaLengkap)
                        .addGap(18, 18, 18)
                        .addComponent(txtNamaLengkap, javax.swing.GroupLayout.DEFAULT_SIZE, 350, Short.MAX_VALUE))
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addComponent(txtKataSandi, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(40, 40, 40)
                        .addComponent(lblKonfirmasiSandi)
                        .addGap(18, 18, 18)
                        .addComponent(txtKonfirmasiSandi, javax.swing.GroupLayout.DEFAULT_SIZE, 350, Short.MAX_VALUE))
                    .addComponent(lblKetSandi))
                .addGap(20, 20, 20))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblUsername)
                    .addComponent(txtUsername, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblNamaLengkap)
                    .addComponent(txtNamaLengkap, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKataSandi)
                    .addComponent(txtKataSandi, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblKonfirmasiSandi)
                    .addComponent(txtKonfirmasiSandi, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkAkunAktif)
                    .addComponent(lblKetSandi))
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

        lblDaftarAkun.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblDaftarAkun.setForeground(new java.awt.Color(33, 37, 41));
        lblDaftarAkun.setText("Daftar akun Petugas (akun Pemilik tidak dapat dihapus dari form ini)");

        tblPetugas.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblPetugas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"petugas1", "Dinda Dwi Rosdiyanti", "Petugas", "Aktif"},
                {"petugas2", "Asep Saepudin", "Petugas", "Aktif"},
                {"petugas3", "Ujang Supriatna", "Petugas", "Nonaktif"}
            },
            new String [] {
                "Username", "Nama Lengkap", "Peran", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPetugas.setRowHeight(26);
        scrollTabel.setViewportView(tblPetugas);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblJudul)
                    .addComponent(pnlFormInput, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblDaftarAkun)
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
                        .addComponent(txtCari, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
                .addGap(18, 18, 18)
                .addComponent(lblDaftarAkun)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 220, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnTambah;
    private javax.swing.JButton btnUbah;
    private javax.swing.JCheckBox chkAkunAktif;
    private javax.swing.JLabel lblCari;
    private javax.swing.JLabel lblDaftarAkun;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKataSandi;
    private javax.swing.JLabel lblKetSandi;
    private javax.swing.JLabel lblKonfirmasiSandi;
    private javax.swing.JLabel lblNamaLengkap;
    private javax.swing.JLabel lblUsername;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblPetugas;
    private javax.swing.JTextField txtCari;
    private javax.swing.JPasswordField txtKataSandi;
    private javax.swing.JPasswordField txtKonfirmasiSandi;
    private javax.swing.JTextField txtNamaLengkap;
    private javax.swing.JTextField txtUsername;
    // End of variables declaration//GEN-END:variables
}
