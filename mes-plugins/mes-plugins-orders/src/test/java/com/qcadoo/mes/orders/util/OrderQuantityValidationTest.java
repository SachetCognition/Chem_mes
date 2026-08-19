package com.qcadoo.mes.orders.util;

import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.model.api.search.CustomRestriction;
import com.qcadoo.model.api.units.PossibleUnitConversions;
import com.qcadoo.model.api.units.UnitConversionService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;

/**
 * Non-functional boundary tests: null, negative and zero quantities passed to unit conversion.
 */
public class OrderQuantityValidationTest {

    private AdditionalUnitService additionalUnitService;

    @Mock
    private UnitConversionService unitConversionService;

    @Mock
    private NumberService numberService;

    @Mock
    private PossibleUnitConversions possibleUnitConversions;

    @Mock
    private Entity order, product;

    @Before
    public void init() {
        additionalUnitService = new AdditionalUnitService();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(additionalUnitService, "unitConversionService", unitConversionService);
        ReflectionTestUtils.setField(additionalUnitService, "numberService", numberService);

        stubBelongsToField(order, OrderFields.PRODUCT, product);

        given(unitConversionService.getPossibleConversions(eq("szt"), any(CustomRestriction.class)))
                .willReturn(possibleUnitConversions);
    }

    @Test
    public void shouldReturnZeroForNullQuantity() {
        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", null, "szt");

        // then
        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    public void shouldConvertNegativeQuantity() {
        // given
        BigDecimal negativeQuantity = new BigDecimal("-10");

        given(possibleUnitConversions.isDefinedFor("kg")).willReturn(true);
        given(possibleUnitConversions.convertTo(negativeQuantity, "kg")).willReturn(new BigDecimal("-5"));

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", negativeQuantity, "szt");

        // then
        assertEquals(new BigDecimal("-5"), result);
    }

    @Test
    public void shouldReturnNegativeQuantityUnchangedWhenUnitsAreEqual() {
        // given
        BigDecimal negativeQuantity = new BigDecimal("-0.001");

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "szt", negativeQuantity, "szt");

        // then
        assertEquals(negativeQuantity, result);
    }

    @Test
    public void shouldConvertZeroQuantity() {
        // given
        given(possibleUnitConversions.isDefinedFor("kg")).willReturn(true);
        given(possibleUnitConversions.convertTo(BigDecimal.ZERO, "kg")).willReturn(BigDecimal.ZERO);

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", BigDecimal.ZERO, "szt");

        // then
        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    public void shouldConvertVeryLargeQuantity() {
        // given
        BigDecimal largeQuantity = new BigDecimal("999999999999999999.999999");

        given(possibleUnitConversions.isDefinedFor("kg")).willReturn(true);
        given(possibleUnitConversions.convertTo(largeQuantity, "kg")).willReturn(largeQuantity);

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", largeQuantity, "szt");

        // then
        assertEquals(largeQuantity, result);
    }
}
