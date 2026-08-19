package com.qcadoo.mes.productionScheduling.states;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.orders.constants.OrdersConstants;
import com.qcadoo.mes.orders.constants.ScheduleStateChangeFields;
import com.qcadoo.mes.orders.states.constants.ScheduleState;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;

public class ScheduleStateChangeDescriberTest {

    @InjectMocks
    private ScheduleStateChangeDescriber scheduleStateChangeDescriber;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private DataDefinition scheduleStateChangeDD, scheduleDD;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_SCHEDULE_STATE_CHANGE))
                .willReturn(scheduleStateChangeDD);
        given(dataDefinitionService.get(OrdersConstants.PLUGIN_IDENTIFIER, OrdersConstants.MODEL_SCHEDULE))
                .willReturn(scheduleDD);
    }

    @Test
    public void shouldReturnScheduleStateChangeDataDefinition() {
        assertEquals(scheduleStateChangeDD, scheduleStateChangeDescriber.getDataDefinition());
    }

    @Test
    public void shouldReturnScheduleOwnerDataDefinition() {
        assertEquals(scheduleDD, scheduleStateChangeDescriber.getOwnerDataDefinition());
    }

    @Test
    public void shouldReturnScheduleOwnerFieldName() {
        assertEquals(ScheduleStateChangeFields.SCHEDULE, scheduleStateChangeDescriber.getOwnerFieldName());
    }

    @Test
    public void shouldParseStateEnum() {
        assertEquals(ScheduleState.APPROVED, scheduleStateChangeDescriber.parseStateEnum("02approved"));
    }

}
