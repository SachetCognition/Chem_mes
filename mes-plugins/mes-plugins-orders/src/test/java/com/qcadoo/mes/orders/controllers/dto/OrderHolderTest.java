package com.qcadoo.mes.orders.controllers.dto;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderHolderTest {

    private OrderHolder createHolder() {
        OrderHolder holder = new OrderHolder();
        holder.setId(1L);
        holder.setNumber("ORD-001");
        holder.setName("order");
        holder.setState("01pending");
        holder.setTypeOfProductionRecording("02cumulated");
        holder.setProductionLineNumber("LINE-01");
        holder.setPlannedQuantity(BigDecimal.TEN);
        holder.setDoneQuantity(BigDecimal.ONE);
        holder.setMasterOrderNumber("MO-001");
        holder.setProductNumber("PROD-01");
        holder.setProductUnit("szt");
        holder.setCompanyName("company");
        holder.setAddressNumber("ADDR-01");
        holder.setReportedProductionQuantity(BigDecimal.valueOf(5));
        holder.setDescription("description");
        holder.setDashboardShowDescription(true);
        holder.setDashboardShowForProduct("01number");
        holder.setProductName("product");
        holder.setOrderCategory("category");
        holder.setMasterOrderQuantity(BigDecimal.valueOf(7));
        holder.setDeadline("2024-01-01");
        holder.setProductionTrackingStaff("Jane Doe");
        return holder;
    }

    @Test
    public void shouldGettersReturnSetValues() {
        // when
        OrderHolder holder = createHolder();

        // then
        assertEquals(Long.valueOf(1L), holder.getId());
        assertEquals("ORD-001", holder.getNumber());
        assertEquals("order", holder.getName());
        assertEquals("01pending", holder.getState());
        assertEquals("02cumulated", holder.getTypeOfProductionRecording());
        assertEquals("LINE-01", holder.getProductionLineNumber());
        assertEquals(BigDecimal.TEN, holder.getPlannedQuantity());
        assertEquals(BigDecimal.ONE, holder.getDoneQuantity());
        assertEquals("MO-001", holder.getMasterOrderNumber());
        assertEquals("PROD-01", holder.getProductNumber());
        assertEquals("szt", holder.getProductUnit());
        assertEquals("company", holder.getCompanyName());
        assertEquals("ADDR-01", holder.getAddressNumber());
        assertEquals(BigDecimal.valueOf(5), holder.getReportedProductionQuantity());
        assertEquals("description", holder.getDescription());
        assertTrue(holder.isDashboardShowDescription());
        assertEquals("01number", holder.getDashboardShowForProduct());
        assertEquals("product", holder.getProductName());
        assertEquals("category", holder.getOrderCategory());
        assertEquals(BigDecimal.valueOf(7), holder.getMasterOrderQuantity());
        assertEquals("2024-01-01", holder.getDeadline());
        assertEquals("Jane Doe", holder.getProductionTrackingStaff());
    }

    @Test
    public void shouldEqualHoldersHaveSameHashCode() {
        // when
        OrderHolder holder = createHolder();
        OrderHolder otherHolder = createHolder();

        // then
        assertEquals(holder, otherHolder);
        assertEquals(holder.hashCode(), otherHolder.hashCode());
    }

    @Test
    public void shouldHoldersWithDifferentNumberNotBeEqual() {
        // given
        OrderHolder holder = createHolder();
        OrderHolder otherHolder = createHolder();

        // when
        otherHolder.setNumber("ORD-002");

        // then
        assertFalse(holder.equals(otherHolder));
    }

    @Test
    public void shouldNotBeEqualToNullOrDifferentType() {
        // given
        OrderHolder holder = createHolder();

        // then
        assertFalse(holder.equals(null));
        assertFalse(holder.equals("string"));
        assertTrue(holder.equals(holder));
    }
}
