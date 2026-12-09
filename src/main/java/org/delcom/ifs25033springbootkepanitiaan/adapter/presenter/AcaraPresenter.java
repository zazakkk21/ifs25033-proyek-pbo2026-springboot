package org.delcom.ifs25033springbootkepanitiaan.adapter.presenter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Memformat nilai acara untuk ditampilkan pada halaman.
 */
public class AcaraPresenter {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("id-ID"));

    /** Memformat tanggal acara dalam bahasa Indonesia. */
    public String formatTanggal(LocalDate tanggal) {
        return tanggal.format(DATE_FORMAT);
    }
}
