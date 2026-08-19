package com.qcadoo.mes.orders.hooks;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.newstates.StateExecutorService;
import com.qcadoo.mes.orders.OperationalTasksService;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.orders.states.OperationalTasksServiceMarker;
import com.qcadoo.mes.orders.states.constants.OperationalTaskStateStringValues;
import com.qcadoo.mes.technologies.constants.OperationFields;
import com.qcadoo.mes.technologies.constants.TechnologyOperationComponentFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.testing.model.EntityListMock;
import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class OperationalTaskHooksTest {

    private static final String L_EXECUTION_OPERATION_IN_ORDER = "02executionOperationInOrder";

    private static final String L_OTHER_CASE = "01otherCase";

    private OperationalTaskHooks operationalTaskHooks;

    @Mock
    private ParameterService parameterService;

    @Mock
    private StateExecutorService stateExecutorService;

    @Mock
    private OperationalTasksService operationalTasksService;

    @Mock
    private DataDefinition operationalTaskDD, orderDD;

    @Mock
    private Entity operationalTask, technologyOperationComponent, operation, order, parameter;

    @Before
    public void init() {
        operationalTaskHooks = new OperationalTaskHooks();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(operationalTaskHooks, "parameterService", parameterService);
        ReflectionTestUtils.setField(operationalTaskHooks, "stateExecutorService", stateExecutorService);
        ReflectionTestUtils.setField(operationalTaskHooks, "operationalTasksService", operationalTasksService);

        given(parameterService.getParameter()).willReturn(parameter);
    }

    @Test
    public void shouldSetInitialStateOnCreate() {
        // when
        operationalTaskHooks.onCreate(operationalTaskDD, operationalTask);

        // then
        verify(stateExecutorService).buildInitial(OperationalTasksServiceMarker.class, operationalTask,
                OperationalTaskStateStringValues.PENDING);
    }

    @Test
    public void shouldSetInitialStateOnCopy() {
        // when
        operationalTaskHooks.onCopy(operationalTaskDD, operationalTask);

        // then
        verify(stateExecutorService).buildInitial(OperationalTasksServiceMarker.class, operationalTask,
                OperationalTaskStateStringValues.PENDING);
    }

    @Test
    public void shouldNotFillNameForNonExecutionType() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_OTHER_CASE);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_OTHER_CASE)).willReturn(false);

        // when
        operationalTaskHooks.fillNameAndDescription(operationalTask);

        // then
        verify(operationalTask, never()).setField(OperationalTaskFields.NAME, null);
    }

    @Test
    public void shouldClearNameAndDescriptionWhenTechnologyOperationComponentIsNull() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT, null);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);

        // when
        operationalTaskHooks.fillNameAndDescription(operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.NAME, null);
        verify(operationalTask).setField(OperationalTaskFields.DESCRIPTION, null);
    }

    @Test
    public void shouldFillNameFromOperationAndDescriptionFromComment() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.OPERATION, operation);
        stubStringField(operation, OperationFields.NAME, "operation name");
        stubStringField(technologyOperationComponent, TechnologyOperationComponentFields.COMMENT, "some comment");

        given(operationalTask.getId()).willReturn(null);
        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);
        given(parameter.getBooleanField("otCopyDescriptionFromProductionOrder")).willReturn(false);

        // when
        operationalTaskHooks.fillNameAndDescription(operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.NAME, "operation name");
        verify(operationalTask).setField(OperationalTaskFields.DESCRIPTION, "some comment");
    }

    @Test
    public void shouldFillDescriptionFromCommentAndOrderDescriptionWhenCopyingFromProductionOrder() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.OPERATION, operation);
        stubStringField(operation, OperationFields.NAME, "operation name");
        stubStringField(technologyOperationComponent, TechnologyOperationComponentFields.COMMENT, "comment");
        stubStringField(order, OrderFields.DESCRIPTION, "order description");

        given(operationalTask.getId()).willReturn(null);
        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);
        given(parameter.getBooleanField("otCopyDescriptionFromProductionOrder")).willReturn(true);

        // when
        operationalTaskHooks.fillNameAndDescription(operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.NAME, "operation name");
        verify(operationalTask).setField(OperationalTaskFields.DESCRIPTION, "comment\norder description");
    }

    @Test
    public void shouldNotChangeDateInOrderWhenParameterIsNotSet() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);
        given(parameter.getBooleanField("setOrderDatesBasedOnTaskDates")).willReturn(false);

        // when
        operationalTaskHooks.changeDateInOrder(operationalTask);

        // then
        verify(operationalTask, never()).getBelongsToField(OperationalTaskFields.ORDER);
    }

    @Test
    public void shouldChangeDatesInOrderBasedOnTaskDates() {
        // given
        DateTime now = DateTime.now();
        Date start = now.toDate();
        Date finish = now.plusHours(2).toDate();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, start);
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, finish);
        stubHasManyField(order, OrderFields.OPERATIONAL_TASKS,
                EntityListMock.create(Lists.<Entity> newArrayList()));
        stubDateField(order, OrderFields.START_DATE, null);
        stubDateField(order, OrderFields.FINISH_DATE, null);

        given(operationalTask.getId()).willReturn(null);
        given(order.getDataDefinition()).willReturn(orderDD);
        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);
        given(parameter.getBooleanField("setOrderDatesBasedOnTaskDates")).willReturn(true);

        // when
        operationalTaskHooks.changeDateInOrder(operationalTask);

        // then
        verify(order).setField(OrderFields.START_DATE, start);
        verify(order).setField(OrderFields.FINISH_DATE, finish);
        verify(orderDD).save(order);
    }

    @Test
    public void shouldNotSaveOrderWhenDatesDidNotChange() {
        // given
        DateTime now = DateTime.now();
        Date start = now.toDate();
        Date finish = now.plusHours(2).toDate();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, L_EXECUTION_OPERATION_IN_ORDER);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, start);
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, finish);
        stubHasManyField(order, OrderFields.OPERATIONAL_TASKS,
                EntityListMock.create(Lists.<Entity> newArrayList()));
        stubDateField(order, OrderFields.START_DATE, start);
        stubDateField(order, OrderFields.FINISH_DATE, finish);

        given(operationalTask.getId()).willReturn(null);
        given(order.getDataDefinition()).willReturn(orderDD);
        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(L_EXECUTION_OPERATION_IN_ORDER))
                .willReturn(true);
        given(parameter.getBooleanField("setOrderDatesBasedOnTaskDates")).willReturn(true);

        // when
        operationalTaskHooks.changeDateInOrder(operationalTask);

        // then
        verify(orderDD, never()).save(order);
    }

    @Test
    public void shouldOnDeleteDoNothingWhenWorkstationIsNull() {
        // given
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, null);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, new Date());

        // when
        operationalTaskHooks.onDelete(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask, never())
                .getHasManyField(OperationalTaskFields.PREVIOUS_WORKSTATION_CHANGEOVER_FOR_OPERATIONAL_TASKS);
    }
}
