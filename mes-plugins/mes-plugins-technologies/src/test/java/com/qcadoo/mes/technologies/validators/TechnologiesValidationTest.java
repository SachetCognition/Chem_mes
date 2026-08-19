package com.qcadoo.mes.technologies.validators;

import com.qcadoo.mes.technologies.dto.OperationProductComponentEntityType;
import com.qcadoo.mes.technologies.dto.OperationProductComponentHolder;
import com.qcadoo.mes.technologies.dto.OperationProductComponentWithQuantityContainer;
import com.qcadoo.mes.technologies.dto.ProductMaterialType;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import org.apache.commons.lang3.StringUtils;
import org.junit.Test;

import java.math.BigDecimal;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Non-functional validation tests: null handling, boundary values, negative quantities and oversized inputs.
 */
public class TechnologiesValidationTest {

    private static final DataDefinition PRODUCT_DD = mockDataDefinition();

    private static final DataDefinition TOC_DD = mockDataDefinition();

    private OperationProductComponentHolder holder(final Long productId) {
        return new OperationProductComponentHolder(productId, 21L, PRODUCT_DD, TOC_DD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRejectNullOperationProductComponentOnPut() {
        // when
        new OperationProductComponentWithQuantityContainer().put((Entity) null, BigDecimal.ONE);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRejectNullOperationProductComponentOnGet() {
        // when
        new OperationProductComponentWithQuantityContainer().get((Entity) null);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRejectNullOperationProductComponentOnRemove() {
        // when
        new OperationProductComponentWithQuantityContainer().remove((Entity) null);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRejectNullOperationProductComponentOnContainsKey() {
        // when
        new OperationProductComponentWithQuantityContainer().containsKey((Entity) null);
    }

    @Test
    public void shouldKeepNegativeAndZeroQuantitiesAsProvided() {
        // given
        OperationProductComponentWithQuantityContainer container = new OperationProductComponentWithQuantityContainer();
        BigDecimal negativeQuantity = new BigDecimal("-123.456");

        // when
        container.put(holder(1L), negativeQuantity);
        container.put(holder(2L), BigDecimal.ZERO);

        // then
        assertEquals(negativeQuantity, container.get(holder(1L)));
        assertEquals(BigDecimal.ZERO, container.get(holder(2L)));
    }

    @Test
    public void shouldHandleVeryLargeQuantities() {
        // given
        OperationProductComponentWithQuantityContainer container = new OperationProductComponentWithQuantityContainer();
        BigDecimal hugeQuantity = new BigDecimal("9".concat(StringUtils.repeat("9", 100)));

        // when
        container.put(holder(1L), hugeQuantity);

        // then
        assertEquals(hugeQuantity, container.get(holder(1L)));
    }

    @Test
    public void shouldParseNullOrEmptyProductMaterialTypeAsNone() {
        // when & then
        assertEquals(ProductMaterialType.NONE, ProductMaterialType.parseString(null));
        assertEquals(ProductMaterialType.NONE, ProductMaterialType.parseString(""));
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectUnknownProductMaterialType() {
        // when
        ProductMaterialType.parseString("99unknown");
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectOversizedProductMaterialTypeString() {
        // when
        ProductMaterialType.parseString(StringUtils.repeat("x", 10000));
    }

    @Test
    public void shouldParseValidProductMaterialTypes() {
        // when & then
        assertEquals(ProductMaterialType.COMPONENT, ProductMaterialType.parseString("01component"));
        assertEquals(ProductMaterialType.INTERMEDIATE, ProductMaterialType.parseString("02intermediate"));
        assertEquals(ProductMaterialType.FINAL_PRODUCT, ProductMaterialType.parseString("03finalProduct"));
        assertEquals(ProductMaterialType.WASTE, ProductMaterialType.parseString("04waste"));
        assertEquals(ProductMaterialType.ADDITIONAL_FINAL_PRODUCT, ProductMaterialType.parseString("05additionalFinalProduct"));
    }

    @Test
    public void shouldParseValidEntityTypes() {
        // when & then
        assertEquals(OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT,
                OperationProductComponentEntityType.parseString("operationProductInComponent"));
        assertEquals(OperationProductComponentEntityType.OPERATION_PRODUCT_OUT_COMPONENT,
                OperationProductComponentEntityType.parseString("operationProductOutComponent"));
        assertTrue(StringUtils.isNotEmpty(
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT.getStringValue()));
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectUnknownEntityType() {
        // when
        OperationProductComponentEntityType.parseString("unknownComponentType");
    }

    @Test(expected = IllegalStateException.class)
    public void shouldRejectNullEntityType() {
        // when
        OperationProductComponentEntityType.parseString(null);
    }
}
