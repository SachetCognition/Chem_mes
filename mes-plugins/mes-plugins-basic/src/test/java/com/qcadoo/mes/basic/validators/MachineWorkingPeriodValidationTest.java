package com.qcadoo.mes.basic.validators;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;

import com.qcadoo.mes.basic.constants.MachineWorkingPeriodFields;
import com.qcadoo.mes.basic.constants.WorkstationFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

/**
 * Non-functional boundary tests for machine working period validation: equal dates, open-ended periods and dates on the edge of
 * "now".
 */
public class MachineWorkingPeriodValidationTest {

    private MachineWorkingPeriodValidators machineWorkingPeriodValidators;

    private DataDefinition dataDefinition;

    private FieldDefinition fieldDefinition;

    private Entity entity;

    @Before
    public void init() {
        machineWorkingPeriodValidators = new MachineWorkingPeriodValidators();

        dataDefinition = mock(DataDefinition.class);
        fieldDefinition = mock(FieldDefinition.class);
        when(dataDefinition.getField(anyString())).thenReturn(fieldDefinition);

        entity = mockEntity();
        Entity workstation = mockEntity(200L);
        stubBelongsToField(entity, MachineWorkingPeriodFields.WORKSTATION, workstation);
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Collections.<Entity> emptyList());
    }

    @Test
    public void shouldRejectStopDateEqualToLaunchDate() {
        Date date = DateTime.now().minusHours(1).toDate();
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, date);
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, date);

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.datesMachineWorkingPeriod");
    }

    @Test
    public void shouldAcceptOpenPeriodWithNullStopDate() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusMinutes(1).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, null);

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertTrue(result);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldRejectPeriodEntirelyInTheFuture() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().plusMinutes(5).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, DateTime.now().plusMinutes(10).toDate());

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.datesMachineWorkingPeriodInFuture");
    }

    @Test
    public void shouldAcceptVeryOldPeriod() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, new DateTime(1970, 1, 1, 0, 0).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, new DateTime(1970, 1, 2, 0, 0).toDate());

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertTrue(result);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

}
