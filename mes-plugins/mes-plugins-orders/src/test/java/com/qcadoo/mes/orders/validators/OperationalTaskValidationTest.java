package com.qcadoo.mes.orders.validators;

import com.qcadoo.mes.orders.OperationalTasksService;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.orders.constants.OperationalTaskType;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.apache.commons.lang3.StringUtils;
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

/**
 * Non-functional boundary tests: nulls, oversized strings and boundary values passed to operational task validation.
 */
public class OperationalTaskValidationTest {

    private OperationalTaskValidators operationalTaskValidators;

    @Mock
    private DataDefinition operationalTaskDD;

    @Mock
    private FieldDefinition nameFieldDefinition, startDateFieldDefinition, finishDateFieldDefinition;

    @Mock
    private Entity operationalTask;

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
    }

    private void stubValidOtherCaseTask() {
        DateTime now = DateTime.now();

        stubStringField(operationalTask, OperationalTaskFields.TYPE, OperationalTaskType.OTHER_CASE.getStringValue());
        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.plusHours(1).toDate());
        stubBelongsToField(operationalTask, OperationalTaskFields.ORDER, null);
        stubBelongsToField(operationalTask, OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT, null);
        stubIntegerField(operationalTask, OperationalTaskFields.ACTUAL_STAFF, null);

        given(operationalTasksService.isOperationalTaskTypeExecutionOperationInOrder(
                OperationalTaskType.OTHER_CASE.getStringValue())).willReturn(false);
    }

    @Test
    public void shouldFailValidationWhenNameIsNull() {
        // given
        stubValidOtherCaseTask();
        stubStringField(operationalTask, OperationalTaskFields.NAME, null);

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(nameFieldDefinition, "orders.operationalTask.error.nameIsBlank");
    }

    @Test
    public void shouldFailValidationWhenNameIsEmpty() {
        // given
        stubValidOtherCaseTask();
        stubStringField(operationalTask, OperationalTaskFields.NAME, "");

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(nameFieldDefinition, "orders.operationalTask.error.nameIsBlank");
    }

    @Test
    public void shouldPassValidationForOversizedName() {
        // given
        stubValidOtherCaseTask();
        stubStringField(operationalTask, OperationalTaskFields.NAME, StringUtils.repeat("x", 10000));

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldPassValidationForSingleCharacterName() {
        // given
        stubValidOtherCaseTask();
        stubStringField(operationalTask, OperationalTaskFields.NAME, "x");

        // when
        boolean result = operationalTaskValidators.onValidate(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldTreatEqualStartAndFinishDatesAsCorrectOrder() {
        // given
        DateTime now = DateTime.now();

        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.toDate());

        // when
        boolean result = operationalTaskValidators.datesAreInCorrectOrder(operationalTaskDD, operationalTask);

        // then
        assertTrue(result);
        verify(operationalTask, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldFailWhenFinishDateIsOneMillisecondBeforeStartDate() {
        // given
        DateTime now = DateTime.now();

        stubDateField(operationalTask, OperationalTaskFields.START_DATE, now.toDate());
        stubDateField(operationalTask, OperationalTaskFields.FINISH_DATE, now.minusMillis(1).toDate());

        // when
        boolean result = operationalTaskValidators.datesAreInCorrectOrder(operationalTaskDD, operationalTask);

        // then
        assertFalse(result);
        verify(operationalTask).addError(startDateFieldDefinition, "orders.operationalTask.error.finishDateIsEarlier");
        verify(operationalTask).addError(finishDateFieldDefinition, "orders.operationalTask.error.finishDateIsEarlier");
    }
}
