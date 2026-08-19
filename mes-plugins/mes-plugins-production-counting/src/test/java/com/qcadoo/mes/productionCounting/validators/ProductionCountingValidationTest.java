package com.qcadoo.mes.productionCounting.validators;

import com.qcadoo.localization.api.utils.DateUtils;
import com.qcadoo.mes.productionCounting.constants.TypeOfProductionRecording;
import com.qcadoo.mes.productionCounting.xls.dto.OrderBalance;
import org.apache.commons.lang3.StringUtils;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Non-functional validation tests: null handling, boundary values, negative quantities, oversized strings and
 * date parsing.
 */
public class ProductionCountingValidationTest {

    @Test
    public void shouldParseValidTypesOfProductionRecording() {
        // when & then
        assertEquals(TypeOfProductionRecording.BASIC, TypeOfProductionRecording.parseString("01basic"));
        assertEquals(TypeOfProductionRecording.CUMULATED, TypeOfProductionRecording.parseString("02cumulated"));
        assertEquals(TypeOfProductionRecording.FOR_EACH, TypeOfProductionRecording.parseString("03forEach"));
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectUnknownTypeOfProductionRecording() {
        // when
        TypeOfProductionRecording.parseString("99unknown");
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectOversizedTypeOfProductionRecordingString() {
        // when
        TypeOfProductionRecording.parseString(StringUtils.repeat("x", 10000));
    }

    @Test
    public void shouldOrderBalanceAcceptNullValues() {
        // given
        OrderBalance orderBalance = new OrderBalance();

        // when
        orderBalance.setOrderNumber(null);
        orderBalance.setPlannedQuantity(null);
        orderBalance.setOrderId(null);

        // then
        assertNull(orderBalance.getOrderNumber());
        assertNull(orderBalance.getPlannedQuantity());
        assertNull(orderBalance.getOrderId());
    }

    @Test
    public void shouldOrderBalanceKeepOversizedStrings() {
        // given
        OrderBalance orderBalance = new OrderBalance();
        String oversizedNumber = StringUtils.repeat("N", 100000);

        // when
        orderBalance.setOrderNumber(oversizedNumber);

        // then
        assertEquals(100000, orderBalance.getOrderNumber().length());
    }

    @Test
    public void shouldOrderBalanceKeepNegativeQuantities() {
        // given
        OrderBalance orderBalance = new OrderBalance();
        BigDecimal negativeQuantity = new BigDecimal("-0.000001");

        // when
        orderBalance.setProducedQuantity(negativeQuantity);

        // then
        assertEquals(negativeQuantity, orderBalance.getProducedQuantity());
    }

    @Test
    public void shouldFormatDatesIndependentlyOfDefaultLocale() {
        // given
        Calendar calendar = Calendar.getInstance(TimeZone.getDefault());
        calendar.set(2024, Calendar.JANUARY, 31, 12, 30, 45);
        calendar.set(Calendar.MILLISECOND, 0);
        Date date = calendar.getTime();

        // when
        String dateString = DateUtils.toDateString(date);
        String dateTimeString = DateUtils.toDateTimeString(date);

        // then
        assertEquals("2024-01-31", dateString);
        assertEquals("2024-01-31 12:30:45", dateTimeString);
    }

    @Test
    public void shouldParseIsoDateStrings() throws Exception {
        // when
        Date parsedDate = DateUtils.parseAndComplete("2024-01-31", false);

        // then
        assertEquals("2024-01-31", DateUtils.toDateString(parsedDate));
    }

    @Test
    public void shouldParseDateReturnNullForNull() {
        // when & then
        assertNull(DateUtils.parseDate(null));
    }
}
