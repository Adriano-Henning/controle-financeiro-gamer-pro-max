package com.personalfinance.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/** Conversões de dinheiro entre texto em reais, BigDecimal e centavos. */
public final class CurrencyUtil {

    public static final Locale BRAZIL = Locale.of("pt", "BR");

    private static final Pattern THOUSANDS_WITH_DOTS = Pattern.compile("\\d{1,3}(\\.\\d{3})+");
    private static final Pattern VALID_NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private CurrencyUtil() {
    }

    /** Formata como "R$ 1.234,56" ou "- R$ 10,00". */
    public static String format(BigDecimal value) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(BRAZIL);
        String formatted = formatter.format(value.abs().setScale(2, RoundingMode.HALF_UP)).replace(' ', ' ');
        return value.signum() < 0 ? "- " + formatted : formatted;
    }

    /** Como {@link #format}, com "+" nos positivos; zero sai sem sinal. */
    public static String formatSigned(BigDecimal value) {
        if (value.signum() == 0) {
            return format(value);
        }
        String formatted = format(value.abs());
        return value.signum() < 0 ? "- " + formatted : "+ " + formatted;
    }

    /** Formato curto para eixos de gráfico, ex.: "4,2 mil". */
    public static String formatCompact(double value) {
        double abs = Math.abs(value);
        String sign = value < 0 ? "-" : "";
        if (abs >= 1_000_000) {
            return sign + String.format(BRAZIL, "%.1f mi", abs / 1_000_000);
        }
        if (abs >= 1_000) {
            return sign + String.format(BRAZIL, "%.1f mil", abs / 1_000);
        }
        return sign + String.format(BRAZIL, "%.0f", abs);
    }

    public static String toInputText(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /**
     * Lê valores como "1.234,56", "1234.56" ou "R$ 50". Sem vírgula, o ponto só é
     * milhar quando separa grupos de 3 dígitos ("1.234").
     */
    public static BigDecimal parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Informe o valor.");
        }
        String normalized = text.replace("R$", "").replace(" ", "").replace(" ", "").trim();
        if (normalized.startsWith("-")) {
            throw new IllegalArgumentException("O valor não pode ser negativo.");
        }
        if (normalized.contains(",")) {
            normalized = normalized.replace(".", "").replace(',', '.');
        } else if (THOUSANDS_WITH_DOTS.matcher(normalized).matches()) {
            normalized = normalized.replace(".", "");
        }
        if (!VALID_NUMBER.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Valor inválido. Use o formato 1.234,56.");
        }
        return new BigDecimal(normalized);
    }

    /** Lança exceção em vez de arredondar frações de centavo. */
    public static long toCents(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
    }

    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
