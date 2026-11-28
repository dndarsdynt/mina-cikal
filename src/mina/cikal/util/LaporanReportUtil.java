package mina.cikal.util;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mina.cikal.model.User;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

/**
 * Utilitas kompilasi templat .jrxml, pengisian data (JRBeanCollectionDataSource),
 * pratinjau JasperViewer, dan ekspor berkas PDF via JasperReports 7.0.3.
 */
public final class LaporanReportUtil {

    public static final String TEMPLATE_PEMBENIHAN = "/mina/cikal/report/laporan_pembenihan.jrxml";
    public static final String TEMPLATE_AKTIVITAS = "/mina/cikal/report/laporan_aktivitas.jrxml";
    public static final String TEMPLATE_SORTIR = "/mina/cikal/report/laporan_hasil_sortir.jrxml";

    private static final Map<String, JasperReport> COMPILED_CACHE = new ConcurrentHashMap<>();

    private LaporanReportUtil() {
    }

    /**
     * Mengisi laporan JasperReports dari templat resource .jrxml dan daftar bean DTO.
     */
    public static JasperPrint buildPrint(String templateResourcePath, String judulLaporan,
            String periode, String filterInfo, String ringkasan, List<?> rows) throws JRException {
        JasperReport report = getCompiledReport(templateResourcePath);

        User user = UserSession.getCurrentUser();
        String pencetak = user != null ? user.getNamaLengkap() + " (" + user.getPeran() + ")" : "Administrator";

        Map<String, Object> params = new HashMap<>();
        params.put("P_JUDUL_LAPORAN", judulLaporan);
        params.put("P_PERIODE", periode);
        params.put("P_FILTER_INFO", filterInfo);
        params.put("P_RINGKASAN", ringkasan);
        params.put("P_TANGGAL_CETAK", DatePickerUtil.formatTanggal(LocalDate.now()));
        params.put("P_PENCETAK", pencetak);

        JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(rows);
        return JasperFillManager.fillReport(report, params, ds);
    }

    /**
     * Membuka pratinjau laporan pada jendela JasperViewer (exitOnClose=false agar jendela utama tetap terbuka).
     */
    public static void showPreview(JasperPrint print, String windowTitle) {
        JasperViewer viewer = new JasperViewer(print, false);
        viewer.setTitle(windowTitle);
        viewer.setVisible(true);
    }

    /**
     * Mengekspor JasperPrint ke berkas PDF pada lokasi yang dipilih pengguna.
     */
    public static void exportToPdf(JasperPrint print, String outputPath) throws JRException {
        JasperExportManager.exportReportToPdfFile(print, outputPath);
    }

    private static JasperReport getCompiledReport(String resourcePath) throws JRException {
        JasperReport cached = COMPILED_CACHE.get(resourcePath);
        if (cached != null) {
            return cached;
        }
        try (InputStream is = LaporanReportUtil.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new JRException("Templat laporan tidak ditemukan: " + resourcePath);
            }
            JasperReport compiled = JasperCompileManager.compileReport(is);
            COMPILED_CACHE.put(resourcePath, compiled);
            return compiled;
        } catch (JRException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new JRException("Gagal membaca templat laporan: " + resourcePath, ex);
        }
    }
}
