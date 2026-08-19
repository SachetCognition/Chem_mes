package com.qcadoo.mes.productionCounting.validators;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.orders.states.constants.OrderStateStringValues;
import com.qcadoo.mes.productionCounting.ProductionCountingService;
import com.qcadoo.mes.productionCounting.ProductionTrackingService;
import com.qcadoo.mes.productionCounting.constants.OrderFieldsPC;
import com.qcadoo.mes.productionCounting.constants.ProductionTrackingFields;
import com.qcadoo.mes.productionCounting.constants.TypeOfProductionRecording;
import com.qcadoo.mes.productionCounting.states.constants.ProductionTrackingStateStringValues;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Date;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.util.ReflectionTestUtils.setField;

public class ProductionTrackingValidatorsTest {

    private ProductionTrackingValidators productionTrackingValidators;

    @Mock
    private ProductionCountingService productionCountingService;

    @Mock
    private ProductionTrackingService productionTrackingService;

    @Mock
    private ParameterService parameterService;

    @Mock
    private DataDefinition productionTrackingDD;

    @Mock
    private FieldDefinition orderFieldDefinition;

    @Mock
    private FieldDefinition tocFieldDefinition;

    @Mock
    private FieldDefinition timeRangeToFieldDefinition;

    private Entity productionTracking;

    private Entity order;

    private Entity correction;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        productionTrackingValidators = new ProductionTrackingValidators();

        setField(productionTrackingValidators, "productionCountingService", productionCountingService);
        setField(productionTrackingValidators, "productionTrackingService", productionTrackingService);
        setField(productionTrackingValidators, "parameterService", parameterService);

        given(productionTrackingDD.getField(ProductionTrackingFields.ORDER)).willReturn(orderFieldDefinition);
        given(productionTrackingDD.getField(ProductionTrackingFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(tocFieldDefinition);
        given(productionTrackingDD.getField(ProductionTrackingFields.TIME_RANGE_TO))
                .willReturn(timeRangeToFieldDefinition);

        order = mockEntity(1L);
        stubStringField(order, OrderFields.STATE, OrderStateStringValues.IN_PROGRESS);
        stubStringField(order, OrderFieldsPC.TYPE_OF_PRODUCTION_RECORDING,
                TypeOfProductionRecording.CUMULATED.getStringValue());

        correction = mockEntity(2L);

        productionTracking = mockEntity(3L, productionTrackingDD);
        stubBelongsToField(productionTracking, ProductionTrackingFields.ORDER, order);
        stubStringField(productionTracking, ProductionTrackingFields.STATE,
                ProductionTrackingStateStringValues.DRAFT);
        stubBooleanField(productionTracking, ProductionTrackingFields.LAST_TRACKING, false);
        stubBelongsToField(productionTracking, ProductionTrackingFields.CORRECTION, correction);

        given(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic(anyString())).willReturn(false);
        given(productionCountingService.isTypeOfProductionRecordingBasic(anyString())).willReturn(false);
        given(productionTrackingService.findExpirationDate(any(Entity.class), any(Entity.class), any(Entity.class),
                any(Entity.class))).willReturn(null);
    }

    @Test
    public void shouldPassForValidProductionTracking() {
        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertTrue(isValid);
        verify(productionTracking, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldFailWhenTypeOfProductionRecordingIsEmptyOrBasic() {
        // given
        given(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic(anyString())).willReturn(true);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertFalse(isValid);
        verify(productionTracking).addError(orderFieldDefinition,
                "productionCounting.validate.global.error.productionTracking.orderError");
    }

    @Test
    public void shouldFailWhenTypeOfProductionRecordingIsBasic() {
        // given
        given(productionCountingService.isTypeOfProductionRecordingBasic(anyString())).willReturn(true);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertFalse(isValid);
        verify(productionTracking).addError(orderFieldDefinition,
                "productionCounting.productionTracking.report.error.orderWithBasicProductionCounting");
    }

    @Test
    public void shouldFailWhenOrderIsNotStarted() {
        // given
        stubStringField(order, OrderFields.STATE, OrderStateStringValues.PENDING);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertFalse(isValid);
        verify(productionTracking).addError(orderFieldDefinition,
                "productionCounting.productionTracking.messages.error.orderIsNotStarted");
    }

    @Test
    public void shouldPassForAcceptedTrackingEvenWhenOrderIsNotStarted() {
        // given
        stubStringField(order, OrderFields.STATE, OrderStateStringValues.PENDING);
        stubStringField(productionTracking, ProductionTrackingFields.STATE,
                ProductionTrackingStateStringValues.ACCEPTED);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertTrue(isValid);
    }

    @Test
    public void shouldFailWhenTimeRangeToIsBeforeTimeRangeFrom() {
        // given
        Date timeRangeFrom = new Date(2000L);
        Date timeRangeTo = new Date(1000L);
        stubDateField(productionTracking, ProductionTrackingFields.TIME_RANGE_FROM, timeRangeFrom);
        stubDateField(productionTracking, ProductionTrackingFields.TIME_RANGE_TO, timeRangeTo);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertFalse(isValid);
        verify(productionTracking).addError(timeRangeToFieldDefinition,
                "productionCounting.productionTracking.productionTrackingError.timeRangeToBeforetumeRangeFrom");
    }

    @Test
    public void shouldPassWhenTimeRangeToIsAfterTimeRangeFrom() {
        // given
        stubDateField(productionTracking, ProductionTrackingFields.TIME_RANGE_FROM, new Date(1000L));
        stubDateField(productionTracking, ProductionTrackingFields.TIME_RANGE_TO, new Date(2000L));

        // when & then
        assertTrue(productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking));
    }

    @Test
    public void shouldFailWhenOperationIsNotSetForForEachRecording() {
        // given
        stubStringField(order, OrderFieldsPC.TYPE_OF_PRODUCTION_RECORDING,
                TypeOfProductionRecording.FOR_EACH.getStringValue());
        given(productionTracking.getField(ProductionTrackingFields.TECHNOLOGY_OPERATION_COMPONENT)).willReturn(null);

        // when
        boolean isValid = productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking);

        // then
        assertFalse(isValid);
        verify(productionTracking).addError(tocFieldDefinition,
                "productionCounting.productionTracking.messages.error.operationIsNotSet");
    }

    @Test
    public void shouldPassWhenOperationIsSetForForEachRecording() {
        // given
        stubStringField(order, OrderFieldsPC.TYPE_OF_PRODUCTION_RECORDING,
                TypeOfProductionRecording.FOR_EACH.getStringValue());
        Entity technologyOperationComponent = mockEntity(4L);
        given(productionTracking.getField(ProductionTrackingFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);

        // when & then
        assertTrue(productionTrackingValidators.validatesWith(productionTrackingDD, productionTracking));
    }
}
