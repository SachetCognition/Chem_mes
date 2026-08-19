package com.qcadoo.mes.productionScheduling.hooks;

import static org.mockito.Mockito.verify;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.newstates.StateExecutorService;
import com.qcadoo.mes.orders.states.constants.ScheduleStateStringValues;
import com.qcadoo.mes.productionScheduling.states.ScheduleServiceMarker;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;

public class ScheduleHooksPSTest {

    @InjectMocks
    private ScheduleHooksPS scheduleHooksPS;

    @Mock
    private StateExecutorService stateExecutorService;

    @Mock
    private DataDefinition scheduleDD;

    @Mock
    private Entity schedule;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void shouldBuildInitialStateOnCreate() {
        // when
        scheduleHooksPS.onCreate(scheduleDD, schedule);

        // then
        verify(stateExecutorService).buildInitial(ScheduleServiceMarker.class, schedule, ScheduleStateStringValues.DRAFT);
    }

    @Test
    public void shouldBuildInitialStateOnCopy() {
        // when
        scheduleHooksPS.onCopy(scheduleDD, schedule);

        // then
        verify(stateExecutorService).buildInitial(ScheduleServiceMarker.class, schedule, ScheduleStateStringValues.DRAFT);
    }

}
