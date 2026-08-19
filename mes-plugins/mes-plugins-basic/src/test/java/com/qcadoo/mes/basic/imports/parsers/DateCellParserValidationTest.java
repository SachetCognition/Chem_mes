package com.qcadoo.mes.basic.imports.parsers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;

import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;

import com.qcadoo.mes.basic.imports.helpers.CellErrorsAccessor;

/**
 * Date format parsing tests: ISO, dotted and slash date formats plus malformed input.
 */
public class DateCellParserValidationTest {

    private DateCellParser dateCellParser;

    private CellErrorsAccessor errorsAccessor;

    private AtomicReference<Object> parsedValue;

    private Consumer<Object> valueConsumer;

    @Before
    public void init() {
        dateCellParser = new DateCellParser();

        errorsAccessor = mock(CellErrorsAccessor.class);
        parsedValue = new AtomicReference<>();
        valueConsumer = parsedValue::set;
    }

    @Test
    public void shouldParseIsoDate() {
        dateCellParser.parse("2024-05-10", null, errorsAccessor, valueConsumer);

        assertEquals(new DateTime(2024, 5, 10, 0, 0).toDate(), parsedValue.get());
        verifyZeroInteractions(errorsAccessor);
    }

    @Test
    public void shouldParseDottedDate() {
        dateCellParser.parse("10.05.2024", null, errorsAccessor, valueConsumer);

        assertEquals(new DateTime(2024, 5, 10, 0, 0).toDate(), parsedValue.get());
        verifyZeroInteractions(errorsAccessor);
    }

    @Test
    public void shouldParseSlashDate() {
        dateCellParser.parse("05/10/24", null, errorsAccessor, valueConsumer);

        assertEquals(new DateTime(2024, 5, 10, 0, 0).toDate(), parsedValue.get());
        verifyZeroInteractions(errorsAccessor);
    }

    @Test
    public void shouldRejectUnsupportedFormat() {
        dateCellParser.parse("2024/05/10", null, errorsAccessor, valueConsumer);

        assertNull(parsedValue.get());
        verify(errorsAccessor).addError("qcadooView.validate.field.error.invalidDateFormat");
    }

    @Test
    public void shouldRejectGarbageInput() {
        dateCellParser.parse("not a date", null, errorsAccessor, valueConsumer);

        assertNull(parsedValue.get());
        verify(errorsAccessor).addError("qcadooView.validate.field.error.invalidDateFormat");
    }

    @Test
    public void shouldRejectImpossibleDottedDate() {
        dateCellParser.parse("45.05.2024", null, errorsAccessor, valueConsumer);

        assertNull(parsedValue.get());
        verify(errorsAccessor).addError("qcadooView.validate.field.error.custom");
    }

    @Test
    public void shouldParseDate(){
        Date expected = new DateTime(2024, 12, 31, 0, 0).toDate();

        dateCellParser.parse("2024-12-31", null, errorsAccessor, valueConsumer);

        assertEquals(expected, parsedValue.get());
    }

}
