package com.qcadoo.mes.orders.validators;

import com.google.common.collect.Lists;
import com.qcadoo.mes.orders.OperationalTasksService;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.orders.constants.OperationalTaskType;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.technologies.constants.TechnologyOperationComponentFields;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubIntegerField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class OperationalTaskValidatorsTest {

    private OperationalTaskValidators operationalTaskValidators;

    @Mock
    private DataDefinition operationalTaskDD;

    @Mock
    private FieldDefinition nameFieldDefinition, startDateFieldDefinition, finishDateFieldDefinition, orderFieldDefinition,
            actualStaffFieldDefinition;

    @Mock
    private Entity operationalTask, order, technology, technologyOperationComponent, parent, child, workstation;

    @Mock
    private OperationalTasksService operationalTasksService;

    @Before
    public void init() {
        operationalTaskValidators = new OperationalTaskValidators();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(operationalTaskValidators, "operationalTasksService", operationalTasksService);

        given(operationalTaskDD.getField(OperationalTaskFields.NAME)).willReturn(nameFieldDefinition);
        given(operationalTaskDD.getField(OperationalTaskFields.START_DATE)).willReturn(startDateFieldDefinition);
        given(operationalTaskDD.getField(OperationalTaskFields.FINISH_DATE)).willReturn(finishDateFieldDefinition);
        given(operationalTaskDD.getField(OperationalTaskFields.ORDER)).willReturn(orderFieldDefinition);
        given(operationalTaskDD.getField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(actualStaffFieldDefinition);
    }

    @Test
    public void shouldDatesBeInCorrectOrderWhenFinishDateIsAfterStartDate() {
        // given
        DateTime now = DateTime.now();

        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());

        // when
        boolean result = operationalTaskValidators.datesAreInCorrectOrder(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldDatesNotBeInCorrectOrderWhenFinishDateIsBeforeStartDate() {
        // given
        DateTime now = DateTime.now();

        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.minusHours(1).toDate());

        // when
        boolean result = operationalTaskValidators.datesAreInCorrectOrder(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(startDateFieldDefinition, "orders.operationalTask.error.finishDateIsEarlier");
        verify(operationalTask).addError(finishDateFieldDefinition, "orders.operationalTask.error.finishDateIsEarlier");
    }

    @Test
    public void shouldOnValidateFailWhenNameIsBlankForOtherCaseType() {
        // given
        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubStringField(operationalTask, OperationalTaskFields.NAME, "   ");

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(nameFieldDefinition, "orders.operationalTask.error.nameIsBlank");
    }

    @Test
    public void shouldOnValidateFailWhenOrderHasNoTechnology() {
        // given
        DateTime now = DateTime.now();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubStringField(operationalTask, OperationalTaskFields.NAME, "some name");
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubBelongsToField(order, OrderFields.TECHNOLOGY, null);

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(orderFieldDefinition, "orders.operationalTask.order.error.technologyIsNull");
    }

    @Test
    public void shouldOnValidatePassForCorrectOtherCaseTask() {
        // given
        DateTime now = DateTime.now();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubStringField(operationalTask, OperationalTaskFields.NAME, "some name");
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, null);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT, null);
        stubIntegerField(operationalTask, OperationalTaskFields.ACTUAL_STAFF, null);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(
                OperationalTaskType.OTHER_CASE.getStringValue())).willReturn(false);

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldOnValidateFailWhenActualStaffIsLowerThanMinStaff() {
        // given
        DateTime now = DateTime.now();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubStringField(operationalTask, OperationalTaskFields.NAME, "some name");
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, null);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, null);
        stubIntegerField(operationalTask, OperationalTaskFields.ACTUAL_STAFF, 1);
        stubIntegerField(technologyOperationComponent, TechnologyOperationComponentFieldsTNFO.MIN_STAFF, 2);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(
                OperationalTaskType.OTHER_CASE.getStringValue())).willReturn(false);

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(actualStaffFieldDefinition,
                "orders.operationalTask.error.minStaffBiggerThanActualStaff");
    }

    @Test
    public void shouldOnValidateFailWhenActualStaffIsNotMultipleOfMinStaff() {
        // given
        DateTime now = DateTime.now();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubStringField(operationalTask, OperationalTaskFields.NAME, "some name");
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, null);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, null);
        stubIntegerField(operationalTask, OperationalTaskFields.ACTUAL_STAFF, 3);
        stubIntegerField(technologyOperationComponent, TechnologyOperationComponentFieldsTNFO.MIN_STAFF, 2);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(
                OperationalTaskType.OTHER_CASE.getStringValue())).willReturn(false);

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(actualStaffFieldDefinition,
                "orders.operationalTask.error.actualStaffMustBeMultipleMinStaff", "2");
    }

    @Test
    public void shouldDatesBeCorrectWhenThereIsNoTechnologyOperationComponent() {
        // given
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT, null);

        // when
        boolean result = operationalTaskValidators.datesAreCorrect(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldDatesNotBeCorrectWhenParentStartsBeforeTaskStartDate() {
        // given
        DateTime now = DateTime.now();

        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, workstation);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());

        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.PARENT, technology);

        stubBelongsToField(parent, OperationalTaskFields.WORKSTATION, workstation);
        stubDateField(parent, OperationalTaskFields.START_DATE, now.minusHours(1).toDate());

        given(operationalTasksService.getParent(technologyOperationComponent, order)).willReturn(parent);

        // when
        boolean result = operationalTaskValidators.datesAreCorrect(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(startDateFieldDefinition, "orders.operationalTask.error.inappropriateStartDateNext");
    }

    @Test
    public void shouldDatesNotBeCorrectWhenParentFinishesBeforeTaskFinishDate() {
        // given
        DateTime now = DateTime.now();

        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, workstation);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(2).toDate());

        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.PARENT, technology);

        stubBelongsToField(parent, OperationalTaskFields.WORKSTATION, workstation);
        stubDateField(parent, OperationalTaskFields.START_DATE, now.plusHours(1).toDate());
        stubDateField(parent, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());

        given(operationalTasksService.getParent(technologyOperationComponent, order)).willReturn(parent);

        // when
        boolean result = operationalTaskValidators.datesAreCorrect(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(finishDateFieldDefinition, "orders.operationalTask.error.inappropriateFinishDateNext");
    }

    @Test
    public void shouldDatesNotBeCorrectWhenChildStartsAfterTaskStartDate() {
        // given
        DateTime now = DateTime.now();

        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, workstation);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(2).toDate());

        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.PARENT, null);

        stubBelongsToField(child, OperationalTaskFields.WORKSTATION, workstation);
        stubDateField(child, OperationalTaskFields.START_DATE, now.plusHours(1).toDate());

        given(operationalTasksService.getChildren(technologyOperationComponent, order)).willReturn(Lists.newArrayList(child));

        // when
        boolean result = operationalTaskValidators.datesAreCorrect(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(startDateFieldDefinition,
                "orders.operationalTask.error.inappropriateStartDatePrevious");
    }

    @Test
    public void shouldDatesBeCorrectWhenChildrenFitWithinTaskDates() {
        // given
        DateTime now = DateTime.now();

        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT,
                technologyOperationComponent);
        stubBelongsToField(operationalTask, OperationalTaskFields.WORKSTATION, workstation);
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, order);
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(2).toDate());

        stubBelongsToField(technologyOperationComponent, TechnologyOperationComponentFields.PARENT, null);

        stubBelongsToField(child, OperationalTaskFields.WORKSTATION, workstation);
        stubDateField(child, OperationalTaskFields.START_DATE, now.minusHours(1).toDate());
        stubDateField(child, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());

        given(operationalTasksService.getChildren(technologyOperationComponent, order)).willReturn(Lists.newArrayList(child));

        // when
        boolean result = operationalTaskValidators.datesAreCorrect(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }
}
