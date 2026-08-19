package com.qcadoo.mes.productionScheduling.listeners;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basicProductionCounting.BasicProductionCountingService;
import com.qcadoo.mes.newstates.StateExecutorService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.orders.constants.OrdersConstants;
import com.qcadoo.mes.orders.constants.ScheduleFields;
import com.qcadoo.mes.orders.constants.SchedulePositionFields;
import com.qcadoo.mes.orders.constants.ScheduleWorkerAssignCriterion;
import com.qcadoo.mes.productionScheduling.states.ScheduleServiceMarker;
import com.qcadoo.mes.technologies.TechnologyService;
import com.qcadoo.mes.technologies.constants.OperationFields;
import com.qcadoo.mes.technologies.constants.OperationProductOutComponentFields;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.mes.technologies.constants.TechnologyOperationComponentFields;
import com.qcadoo.mes.timeNormsForOperations.NormService;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.mes.basic.constants.WorkstationFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.EntityList;
import com.qcadoo.model.api.search.JoinType;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchOrder;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.api.search.SearchResult;
import com.qcadoo.model.internal.api.DataAccessService;
import com.qcadoo.testing.model.EntityListMock;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.FormComponent;

public class ScheduleDetailsListenersPSTest {

    @InjectMocks
    private ScheduleDetailsListenersPS scheduleDetailsListenersPS;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private TechnologyService technologyService;

    @Mock
    private NormService normService;

    @Mock
    private BasicProductionCountingService basicProductionCountingService;

    @Mock
    private StateExecutorService stateExecutorService;

    @Mock
    private DataAccessService dataAccessService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private FormComponent formComponent;

    @Mock
    private DataDefinition schedulePositionDD, scheduleDD, operationalTaskDD, positionDD;

    @Mock
    private SearchCriteriaBuilder positionsScb, operationalTaskScb;

    @Mock
    private SearchResult positionsResult;

    @Mock
    private EntityList positionsEntityList;

    @Mock
    private Entity schedule, scheduleFromDB, order, technology, operationComponent, operation, outputProduct, product,
            schedulePosition, position, workstation, workstationStaff, technologyOperationComponent;

    @Before
    public void init() throws Exception {
        MockitoAnnotations.initMocks(this);

        Field dataAccessServiceField = SearchRestrictions.class.getDeclaredField("dataAccessService");
        dataAccessServiceField.setAccessible(true);
        dataAccessServiceField.set(null, dataAccessService);
        given(dataAccessService.convertToDatabaseEntity(any(Entity.class))).willReturn(new Object());
    }

    @Test
    public void shouldDelegateChangeState() {
        // given
        String[] args = { "approve" };

        // when
        scheduleDetailsListenersPS.changeState(view, formComponent, args);

        // then
        verify(stateExecutorService).changeState(ScheduleServiceMarker.class, view, args);
    }

    @Test
    public void shouldShowInfoWhenScheduleHasNoOrders() {
        // given
        given(formComponent.getPersistedEntityWithIncludedFormValues()).willReturn(schedule);
        given(schedule.getManyToManyField(ScheduleFields.ORDERS)).willReturn(EntityListMock.create());

        // when
        scheduleDetailsListenersPS.getOperations(view, formComponent, new String[0]);

        // then
        verify(view).addMessage("productionScheduling.error.scheduleNoOrders", ComponentState.MessageType.INFO);
        verify(schedule, never()).setField(anyString(), any());
    }

    @Test
    public void shouldGenerateSchedulePositionsForOrders() {
        // given
        given(formComponent.getPersistedEntityWithIncludedFormValues()).willReturn(schedule);
        given(schedule.getManyToManyField(ScheduleFields.ORDERS))
                .willReturn(EntityListMock.create(Arrays.asList(order)));
        given(schedule.getBooleanField(ScheduleFields.INCLUDE_TPZ)).willReturn(true);
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_SCHEDULE_POSITION))
                .willReturn(schedulePositionDD);
        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(operationComponent)));
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent)).willReturn(BigDecimal.ONE);
        given(operationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF)).willReturn(1);
        given(operationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(30);
        given(normService.getStaffFactor(operationComponent, 1)).willReturn(BigDecimal.ONE);

        OperationWorkTime operationWorkTime = new OperationWorkTime();
        operationWorkTime.setLaborWorkTime(100);
        operationWorkTime.setMachineWorkTime(200);
        given(operationWorkTimeService.estimateOperationWorkTime(null, operationComponent, BigDecimal.ONE, true, false, false,
                BigDecimal.ONE)).willReturn(operationWorkTime);

        given(technologyService.getMainOutputProductComponent(operationComponent)).willReturn(outputProduct);
        given(outputProduct.getBelongsToField(OperationProductOutComponentFields.PRODUCT)).willReturn(product);
        given(product.getField("entityType")).willReturn("01particularProduct");
        given(basicProductionCountingService.getProductPlannedQuantity(order, operationComponent, product))
                .willReturn(BigDecimal.TEN);
        given(operationComponent.getStringField(TechnologyOperationComponentFieldsTNFO.NEXT_OPERATION_AFTER_PRODUCED_TYPE))
                .willReturn("01all");
        given(schedulePositionDD.create()).willReturn(schedulePosition);
        given(schedule.getDataDefinition()).willReturn(scheduleDD);
        given(scheduleDD.save(schedule)).willReturn(schedule);

        // when
        scheduleDetailsListenersPS.getOperations(view, formComponent, new String[0]);

        // then
        verify(schedulePosition).setField(SchedulePositionFields.SCHEDULE, schedule);
        verify(schedulePosition).setField(SchedulePositionFields.ORDER, order);
        verify(schedulePosition).setField(SchedulePositionFields.TECHNOLOGY_OPERATION_COMPONENT, operationComponent);
        verify(schedulePosition).setField(SchedulePositionFields.PRODUCT, product);
        verify(schedulePosition).setField(SchedulePositionFields.QUANTITY, BigDecimal.TEN);
        verify(schedulePosition).setField(SchedulePositionFields.LABOR_WORK_TIME, 100);
        verify(schedulePosition).setField(SchedulePositionFields.MACHINE_WORK_TIME, 200);
        verify(schedule).setField(ScheduleFields.POSITIONS, Arrays.asList(schedulePosition));
        verify(schedule).setField(ScheduleFields.INCLUDE_TPZ_CHANGED, false);
        verify(formComponent).setEntity(schedule);
        verify(view).addMessage("productionScheduling.info.schedulePositionsGenerated", ComponentState.MessageType.SUCCESS);
    }

    private void stubSortedPositions(final List<Entity> positions) {
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_SCHEDULE))
                .willReturn(scheduleDD);
        given(schedule.getId()).willReturn(1L);
        given(scheduleDD.get(1L)).willReturn(scheduleFromDB);
        given(scheduleFromDB.getHasManyField(ScheduleFields.POSITIONS)).willReturn(positionsEntityList);
        given(positionsEntityList.find()).willReturn(positionsScb);
        given(positionsScb.addOrder(any(SearchOrder.class))).willReturn(positionsScb);
        given(positionsScb.list()).willReturn(positionsResult);
        given(positionsResult.getEntities()).willReturn(positions);
    }

    @Test
    public void shouldAssignDefaultWorkstationOperatorToPositions() {
        // given
        given(formComponent.getEntity()).willReturn(schedule);
        given(schedule.getStringField(ScheduleFields.WORKER_ASSIGN_CRITERION))
                .willReturn(ScheduleWorkerAssignCriterion.WORKSTATION_DEFAULT_OPERATOR.getStringValue());
        stubSortedPositions(Arrays.asList(position));
        given(position.getBelongsToField(SchedulePositionFields.WORKSTATION)).willReturn(workstation);
        given(position.getBelongsToField(SchedulePositionFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(position.getIntegerField(SchedulePositionFields.MACHINE_WORK_TIME)).willReturn(100);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF))
                .willReturn(1);
        given(workstation.getBelongsToField(WorkstationFields.STAFF)).willReturn(workstationStaff);
        given(position.getDataDefinition()).willReturn(positionDD);

        // when
        scheduleDetailsListenersPS.assignWorkersToOperations(view, formComponent, new String[0]);

        // then
        verify(position).setField(SchedulePositionFields.STAFF, workstationStaff);
        verify(positionDD).fastSave(position);
    }

    @Test
    public void shouldSkipPositionsWithoutWorkstationOrMachineTime() {
        // given
        given(formComponent.getEntity()).willReturn(schedule);
        given(schedule.getStringField(ScheduleFields.WORKER_ASSIGN_CRITERION))
                .willReturn(ScheduleWorkerAssignCriterion.WORKSTATION_DEFAULT_OPERATOR.getStringValue());
        stubSortedPositions(Arrays.asList(position));
        given(position.getBelongsToField(SchedulePositionFields.WORKSTATION)).willReturn(null);
        given(position.getBelongsToField(SchedulePositionFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(position.getIntegerField(SchedulePositionFields.MACHINE_WORK_TIME)).willReturn(100);

        // when
        scheduleDetailsListenersPS.assignWorkersToOperations(view, formComponent, new String[0]);

        // then
        verify(position, never()).setField(anyString(), any());
        verify(positionDD, never()).fastSave(position);
    }

    @Test
    public void shouldLeaveStaffEmptyWhenNoSkilledWorkersAvailable() {
        // given
        given(formComponent.getEntity()).willReturn(schedule);
        given(schedule.getStringField(ScheduleFields.WORKER_ASSIGN_CRITERION))
                .willReturn(ScheduleWorkerAssignCriterion.WORKSTATION_LAST_OPERATOR_LATEST_FINISHED.getStringValue());
        given(schedule.getDateField(ScheduleFields.START_TIME)).willReturn(new Date());
        stubSortedPositions(Arrays.asList(position));
        given(position.getBelongsToField(SchedulePositionFields.WORKSTATION)).willReturn(workstation);
        given(workstation.getId()).willReturn(5L);
        given(position.getBelongsToField(SchedulePositionFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(position.getIntegerField(SchedulePositionFields.MACHINE_WORK_TIME)).willReturn(100);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF))
                .willReturn(1);
        given(technologyOperationComponent.getBelongsToField(TechnologyOperationComponentFields.OPERATION))
                .willReturn(operation);
        given(operation.getManyToManyField(OperationFields.OPERATION_SKILLS)).willReturn(EntityListMock.create());
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_OPERATIONAL_TASK))
                .willReturn(operationalTaskDD);
        given(operationalTaskDD.find()).willReturn(operationalTaskScb);
        given(operationalTaskScb.add(any(SearchCriterion.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.createAlias(anyString(), anyString(), any(JoinType.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.addOrder(any(SearchOrder.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.setMaxResults(1)).willReturn(operationalTaskScb);
        given(operationalTaskScb.uniqueResult()).willReturn(null);
        given(position.getDataDefinition()).willReturn(positionDD);

        // when
        scheduleDetailsListenersPS.assignWorkersToOperations(view, formComponent, new String[0]);

        // then
        verify(position).setField(SchedulePositionFields.STAFF, null);
        verify(positionDD).fastSave(position);
    }

}
