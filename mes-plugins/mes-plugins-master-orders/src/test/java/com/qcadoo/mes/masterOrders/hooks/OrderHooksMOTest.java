package com.qcadoo.mes.masterOrders.hooks;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.masterOrders.constants.MasterOrderFields;
import com.qcadoo.mes.masterOrders.constants.OrderFieldsMO;
import com.qcadoo.mes.orders.constants.OrderFields;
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
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class OrderHooksMOTest {

    private static final String L_SET_MASTER_ORDER_DATE_PARAMETER = "setMasterOrderDateBasedOnOrderDates";

    private OrderHooksMO orderHooksMO;

    @Mock
    private ParameterService parameterService;

    @Mock
    private DataDefinition orderDD, masterOrderDD;

    @Mock
    private Entity order, otherOrder, masterOrder, parameter;

    @Before
    public void init() {
        orderHooksMO = new OrderHooksMO();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(orderHooksMO, "parameterService", parameterService);

        given(parameterService.getParameter()).willReturn(parameter);
    }

    @Test
    public void shouldOnDeleteReturnTrueWhenParameterIsNotSet() {
        // given
        given(parameter.getBooleanField(L_SET_MASTER_ORDER_DATE_PARAMETER)).willReturn(false);

        // when
        boolean result = orderHooksMO.onDelete(orderDD, order);

        // then
        assertTrue(result);
        verify(order, never()).getBelongsToField(OrderFieldsMO.MASTER_ORDER);
    }

    @Test
    public void shouldOnDeleteReturnTrueWhenMasterOrderIsNull() {
        // given
        given(parameter.getBooleanField(L_SET_MASTER_ORDER_DATE_PARAMETER)).willReturn(true);
        stubBelongsToField(order, OrderFieldsMO.MASTER_ORDER, null);

        // when
        boolean result = orderHooksMO.onDelete(orderDD, order);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldOnDeleteClearMasterOrderDatesWhenRemainingOrdersHaveNoDates() {
        // given
        given(parameter.getBooleanField(L_SET_MASTER_ORDER_DATE_PARAMETER)).willReturn(true);

        stubBelongsToField(order, OrderFieldsMO.MASTER_ORDER, masterOrder);
        given(order.getId()).willReturn(1L);

        given(otherOrder.getId()).willReturn(2L);
        stubDateField(otherOrder, OrderFields.START_DATE, null);
        stubDateField(otherOrder, OrderFields.FINISH_DATE, null);

        stubHasManyField(masterOrder, MasterOrderFields.ORDERS,
                EntityListMock.create(Lists.newArrayList(otherOrder)));
        stubDateField(masterOrder, MasterOrderFields.START_DATE, new Date());
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, new Date());
        given(masterOrder.getDataDefinition()).willReturn(masterOrderDD);

        // when
        boolean result = orderHooksMO.onDelete(orderDD, order);

        // then
        assertTrue(result);
        verify(masterOrder).setField(MasterOrderFields.START_DATE, null);
        verify(masterOrder).setField(MasterOrderFields.FINISH_DATE, null);
        verify(masterOrderDD).fastSave(masterOrder);
    }

    @Test
    public void shouldOnDeleteRecalculateMasterOrderDatesFromRemainingOrders() {
        // given
        DateTime now = DateTime.now();
        Date start = now.toDate();
        Date finish = now.plusDays(2).toDate();

        given(parameter.getBooleanField(L_SET_MASTER_ORDER_DATE_PARAMETER)).willReturn(true);

        stubBelongsToField(order, OrderFieldsMO.MASTER_ORDER, masterOrder);
        given(order.getId()).willReturn(1L);

        given(otherOrder.getId()).willReturn(2L);
        stubDateField(otherOrder, OrderFields.START_DATE, start);
        stubDateField(otherOrder, OrderFields.FINISH_DATE, finish);

        stubHasManyField(masterOrder, MasterOrderFields.ORDERS,
                EntityListMock.create(Lists.newArrayList(otherOrder)));
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);
        given(masterOrder.getDataDefinition()).willReturn(masterOrderDD);

        // when
        boolean result = orderHooksMO.onDelete(orderDD, order);

        // then
        assertTrue(result);
        verify(masterOrder).setField(MasterOrderFields.START_DATE, start);
        verify(masterOrder).setField(MasterOrderFields.FINISH_DATE, finish);
        verify(masterOrderDD).fastSave(masterOrder);
    }

    @Test
    public void shouldOnDeleteNotSaveMasterOrderWhenDatesDidNotChange() {
        // given
        DateTime now = DateTime.now();
        Date start = now.toDate();
        Date finish = now.plusDays(2).toDate();

        given(parameter.getBooleanField(L_SET_MASTER_ORDER_DATE_PARAMETER)).willReturn(true);

        stubBelongsToField(order, OrderFieldsMO.MASTER_ORDER, masterOrder);
        given(order.getId()).willReturn(1L);

        given(otherOrder.getId()).willReturn(2L);
        stubDateField(otherOrder, OrderFields.START_DATE, start);
        stubDateField(otherOrder, OrderFields.FINISH_DATE, finish);

        stubHasManyField(masterOrder, MasterOrderFields.ORDERS,
                EntityListMock.create(Lists.newArrayList(otherOrder)));
        stubDateField(masterOrder, MasterOrderFields.START_DATE, start);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, finish);
        given(masterOrder.getDataDefinition()).willReturn(masterOrderDD);

        // when
        boolean result = orderHooksMO.onDelete(orderDD, order);

        // then
        assertTrue(result);
        verify(masterOrderDD, never()).fastSave(masterOrder);
    }
}
