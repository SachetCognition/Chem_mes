package com.qcadoo.mes.productionScheduling.hooks;

import static org.mockito.Mockito.verify;

import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.orders.util.OrderDetailsRibbonHelper;
import com.qcadoo.view.api.ViewDefinitionState;

public class OrderDetailsHooksPSTest {

    @InjectMocks
    private OrderDetailsHooksPS orderDetailsHooksPS;

    @Mock
    private OrderDetailsRibbonHelper orderDetailsRibbonHelper;

    @Mock
    private ViewDefinitionState view;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void shouldEnableOperationDurationButtonOnBeforeRender() {
        // when
        orderDetailsHooksPS.onBeforeRender(view);

        // then
        verify(orderDetailsRibbonHelper).setButtonEnabled(view, "operationDuration", "operationDuration",
                OrderDetailsRibbonHelper.HAS_CHECKED_OR_ACCEPTED_TECHNOLOGY,
                Optional.of("orders.ribbon.message.mustChangeTechnologyState"));
    }

}
