package com.qcadoo.mes.materialFlowResources.constants;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import org.junit.Test;

import com.qcadoo.model.api.Entity;

public class ProductsToUpdateTest {

    @Test
    public void shouldParseStringValues() {
        assertEquals(ProductsToUpdate.ALL, ProductsToUpdate.parseString("01all"));
        assertEquals(ProductsToUpdate.SELECTED, ProductsToUpdate.parseString("02selected"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForUnknownValue() {
        ProductsToUpdate.parseString("03other");
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullEntity() {
        ProductsToUpdate.of(null);
    }

    @Test
    public void shouldGetProductsToUpdateOfEntity() {
        // given
        Entity entity = mock(Entity.class);
        given(entity.getStringField(CostNormsGeneratorFields.PRODUCTS_TO_UPDATE)).willReturn("01all");

        // when
        ProductsToUpdate result = ProductsToUpdate.of(entity);

        // then
        assertEquals(ProductsToUpdate.ALL, result);
    }

    @Test
    public void shouldReturnStringValues() {
        assertEquals("01all", ProductsToUpdate.ALL.getStringValue());
        assertEquals("02selected", ProductsToUpdate.SELECTED.getStringValue());
    }

}
