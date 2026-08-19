package com.qcadoo.mes.productionScheduling.listeners;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Arrays;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.orders.TechnologyServiceO;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.orders.constants.OrdersConstants;
import com.qcadoo.mes.productionLines.constants.ProductionLinesConstants;
import com.qcadoo.mes.productionScheduling.OrderRealizationTimeService;
import com.qcadoo.mes.productionScheduling.ProductionSchedulingService;
import com.qcadoo.mes.productionScheduling.constants.OrderFieldsPS;
import com.qcadoo.mes.technologies.TechnologyService;
import com.qcadoo.mes.technologies.constants.OperationProductOutComponentFields;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.EntityTree;
import com.qcadoo.model.api.EntityTreeNode;
import com.qcadoo.testing.model.EntityListMock;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ComponentState.MessageType;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.FieldComponent;
import com.qcadoo.view.api.components.FormComponent;
import com.qcadoo.view.api.components.LookupComponent;
import com.qcadoo.view.constants.QcadooViewConstants;

public class OperationDurationDetailsInOrderListenersTest {

    @InjectMocks
    private OperationDurationDetailsInOrderListeners operationDurationDetailsInOrderListeners;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private OrderRealizationTimeService orderRealizationTimeService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private ProductionSchedulingService productionSchedulingService;

    @Mock
    private TechnologyServiceO technologyServiceO;

    @Mock
    private TechnologyService technologyService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private ComponentState state;

    @Mock
    private FormComponent orderForm;

    @Mock
    private FieldComponent startTimeField, generatedEndDateField, includeTpzField, includeAdditionalTimeField,
            laborWorkTimeField, machineWorkTimeField, stopTimeField;

    @Mock
    private LookupComponent prodLineLookup;

    @Mock
    private DataDefinition productionLineDD, orderDD, operationalTaskDD;

    @Mock
    private Entity productionLine, order, orderFormEntity, technology, technologyOperationComponent,
            techOperCompTimeCalculation, operationalTask, mainOutputProductComponent, product, division;

    @Mock
    private EntityTree operationComponents;

    @Mock
    private EntityTreeNode rootComponent;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(orderForm);
        given(view.getComponentByReference("startTime")).willReturn(startTimeField);
        given(view.getComponentByReference(OrderFields.PRODUCTION_LINE)).willReturn(prodLineLookup);
        given(view.getComponentByReference(OrderFieldsPS.GENERATED_END_DATE)).willReturn(generatedEndDateField);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_TPZ)).willReturn(includeTpzField);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_ADDITIONAL_TIME)).willReturn(includeAdditionalTimeField);
        given(view.getComponentByReference(OrderFieldsPS.LABOR_WORK_TIME)).willReturn(laborWorkTimeField);
        given(view.getComponentByReference(OrderFieldsPS.MACHINE_WORK_TIME)).willReturn(machineWorkTimeField);
    }

    @Test
    public void shouldFailGenerateRealizationTimeWhenStartTimeIsMissing() {
        // given
        given(startTimeField.getFieldValue()).willReturn("");

        // when
        operationDurationDetailsInOrderListeners.generateRealizationTime(view, state, new String[0]);

        // then
        verify(startTimeField).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
        verify(operationWorkTimeService, never()).deleteOperCompTimeCalculations(any(Entity.class));
    }

    @Test
    public void shouldFailGenerateRealizationTimeWhenProductionLineIsMissing() {
        // given
        given(startTimeField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(prodLineLookup.isEmpty()).willReturn(true);

        // when
        operationDurationDetailsInOrderListeners.generateRealizationTime(view, state, new String[0]);

        // then
        verify(prodLineLookup).addMessage("productionScheduling.error.fieldRequired", MessageType.FAILURE);
        verify(operationWorkTimeService, never()).deleteOperCompTimeCalculations(any(Entity.class));
    }

    private void stubGenerateRealizationTime(final int maxPathTime) {
        given(startTimeField.getFieldValue()).willReturn("2026-08-19 10:00:00");
        given(prodLineLookup.isEmpty()).willReturn(false);
        given(prodLineLookup.getFieldValue()).willReturn(3L);
        given(dataDefinitionService.get(ProductionLinesConstants.PLUGIN_IDENTIFIER,
                ProductionLinesConstants.MODEL_PRODUCTION_LINE)).willReturn(productionLineDD);
        given(productionLineDD.get(3L)).willReturn(productionLine);
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_ORDER))
                .willReturn(orderDD);
        given(orderForm.getEntity()).willReturn(orderFormEntity);
        given(orderFormEntity.getId()).willReturn(11L);
        given(orderDD.get(11L)).willReturn(order);
        given(order.getId()).willReturn(11L);
        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(includeTpzField.getFieldValue()).willReturn("1");
        given(includeAdditionalTimeField.getFieldValue()).willReturn("0");

        OperationWorkTime workTime = new OperationWorkTime();
        workTime.setLaborWorkTime(100);
        workTime.setMachineWorkTime(200);
        given(orderRealizationTimeService.estimateTotalWorkTimeForOrder(order, true, false, true)).willReturn(workTime);
        given(technology.getTreeField(TechnologyFields.OPERATION_COMPONENTS)).willReturn(operationComponents);
        given(operationComponents.getRoot()).willReturn(rootComponent);
        given(orderRealizationTimeService.estimateOperationTimeConsumption(null, order, rootComponent, true, false,
                true, productionLine, Optional.empty())).willReturn(maxPathTime);
    }

    @Test
    public void shouldFailGenerateRealizationTimeWhenRealizationTimeIsTooLong() {
        // given
        stubGenerateRealizationTime(OrderRealizationTimeService.MAX_REALIZATION_TIME + 1);

        // when
        operationDurationDetailsInOrderListeners.generateRealizationTime(view, state, new String[0]);

        // then
        verify(state).addMessage("orders.validate.global.error.RealizationTimeIsToLong", MessageType.FAILURE);
        verify(generatedEndDateField).setFieldValue(null);
        verify(laborWorkTimeField).setFieldValue(100);
        verify(machineWorkTimeField).setFieldValue(200);
        verify(generatedEndDateField).requestComponentUpdateState();
        verify(productionSchedulingService, never()).scheduleOrder(order);
    }

    @Test
    public void shouldNotScheduleOrderWhenTimeNormsAreZero() {
        // given
        stubGenerateRealizationTime(0);
        given(order.getDateField(OrderFields.DATE_FROM)).willReturn(new java.util.Date());

        // when
        operationDurationDetailsInOrderListeners.generateRealizationTime(view, state, new String[0]);

        // then
        verify(order).setField(OrderFieldsPS.REALIZATION_TIME, 0);
        verify(orderForm).addMessage("productionScheduling.timenorms.isZero", MessageType.FAILURE, false);
        verify(generatedEndDateField).setFieldValue(null);
        verify(orderForm).addMessage("orders.dateFrom.info.dateFromSetToFirstPossible", MessageType.INFO, false);
        verify(productionSchedulingService, never()).scheduleOrder(order);
    }

    @Test
    public void shouldFailGenerateRealizationTimeWhenDateFromIsNull() {
        // given
        stubGenerateRealizationTime(3600);
        given(order.getDateField(OrderFields.DATE_FROM)).willReturn(null);

        // when
        operationDurationDetailsInOrderListeners.generateRealizationTime(view, state, new String[0]);

        // then
        verify(startTimeField).addMessage("orders.validate.global.error.dateFromIsNull", MessageType.FAILURE);
        verify(productionSchedulingService, never()).scheduleOrder(order);
    }

    @Test
    public void shouldCopyRealizationTimeAndSave() {
        // given
        given(view.getComponentByReference("stopTime")).willReturn(stopTimeField);
        given(generatedEndDateField.getFieldValue()).willReturn("2026-08-19 12:00:00");

        // when
        operationDurationDetailsInOrderListeners.copyRealizationTime(view, state, new String[0]);

        // then
        verify(stopTimeField).setFieldValue("2026-08-19 12:00:00");
        verify(state).performEvent(view, "save");
    }

    @Test
    public void shouldNotCreateOperationalTasksWhenOrderIdIsNull() {
        // given
        given(orderForm.getEntityId()).willReturn(null);

        // when
        operationDurationDetailsInOrderListeners.createOperationalTasks(view, state, new String[0]);

        // then
        verify(orderForm, never()).addMessage(anyString(), any(MessageType.class));
    }

    @Test
    public void shouldCreateOperationalTasksForTechnologyOperationComponents() {
        // given
        given(orderForm.getEntityId()).willReturn(11L);
        given(orderForm.getEntity()).willReturn(orderFormEntity);
        given(orderFormEntity.getDataDefinition()).willReturn(orderDD);
        given(orderDD.get(11L)).willReturn(order);
        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(technologyOperationComponent)));
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(order, technologyOperationComponent))
                .willReturn(techOperCompTimeCalculation);
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_OPERATIONAL_TASK))
                .willReturn(operationalTaskDD);
        given(operationalTaskDD.create()).willReturn(operationalTask);
        given(technologyService.getMainOutputProductComponent(technologyOperationComponent))
                .willReturn(mainOutputProductComponent);
        given(mainOutputProductComponent.getBelongsToField(OperationProductOutComponentFields.PRODUCT))
                .willReturn(product);
        given(product.getField("entityType")).willReturn("01particularProduct");
        given(technologyServiceO.extractDivision(technology, technologyOperationComponent))
                .willReturn(Optional.of(division));
        given(operationalTask.getDataDefinition()).willReturn(operationalTaskDD);

        // when
        operationDurationDetailsInOrderListeners.createOperationalTasks(view, state, new String[0]);

        // then
        verify(operationalTask).setField(OperationalTaskFields.ORDER, order);
        verify(operationalTask).setField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        verify(operationalTask).setField(OperationalTaskFields.PRODUCT, product);
        verify(operationalTask).setField(OperationalTaskFields.DIVISION, division);
        verify(operationalTaskDD).save(operationalTask);
        verify(orderForm).addMessage("productionScheduling.operationDurationDetailsInOrder.info.operationalTasksCreated",
                MessageType.SUCCESS);
    }

}
