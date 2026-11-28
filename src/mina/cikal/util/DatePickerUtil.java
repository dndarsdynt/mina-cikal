package mina.cikal.util;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import java.awt.Font;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.GroupLayout;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Utilitas integrasi komponen pemilih tanggal LGoodDatePicker ke dalam form NetBeans GroupLayout
 * serta pemformatan tanggal standar aplikasi (dd-MM-yyyy).
 */
public final class DatePickerUtil {

    public static final DateTimeFormatter FORMAT_ID = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final Locale LOCALE_ID = Locale.of("id", "ID");

    private DatePickerUtil() {
    }

    /**
     * Membuat instance DatePicker terkonfigurasi dalam format dd-MM-yyyy dan font Segoe UI 11pt.
     */
    public static DatePicker createDatePicker(boolean allowEmpty) {
        DatePickerSettings settings = new DatePickerSettings(LOCALE_ID);
        settings.setFormatForDatesCommonEra("dd-MM-yyyy");
        settings.setFormatForDatesBeforeCommonEra("dd-MM-uuuu");
        settings.setAllowEmptyDates(allowEmpty);
        settings.setFontValidDate(new Font("Segoe UI", Font.PLAIN, 11));

        DatePicker dp = new DatePicker(settings);
        dp.getComponentDateTextField().setFont(new Font("Segoe UI", Font.PLAIN, 11));
        dp.getComponentToggleCalendarButton().setToolTipText("Pilih tanggal");
        return dp;
    }

    /**
     * Mengganti JTextField placeholder di dalam panel ber-GroupLayout menjadi komponen DatePicker
     * pada runtime, tanpa mengganggu kompatibilitas tab Design NetBeans Matisse pada berkas .form.
     */
    public static DatePicker replaceTextField(JPanel container, JTextField placeholder, boolean allowEmpty) {
        DatePicker dp = createDatePicker(allowEmpty);
        dp.setPreferredSize(placeholder.getPreferredSize());
        dp.setMinimumSize(placeholder.getMinimumSize());
        if (container.getLayout() instanceof GroupLayout gl) {
            gl.replace(placeholder, dp);
            container.revalidate();
            container.repaint();
        }
        return dp;
    }

    /**
     * Memvalidasi dan mengambil LocalDate dari DatePicker (membedakan teks kosong vs teks salah format).
     */
    public static LocalDate readValidatedDate(DatePicker dp, String namaField, boolean wajibDiisi) {
        String raw = dp.getComponentDateTextField().getText().trim();
        LocalDate val = dp.getDate();
        if (val == null) {
            if (!raw.isEmpty()) {
                JOptionPane.showMessageDialog(
                        dp,
                        "Format " + namaField + " tidak valid. Gunakan format dd-MM-yyyy atau pilih dari kalender.",
                        "Validasi Tanggal",
                        JOptionPane.WARNING_MESSAGE
                );
                dp.getComponentDateTextField().requestFocus();
                return null;
            }
            if (wajibDiisi) {
                JOptionPane.showMessageDialog(
                        dp,
                        namaField + " wajib diisi.",
                        "Validasi Tanggal",
                        JOptionPane.WARNING_MESSAGE
                );
                dp.getComponentDateTextField().requestFocus();
                return null;
            }
        }
        return val;
    }

    public static boolean hasInvalidRawText(DatePicker dp) {
        String raw = dp.getComponentDateTextField().getText().trim();
        return !raw.isEmpty() && dp.getDate() == null;
    }

    public static String formatTanggal(Date sqlDate) {
        if (sqlDate == null) {
            return "-";
        }
        return sqlDate.toLocalDate().format(FORMAT_ID);
    }

    public static String formatTanggal(LocalDate date) {
        if (date == null) {
            return "-";
        }
        return date.format(FORMAT_ID);
    }

    public static Date toSqlDate(LocalDate date) {
        return date != null ? Date.valueOf(date) : null;
    }
}
