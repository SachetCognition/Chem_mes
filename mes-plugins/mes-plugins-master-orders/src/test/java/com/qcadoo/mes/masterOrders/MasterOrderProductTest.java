package com.qcadoo.mes.masterOrders;

import com.google.common.collect.Lists;
import com.qcadoo.model.api.Entity;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class MasterOrderProductTest {

    @Mock
    private Entity masterOrderProductEntity, product, technology, masterOrder, otherEntity;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void shouldBuildMasterOrderProductWithAllFields() {
        // given
        List<Entity> grouped = Lists.newArrayList(masterOrderProductEntity);

        // when
        MasterOrderProduct masterOrderProduct = MasterOrderProduct.newMasterOrderProduct()
                .createCollectiveOrders(true)
                .masterOrderProduct(masterOrderProductEntity)
                .groupedMasterOrderProduct(grouped)
                .product(product)
                .technology(technology)
                .masterOrder(masterOrder)
                .comments("some comments")
                .quantityRemainingToOrder(BigDecimal.TEN)
                .minStateQuantity(BigDecimal.ONE)
                .build();

        // then
        assertTrue(masterOrderProduct.isCreateCollectiveOrders());
        assertSame(masterOrderProductEntity, masterOrderProduct.getMasterOrderProduct());
        assertSame(grouped, masterOrderProduct.getGroupedMasterOrderProduct());
        assertSame(product, masterOrderProduct.getProduct());
        assertSame(technology, masterOrderProduct.getTechnology());
        assertSame(masterOrder, masterOrderProduct.getMasterOrder());
        assertEquals("some comments", masterOrderProduct.getComments());
        assertEquals(BigDecimal.TEN, masterOrderProduct.getQuantityRemainingToOrder());
        assertEquals(BigDecimal.ONE, masterOrderProduct.getMinStateQuantity());
    }

    @Test
    public void shouldBuildEmptyMasterOrderProduct() {
        // when
        MasterOrderProduct masterOrderProduct = MasterOrderProduct.newMasterOrderProduct().build();

        // then
        assertFalse(masterOrderProduct.isCreateCollectiveOrders());
        assertEquals(null, masterOrderProduct.getMasterOrderProduct());
        assertEquals(null, masterOrderProduct.getProduct());
        assertEquals(null, masterOrderProduct.getTechnology());
        assertEquals(null, masterOrderProduct.getMasterOrder());
        assertEquals(null, masterOrderProduct.getComments());
        assertEquals(null, masterOrderProduct.getQuantityRemainingToOrder());
        assertEquals(null, masterOrderProduct.getMinStateQuantity());
    }

    @Test
    public void shouldSettersOverrideBuiltValues() {
        // given
        MasterOrderProduct masterOrderProduct = MasterOrderProduct.newMasterOrderProduct()
                .createCollectiveOrders(false)
                .product(product)
                .build();

        // when
        masterOrderProduct.setCreateCollectiveOrders(true);
        masterOrderProduct.setProduct(otherEntity);
        masterOrderProduct.setTechnology(technology);
        masterOrderProduct.setMasterOrder(masterOrder);
        masterOrderProduct.setMasterOrderProduct(masterOrderProductEntity);
        masterOrderProduct.setGroupedMasterOrderProduct(Lists.newArrayList(otherEntity));
        masterOrderProduct.setComments("updated");
        masterOrderProduct.setQuantityRemainingToOrder(new BigDecimal("2.5"));
        masterOrderProduct.setMinStateQuantity(new BigDecimal("0.5"));

        // then
        assertTrue(masterOrderProduct.isCreateCollectiveOrders());
        assertSame(otherEntity, masterOrderProduct.getProduct());
        assertSame(technology, masterOrderProduct.getTechnology());
        assertSame(masterOrder, masterOrderProduct.getMasterOrder());
        assertSame(masterOrderProductEntity, masterOrderProduct.getMasterOrderProduct());
        assertEquals(1, masterOrderProduct.getGroupedMasterOrderProduct().size());
        assertEquals("updated", masterOrderProduct.getComments());
        assertEquals(new BigDecimal("2.5"), masterOrderProduct.getQuantityRemainingToOrder());
        assertEquals(new BigDecimal("0.5"), masterOrderProduct.getMinStateQuantity());
    }
}
