package com.qcadoo.mes.orders.util;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.constants.ProductFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.model.api.units.PossibleUnitConversions;
import com.qcadoo.model.api.units.UnitConversionService;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.FieldComponent;
import com.qcadoo.view.api.components.FormComponent;
import com.qcadoo.view.constants.QcadooViewConstants;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

public class AdditionalUnitServiceTest {

    private AdditionalUnitService additionalUnitService;

    @Mock
    private UnitConversionService unitConversionService;

    @Mock
    private NumberService numberService;

    @Mock
    private PossibleUnitConversions possibleUnitConversions;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private FormComponent form;

    @Mock
    private FieldComponent fieldComponent;

    @Mock
    private Entity order, product, formEntity;

    @Before
    public void init() {
        additionalUnitService = new AdditionalUnitService();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(additionalUnitService, "unitConversionService", unitConversionService);
        ReflectionTestUtils.setField(additionalUnitService, "numberService", numberService);
    }

    @Test
    public void shouldReturnDashForNullProduct() {
        // when
        String result = additionalUnitService.getAdditionalUnit(null);

        // then
        assertEquals("-", result);
    }

    @Test
    public void shouldReturnAdditionalUnitWhenItIsSet() {
        // given
        stubStringField(product, ProductFields.ADDITIONAL_UNIT, "kg");
        stubStringField(product, ProductFields.UNIT, "szt");

        // when
        String result = additionalUnitService.getAdditionalUnit(product);

        // then
        assertEquals("kg", result);
    }

    @Test
    public void shouldFallBackToBaseUnitWhenAdditionalUnitIsNotSet() {
        // given
        stubStringField(product, ProductFields.ADDITIONAL_UNIT, null);
        stubStringField(product, ProductFields.UNIT, "szt");

        // when
        String result = additionalUnitService.getAdditionalUnit(product);

        // then
        assertEquals("szt", result);
    }

    @Test
    public void shouldReturnZeroWhenQuantityIsNull() {
        // given
        stubBelongsToField(order, OrderFields.PRODUCT, product);

        given(unitConversionService.getPossibleConversions(eq("szt"), any(com.qcadoo.model.api.search.CustomRestriction.class)))
                .willReturn(possibleUnitConversions);

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", null, "szt");

        // then
        assertEquals(BigDecimal.ZERO, result);
    }

    @Test
    public void shouldReturnSameQuantityWhenUnitsAreEqual() {
        // given
        stubBelongsToField(order, OrderFields.PRODUCT, product);

        given(unitConversionService.getPossibleConversions(eq("szt"), any(com.qcadoo.model.api.search.CustomRestriction.class)))
                .willReturn(possibleUnitConversions);

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "szt", BigDecimal.TEN, "szt");

        // then
        assertEquals(BigDecimal.TEN, result);
    }

    @Test
    public void shouldConvertQuantityWhenConversionIsDefined() {
        // given
        stubBelongsToField(order, OrderFields.PRODUCT, product);

        given(unitConversionService.getPossibleConversions(eq("szt"), any(com.qcadoo.model.api.search.CustomRestriction.class)))
                .willReturn(possibleUnitConversions);
        given(possibleUnitConversions.isDefinedFor("kg")).willReturn(true);
        given(possibleUnitConversions.convertTo(BigDecimal.TEN, "kg")).willReturn(new BigDecimal("5"));

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", BigDecimal.TEN, "szt");

        // then
        assertEquals(new BigDecimal("5"), result);
    }

    @Test
    public void shouldReturnUnchangedQuantityWhenConversionIsNotDefined() {
        // given
        stubBelongsToField(order, OrderFields.PRODUCT, product);

        given(unitConversionService.getPossibleConversions(eq("szt"), any(com.qcadoo.model.api.search.CustomRestriction.class)))
                .willReturn(possibleUnitConversions);
        given(possibleUnitConversions.isDefinedFor("kg")).willReturn(false);

        // when
        BigDecimal result = additionalUnitService.getQuantityAfterConversion(order, "kg", BigDecimal.TEN, "szt");

        // then
        assertEquals(BigDecimal.TEN, result);
    }

    @Test
    public void shouldValidDecimalFieldReturnTrueWhenFieldParses() {
        // given
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(form.getEntity()).willReturn(formEntity);
        given(formEntity.getDecimalField(OrderFields.PLANNED_QUANTITY)).willReturn(BigDecimal.ONE);

        // when
        boolean result = additionalUnitService.isValidDecimalField(view, Lists.newArrayList(OrderFields.PLANNED_QUANTITY));

        // then
        assertTrue(result);
    }

    @Test
    public void shouldValidDecimalFieldReturnFalseAndAddMessageWhenFieldDoesNotParse() {
        // given
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(view.getComponentByReference(OrderFields.PLANNED_QUANTITY)).willReturn(fieldComponent);
        given(form.getEntity()).willReturn(formEntity);
        doThrow(new IllegalArgumentException("invalid number")).when(formEntity)
                .getDecimalField(OrderFields.PLANNED_QUANTITY);

        // when
        boolean result = additionalUnitService.isValidDecimalField(view, Lists.newArrayList(OrderFields.PLANNED_QUANTITY));

        // then
        assertFalse(result);
        verify(fieldComponent).addMessage("qcadooView.validate.field.error.invalidNumericFormat",
                ComponentState.MessageType.FAILURE);
    }

    @Test
    public void shouldValidDecimalFieldWithoutMsgReturnFalseWhenFieldDoesNotParse() {
        // given
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(form.getEntity()).willReturn(formEntity);
        doThrow(new IllegalArgumentException("invalid number")).when(formEntity)
                .getDecimalField(OrderFields.PLANNED_QUANTITY);

        // when
        boolean result = additionalUnitService.isValidDecimalFieldWithoutMsg(view,
                Lists.newArrayList(OrderFields.PLANNED_QUANTITY));

        // then
        assertFalse(result);
        verify(view, org.mockito.Mockito.never()).getComponentByReference(OrderFields.PLANNED_QUANTITY);
    }

    @Test
    public void shouldValidDecimalFieldWithoutMsgReturnTrueWhenFieldParses() {
        // given
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(form.getEntity()).willReturn(formEntity);
        given(formEntity.getDecimalField(OrderFields.PLANNED_QUANTITY)).willReturn(BigDecimal.ONE);

        // when
        boolean result = additionalUnitService.isValidDecimalFieldWithoutMsg(view,
                Lists.newArrayList(OrderFields.PLANNED_QUANTITY));

        // then
        assertTrue(result);
    }

    @Test
    public void shouldSetAdditionalUnitFieldOnView() {
        // given
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(form.getEntity()).willReturn(order);
        stubBelongsToField(order, "product", product);
        stubStringField(product, ProductFields.ADDITIONAL_UNIT, "kg");
        given(view.getComponentByReference(OrderFields.UNIT_FOR_ADDITIONAL_UNIT)).willReturn(fieldComponent);

        // when
        additionalUnitService.setAdditionalUnitField(view);

        // then
        verify(fieldComponent).setFieldValue("kg");
        verify(fieldComponent).requestComponentUpdateState();
    }
}
