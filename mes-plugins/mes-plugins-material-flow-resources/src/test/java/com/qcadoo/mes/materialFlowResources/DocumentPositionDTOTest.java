package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

import org.junit.Test;

import com.google.common.collect.Maps;

public class DocumentPositionDTOTest {

    private DocumentPositionDTO buildPosition() {
        DocumentPositionDTO position = new DocumentPositionDTO();
        position.setId(1L);
        position.setDocument(2L);
        position.setNumber(3);
        position.setProduct("PROD-01");
        position.setProductName("Product one");
        position.setQuantity(new BigDecimal("10.50"));
        position.setUnit("szt");
        position.setGivenquantity(new BigDecimal("21.00"));
        position.setGivenunit("kg");
        position.setConversion(new BigDecimal("2"));
        position.setExpirationDate(new Date(1700000000000L));
        position.setProductionDate(new Date(1600000000000L));
        position.setPalletNumber("PAL-01");
        position.setResourceNumber("RES-01");
        position.setPickingDate(new Date(1650000000000L));
        position.setPickingWorker("worker");
        position.setTypeOfLoadUnit("pallet");
        position.setStorageLocation("SL-01");
        position.setPrice(new BigDecimal("99.99"));
        position.setSellingPrice(new BigDecimal("120.00"));
        position.setBatch("BATCH-01");
        position.setBatchId(4L);
        position.setResource("RESOURCE");
        position.setWaste(Boolean.FALSE);
        position.setLastResource(Boolean.TRUE);
        return position;
    }

    @Test
    public void shouldReturnValuesSetOnFields() {
        // when
        DocumentPositionDTO position = buildPosition();

        // then
        assertEquals(Long.valueOf(1L), position.getId());
        assertEquals(Long.valueOf(2L), position.getDocument());
        assertEquals(Integer.valueOf(3), position.getNumber());
        assertEquals("PROD-01", position.getProduct());
        assertEquals("Product one", position.getProductName());
        assertEquals(new BigDecimal("10.50"), position.getQuantity());
        assertEquals("szt", position.getUnit());
        assertEquals(new BigDecimal("21.00"), position.getGivenquantity());
        assertEquals("kg", position.getGivenunit());
        assertEquals(new BigDecimal("2"), position.getConversion());
        assertEquals(new Date(1700000000000L), position.getExpirationDate());
        assertEquals(new Date(1600000000000L), position.getProductionDate());
        assertEquals("PAL-01", position.getPalletNumber());
        assertEquals("RES-01", position.getResourceNumber());
        assertEquals(new Date(1650000000000L), position.getPickingDate());
        assertEquals("worker", position.getPickingWorker());
        assertEquals("pallet", position.getTypeOfLoadUnit());
        assertEquals("SL-01", position.getStorageLocation());
        assertEquals(new BigDecimal("99.99"), position.getPrice());
        assertEquals(new BigDecimal("120.00"), position.getSellingPrice());
        assertEquals("BATCH-01", position.getBatch());
        assertEquals(Long.valueOf(4L), position.getBatchId());
        assertEquals("RESOURCE", position.getResource());
        assertEquals(Boolean.FALSE, position.isWaste());
        assertEquals(Boolean.TRUE, position.getLastResource());
    }

    @Test
    public void shouldStoreAttributes() {
        // given
        DocumentPositionDTO position = new DocumentPositionDTO();

        // then
        assertTrue(position.getAttrs().isEmpty());

        // when
        Map<String, Object> attrs = Maps.newHashMap();
        attrs.put("color", "red");
        position.setAttrs(attrs);

        // then
        assertEquals("red", position.getAttrs().get("color"));
    }

    @Test
    public void shouldBeEqualForSameFieldValues() {
        // given
        DocumentPositionDTO first = buildPosition();
        DocumentPositionDTO second = buildPosition();

        // then
        assertTrue(first.equals(second));
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    public void shouldNotBeEqualForDifferentFieldValues() {
        // given
        DocumentPositionDTO first = buildPosition();
        DocumentPositionDTO second = buildPosition();
        second.setQuantity(new BigDecimal("999"));

        // then
        assertFalse(first.equals(second));
    }

    @Test
    public void shouldNotBeEqualToNullOrOtherClass() {
        // given
        DocumentPositionDTO position = buildPosition();

        // then
        assertFalse(position.equals(null));
        assertFalse(position.equals("some string"));
    }

    @Test
    public void shouldBuildToStringWithFieldValues() {
        // given
        DocumentPositionDTO position = buildPosition();

        // when
        String result = position.toString();

        // then
        assertTrue(result.contains("PROD-01"));
        assertTrue(result.contains("10.50"));
        assertTrue(result.contains("PAL-01"));
    }

    @Test
    public void shouldReturnNullsForEmptyDto() {
        // given
        DocumentPositionDTO position = new DocumentPositionDTO();

        // then
        assertNull(position.getId());
        assertNull(position.getQuantity());
        assertNull(position.getExpirationDate());
        assertNull(position.isWaste());
    }

}
