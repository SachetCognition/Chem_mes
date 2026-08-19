package com.qcadoo.mes.basic.imports.parsers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import com.qcadoo.mes.basic.imports.helpers.CellErrorsAccessor;

/**
 * Locale-dependent number parsing tests: Polish comma decimals, English dot decimals, negatives and malformed input.
 */
public class BigDecimalCellParserValidationTest {

    private BigDecimalCellParser bigDecimalCellParser;

    private CellErrorsAccessor errorsAccessor;

    private AtomicReference<Object> parsedValue;

    private Consumer<Object> valueConsumer;

    @Before
    public void init() {
        bigDecimalCellParser = new BigDecimalCellParser();

        errorsAccessor = mock(CellErrorsAccessor.class);
        parsedValue = new AtomicReference<>();
        valueConsumer = parsedValue::set;
    }

    @After
    public void cleanUp() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    public void shouldParseCommaDecimalForPolishLocale() {
        LocaleContextHolder.setLocale(new Locale("pl"));

        bigDecimalCellParser.parse("123,45", null, errorsAccessor, valueConsumer);

        assertEquals(0, new BigDecimal("123.45").compareTo((BigDecimal) parsedValue.get()));
        verifyZeroInteractions(errorsAccessor);
    }

    @Test
    public void shouldParseDotDecimalForEnglishLocale() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        bigDecimalCellParser.parse("123.45", null, errorsAccessor, valueConsumer);

        assertEquals(0, new BigDecimal("123.45").compareTo((BigDecimal) parsedValue.get()));
        verifyZeroInteractions(errorsAccessor);
    }

    @Test
    public void shouldParseNegativeNumber() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        bigDecimalCellParser.parse("-42", null, errorsAccessor, valueConsumer);

        assertEquals(0, new BigDecimal("-42").compareTo((BigDecimal) parsedValue.get()));
    }

    @Test
    public void shouldRejectDotDecimalForPolishLocale() {
        LocaleContextHolder.setLocale(new Locale("pl"));

        bigDecimalCellParser.parse("123.45", null, errorsAccessor, valueConsumer);

        assertNull(parsedValue.get());
        verify(errorsAccessor).addError("qcadooView.validate.field.error.invalidNumericFormat");
    }

    @Test
    public void shouldRejectNonNumericInput() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        bigDecimalCellParser.parse("12a", null, errorsAccessor, valueConsumer);

        assertNull(parsedValue.get());
        verify(errorsAccessor).addError("qcadooView.validate.field.error.invalidNumericFormat");
    }

    @Test(expected = IllegalStateException.class)
    public void shouldThrowExceptionForUnsupportedLocale() {
        LocaleContextHolder.setLocale(Locale.GERMAN);

        bigDecimalCellParser.parse("123", null, errorsAccessor, valueConsumer);
    }

}
