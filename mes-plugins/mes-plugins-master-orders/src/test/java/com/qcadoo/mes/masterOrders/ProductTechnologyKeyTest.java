package com.qcadoo.mes.masterOrders;

import com.qcadoo.mes.masterOrders.constants.MasterOrderProductFields;
import com.qcadoo.model.api.Entity;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubId;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class ProductTechnologyKeyTest {

    @Mock
    private Entity masterOrderProduct, otherMasterOrderProduct, product, technology;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        stubId(product, 100L);
        stubId(technology, 200L);
    }

    @Test
    public void shouldBuildKeyFromProductAndTechnology() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        // when
        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);

        // then
        assertEquals(Long.valueOf(100L), key.getProductId());
        assertSame(product, key.getProduct());
        assertEquals(Long.valueOf(200L), key.getTechnologyId());
        assertSame(technology, key.getTechnology());
    }

    @Test
    public void shouldBuildKeyWithNullTechnology() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, null);

        // when
        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);

        // then
        assertEquals(Long.valueOf(100L), key.getProductId());
        assertNull(key.getTechnologyId());
        assertNull(key.getTechnology());
    }

    @Test
    public void shouldKeysWithSameIdsBeEqual() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        stubBelongsToField(otherMasterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(otherMasterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        // when
        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);
        ProductTechnologyKey otherKey = new ProductTechnologyKey(otherMasterOrderProduct);

        // then
        assertEquals(key, otherKey);
        assertEquals(key.hashCode(), otherKey.hashCode());
    }

    @Test
    public void shouldKeysWithDifferentTechnologyNotBeEqual() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        stubBelongsToField(otherMasterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(otherMasterOrderProduct, MasterOrderProductFields.TECHNOLOGY, null);

        // when
        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);
        ProductTechnologyKey otherKey = new ProductTechnologyKey(otherMasterOrderProduct);

        // then
        assertFalse(key.equals(otherKey));
    }

    @Test
    public void shouldNotBeEqualToDifferentType() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);

        // then
        assertFalse(key.equals("not a key"));
        assertTrue(key.equals(key));
    }

    @Test
    public void shouldSettersOverrideValues() {
        // given
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.TECHNOLOGY, technology);

        ProductTechnologyKey key = new ProductTechnologyKey(masterOrderProduct);

        // when
        key.setProductId(300L);
        key.setTechnologyId(400L);
        key.setProduct(technology);
        key.setTechnology(product);

        // then
        assertEquals(Long.valueOf(300L), key.getProductId());
        assertEquals(Long.valueOf(400L), key.getTechnologyId());
        assertSame(technology, key.getProduct());
        assertSame(product, key.getTechnology());
    }
}
