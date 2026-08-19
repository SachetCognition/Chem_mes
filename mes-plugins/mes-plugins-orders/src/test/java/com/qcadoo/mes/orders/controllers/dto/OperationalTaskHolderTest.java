package com.qcadoo.mes.orders.controllers.dto;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OperationalTaskHolderTest {

    private OperationalTaskHolder createHolder() {
        OperationalTaskHolder holder = new OperationalTaskHolder();
        holder.setId(1L);
        holder.setNumber("OT-001");
        holder.setName("task");
        holder.setDescription("description");
        holder.setState("01pending");
        holder.setType("01otherCase");
        holder.setPlannedQuantity(BigDecimal.TEN);
        holder.setUsedQuantity(BigDecimal.ONE);
        holder.setOrderNumber("ORD-001");
        holder.setWorkstationNumber("WS-01");
        holder.setProductNumber("PROD-01");
        holder.setProductName("product");
        holder.setProductUnit("szt");
        holder.setStaffName("John Smith");
        holder.setOrderProductNumber("PROD-02");
        holder.setOrderProductName("order product");
        holder.setOrderId(2L);
        holder.setDashboardShowForProduct("01number");
        holder.setDashboardShowDescription(true);
        holder.setProductionTrackingStaff("Jane Doe");
        return holder;
    }

    @Test
    public void shouldGettersReturnSetValues() {
        // when
        OperationalTaskHolder holder = createHolder();

        // then
        assertEquals(Long.valueOf(1L), holder.getId());
        assertEquals("OT-001", holder.getNumber());
        assertEquals("task", holder.getName());
        assertEquals("description", holder.getDescription());
        assertEquals("01pending", holder.getState());
        assertEquals("01otherCase", holder.getType());
        assertEquals(BigDecimal.TEN, holder.getPlannedQuantity());
        assertEquals(BigDecimal.ONE, holder.getUsedQuantity());
        assertEquals("ORD-001", holder.getOrderNumber());
        assertEquals("WS-01", holder.getWorkstationNumber());
        assertEquals("PROD-01", holder.getProductNumber());
        assertEquals("product", holder.getProductName());
        assertEquals("szt", holder.getProductUnit());
        assertEquals("John Smith", holder.getStaffName());
        assertEquals("PROD-02", holder.getOrderProductNumber());
        assertEquals("order product", holder.getOrderProductName());
        assertEquals(Long.valueOf(2L), holder.getOrderId());
        assertEquals("01number", holder.getDashboardShowForProduct());
        assertTrue(holder.isDashboardShowDescription());
        assertEquals("Jane Doe", holder.getProductionTrackingStaff());
    }

    @Test
    public void shouldEqualHoldersHaveSameHashCode() {
        // when
        OperationalTaskHolder holder = createHolder();
        OperationalTaskHolder otherHolder = createHolder();

        // then
        assertEquals(holder, otherHolder);
        assertEquals(holder.hashCode(), otherHolder.hashCode());
    }

    @Test
    public void shouldHoldersWithDifferentNumberNotBeEqual() {
        // given
        OperationalTaskHolder holder = createHolder();
        OperationalTaskHolder otherHolder = createHolder();

        // when
        otherHolder.setNumber("OT-002");

        // then
        assertFalse(holder.equals(otherHolder));
    }

    @Test
    public void shouldNotBeEqualToNullOrDifferentType() {
        // given
        OperationalTaskHolder holder = createHolder();

        // then
        assertFalse(holder.equals(null));
        assertFalse(holder.equals("string"));
        assertTrue(holder.equals(holder));
    }
}
