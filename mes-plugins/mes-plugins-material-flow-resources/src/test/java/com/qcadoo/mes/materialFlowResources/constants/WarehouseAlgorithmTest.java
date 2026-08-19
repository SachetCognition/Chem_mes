package com.qcadoo.mes.materialFlowResources.constants;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class WarehouseAlgorithmTest {

    @Test
    public void shouldParseStringValues() {
        assertEquals(WarehouseAlgorithm.FIFO, WarehouseAlgorithm.parseString("01fifo"));
        assertEquals(WarehouseAlgorithm.LIFO, WarehouseAlgorithm.parseString("02lifo"));
        assertEquals(WarehouseAlgorithm.FEFO, WarehouseAlgorithm.parseString("03fefo"));
        assertEquals(WarehouseAlgorithm.LEFO, WarehouseAlgorithm.parseString("04lefo"));
    }

    @Test
    public void shouldParseIgnoringCase() {
        assertEquals(WarehouseAlgorithm.LIFO, WarehouseAlgorithm.parseString("02LIFO"));
        assertEquals(WarehouseAlgorithm.FEFO, WarehouseAlgorithm.parseString("03FEFO"));
    }

    @Test
    public void shouldFallBackToFifoForUnknownOrNullValue() {
        assertEquals(WarehouseAlgorithm.FIFO, WarehouseAlgorithm.parseString("unknown"));
        assertEquals(WarehouseAlgorithm.FIFO, WarehouseAlgorithm.parseString(null));
        assertEquals(WarehouseAlgorithm.FIFO, WarehouseAlgorithm.parseString(""));
    }

    @Test
    public void shouldReturnStringValues() {
        assertEquals("01fifo", WarehouseAlgorithm.FIFO.getStringValue());
        assertEquals("02lifo", WarehouseAlgorithm.LIFO.getStringValue());
        assertEquals("03fefo", WarehouseAlgorithm.FEFO.getStringValue());
        assertEquals("04lefo", WarehouseAlgorithm.LEFO.getStringValue());
    }

}
