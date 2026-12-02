package com.personalfinance.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Conversões de dinheiro entre texto em reais, {@link BigDecimal} e centavos.
 *
 * <p>Os valores trafegam como {@code BigDecimal} na aplicação (sem erros de ponto flutuante)
 * e são gravados no banco como centavos inteiros.</p>
 */
public final class CurrencyUtil {

    /** Locale pt-BR, usado também para nomes de meses e formatação de números. */
    public static final Locale BRAZIL = Locale.of("pt", "BR");

    /** Número só com pontos de milhar, ex.: "1.234" ou "1.234.567" (sem vírgula decimal). */
    private static final Pattern THOUSANDS_WITH_DOTS = Pattern.compile("\\d{1,3}(\\.\\d{3})+");
    /** Formato final aceito depois da normalização: dígitos com parte decimal opcional após ".". */
    private static final Pattern VALID_NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private CurrencyUtil() {
    }

    /**
     * Formata em reais, ex.: "R$ 1.234,56" ou "- R$ 10,00".
     *
     * <p>O formatador do Java separa "R$" do número com um espaço não separável; ele é trocado
     * por um espaço comum para o texto ficar consistente na interface. O sinal negativo é
     * montado manualmente para seguir sempre o padrão "- R$".</p>
     */
    public static String format(BigDecimal value) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(BRAZIL);
        String formatted = formatter.format(value.abs().setScale(2, RoundingMode.HALF_UP)).replace(' ', ' ');
        return value.signum() < 0 ? "- " + formatted : formatted;
    }

    /** Como {@link #format}, mas com "+" explícito nos positivos. Zero sai sem sinal ("R$ 0,00"). */
    public static String formatSigned(BigDecimal value) {
        if (value.signum() == 0) {
            return format(value);
        }
        String formatted = format(value.abs());
        return value.signum() < 0 ? "- " + formatted : "+ " + formatted;
    }

    /** Versão curta para eixos de gráfico, ex.: "4,2 mil" ou "1,5 mi". */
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

    /** Texto para preencher o campo de valor ao editar, ex.: "1234,50" (sem "R$" e sem milhar). */
    public static String toInputText(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    /**
     * Converte o texto digitado pelo usuário em valor. Aceita "1.234,56", "1234,56",
     * "1234.56", "1.234" e o prefixo "R$".
     *
     * <p>Regra para o ponto: se houver vírgula, ela é a casa decimal e os pontos são de milhar;
     * sem vírgula, o ponto só é tratado como milhar quando separa grupos de exatamente 3 dígitos
     * ("1.234"); caso contrário é decimal ("1234.56").</p>
     *
     * @throws IllegalArgumentException com mensagem para o usuário, se o texto for vazio, negativo ou inválido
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

    /**
     * Converte para centavos, ex.: 12,34 resulta em 1234. Usa {@code UNNECESSARY} de propósito:
     * se o valor tiver frações de centavo, uma exceção é lançada em vez de arredondar em silêncio.
     */
    public static long toCents(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
    }

    /** Converte centavos do banco em valor com 2 casas decimais, ex.: 1230 resulta em 12.30. */
    public static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2);
    }
}
