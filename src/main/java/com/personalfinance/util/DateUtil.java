package com.personalfinance.util;

import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;

/** Formatação e leitura de datas no padrão brasileiro e nomes de meses em português. */
public final class DateUtil {

    /**
     * Formato dd/MM/aaaa em modo estrito: datas inexistentes, como 31/02, são rejeitadas
     * em vez de "corrigidas" para outro dia. O padrão usa {@code uuuu} (ano), que é o exigido
     * pelo modo estrito; {@code yyyy} (ano da era) não funcionaria aqui.
     */
    public static final DateTimeFormatter BRAZILIAN_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private DateUtil() {
    }

    public static String format(LocalDate date) {
        return date == null ? "" : BRAZILIAN_FORMAT.format(date);
    }

    /** @return a data lida, ou {@code null} se o texto estiver vazio ou não for uma data válida */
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

    /** Nome abreviado do mês para eixos de gráfico, ex.: "Jan" (o Java retorna "jan."). */
    public static String shortMonth(YearMonth month) {
        String name = month.getMonth().getDisplayName(TextStyle.SHORT, CurrencyUtil.BRAZIL).replace(".", "");
        return capitalize(name);
    }

    /** Mês por extenso com ano, ex.: "Dezembro de 2026". */
    public static String fullMonth(YearMonth month) {
        String name = month.getMonth().getDisplayName(TextStyle.FULL, CurrencyUtil.BRAZIL);
        return capitalize(name) + " de " + month.getYear();
    }

    /**
     * Conversor para os DatePicker, que por padrão seguiriam o formato do sistema operacional.
     * Garante dd/mm/aaaa ao exibir e ao ler o que o usuário digitou no campo.
     */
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
