package com.qcadoo.mes.materialFlowResources.print.helper;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;

import org.junit.Test;

public class PositionTest {

    @Test
    public void shouldReturnConstructorValues() {
        // when
        Position position = new Position("1", 2L, "SL-1", "pallet", "PAL-1", new BigDecimal("10"), "Product one", "szt",
                "BATCH-1");

        // then
        assertEquals("1", position.getIndex());
        assertEquals(Long.valueOf(2L), position.getProduct());
        assertEquals("SL-1", position.getStorageLocation());
        assertEquals("pallet", position.getTypeOfLoadUnit());
        assertEquals("PAL-1", position.getPalletNumber());
        assertEquals(new BigDecimal("10"), position.getQuantity());
        assertEquals("Product one", position.getProductName());
        assertEquals("szt", position.getUnit());
        assertEquals("BATCH-1", position.getBatch());
    }

    @Test
    public void shouldUpdateQuantity() {
        // given
        Position position = new Position("1", 2L, "SL-1", "pallet", "PAL-1", new BigDecimal("10"), "Product one", "szt",
                "BATCH-1");

        // when
        position.setQuantity(new BigDecimal("42"));

        // then
        assertEquals(new BigDecimal("42"), position.getQuantity());
    }

}
