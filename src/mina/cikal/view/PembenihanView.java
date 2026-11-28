/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package mina.cikal.view;

import com.github.lgooddatepicker.components.DatePicker;
import java.awt.Color;
import java.awt.Window;
import java.beans.Beans;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import mina.cikal.dao.PembenihanDAO;
import mina.cikal.model.Indukan;
import mina.cikal.model.Kolam;
import mina.cikal.model.Pembenihan;
import mina.cikal.util.DatePickerUtil;
import mina.cikal.util.UserSession;

/**
 * PembenihanView - Form Siklus Data Pembenihan
 * Sistem Informasi Pencatatan Pembenihan Ikan Lele UMKM Mina Cikal
 * 
 * @author azlir
 */
public class PembenihanView extends javax.swing.JPanel {

    private final PembenihanDAO pembenihanDAO = new PembenihanDAO();
    private DatePicker dpTglMulai;
    private DatePicker dpTglSelesai;

    private List<Kolam> listKolam = new ArrayList<>();
    private List<Indukan> listJantan = new ArrayList<>();
    private List<Indukan> listBetinaPool = new ArrayList<>();
    private List<Indukan> listBetinaFiltered = new ArrayList<>();
    private List<Pembenihan> listPembenihan = new ArrayList<>();

    private int selectedIdPembenihan = -1;
    private boolean isPopulating = false;
    private final DecimalFormat intFormat;

    /**
     * Creates new form PembenihanView
     */
    public PembenihanView() {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.of("id", "ID"));
        sym.setGroupingSeparator('.');
        this.intFormat = new DecimalFormat("#,##0", sym);

        initComponents();
        dpTglMulai = DatePickerUtil.replaceTextField(pnlFormInput, txtTglMulai, false);
        dpTglSelesai = DatePickerUtil.replaceTextField(pnlFormInput, txtTglSelesai, true);
        initEvents();

        if (!Beans.isDesignTime()) {
            loadAllData();
            resetForm();
        }
    }

    private void initEvents() {
        cmbIndukanJantan.addActionListener(e -> {
            if (!isPopulating) {
                filterBetinaByJantan(-1);
            }
        });

        dpTglMulai.addDateChangeListener(e -> {
            if (!isPopulating && selectedIdPembenihan <= 0 && e.getNewDate() != null) {
                updateGeneratedKode(e.getNewDate());
            }
        });

        btnSimpan.addActionListener(e -> simpanPembenihan());
        btnUbah.addActionListener(e -> ubahPembenihan());
        btnHapus.addActionListener(e -> hapusPembenihan());
        btnBersihkan.addActionListener(e -> {
            loadTableData();
            resetForm();
        });

        btnLihatAktivitas.addActionListener(e -> bukaAktivitasTerpilih());
        btnLihatHasilSortir.addActionListener(e -> bukaHasilSortirTerpilih());

        tblPembenihan.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !isPopulating) {
                pilihBarisTabel();
            }
        });
    }

    public void loadAllData() {
        loadTableData();
        loadReferensiCombo(-1, -1);
    }

    private void loadTableData() {
        DefaultTableModel model = (DefaultTableModel) tblPembenihan.getModel();
        model.setRowCount(0);
        try {
            listPembenihan = pembenihanDAO.findAll();
            for (Pembenihan p : listPembenihan) {
                model.addRow(new Object[]{
                    p.getKodePembenihan(),
                    p.getKodeKolam(),
                    p.getKodeJantan(),
                    p.getKodeBetina(),
                    DatePickerUtil.formatTanggal(p.getTanggalMulai()),
                    DatePickerUtil.formatTanggal(p.getTanggalSelesai()),
                    p.getStatusPembenihan()
                });
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadReferensiCombo(int includeJantanId, int includeBetinaId) {
        isPopulating = true;
        try {
            listKolam = pembenihanDAO.findAllKolam();
            cmbKolam.removeAllItems();
            for (Kolam k : listKolam) {
                cmbKolam.addItem(k.toString());
            }

            listJantan = pembenihanDAO.findIndukanTersedia("Jantan");
            if (includeJantanId > 0 && listJantan.stream().noneMatch(i -> i.getIdIndukan() == includeJantanId)) {
                Indukan currentJ = pembenihanDAO.findIndukanById(includeJantanId);
                if (currentJ != null) {
                    listJantan.add(0, currentJ);
                }
            }
            cmbIndukanJantan.removeAllItems();
            if (listJantan.isEmpty()) {
                cmbIndukanJantan.addItem("(Tidak ada Jantan Tersedia)");
            } else {
                for (Indukan j : listJantan) {
                    cmbIndukanJantan.addItem(j.toString());
                }
            }

            listBetinaPool = pembenihanDAO.findIndukanTersedia("Betina");
            if (includeBetinaId > 0 && listBetinaPool.stream().noneMatch(i -> i.getIdIndukan() == includeBetinaId)) {
                Indukan currentB = pembenihanDAO.findIndukanById(includeBetinaId);
                if (currentB != null) {
                    listBetinaPool.add(0, currentB);
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        } finally {
            isPopulating = false;
        }
        filterBetinaByJantan(includeBetinaId);
    }

    /**
     * Memfilter daftar combo betina agar hanya menampilkan indukan berstrain sama dengan jantan (AB-04),
     * serta memperbarui status ketersediaan indukan per strain pada lblInfoIndukan.
     */
    private void filterBetinaByJantan(int selectBetinaId) {
        isPopulating = true;
        try {
            cmbIndukanBetina.removeAllItems();
            listBetinaFiltered = new ArrayList<>();
            int idxJantan = cmbIndukanJantan.getSelectedIndex();
            if (listJantan.isEmpty() || idxJantan < 0 || idxJantan >= listJantan.size()) {
                cmbIndukanBetina.addItem("(Pilih Jantan Tersedia dahulu)");
                return;
            }
            String strainJantan = listJantan.get(idxJantan).getStrain();
            int targetIdx = -1;
            for (Indukan b : listBetinaPool) {
                if (strainJantan.equalsIgnoreCase(b.getStrain())) {
                    listBetinaFiltered.add(b);
                    cmbIndukanBetina.addItem(b.toString());
                    if (b.getIdIndukan() == selectBetinaId) {
                        targetIdx = listBetinaFiltered.size() - 1;
                    }
                }
            }
            if (listBetinaFiltered.isEmpty()) {
                cmbIndukanBetina.addItem("(Tidak ada Betina " + strainJantan + " Tersedia)");
            } else if (targetIdx >= 0) {
                cmbIndukanBetina.setSelectedIndex(targetIdx);
            } else {
                cmbIndukanBetina.setSelectedIndex(0);
            }
        } finally {
            isPopulating = false;
            updateInfoIndukan();
        }
    }

    private int countTersediaByStrain(List<Indukan> list, String strain) {
        int count = 0;
        for (Indukan ind : list) {
            if ("Tersedia".equalsIgnoreCase(ind.getStatusIndukan())
                    && strain.equalsIgnoreCase(ind.getStrain())) {
                count++;
            }
        }
        return count;
    }

    private void updateInfoIndukan() {
        int jMut = countTersediaByStrain(listJantan, "Mutiara");
        int jMas = countTersediaByStrain(listJantan, "Masamo");
        int bMut = countTersediaByStrain(listBetinaPool, "Mutiara");
        int bMas = countTersediaByStrain(listBetinaPool, "Masamo");

        String ringkasanStok = "Stok Tersedia: Mutiara (" + jMut + " Jantan, " + bMut
                + " Betina) | Masamo (" + jMas + " Jantan, " + bMas + " Betina).";

        List<String> belumLengkap = new ArrayList<>();
        if (jMut == 0 && bMut > 0) {
            belumLengkap.add("Mutiara (" + bMut + " Betina belum tampil karena butuh Jantan Mutiara Tersedia)");
        } else if (bMut == 0 && jMut > 0) {
            belumLengkap.add("Mutiara (" + jMut + " Jantan belum punya pasangan Betina Mutiara)");
        }
        if (jMas == 0 && bMas > 0) {
            belumLengkap.add("Masamo (" + bMas + " Betina belum tampil karena butuh Jantan Masamo Tersedia)");
        } else if (bMas == 0 && jMas > 0) {
            belumLengkap.add("Masamo (" + jMas + " Jantan belum punya pasangan Betina Masamo)");
        }

        int idxJantan = cmbIndukanJantan.getSelectedIndex();
        String strainSelected = (!listJantan.isEmpty() && idxJantan >= 0 && idxJantan < listJantan.size())
                ? listJantan.get(idxJantan).getStrain() : null;

        if (listJantan.isEmpty()) {
            lblInfoIndukan.setForeground(new Color(180, 83, 9));
            lblInfoIndukan.setText("<html>Belum ada indukan Jantan Tersedia. Perkawinan wajib sesama strain "
                    + "(Mutiara x Mutiara / Masamo x Masamo).<br>" + ringkasanStok + "</html>");
        } else if (listBetinaFiltered.isEmpty() && strainSelected != null) {
            lblInfoIndukan.setForeground(new Color(201, 42, 42));
            lblInfoIndukan.setText("<html>Belum ada Betina strain <b>" + strainSelected
                    + "</b> berstatus Tersedia (kawin silang antar strain dilarang).<br>"
                    + ringkasanStok + "</html>");
        } else if (!belumLengkap.isEmpty()) {
            lblInfoIndukan.setForeground(new Color(180, 83, 9));
            lblInfoIndukan.setText("<html>Kawin wajib sesama strain (Mutiara x Mutiara / Masamo x Masamo) - "
                    + String.join("; ", belumLengkap) + ".<br>" + ringkasanStok + "</html>");
        } else {
            lblInfoIndukan.setForeground(new Color(108, 117, 125));
            lblInfoIndukan.setText("<html>Kawin wajib sesama strain (Mutiara x Mutiara / Masamo x Masamo); "
                    + "hanya indukan Tersedia yang dapat dipilih.<br>" + ringkasanStok + "</html>");
        }
    }

    private void updateGeneratedKode(LocalDate tglMulai) {
        try {
            txtKodePembenihan.setText(pembenihanDAO.generateNextKode(tglMulai));
        } catch (SQLException ex) {
            txtKodePembenihan.setText("PB-" + java.time.format.DateTimeFormatter.ofPattern("yyyyMM").format(tglMulai) + "-001");
        }
    }

    private void resetForm() {
        selectedIdPembenihan = -1;
        tblPembenihan.clearSelection();
        loadReferensiCombo(-1, -1);
        LocalDate today = LocalDate.now();
        isPopulating = true;
        try {
            dpTglMulai.setDate(today);
            dpTglSelesai.setDate(null);
            if (!listKolam.isEmpty()) {
                cmbKolam.setSelectedIndex(0);
            }
            if (!listJantan.isEmpty()) {
                cmbIndukanJantan.setSelectedIndex(0);
            }
            cmbStatus.setSelectedItem("Berjalan");
            txtPerkiraanTelur.setText("");
            txtCatatan.setText("");
        } finally {
            isPopulating = false;
        }
        filterBetinaByJantan(-1);
        updateGeneratedKode(today);
    }

    private void pilihBarisTabel() {
        int row = tblPembenihan.getSelectedRow();
        if (row < 0 || row >= listPembenihan.size()) {
            return;
        }
        Pembenihan p = listPembenihan.get(row);
        selectedIdPembenihan = p.getIdPembenihan();
        txtKodePembenihan.setText(p.getKodePembenihan());

        loadReferensiCombo(p.getIdIndukanJantan(), p.getIdIndukanBetina());

        isPopulating = true;
        try {
            for (int i = 0; i < listKolam.size(); i++) {
                if (listKolam.get(i).getIdKolam() == p.getIdKolam()) {
                    cmbKolam.setSelectedIndex(i);
                    break;
                }
            }
            for (int i = 0; i < listJantan.size(); i++) {
                if (listJantan.get(i).getIdIndukan() == p.getIdIndukanJantan()) {
                    cmbIndukanJantan.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            isPopulating = false;
        }
        filterBetinaByJantan(p.getIdIndukanBetina());

        isPopulating = true;
        try {
            dpTglMulai.setDate(p.getTanggalMulai() != null ? p.getTanggalMulai().toLocalDate() : null);
            dpTglSelesai.setDate(p.getTanggalSelesai() != null ? p.getTanggalSelesai().toLocalDate() : null);
            txtPerkiraanTelur.setText(p.getPerkiraanJumlahTelur() != null
                    ? intFormat.format(p.getPerkiraanJumlahTelur()) : "");
            cmbStatus.setSelectedItem(p.getStatusPembenihan());
            txtCatatan.setText(p.getCatatan() != null ? p.getCatatan() : "");
        } finally {
            isPopulating = false;
        }
    }

    private Pembenihan buildAndValidateInput(boolean isInsert) {
        int idxKolam = cmbKolam.getSelectedIndex();
        if (idxKolam < 0 || idxKolam >= listKolam.size()) {
            JOptionPane.showMessageDialog(this, "Pilih kolam pembenihan terlebih dahulu.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int idxJantan = cmbIndukanJantan.getSelectedIndex();
        if (listJantan.isEmpty() || idxJantan < 0 || idxJantan >= listJantan.size()) {
            JOptionPane.showMessageDialog(this, "Pilih indukan jantan berstatus Tersedia terlebih dahulu.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        Indukan jantan = listJantan.get(idxJantan);
        int idxBetina = cmbIndukanBetina.getSelectedIndex();
        if (listBetinaFiltered.isEmpty() || idxBetina < 0 || idxBetina >= listBetinaFiltered.size()) {
            JOptionPane.showMessageDialog(this,
                    "Tidak ada indukan betina strain " + jantan.getStrain() + " berstatus Tersedia.\n"
                    + "Perkawinan tidak dapat dicampur antar strain (hanya sesama strain: Mutiara x Mutiara atau Masamo x Masamo).",
                    "Validasi Pasangan Indukan", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        Indukan betina = listBetinaFiltered.get(idxBetina);
        if (jantan.getStrain() == null || !jantan.getStrain().equalsIgnoreCase(betina.getStrain())) {
            JOptionPane.showMessageDialog(this,
                    "Perkawinan silang antar strain tidak diperbolehkan (AB-04).\n"
                    + "Hanya boleh sesama strain: Mutiara x Mutiara atau Masamo x Masamo.",
                    "Validasi Pasangan Indukan", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        LocalDate tglMulai = DatePickerUtil.readValidatedDate(dpTglMulai, "Tanggal mulai", true);
        if (tglMulai == null) {
            return null;
        }
        LocalDate tglSelesai = DatePickerUtil.readValidatedDate(dpTglSelesai, "Tanggal selesai", false);
        if (DatePickerUtil.hasInvalidRawText(dpTglSelesai)) {
            return null;
        }
        if (tglSelesai != null && tglSelesai.isBefore(tglMulai)) {
            JOptionPane.showMessageDialog(this, "Tanggal selesai tidak boleh lebih awal dari tanggal mulai.",
                    "Validasi Tanggal", JOptionPane.WARNING_MESSAGE);
            dpTglSelesai.getComponentDateTextField().requestFocus();
            return null;
        }

        String status = (String) cmbStatus.getSelectedItem();
        if ("Selesai".equals(status) && tglSelesai == null) {
            tglSelesai = LocalDate.now().isBefore(tglMulai) ? tglMulai : LocalDate.now();
            dpTglSelesai.setDate(tglSelesai);
        }

        Integer perkiraanTelur = null;
        String telurStr = txtPerkiraanTelur.getText().trim().replace(".", "").replace(",", "");
        if (!telurStr.isEmpty()) {
            try {
                int val = Integer.parseInt(telurStr);
                if (val < 0) {
                    JOptionPane.showMessageDialog(this, "Perkiraan jumlah telur tidak boleh negatif.",
                            "Validasi Input", JOptionPane.WARNING_MESSAGE);
                    txtPerkiraanTelur.requestFocus();
                    return null;
                }
                perkiraanTelur = val;
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Perkiraan jumlah telur harus berupa angka bulat (contoh: 80000).",
                        "Validasi Input", JOptionPane.WARNING_MESSAGE);
                txtPerkiraanTelur.requestFocus();
                return null;
            }
        }

        Pembenihan p = new Pembenihan();
        p.setIdPembenihan(selectedIdPembenihan);
        if (isInsert) {
            try {
                String kode = pembenihanDAO.generateNextKode(tglMulai);
                txtKodePembenihan.setText(kode);
                p.setKodePembenihan(kode);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                        "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
                return null;
            }
        } else {
            p.setKodePembenihan(txtKodePembenihan.getText().trim());
        }

        p.setIdKolam(listKolam.get(idxKolam).getIdKolam());
        p.setIdIndukanJantan(listJantan.get(idxJantan).getIdIndukan());
        p.setIdIndukanBetina(listBetinaFiltered.get(idxBetina).getIdIndukan());
        p.setIdUser(UserSession.getCurrentUserId() > 0 ? UserSession.getCurrentUserId() : 1);
        p.setTanggalMulai(DatePickerUtil.toSqlDate(tglMulai));
        p.setTanggalSelesai(DatePickerUtil.toSqlDate(tglSelesai));
        p.setPerkiraanJumlahTelur(perkiraanTelur);
        p.setStatusPembenihan(status);
        p.setCatatan(txtCatatan.getText().trim());
        return p;
    }

    private void simpanPembenihan() {
        Pembenihan p = buildAndValidateInput(true);
        if (p == null) {
            return;
        }
        try {
            pembenihanDAO.insert(p);
            JOptionPane.showMessageDialog(this,
                    "Siklus pembenihan " + p.getKodePembenihan() + " berhasil disimpan.\n"
                    + "Status kedua indukan otomatis diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadTableData();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Gagal Menyimpan Siklus", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahPembenihan() {
        if (selectedIdPembenihan <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris siklus pembenihan pada tabel yang ingin diubah terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Pembenihan p = buildAndValidateInput(false);
        if (p == null) {
            return;
        }
        try {
            pembenihanDAO.update(p);
            JOptionPane.showMessageDialog(this,
                    "Data siklus pembenihan " + p.getKodePembenihan() + " berhasil diperbarui.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadTableData();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Gagal Mengubah Siklus", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusPembenihan() {
        if (selectedIdPembenihan <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih baris siklus pembenihan pada tabel yang ingin dihapus terlebih dahulu.",
                    "Pilih Data", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int konfirmasi = JOptionPane.showConfirmDialog(
                this,
                "Hapus siklus pembenihan \"" + txtKodePembenihan.getText().trim() + "\"?\n"
                + "Seluruh riwayat aktivitas dan hasil sortir terkait siklus ini juga akan ikut terhapus.",
                "Konfirmasi Hapus Siklus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (konfirmasi != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            pembenihanDAO.delete(selectedIdPembenihan);
            JOptionPane.showMessageDialog(this, "Siklus pembenihan berhasil dihapus.",
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            loadTableData();
            resetForm();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, PembenihanDAO.formatError(ex),
                    "Gagal Menghapus Siklus", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void bukaAktivitasTerpilih() {
        if (selectedIdPembenihan <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu siklus pada tabel terlebih dahulu.",
                    "Pilih Siklus", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window win = SwingUtilities.getWindowAncestor(this);
        if (win instanceof MainFrame mf) {
            mf.openAktivitasView(selectedIdPembenihan);
        }
    }

    private void bukaHasilSortirTerpilih() {
        if (selectedIdPembenihan <= 0) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu siklus pada tabel terlebih dahulu.",
                    "Pilih Siklus", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window win = SwingUtilities.getWindowAncestor(this);
        if (win instanceof MainFrame mf) {
            mf.openHasilSortirView(selectedIdPembenihan);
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
        lblKodePembenihan = new javax.swing.JLabel();
        txtKodePembenihan = new javax.swing.JTextField();
        lblKolam = new javax.swing.JLabel();
        cmbKolam = new javax.swing.JComboBox<>();
        lblIndukanJantan = new javax.swing.JLabel();
        cmbIndukanJantan = new javax.swing.JComboBox<>();
        lblIndukanBetina = new javax.swing.JLabel();
        cmbIndukanBetina = new javax.swing.JComboBox<>();
        lblTglMulai = new javax.swing.JLabel();
        txtTglMulai = new javax.swing.JTextField();
        lblTglSelesai = new javax.swing.JLabel();
        txtTglSelesai = new javax.swing.JTextField();
        lblPerkiraanTelur = new javax.swing.JLabel();
        txtPerkiraanTelur = new javax.swing.JTextField();
        lblStatus = new javax.swing.JLabel();
        cmbStatus = new javax.swing.JComboBox<>();
        lblCatatan = new javax.swing.JLabel();
        txtCatatan = new javax.swing.JTextField();
        btnSimpan = new javax.swing.JButton();
        btnUbah = new javax.swing.JButton();
        btnHapus = new javax.swing.JButton();
        btnBersihkan = new javax.swing.JButton();
        btnLihatAktivitas = new javax.swing.JButton();
        btnLihatHasilSortir = new javax.swing.JButton();
        scrollTabel = new javax.swing.JScrollPane();
        tblPembenihan = new javax.swing.JTable();
        lblInfoIndukan = new javax.swing.JLabel();

        setBackground(new java.awt.Color(244, 246, 249));

        lblJudul.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblJudul.setForeground(new java.awt.Color(27, 73, 101));
        lblJudul.setText("DATA PEMBENIHAN (SATU KODE = SATU KOLAM + SATU PASANG INDUKAN)");

        pnlFormInput.setBackground(new java.awt.Color(255, 255, 255));
        pnlFormInput.setBorder(new javax.swing.border.LineBorder(new java.awt.Color(222, 226, 230), 1, true));

        lblKodePembenihan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKodePembenihan.setForeground(new java.awt.Color(33, 37, 41));
        lblKodePembenihan.setText("Kode pembenihan");

        txtKodePembenihan.setEditable(false);
        txtKodePembenihan.setFont(new java.awt.Font("Segoe UI", 0, 12)); // NOI18N
        txtKodePembenihan.setText("PB-202611-001");

        lblKolam.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblKolam.setForeground(new java.awt.Color(33, 37, 41));
        lblKolam.setText("Kolam");

        cmbKolam.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbKolam.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "K01 - Kolam 1", "K02 - Kolam 2", "K03 - Kolam 3" }));

        lblIndukanJantan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblIndukanJantan.setForeground(new java.awt.Color(33, 37, 41));
        lblIndukanJantan.setText("Indukan jantan");

        cmbIndukanJantan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbIndukanJantan.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "J001 - Mutiara (Tersedia)", "J003 - Masamo (Tersedia)" }));

        lblIndukanBetina.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblIndukanBetina.setForeground(new java.awt.Color(33, 37, 41));
        lblIndukanBetina.setText("Indukan betina");

        cmbIndukanBetina.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbIndukanBetina.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "B001 - Mutiara (Tersedia)", "B003 - Mutiara (Tersedia)" }));

        lblTglMulai.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTglMulai.setForeground(new java.awt.Color(33, 37, 41));
        lblTglMulai.setText("Tanggal mulai");

        txtTglMulai.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTglMulai.setText("01-11-2026");

        lblTglSelesai.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTglSelesai.setForeground(new java.awt.Color(33, 37, 41));
        lblTglSelesai.setText("Tanggal selesai");

        txtTglSelesai.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtTglSelesai.setText("25-11-2026");

        lblPerkiraanTelur.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPerkiraanTelur.setForeground(new java.awt.Color(33, 37, 41));
        lblPerkiraanTelur.setText("Perkiraan telur");

        txtPerkiraanTelur.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtPerkiraanTelur.setText("80.000");

        lblStatus.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(33, 37, 41));
        lblStatus.setText("Status");

        cmbStatus.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        cmbStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Berjalan", "Selesai", "Dibatalkan" }));

        lblCatatan.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCatatan.setForeground(new java.awt.Color(33, 37, 41));
        lblCatatan.setText("Catatan:");

        txtCatatan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        txtCatatan.setText("Pemijahan alami lancar");

        javax.swing.GroupLayout pnlFormInputLayout = new javax.swing.GroupLayout(pnlFormInput);
        pnlFormInput.setLayout(pnlFormInputLayout);
        pnlFormInputLayout.setHorizontalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblKodePembenihan)
                    .addComponent(lblKolam)
                    .addComponent(lblIndukanJantan)
                    .addComponent(lblIndukanBetina))
                .addGap(12, 12, 12)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(txtKodePembenihan, javax.swing.GroupLayout.DEFAULT_SIZE, 180, Short.MAX_VALUE)
                    .addComponent(cmbKolam, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(cmbIndukanJantan, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(cmbIndukanBetina, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(20, 20, 20)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTglMulai)
                    .addComponent(lblTglSelesai)
                    .addComponent(lblPerkiraanTelur)
                    .addComponent(lblStatus))
                .addGap(12, 12, 12)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlFormInputLayout.createSequentialGroup()
                        .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(txtTglMulai, javax.swing.GroupLayout.DEFAULT_SIZE, 138, Short.MAX_VALUE)
                            .addComponent(txtTglSelesai))
                        .addGap(16, 16, 16)
                        .addComponent(lblCatatan)
                        .addGap(8, 8, 8)
                        .addComponent(txtCatatan, javax.swing.GroupLayout.DEFAULT_SIZE, 120, Short.MAX_VALUE))
                    .addComponent(txtPerkiraanTelur, javax.swing.GroupLayout.PREFERRED_SIZE, 138, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 138, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
        pnlFormInputLayout.setVerticalGroup(
            pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFormInputLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKodePembenihan)
                    .addComponent(txtKodePembenihan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTglMulai)
                    .addComponent(txtTglMulai, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCatatan)
                    .addComponent(txtCatatan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKolam)
                    .addComponent(cmbKolam, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTglSelesai)
                    .addComponent(txtTglSelesai, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblIndukanJantan)
                    .addComponent(cmbIndukanJantan, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPerkiraanTelur)
                    .addComponent(txtPerkiraanTelur, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlFormInputLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblIndukanBetina)
                    .addComponent(cmbIndukanBetina, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblStatus)
                    .addComponent(cmbStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 28, javax.swing.GroupLayout.PREFERRED_SIZE))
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

        btnLihatAktivitas.setBackground(new java.awt.Color(27, 73, 101));
        btnLihatAktivitas.setFont(new java.awt.Font("Segoe UI", 1, 11)); // NOI18N
        btnLihatAktivitas.setForeground(new java.awt.Color(255, 255, 255));
        btnLihatAktivitas.setText("Lihat Aktivitas");

        btnLihatHasilSortir.setBackground(new java.awt.Color(233, 236, 239));
        btnLihatHasilSortir.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        btnLihatHasilSortir.setForeground(new java.awt.Color(33, 37, 41));
        btnLihatHasilSortir.setText("Lihat Hasil Sortir");

        tblPembenihan.setFont(new java.awt.Font("Segoe UI", 0, 11)); // NOI18N
        tblPembenihan.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {"PB-202611-001", "K01", "J001", "B001", "01-11-2026", "-", "Berjalan"},
                {"PB-202611-002", "K03", "J003", "B002", "05-11-2026", "-", "Berjalan"},
                {"PB-202610-008", "K02", "J004", "B004", "15-10-2026", "08-11-2026", "Selesai"}
            },
            new String [] {
                "Kode", "Kolam", "Jantan", "Betina", "Tgl Mulai", "Tgl Selesai", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPembenihan.setRowHeight(26);
        scrollTabel.setViewportView(tblPembenihan);

        lblInfoIndukan.setFont(new java.awt.Font("Segoe UI", 2, 11)); // NOI18N
        lblInfoIndukan.setForeground(new java.awt.Color(108, 117, 125));
        lblInfoIndukan.setText("Kawin wajib sesama strain (Mutiara x Mutiara / Masamo x Masamo); hanya indukan Tersedia yang dapat dipilih.");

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
                        .addComponent(btnSimpan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnUbah, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnHapus, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 60, Short.MAX_VALUE)
                        .addComponent(btnLihatAktivitas, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(btnLihatHasilSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(lblInfoIndukan))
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
                    .addComponent(btnBersihkan, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnLihatAktivitas, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnLihatHasilSortir, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(scrollTabel, javax.swing.GroupLayout.DEFAULT_SIZE, 210, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblInfoIndukan)
                .addGap(15, 15, 15))
        );
    }// </editor-fold>//GEN-END:initComponents


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBersihkan;
    private javax.swing.JButton btnHapus;
    private javax.swing.JButton btnLihatAktivitas;
    private javax.swing.JButton btnLihatHasilSortir;
    private javax.swing.JButton btnSimpan;
    private javax.swing.JButton btnUbah;
    private javax.swing.JComboBox<String> cmbIndukanBetina;
    private javax.swing.JComboBox<String> cmbIndukanJantan;
    private javax.swing.JComboBox<String> cmbKolam;
    private javax.swing.JComboBox<String> cmbStatus;
    private javax.swing.JLabel lblCatatan;
    private javax.swing.JLabel lblIndukanBetina;
    private javax.swing.JLabel lblIndukanJantan;
    private javax.swing.JLabel lblInfoIndukan;
    private javax.swing.JLabel lblJudul;
    private javax.swing.JLabel lblKodePembenihan;
    private javax.swing.JLabel lblKolam;
    private javax.swing.JLabel lblPerkiraanTelur;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTglMulai;
    private javax.swing.JLabel lblTglSelesai;
    private javax.swing.JPanel pnlFormInput;
    private javax.swing.JScrollPane scrollTabel;
    private javax.swing.JTable tblPembenihan;
    private javax.swing.JTextField txtCatatan;
    private javax.swing.JTextField txtKodePembenihan;
    private javax.swing.JTextField txtPerkiraanTelur;
    private javax.swing.JTextField txtTglMulai;
    private javax.swing.JTextField txtTglSelesai;
    // End of variables declaration//GEN-END:variables
}
