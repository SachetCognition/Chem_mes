package com.qcadoo.mes.productionScheduling.states;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.orders.TechnologyServiceO;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.orders.constants.OrdersConstants;
import com.qcadoo.mes.orders.constants.ScheduleFields;
import com.qcadoo.mes.orders.constants.SchedulePositionFields;
import com.qcadoo.mes.orders.constants.ScheduleStateChangeFields;
import com.qcadoo.mes.orders.hooks.OperationalTaskHooks;
import com.qcadoo.mes.orders.services.WorkstationChangeoverService;
import com.qcadoo.mes.orders.states.OperationalTaskOrderStateService;
import com.qcadoo.mes.orders.states.ProductionLineScheduleStateService;
import com.qcadoo.mes.orders.states.constants.OrderStateStringValues;
import com.qcadoo.mes.orders.states.constants.ScheduleStateStringValues;
import com.qcadoo.mes.productionScheduling.hooks.OperationalTaskHooksPS;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.search.JoinType;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchOrder;
import com.qcadoo.model.api.search.SearchProjection;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.api.search.SearchResult;
import com.qcadoo.model.internal.api.DataAccessService;
import com.qcadoo.testing.model.EntityListMock;

public class ScheduleStateServiceTest {

    @InjectMocks
    private ScheduleStateService scheduleStateService;

    @Mock
    private ScheduleStateChangeDescriber scheduleStateChangeDescriber;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private OperationalTaskOrderStateService operationalTaskOrderStateService;

    @Mock
    private TechnologyServiceO technologyServiceO;

    @Mock
    private OperationalTaskHooks operationalTaskHooks;

    @Mock
    private OperationalTaskHooksPS operationalTaskHooksPS;

    @Mock
    private ProductionLineScheduleStateService productionLineScheduleStateService;

    @Mock
    private WorkstationChangeoverService workstationChangeoverService;

    @Mock
    private DataAccessService dataAccessService;

    @Mock
    private DataDefinition schedulePositionDD, operationalTaskDD, orderDD, workstationChangeoverForOperationalTaskDD;

    @Mock
    private SearchCriteriaBuilder schedulePositionScb, operationalTaskScb;

    @Mock
    private SearchResult schedulePositionResult, operationalTaskResult;

    @Mock
    private Entity schedule, stateChangeEntity, position, order, technology, technologyOperationComponent, operationalTask,
            orderFromDB, minStartTimeProjection, maxEndTimeProjection, wrongOrderNumberProjection;

    @Before
    public void init() throws Exception {
        MockitoAnnotations.initMocks(this);

        Field dataAccessServiceField = SearchRestrictions.class.getDeclaredField("dataAccessService");
        dataAccessServiceField.setAccessible(true);
        dataAccessServiceField.set(null, dataAccessService);
        given(dataAccessService.convertToDatabaseEntity(any(Entity.class))).willReturn(new Object());

        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_SCHEDULE_POSITION))
                .willReturn(schedulePositionDD);
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_OPERATIONAL_TASK))
                .willReturn(operationalTaskDD);

        given(schedulePositionDD.find()).willReturn(schedulePositionScb);
        given(schedulePositionScb.add(any(SearchCriterion.class))).willReturn(schedulePositionScb);
        given(schedulePositionScb.createAlias(anyString(), anyString(), any(JoinType.class))).willReturn(schedulePositionScb);
        given(schedulePositionScb.setProjection(any(SearchProjection.class))).willReturn(schedulePositionScb);
        given(schedulePositionScb.addOrder(any(SearchOrder.class))).willReturn(schedulePositionScb);
        given(schedulePositionScb.setMaxResults(1)).willReturn(schedulePositionScb);
        given(schedulePositionScb.list()).willReturn(schedulePositionResult);

        given(operationalTaskDD.find()).willReturn(operationalTaskScb);
        given(operationalTaskScb.add(any(SearchCriterion.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.createAlias(anyString(), anyString(), any(JoinType.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.setProjection(any(SearchProjection.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.addOrder(any(SearchOrder.class))).willReturn(operationalTaskScb);
        given(operationalTaskScb.setMaxResults(1)).willReturn(operationalTaskScb);
        given(operationalTaskScb.list()).willReturn(operationalTaskResult);
    }

    @Test
    public void shouldReturnScheduleStateChangeDescriber() {
        assertEquals(scheduleStateChangeDescriber, scheduleStateService.getChangeEntityDescriber());
    }

    @Test
    public void shouldAddErrorsWhenApprovingScheduleWithoutPositions() {
        // given
        given(schedule.getHasManyField(ScheduleFields.POSITIONS)).willReturn(EntityListMock.create());
        given(schedulePositionResult.getEntities()).willReturn(Collections.<Entity> emptyList());

        // when
        scheduleStateService.onValidate(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.APPROVED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule).addGlobalError("orders.schedule.positions.isEmpty");
    }

    @Test
    public void shouldAddErrorsWhenApprovingScheduleWithInvalidPositions() {
        // given
        given(schedule.getId()).willReturn(1L);
        given(order.getId()).willReturn(2L);
        given(schedule.getHasManyField(ScheduleFields.POSITIONS)).willReturn(EntityListMock.create(Arrays.asList(position)));
        given(position.getBelongsToField(SchedulePositionFields.ORDER)).willReturn(order);
        given(order.getStringField("typeOfProductionRecording")).willReturn("01basic");
        given(order.getStringField(OrderFields.STATE)).willReturn(OrderStateStringValues.IN_PROGRESS);
        given(position.getField(SchedulePositionFields.START_TIME)).willReturn(null);
        given(order.getStringField(OrderFields.NUMBER)).willReturn("000123");
        given(wrongOrderNumberProjection.getStringField(OrderFields.NUMBER)).willReturn("000123");
        given(operationalTaskResult.getEntities()).willReturn(Arrays.asList(wrongOrderNumberProjection));
        given(schedulePositionResult.getEntities()).willReturn(Arrays.asList(wrongOrderNumberProjection));

        // when
        scheduleStateService.onValidate(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.APPROVED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule).addGlobalError("orders.schedule.orders.wrongTypeOfProductionRecording");
        verify(schedule).addGlobalError("orders.schedule.orders.wrongState");
        verify(schedule).addGlobalError("orders.schedule.positions.datesIsEmpty");
        verify(schedule).addGlobalError("orders.schedule.operationalTasks.wrongState", false, true, "000123, ");
        verify(schedule).addGlobalError("orders.schedule.orders.technologyChanged", false, true, "000123, ");
    }

    @Test
    public void shouldAddErrorWhenRejectingScheduleWithCompletedOrder() {
        // given
        given(schedule.getHasManyField(ScheduleFields.POSITIONS)).willReturn(EntityListMock.create(Arrays.asList(position)));
        given(position.getBelongsToField(SchedulePositionFields.ORDER)).willReturn(order);
        given(order.getStringField(OrderFields.STATE)).willReturn(OrderStateStringValues.COMPLETED);

        // when
        scheduleStateService.onValidate(schedule, ScheduleStateStringValues.APPROVED, ScheduleStateStringValues.REJECTED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule).addGlobalError("orders.schedule.orders.wrongState");
    }

    @Test
    public void shouldNotAddErrorWhenRejectingScheduleWithPendingOrder() {
        // given
        given(schedule.getHasManyField(ScheduleFields.POSITIONS)).willReturn(EntityListMock.create(Arrays.asList(position)));
        given(position.getBelongsToField(SchedulePositionFields.ORDER)).willReturn(order);
        given(order.getStringField(OrderFields.STATE)).willReturn(OrderStateStringValues.PENDING);

        // when
        scheduleStateService.onValidate(schedule, ScheduleStateStringValues.APPROVED, ScheduleStateStringValues.REJECTED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule, never()).addGlobalError(anyString());
    }

    @Test
    public void shouldSetApproveTimeOnBeforeSave() {
        // given
        Date approveTime = new Date();
        given(stateChangeEntity.getDateField(ScheduleStateChangeFields.DATE_AND_TIME)).willReturn(approveTime);

        // when
        scheduleStateService.onBeforeSave(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.APPROVED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule).setField(ScheduleFields.APPROVE_TIME, approveTime);
    }

    @Test
    public void shouldNotSetApproveTimeOnBeforeSaveForOtherStates() {
        // when
        scheduleStateService.onBeforeSave(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.REJECTED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(schedule, never()).setField(anyString(), any());
    }

    @Test
    public void shouldRejectOperationalTasksWhenRejectingApprovedSchedule() {
        // when
        scheduleStateService.onAfterSave(schedule, ScheduleStateStringValues.APPROVED, ScheduleStateStringValues.REJECTED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(operationalTaskOrderStateService).rejectOperationalTasksForSchedule(schedule);
    }

    @Test
    public void shouldNotRejectOperationalTasksWhenRejectingDraftSchedule() {
        // when
        scheduleStateService.onAfterSave(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.REJECTED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(operationalTaskOrderStateService, never()).rejectOperationalTasksForSchedule(schedule);
    }

    @Test
    public void shouldGenerateOperationalTasksAndUpdateOrderDatesOnApprove() {
        // given
        Date startTime = new Date();
        Date endTime = new Date(startTime.getTime() + 3600000L);

        given(schedule.getId()).willReturn(1L);
        given(order.getId()).willReturn(2L);
        given(schedule.getHasManyField(ScheduleFields.POSITIONS)).willReturn(EntityListMock.create(Arrays.asList(position)));
        given(position.getDateField(SchedulePositionFields.START_TIME)).willReturn(startTime);
        given(position.getField(SchedulePositionFields.START_TIME)).willReturn(startTime);
        given(position.getField(SchedulePositionFields.END_TIME)).willReturn(endTime);
        given(position.getBelongsToField(SchedulePositionFields.ORDER)).willReturn(order);
        given(position.getBelongsToField(SchedulePositionFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(position.getHasManyField(SchedulePositionFields.CURRENT_WORKSTATION_CHANGEOVER_FOR_SCHEDULE_POSITIONS))
                .willReturn(EntityListMock.create());
        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(order.getDataDefinition()).willReturn(orderDD);
        given(orderDD.get(2L)).willReturn(orderFromDB);

        given(workstationChangeoverService.getWorkstationChangeoverForOperationalTaskDD())
                .willReturn(workstationChangeoverForOperationalTaskDD);
        given(operationalTaskDD.create()).willReturn(operationalTask);
        given(operationalTaskDD.fastSave(operationalTask)).willReturn(operationalTask);
        given(operationalTask.getBelongsToField(OperationalTaskFields.WORKSTATION)).willReturn(null);
        given(technologyServiceO.extractDivision(technology, technologyOperationComponent))
                .willReturn(Optional.<Entity> empty());

        given(minStartTimeProjection.getDateField(SchedulePositionFields.START_TIME)).willReturn(startTime);
        given(maxEndTimeProjection.getDateField(SchedulePositionFields.END_TIME)).willReturn(endTime);
        given(schedulePositionScb.uniqueResult()).willReturn(minStartTimeProjection, maxEndTimeProjection);

        // when
        scheduleStateService.onAfterSave(schedule, ScheduleStateStringValues.DRAFT, ScheduleStateStringValues.APPROVED,
                stateChangeEntity, scheduleStateChangeDescriber);

        // then
        verify(operationalTask).setField(OperationalTaskFields.START_DATE, startTime);
        verify(operationalTask).setField(OperationalTaskFields.FINISH_DATE, endTime);
        verify(operationalTask).setField(OperationalTaskFields.ORDER, order);
        verify(operationalTask).setField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT, technologyOperationComponent);
        verify(operationalTaskHooks).setInitialState(operationalTask);
        verify(operationalTaskHooks).fillNameAndDescription(operationalTask);
        verify(operationalTaskHooksPS).setStaff(operationalTaskDD, operationalTask);
        verify(operationalTaskDD).fastSave(operationalTask);
        verify(productionLineScheduleStateService).setOrderDateFrom(order, startTime, orderFromDB);
        verify(productionLineScheduleStateService).setOrderDateTo(order, endTime, orderFromDB);
        verify(orderDD).fastSave(order);
        verify(schedule).addGlobalMessage("productionScheduling.operationDurationDetailsInOrder.info.operationalTasksCreated");
    }

}
