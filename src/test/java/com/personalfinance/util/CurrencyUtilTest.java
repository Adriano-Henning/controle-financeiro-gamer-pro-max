package com.personalfinance.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Testes de leitura e formatação de valores em reais. */
class CurrencyUtilTest {

    /** Cada linha: texto digitado | valor esperado. "1.234" sem vírgula é milhar, não decimal. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1234,56    | 1234.56",
            "1.234,56   | 1234.56",
            "R$ 1.234,56| 1234.56",
            "1234.56    | 1234.56",
            "1.234      | 1234",
            "1.234.567  | 1234567",
            "50         | 50",
            "0,5        | 0.5"
    })
    void parsesBrazilianAndPlainFormats(String input, String expected) {
        assertEquals(0, new BigDecimal(expected).compareTo(CurrencyUtil.parse(input)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc", "-10", "10,5,3", "1,2.3x"})
    void rejectsInvalidValues(String input) {
        assertThrows(IllegalArgumentException.class, () -> CurrencyUtil.parse(input));
    }

    @Test
    void formatsAsBrazilianReal() {
        assertEquals("R$ 1.234,56", CurrencyUtil.format(new BigDecimal("1234.56")));
        assertEquals("R$ 0,00", CurrencyUtil.format(BigDecimal.ZERO));
        assertEquals("- R$ 2.603,65", CurrencyUtil.format(new BigDecimal("-2603.65")));
        assertEquals("+ R$ 5,00", CurrencyUtil.formatSigned(new BigDecimal("5")));
        assertEquals("- R$ 10,50", CurrencyUtil.formatSigned(new BigDecimal("-10.5")));
        assertEquals("R$ 0,00", CurrencyUtil.formatSigned(BigDecimal.ZERO));
    }

    @Test
    void convertsToAndFromCents() {
        assertEquals(123456L, CurrencyUtil.toCents(new BigDecimal("1234.56")));
        assertEquals(new BigDecimal("12.30"), CurrencyUtil.fromCents(1230));
    }
}
