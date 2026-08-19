package com.qcadoo.mes.productionScheduling.listeners;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ViewDefinitionState;

public class OrderDetailsListenersPSTest {

    private OrderDetailsListenersPS orderDetailsListenersPS;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private ComponentState triggerState;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        orderDetailsListenersPS = new OrderDetailsListenersPS();
    }

    @Test
    public void shouldRedirectToOperationDurationDetailsWhenOrderIdIsPresent() {
        // given
        given(triggerState.getFieldValue()).willReturn(13L);

        // when
        orderDetailsListenersPS.redirectToOperationDurationDetailsInOrder(view, triggerState, new String[0]);

        // then
        verify(view).redirectTo("/page/productionScheduling/operationDurationDetailsInOrder.html?context={\"form.id\":\"13\"}",
                false, true);
    }

    @Test
    public void shouldNotRedirectWhenOrderIdIsNull() {
        // given
        given(triggerState.getFieldValue()).willReturn(null);

        // when
        orderDetailsListenersPS.redirectToOperationDurationDetailsInOrder(view, triggerState, new String[0]);

        // then
        verify(view, never()).redirectTo(Mockito.anyString(), Mockito.anyBoolean(), Mockito.anyBoolean());
    }

}
