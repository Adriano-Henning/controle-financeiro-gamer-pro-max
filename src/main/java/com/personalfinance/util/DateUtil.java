package com.personalfinance.util;

import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;

/** Datas no formato brasileiro e nomes de meses em português. */
public final class DateUtil {

    /** dd/MM/aaaa em modo estrito: rejeita datas inexistentes como 31/02. */
    public static final DateTimeFormatter BRAZILIAN_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateUtil() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : BRAZILIAN_FORMAT.format(date);
    }

    /** Retorna {@code null} para texto vazio ou data inválida. */
    public static LocalDate parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), BRAZILIAN_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String shortMonth(YearMonth month) {
        String name = month.getMonth().getDisplayName(TextStyle.SHORT, CurrencyUtil.BRAZIL).replace(".", "");
        return capitalize(name);
    }

    public static String fullMonth(YearMonth month) {
        String name = month.getMonth().getDisplayName(TextStyle.FULL, CurrencyUtil.BRAZIL);
        return capitalize(name) + " de " + month.getYear();
    }

    /** Faz os DatePicker usarem dd/mm/aaaa, independente do sistema. */
    public static StringConverter<LocalDate> datePickerConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                return parse(text);
            }
        };
    }

    private static String capitalize(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
