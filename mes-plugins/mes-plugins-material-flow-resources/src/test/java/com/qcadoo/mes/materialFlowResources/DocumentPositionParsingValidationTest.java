package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Locale;

import org.junit.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Non-functional validation tests covering number / date parsing and locale handling for JSON payloads bound to
 * {@link DocumentPositionDTO} through the custom deserializers.
 */
public class DocumentPositionParsingValidationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static String messagesOfCauseChain(final Throwable throwable) {
        StringBuilder messages = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            messages.append(current.getMessage()).append("; ");
            current = current.getCause();
        }
        return messages.toString();
    }

    @Test
    public void shouldParseValidNumericStrings() throws Exception {
        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"quantity\": \"12.34\", \"price\": \"0.01\"}",
                DocumentPositionDTO.class);

        // then
        assertEquals(new BigDecimal("12.34"), position.getQuantity());
        assertEquals(new BigDecimal("0.01"), position.getPrice());
    }

    @Test
    public void shouldParseNegativeAndZeroQuantities() throws Exception {
        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"quantity\": \"-5\", \"conversion\": \"0\"}",
                DocumentPositionDTO.class);

        // then
        assertEquals(new BigDecimal("-5"), position.getQuantity());
        assertEquals(BigDecimal.ZERO.compareTo(position.getConversion()), 0);
    }

    @Test
    public void shouldRejectNonNumericQuantity() {
        try {
            objectMapper.readValue("{\"quantity\": \"not a number\"}", DocumentPositionDTO.class);
            fail("expected invalid numeric format error");
        } catch (Exception e) {
            assertTrue(messagesOfCauseChain(e).contains("documentGrid.validate.field.error.invalidNumericFormat"));
        }
    }

    @Test
    public void shouldRejectNumberWithLocaleSpecificGroupingSeparator() {
        try {
            objectMapper.readValue("{\"quantity\": \"1 234,56\"}", DocumentPositionDTO.class);
            fail("expected invalid numeric format error");
        } catch (Exception e) {
            assertTrue(messagesOfCauseChain(e).contains("documentGrid.validate.field.error.invalidNumericFormat"));
        }
    }

    @Test
    public void shouldParseIsoDate() throws Exception {
        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"expirationDate\": \"2025-06-30\"}",
                DocumentPositionDTO.class);

        // then
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        assertEquals("2025-06-30", format.format(position.getExpirationDate()));
    }

    @Test
    public void shouldReturnNullDateForEmptyString() throws Exception {
        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"expirationDate\": \"\"}", DocumentPositionDTO.class);

        // then
        assertNull(position.getExpirationDate());
    }

    @Test
    public void shouldRejectNonExistingCalendarDate() {
        try {
            objectMapper.readValue("{\"expirationDate\": \"2025-02-30\"}", DocumentPositionDTO.class);
            fail("expected invalid date format error");
        } catch (Exception e) {
            assertTrue(messagesOfCauseChain(e).contains("documentGrid.validate.field.error.invalidDateFormat"));
        }
    }

    @Test
    public void shouldRejectDateInLocaleSpecificFormat() {
        try {
            objectMapper.readValue("{\"productionDate\": \"30.06.2025\"}", DocumentPositionDTO.class);
            fail("expected invalid date format error");
        } catch (Exception e) {
            assertTrue(messagesOfCauseChain(e).contains("documentGrid.validate.field.error.invalidDateFormat"));
        }
    }

    @Test
    public void shouldParseBooleanFlagsFromNumericStrings() throws Exception {
        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"waste\": \"1\", \"lastResource\": \"0\"}",
                DocumentPositionDTO.class);

        // then
        assertEquals(Boolean.TRUE, position.isWaste());
        assertEquals(Boolean.FALSE, position.getLastResource());
    }

    @Test
    public void shouldRejectUnsupportedBooleanLiterals() {
        try {
            objectMapper.readValue("{\"waste\": \"yes\"}", DocumentPositionDTO.class);
            fail("expected invalid format error");
        } catch (Exception e) {
            assertTrue(messagesOfCauseChain(e).contains("documentGrid.validate.field.error.invalidNumericFormat"));
        }
    }

    @Test
    public void shouldIgnoreOversizedStringsGracefully() throws Exception {
        // given
        StringBuilder oversized = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            oversized.append('x');
        }

        // when
        DocumentPositionDTO position = objectMapper.readValue("{\"product\": \"" + oversized + "\"}",
                DocumentPositionDTO.class);

        // then
        assertEquals(10000, position.getProduct().length());
    }

}
