package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

import org.junit.Test;

import com.google.common.collect.Maps;

public class ResourceDTOTest {

    @Test
    public void shouldReturnValuesSetOnFields() {
        // given
        ResourceDTO resource = new ResourceDTO();

        // when
        resource.setId(11L);
        resource.setNumber("RES-11");
        resource.setBatch("BATCH-1");
        resource.setBatchId(21L);
        resource.setQuantity(new BigDecimal("100.000"));
        resource.setQuantityInAdditionalUnit(new BigDecimal("50.00"));
        resource.setReservedQuantity(new BigDecimal("10"));
        resource.setAvailableQuantity(new BigDecimal("90"));
        resource.setPrice(new BigDecimal("12.30"));
        resource.setConversion(new BigDecimal("0.5"));
        resource.setGivenUnit("kg");
        resource.setUnit("szt");
        resource.setProduct("PROD-1");
        resource.setExpirationDate(new Date(1700000000000L));
        resource.setProductionDate(new Date(1600000000000L));
        resource.setStorageLocation("SL-1");
        resource.setPalletNumber("PAL-1");
        resource.setTypeOfLoadUnit("pallet");
        resource.setWaste(Boolean.TRUE);
        resource.setWasteString("yes");
        resource.setLastResource(Boolean.FALSE);
        resource.setLastResourceString("no");

        // then
        assertEquals(Long.valueOf(11L), resource.getId());
        assertEquals("RES-11", resource.getNumber());
        assertEquals("BATCH-1", resource.getBatch());
        assertEquals(Long.valueOf(21L), resource.getBatchId());
        assertEquals(new BigDecimal("100.000"), resource.getQuantity());
        assertEquals(new BigDecimal("50.00"), resource.getQuantityInAdditionalUnit());
        assertEquals(new BigDecimal("10"), resource.getReservedQuantity());
        assertEquals(new BigDecimal("90"), resource.getAvailableQuantity());
        assertEquals(new BigDecimal("12.30"), resource.getPrice());
        assertEquals(new BigDecimal("0.5"), resource.getConversion());
        assertEquals("kg", resource.getGivenUnit());
        assertEquals("szt", resource.getUnit());
        assertEquals("PROD-1", resource.getProduct());
        assertEquals(new Date(1700000000000L), resource.getExpirationDate());
        assertEquals(new Date(1600000000000L), resource.getProductionDate());
        assertEquals("SL-1", resource.getStorageLocation());
        assertEquals("PAL-1", resource.getPalletNumber());
        assertEquals("pallet", resource.getTypeOfLoadUnit());
        assertEquals(Boolean.TRUE, resource.isWaste());
        assertEquals("yes", resource.getWasteString());
        assertEquals(Boolean.FALSE, resource.getLastResource());
        assertEquals("no", resource.getLastResourceString());
    }

    @Test
    public void shouldStoreAttributes() {
        // given
        ResourceDTO resource = new ResourceDTO();

        // then
        assertTrue(resource.getAttrs().isEmpty());

        // when
        Map<String, Object> attrs = Maps.newHashMap();
        attrs.put("grade", "A");
        resource.setAttrs(attrs);

        // then
        assertEquals("A", resource.getAttrs().get("grade"));
    }

    @Test
    public void shouldReturnNullsForEmptyDto() {
        // given
        ResourceDTO resource = new ResourceDTO();

        // then
        assertNull(resource.getId());
        assertNull(resource.getQuantity());
        assertNull(resource.isWaste());
        assertNull(resource.getExpirationDate());
    }

}
