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

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.constants.MachineWorkingPeriodFields;
import com.qcadoo.mes.basic.constants.WorkstationFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

public class MachineWorkingPeriodValidatorsTest {

    private MachineWorkingPeriodValidators machineWorkingPeriodValidators;

    private DataDefinition dataDefinition;

    private FieldDefinition fieldDefinition;

    private Entity entity;

    private Entity workstation;

    @Before
    public void init() {
        machineWorkingPeriodValidators = new MachineWorkingPeriodValidators();

        dataDefinition = mock(DataDefinition.class);
        fieldDefinition = mock(FieldDefinition.class);
        when(dataDefinition.getField(anyString())).thenReturn(fieldDefinition);

        entity = mockEntity();
        workstation = mockEntity(100L);
        stubBelongsToField(entity, MachineWorkingPeriodFields.WORKSTATION, workstation);
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Collections.<Entity> emptyList());
    }

    private Entity mockPeriod(final Long id, final Date launchDate, final Date stopDate) {
        Entity period = mockEntity(id);
        stubDateField(period, MachineWorkingPeriodFields.LAUNCH_DATE, launchDate);
        stubDateField(period, MachineWorkingPeriodFields.STOP_DATE, stopDate);
        return period;
    }

    @Test
    public void shouldPassForValidClosedPeriod() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(2).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, DateTime.now().minusHours(1).toDate());

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertTrue(result);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldFailWhenStopDateIsBeforeLaunchDate() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(1).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, DateTime.now().minusHours(2).toDate());

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.datesMachineWorkingPeriod");
    }

    @Test
    public void shouldFailWhenLaunchDateIsInFuture() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().plusDays(1).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, null);

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.datesMachineWorkingPeriodInFuture");
    }

    @Test
    public void shouldFailWhenStopDateIsInFuture() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(1).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, DateTime.now().plusDays(1).toDate());

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.datesMachineWorkingPeriodInFuture");
    }

    @Test
    public void shouldFailWhenAnotherOpenPeriodExists() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(1).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, null);

        Entity openPeriod = mockPeriod(5L, DateTime.now().minusHours(3).toDate(), null);
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Lists.newArrayList(openPeriod));

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.machineWorkingPeriodWithoutStopDateExists");
    }

    @Test
    public void shouldFailWhenPeriodWithSameLaunchDateExists() {
        Date launchDate = DateTime.now().minusHours(2).toDate();
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, launchDate);
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, DateTime.now().minusHours(1).toDate());

        Entity duplicatePeriod = mockPeriod(7L, launchDate, DateTime.now().minusMinutes(30).toDate());
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Lists.newArrayList(duplicatePeriod));

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.machineWorkingPeriodWithLaunchDateExists");
    }

    @Test
    public void shouldFailWhenPeriodWithSameStopDateExists() {
        Date stopDate = DateTime.now().minusHours(1).toDate();
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(2).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, stopDate);

        Entity duplicatePeriod = mockPeriod(9L, DateTime.now().minusHours(6).toDate(), stopDate);
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Lists.newArrayList(duplicatePeriod));

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.machineWorkingPeriodWithStopDateExists");
    }

    @Test
    public void shouldIgnorePeriodsOfSameEntityWhenEditing() {
        Date launchDate = DateTime.now().minusHours(2).toDate();
        Date stopDate = DateTime.now().minusHours(1).toDate();

        Entity editedEntity = mockPeriod(11L, launchDate, stopDate);
        stubBelongsToField(editedEntity, MachineWorkingPeriodFields.WORKSTATION, workstation);

        Entity samePeriodInDb = mockPeriod(11L, launchDate, stopDate);
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Lists.newArrayList(samePeriodInDb));

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, editedEntity);

        assertTrue(result);
        verify(editedEntity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldFailWhenOpenPeriodIsNotLast() {
        stubDateField(entity, MachineWorkingPeriodFields.LAUNCH_DATE, DateTime.now().minusHours(5).toDate());
        stubDateField(entity, MachineWorkingPeriodFields.STOP_DATE, null);

        Entity laterPeriod = mockPeriod(13L, DateTime.now().minusHours(2).toDate(), DateTime.now().minusHours(1).toDate());
        stubHasManyField(workstation, WorkstationFields.MACHINE_WORKING_PERIODS, Lists.newArrayList(laterPeriod));

        boolean result = machineWorkingPeriodValidators.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.validate.global.error.machineWorkingPeriodWithoutStopDateNotLast");
    }

}
