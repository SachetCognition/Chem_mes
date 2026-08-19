package com.qcadoo.mes.materialFlowResources.print.helper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.Date;

import org.junit.Test;

public class ResourceTest {

    private ResourceDto buildDto() {
        ResourceDto dto = new ResourceDto();
        dto.setId(1L);
        dto.setNumber("RES-1");
        dto.setQuantity(new BigDecimal("10"));
        dto.setPrice(new BigDecimal("2.50"));
        dto.setProductionDate(new Date(1600000000000L));
        dto.setExpirationDate(new Date(1700000000000L));
        dto.setQuantityInAdditionalUnit(new BigDecimal("5"));
        dto.setConversion(new BigDecimal("0.5"));
        dto.setAvailableQuantity(new BigDecimal("8"));
        dto.setReservedQuantity(new BigDecimal("2"));
        dto.setGivenUnit("kg");
        dto.setProductUnit("szt");
        dto.setStorageLocationId(31L);
        dto.setStorageLocationNumber("SL-1");
        dto.setProductId(41L);
        dto.setProductNumber("PROD-1");
        dto.setProductName("Product one");
        dto.setPalletNumberId(51L);
        dto.setPalletNumberNumber("PAL-1");
        dto.setBatch("BATCH-1");
        dto.setBatchId(61L);
        dto.setTypeOfLoadUnitId(71L);
        return dto;
    }

    @Test
    public void shouldCopyAllFieldsFromDto() {
        // given
        ResourceDto dto = buildDto();

        // when
        Resource resource = new Resource(dto);

        // then
        assertEquals(Long.valueOf(1L), resource.getId());
        assertEquals("RES-1", resource.getNumber());
        assertEquals(new BigDecimal("10"), resource.getQuantity());
        assertEquals(new BigDecimal("2.50"), resource.getPrice());
        assertEquals(new Date(1600000000000L), resource.getProductionDate());
        assertEquals(new Date(1700000000000L), resource.getExpirationDate());
        assertEquals(new BigDecimal("5"), resource.getQuantityInAdditionalUnit());
        assertEquals(new BigDecimal("0.5"), resource.getConversion());
        assertEquals(new BigDecimal("8"), resource.getAvailableQuantity());
        assertEquals(new BigDecimal("2"), resource.getReservedQuantity());
        assertEquals("kg", resource.getGivenUnit());
        assertEquals("szt", resource.getProductUnit());
        assertEquals(Long.valueOf(31L), resource.getStorageLocationId());
        assertEquals("SL-1", resource.getStorageLocationNumber());
        assertEquals(Long.valueOf(41L), resource.getProductId());
        assertEquals("PROD-1", resource.getProductNumber());
        assertEquals("Product one", resource.getProductName());
        assertEquals(Long.valueOf(51L), resource.getPalletNumberId());
        assertEquals("PAL-1", resource.getPalletNumberNumber());
        assertEquals("BATCH-1", resource.getBatch());
        assertEquals(Long.valueOf(61L), resource.getBatchId());
        assertEquals(Long.valueOf(71L), resource.getTypeOfLoadUnitId());
    }

    @Test
    public void shouldUpdateValuesThroughSetters() {
        // given
        Resource resource = new Resource(buildDto());

        // when
        resource.setNumber("RES-2");
        resource.setQuantity(new BigDecimal("99"));
        resource.setAvailableQuantity(new BigDecimal("77"));
        resource.setReservedQuantity(new BigDecimal("22"));
        resource.setPrice(new BigDecimal("3.14"));
        resource.setGivenUnit("t");
        resource.setProductUnit("kg");
        resource.setProductName("Other");
        resource.setStorageLocationNumber("SL-2");
        resource.setPalletNumberNumber("PAL-2");

        // then
        assertEquals("RES-2", resource.getNumber());
        assertEquals(new BigDecimal("99"), resource.getQuantity());
        assertEquals(new BigDecimal("77"), resource.getAvailableQuantity());
        assertEquals(new BigDecimal("22"), resource.getReservedQuantity());
        assertEquals(new BigDecimal("3.14"), resource.getPrice());
        assertEquals("t", resource.getGivenUnit());
        assertEquals("kg", resource.getProductUnit());
        assertEquals("Other", resource.getProductName());
        assertEquals("SL-2", resource.getStorageLocationNumber());
        assertEquals("PAL-2", resource.getPalletNumberNumber());
    }

    @Test
    public void shouldBeEqualWhenKeyFieldsMatch() {
        // given
        Resource first = new Resource(buildDto());
        Resource second = new Resource(buildDto());

        // when
        second.setQuantity(new BigDecimal("12345"));

        // then equals only considers key fields (batch, dates, ids)
        assertTrue(first.equals(second));
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    public void shouldNotBeEqualWhenKeyFieldDiffers() {
        // given
        Resource first = new Resource(buildDto());
        Resource second = new Resource(buildDto());

        // when
        second.setBatch("OTHER-BATCH");

        // then
        assertFalse(first.equals(second));
    }

    @Test
    public void shouldNotBeEqualToOtherTypes() {
        // given
        Resource resource = new Resource(buildDto());

        // then
        assertFalse(resource.equals(null));
        assertFalse(resource.equals("resource"));
        assertTrue(resource.equals(resource));
    }

}
