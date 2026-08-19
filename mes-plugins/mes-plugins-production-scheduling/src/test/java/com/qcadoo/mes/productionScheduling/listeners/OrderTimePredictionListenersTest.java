package com.qcadoo.mes.productionScheduling.listeners;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ShiftsServiceImpl;
import com.qcadoo.mes.basic.constants.ProductFields;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.operationTimeCalculations.constants.OperCompTimeCalculationsFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.productionLines.constants.ProductionLinesConstants;
import com.qcadoo.mes.productionScheduling.OrderRealizationTimeService;
import com.qcadoo.mes.productionScheduling.ProductionSchedulingService;
import com.qcadoo.mes.productionScheduling.constants.OrderFieldsPS;
import com.qcadoo.mes.technologies.ProductQuantitiesService;
import com.qcadoo.mes.technologies.constants.TechnologiesConstants;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.mes.technologies.dto.ProductQuantitiesHolder;
import com.qcadoo.mes.technologies.states.constants.TechnologyState;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.testing.model.EntityListMock;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ComponentState.MessageType;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.FieldComponent;
import com.qcadoo.view.api.components.FormComponent;
import com.qcadoo.view.api.components.LookupComponent;
import com.qcadoo.view.constants.QcadooViewConstants;

public class OrderTimePredictionListenersTest {

    @InjectMocks
    private OrderTimePredictionListeners orderTimePredictionListeners;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private ShiftsServiceImpl shiftsService;

    @Mock
    private ProductQuantitiesService productQuantitiesService;

    @Mock
    private OrderRealizationTimeService orderRealizationTimeService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private ProductionSchedulingService productionSchedulingService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private ComponentState state;

    @Mock
    private LookupComponent technologyLookup;

    @Mock
    private FormComponent orderForm;

    @Mock
    private FieldComponent technologyField, plannedQuantityField, dateFromField, dateToField, productionLineLookup, unitField,
            laborWorkTimeField, machineWorkTimeField, includeTpzField, includeAdditionalTimeField;

    @Mock
    private DataDefinition technologyDD, productionLineDD, operCompTimeCalculationDD;

    @Mock
    private Entity technology, product, technologyOperationComponent, operCompTimeCalculation, productionLine;

    @Mock
    private com.qcadoo.model.api.EntityTreeNode rootComponent;

    @Mock
    private com.qcadoo.model.api.EntityTree operationComponentsTree;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(view.getComponentByReference(OrderFields.TECHNOLOGY)).willReturn(technologyLookup);
    }

    @Test
    public void shouldNotClearValuesWhenTechnologyIsNull() {
        // given
        given(technologyLookup.getEntity()).willReturn(null);

        // when
        orderTimePredictionListeners.clearValueOnTechnologyChange(view, state, new String[0]);

        // then
        verify(operationWorkTimeService, never()).createOrGetOperCompTimeCalculation(any(Entity.class), any(Entity.class));
    }

    @Test
    public void shouldClearOperCompTimeCalculationsOnTechnologyChange() {
        // given
        given(technologyLookup.getEntity()).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(technologyOperationComponent)));
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(null, technologyOperationComponent))
                .willReturn(operCompTimeCalculation);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationDD);

        // when
        orderTimePredictionListeners.clearValueOnTechnologyChange(view, state, new String[0]);

        // then
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.DURATION, null);
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.EFFECTIVE_DATE_FROM, null);
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.EFFECTIVE_DATE_TO, null);
        verify(operCompTimeCalculationDD).save(operCompTimeCalculation);
    }

    @Test
    public void shouldFillUnitFieldFromTechnologyProduct() {
        // given
        given(view.getComponentByReference(OrderFieldsPS.OPERATION_DURATION_QUANTITY_UNIT)).willReturn(unitField);
        given(technologyLookup.getEntity()).willReturn(technology);
        given(technology.getBelongsToField(TechnologyFields.PRODUCT)).willReturn(product);
        given(product.getField(ProductFields.UNIT)).willReturn("pcs");

        // when
        orderTimePredictionListeners.fillUnitField(view, state, new String[0]);

        // then
        verify(unitField).setFieldValue("pcs");
        verify(unitField).requestComponentUpdateState();
    }

    @Test
    public void shouldNotFillUnitFieldWhenTechnologyIsNull() {
        // given
        given(view.getComponentByReference(OrderFieldsPS.OPERATION_DURATION_QUANTITY_UNIT)).willReturn(unitField);
        given(technologyLookup.getEntity()).willReturn(null);

        // when
        orderTimePredictionListeners.fillUnitField(view, state, new String[0]);

        // then
        verify(unitField, never()).setFieldValue(any());
    }

    private void stubChangeRealizationTimeComponents() {
        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(orderForm);
        given(view.getComponentByReference(OrderFields.TECHNOLOGY)).willReturn(technologyField);
        given(view.getComponentByReference(OrderFields.PLANNED_QUANTITY)).willReturn(plannedQuantityField);
        given(view.getComponentByReference(OrderFields.DATE_FROM)).willReturn(dateFromField);
        given(view.getComponentByReference(OrderFields.DATE_TO)).willReturn(dateToField);
        given(view.getComponentByReference(OrderFields.PRODUCTION_LINE)).willReturn(productionLineLookup);
        given(view.getComponentByReference(OrderFieldsPS.LABOR_WORK_TIME)).willReturn(laborWorkTimeField);
        given(view.getComponentByReference(OrderFieldsPS.MACHINE_WORK_TIME)).willReturn(machineWorkTimeField);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_TPZ)).willReturn(includeTpzField);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_ADDITIONAL_TIME)).willReturn(includeAdditionalTimeField);
        given(view.getLocale()).willReturn(Locale.US);
    }

    @Test
    public void shouldFailChangeRealizationTimeWhenTechnologyIsMissing() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(null);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(technologyField).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeWhenDateFromIsMissing() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("");

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(dateFromField).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeWhenPlannedQuantityIsMissing() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("");

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(plannedQuantityField).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeWhenProductionLineIsMissing() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("10");
        given(productionLineLookup.getFieldValue()).willReturn(null);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(productionLineLookup).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeForNonNumericQuantity() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("abc");
        given(productionLineLookup.getFieldValue()).willReturn(2L);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(plannedQuantityField).addMessage("qcadooView.validate.field.error.invalidNumericFormat", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeForTooBigScale() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("0.123456789");
        given(productionLineLookup.getFieldValue()).willReturn(2L);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(plannedQuantityField).addMessage("qcadooView.validate.field.error.invalidScale.max", MessageType.FAILURE, "7");
    }

    @Test
    public void shouldFailChangeRealizationTimeForTooBigPrecision() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("123456789");
        given(productionLineLookup.getFieldValue()).willReturn(2L);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(plannedQuantityField).addMessage("qcadooView.validate.field.error.invalidPrecision.max", MessageType.FAILURE,
                "7");
    }

    @Test
    public void shouldFailChangeRealizationTimeForNonPositiveQuantity() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("0");
        given(productionLineLookup.getFieldValue()).willReturn(2L);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(plannedQuantityField).addMessage("qcadooView.validate.field.error.outOfRange.toSmall", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeForDraftTechnology() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("10");
        given(productionLineLookup.getFieldValue()).willReturn(2L);
        given(dataDefinitionService.get(TechnologiesConstants.PLUGIN_IDENTIFIER, TechnologiesConstants.MODEL_TECHNOLOGY))
                .willReturn(technologyDD);
        given(technologyDD.get(1L)).willReturn(technology);
        given(technology.getStringField(TechnologyFields.STATE)).willReturn(TechnologyState.DRAFT.getStringValue());

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(technologyField).addMessage("productionScheduling.technology.incorrectState", MessageType.FAILURE);
    }

    @Test
    public void shouldFailChangeRealizationTimeWhenTimeNormsAreZero() {
        // given
        stubChangeRealizationTimeComponents();
        given(technologyField.getFieldValue()).willReturn(1L);
        given(dateFromField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(plannedQuantityField.getFieldValue()).willReturn("10");
        given(productionLineLookup.getFieldValue()).willReturn(2L);
        given(dataDefinitionService.get(TechnologiesConstants.PLUGIN_IDENTIFIER, TechnologiesConstants.MODEL_TECHNOLOGY))
                .willReturn(technologyDD);
        given(technologyDD.get(1L)).willReturn(technology);
        given(technology.getStringField(TechnologyFields.STATE)).willReturn(TechnologyState.ACCEPTED.getStringValue());
        given(dataDefinitionService.get(ProductionLinesConstants.PLUGIN_IDENTIFIER,
                ProductionLinesConstants.MODEL_PRODUCTION_LINE)).willReturn(productionLineDD);
        given(productionLineDD.get(2L)).willReturn(productionLine);
        given(includeTpzField.getFieldValue()).willReturn("1");
        given(includeAdditionalTimeField.getFieldValue()).willReturn("0");
        given(technology.getTreeField(TechnologyFields.OPERATION_COMPONENTS)).willReturn(operationComponentsTree);
        given(operationComponentsTree.getRoot()).willReturn(rootComponent);

        ProductQuantitiesHolder productQuantitiesHolder = new ProductQuantitiesHolder(
                new com.qcadoo.mes.technologies.dto.OperationProductComponentWithQuantityContainer(),
                java.util.Collections.<Long, BigDecimal> emptyMap());
        given(productQuantitiesService.getProductComponentQuantities(technology, BigDecimal.TEN))
                .willReturn(productQuantitiesHolder);

        OperationWorkTime workTime = new OperationWorkTime();
        workTime.setLaborWorkTime(100);
        workTime.setMachineWorkTime(200);
        given(operationWorkTimeService.estimateTotalWorkTimeForTechnology(any(Entity.class), any(Map.class), anyBoolean(),
                anyBoolean(), anyBoolean())).willReturn(workTime);
        given(orderRealizationTimeService.estimateOperationTimeConsumption(any(Entity.class), any(Entity.class),
                any(Entity.class), anyBoolean(), anyBoolean(), anyBoolean(), any(Entity.class), any(java.util.Optional.class)))
                .willReturn(0);

        // when
        orderTimePredictionListeners.changeRealizationTime(view, state, new String[0]);

        // then
        verify(laborWorkTimeField).setFieldValue(100);
        verify(machineWorkTimeField).setFieldValue(200);
        verify(orderForm).addMessage("productionScheduling.timenorms.isZero", MessageType.FAILURE, false);
        verify(dateToField).setFieldValue(null);
        verify(state).performEvent(view, "refresh");
        verify(orderForm, never()).addMessage("productionScheduling.info.calculationGenerated", MessageType.SUCCESS);
    }

}
