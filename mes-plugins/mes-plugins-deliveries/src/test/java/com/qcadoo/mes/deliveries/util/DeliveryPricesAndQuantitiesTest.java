package com.qcadoo.mes.deliveries.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.contains;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.Before;
import org.junit.Test;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.model.api.search.SearchQueryBuilder;

public class DeliveryPricesAndQuantitiesTest {

    private static final long L_DELIVERY_ID = 10L;

    private Entity delivery;

    private DataDefinition dataDefinition;

    private NumberService numberService;

    @Before
    public void init() {
        delivery = mock(Entity.class);
        dataDefinition = mock(DataDefinition.class);
        numberService = mock(NumberService.class);

        when(delivery.getId()).thenReturn(L_DELIVERY_ID);
        when(delivery.getDataDefinition()).thenReturn(dataDefinition);

        when(numberService.setScaleWithDefaultMathContext(any(BigDecimal.class))).thenAnswer(new Answer<BigDecimal>() {

            @Override
            public BigDecimal answer(final InvocationOnMock invocation) {
                return (BigDecimal) invocation.getArguments()[0];
            }
        });
    }

    private void stubQueryResult(final String queryFragment, final BigDecimal sum) {
        SearchQueryBuilder queryBuilder = mock(SearchQueryBuilder.class);
        Entity result = mock(Entity.class);

        when(dataDefinition.find(contains(queryFragment))).thenReturn(queryBuilder);
        when(queryBuilder.setLong("deliveryId", L_DELIVERY_ID)).thenReturn(queryBuilder);
        when(queryBuilder.setMaxResults(1)).thenReturn(queryBuilder);
        when(queryBuilder.uniqueResult()).thenReturn(result);
        when(result.getDecimalField("sumResult")).thenReturn(sum);
    }

    private void stubAllQueries(final BigDecimal deliveredQuantity, final BigDecimal deliveredPrice,
            final BigDecimal orderedQuantity, final BigDecimal orderedPrice) {
        stubQueryResult("SUM(m.deliveredQuantity)", deliveredQuantity);
        stubQueryResult("SUM(m.totalPrice) as sumResult FROM #deliveries_deliveredProduct", deliveredPrice);
        stubQueryResult("SUM(m.orderedQuantity)", orderedQuantity);
        stubQueryResult("SUM(m.totalPrice) as sumResult FROM #deliveries_orderedProduct", orderedPrice);
    }

    @Test
    public void shouldReturnSummedQuantitiesAndPrices() {
        stubAllQueries(new BigDecimal("11"), new BigDecimal("22"), new BigDecimal("33"), new BigDecimal("44"));

        DeliveryPricesAndQuantities pricesAndQuantities = new DeliveryPricesAndQuantities(delivery, numberService);

        assertEquals(new BigDecimal("11"), pricesAndQuantities.getDeliveredCumulatedQuantity());
        assertEquals(new BigDecimal("22"), pricesAndQuantities.getDeliveredTotalPrice());
        assertEquals(new BigDecimal("33"), pricesAndQuantities.getOrderedCumulatedQuantity());
        assertEquals(new BigDecimal("44"), pricesAndQuantities.getOrderedTotalPrice());
    }

    @Test
    public void shouldConvertNullSumsToZero() {
        stubAllQueries(null, null, null, null);

        DeliveryPricesAndQuantities pricesAndQuantities = new DeliveryPricesAndQuantities(delivery, numberService);

        assertEquals(0, BigDecimal.ZERO.compareTo(pricesAndQuantities.getDeliveredCumulatedQuantity()));
        assertEquals(0, BigDecimal.ZERO.compareTo(pricesAndQuantities.getDeliveredTotalPrice()));
        assertEquals(0, BigDecimal.ZERO.compareTo(pricesAndQuantities.getOrderedCumulatedQuantity()));
        assertEquals(0, BigDecimal.ZERO.compareTo(pricesAndQuantities.getOrderedTotalPrice()));
    }

    @Test(expected = NullPointerException.class)
    public void shouldThrowExceptionForNullDelivery() {
        new DeliveryPricesAndQuantities(null, numberService);
    }

    @Test(expected = NullPointerException.class)
    public void shouldThrowExceptionForNullNumberService() {
        new DeliveryPricesAndQuantities(delivery, null);
    }

    @Test
    public void shouldBeEqualForSameDeliveryAndSums() {
        stubAllQueries(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);

        DeliveryPricesAndQuantities first = new DeliveryPricesAndQuantities(delivery, numberService);
        DeliveryPricesAndQuantities second = new DeliveryPricesAndQuantities(delivery, numberService);

        assertTrue(first.equals(second));
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    public void shouldNotBeEqualToNullOrOtherType() {
        stubAllQueries(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);

        DeliveryPricesAndQuantities pricesAndQuantities = new DeliveryPricesAndQuantities(delivery, numberService);

        assertFalse(pricesAndQuantities.equals(null));
        assertFalse(pricesAndQuantities.equals("some string"));
        assertTrue(pricesAndQuantities.equals(pricesAndQuantities));
    }

}
