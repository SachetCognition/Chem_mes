package com.qcadoo.mes.technologies.dto;

import com.qcadoo.mes.technologies.constants.OperationProductInComponentFields;
import com.qcadoo.mes.technologies.constants.OperationProductOutComponentFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import org.junit.Before;
import org.junit.Test;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;

public class OperationProductComponentHolderTest {

    private static final String L_OPERATION_COMPONENT = "operationComponent";

    private DataDefinition opicDD;

    private DataDefinition opocDD;

    private DataDefinition productDD;

    private DataDefinition tocDD;

    private Entity product;

    private Entity toc;

    @Before
    public void setUp() {
        opicDD = mockDataDefinition();
        given(opicDD.getName()).willReturn("operationProductInComponent");

        opocDD = mockDataDefinition();
        given(opocDD.getName()).willReturn("operationProductOutComponent");

        productDD = mockDataDefinition();
        tocDD = mockDataDefinition();

        product = mockEntity(11L, productDD);
        toc = mockEntity(21L, tocDD);
    }

    private Entity mockOpic(final Long id) {
        Entity opic = mockEntity(id, opicDD);
        stubBelongsToField(opic, "product", product);
        stubBelongsToField(opic, L_OPERATION_COMPONENT, toc);
        return opic;
    }

    private Entity mockOpoc(final Long id, final boolean waste) {
        Entity opoc = mockEntity(id, opocDD);
        stubBelongsToField(opoc, "product", product);
        stubBelongsToField(opoc, L_OPERATION_COMPONENT, toc);
        stubBooleanField(opoc, OperationProductOutComponentFields.WASTE, waste);
        return opoc;
    }

    @Test
    public void shouldBuildHolderFromInComponent() {
        // given
        Entity opic = mockOpic(31L);
        Entity technologyInputProductType = mockEntity(41L, mockDataDefinition());
        stubBelongsToField(opic, OperationProductInComponentFields.TECHNOLOGY_INPUT_PRODUCT_TYPE,
                technologyInputProductType);
        Entity attribute = mockEntity(51L, mockDataDefinition());
        stubBelongsToField(opic, OperationProductInComponentFields.ATTRIBUTE, attribute);

        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(opic);

        // then
        assertEquals(Long.valueOf(11L), holder.getProductId());
        assertEquals(Long.valueOf(21L), holder.getTechnologyOperationComponentId());
        assertEquals(Long.valueOf(31L), holder.getOperationProductComponentId());
        assertEquals(OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT, holder.getEntityType());
        assertEquals(ProductMaterialType.NONE, holder.getProductMaterialType());
        assertFalse(holder.isWaste());
        assertNull(holder.getProductionCountingQuantityId());
        assertSame(productDD, holder.getProductDD());
        assertSame(tocDD, holder.getTechnologyOperationComponentDD());
        assertSame(opicDD, holder.getOperationProductComponentDD());
        assertTrue(holder.isEntityTypeSame("operationProductInComponent"));
        assertFalse(holder.isEntityTypeSame("operationProductOutComponent"));
    }

    @Test
    public void shouldBuildHolderFromInComponentWithoutOptionalFields() {
        // given
        Entity opic = mockOpic(31L);

        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(opic);

        // then
        assertNull(holder.getTechnologyInputProductType());
        assertNull(holder.getAttribute());
        assertFalse(holder.isWaste());
    }

    @Test
    public void shouldBuildHolderFromOutComponentWithWaste() {
        // given
        Entity opoc = mockOpoc(32L, true);

        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(opoc);

        // then
        assertEquals(OperationProductComponentEntityType.OPERATION_PRODUCT_OUT_COMPONENT, holder.getEntityType());
        assertTrue(holder.isWaste());
        assertNull(holder.getTechnologyInputProductType());
        assertNull(holder.getAttribute());
    }

    @Test
    public void shouldBuildHolderFromComponentAndExplicitProduct() {
        // given
        Entity opoc = mockOpoc(33L, false);
        Entity otherProduct = mockEntity(12L, productDD);

        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(opoc, otherProduct);

        // then
        assertEquals(Long.valueOf(12L), holder.getProductId());
        assertFalse(holder.isWaste());
        assertEquals(OperationProductComponentEntityType.OPERATION_PRODUCT_OUT_COMPONENT, holder.getEntityType());
    }

    @Test
    public void shouldBuildHolderFromProductAndToc() {
        // given
        Entity productionCountingQuantity = mockEntity(61L, mockDataDefinition());

        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(product, toc, null, null,
                productionCountingQuantity, OperationProductComponentEntityType.OPERATION_PRODUCT_OUT_COMPONENT,
                ProductMaterialType.WASTE);

        // then
        assertEquals(Long.valueOf(11L), holder.getProductId());
        assertEquals(Long.valueOf(61L), holder.getProductionCountingQuantityId());
        assertTrue(holder.isWaste());
        assertNull(holder.getOperationProductComponentId());
        assertNull(holder.getOperationProductComponent());
        assertEquals(ProductMaterialType.WASTE, holder.getProductMaterialType());
    }

    @Test
    public void shouldBuildHolderFromIdsAndDataDefinitions() {
        // when
        OperationProductComponentHolder holder = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);

        // then
        assertEquals(Long.valueOf(11L), holder.getProductId());
        assertEquals(Long.valueOf(21L), holder.getTechnologyOperationComponentId());
        assertFalse(holder.isWaste());
        assertNull(holder.getProductionCountingQuantityId());
    }

    @Test
    public void shouldGetEntitiesUsingDataDefinitions() {
        // given
        OperationProductComponentHolder holder = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);
        given(productDD.get(11L)).willReturn(product);
        given(tocDD.get(21L)).willReturn(toc);

        // when & then
        assertSame(product, holder.getProduct());
        assertSame(toc, holder.getTechnologyOperationComponent());
    }

    @Test
    public void shouldReturnNullEntitiesForMissingIds() {
        // given
        OperationProductComponentHolder holder = new OperationProductComponentHolder(null, null, null, null,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);

        // when & then
        assertNull(holder.getProduct());
        assertNull(holder.getTechnologyOperationComponent());
        assertNull(holder.getOperationProductComponent());
        assertNull(holder.getAttribute());
        assertNull(holder.getTechnologyInputProductType());
    }

    @Test
    public void shouldHoldersWithSameKeyFieldsBeEqual() {
        // given
        OperationProductComponentHolder first = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);
        OperationProductComponentHolder second = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);

        // when & then
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(first, first);
    }

    @Test
    public void shouldHoldersWithDifferentKeyFieldsNotBeEqual() {
        // given
        OperationProductComponentHolder first = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);
        OperationProductComponentHolder differentProduct = new OperationProductComponentHolder(12L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);
        OperationProductComponentHolder differentType = new OperationProductComponentHolder(11L, 21L, productDD, tocDD,
                OperationProductComponentEntityType.OPERATION_PRODUCT_OUT_COMPONENT);

        // when & then
        assertFalse(first.equals(differentProduct));
        assertFalse(first.equals(differentType));
        assertFalse(first.equals("notAHolder"));
        assertFalse(first.equals(null));
    }

    @Test
    public void shouldHoldersWithoutProductCompareByOperationProductComponentId() {
        // given
        Entity opic1 = mockEntity(31L, opicDD);
        stubBelongsToField(opic1, L_OPERATION_COMPONENT, toc);
        Entity opic2 = mockEntity(31L, opicDD);
        stubBelongsToField(opic2, L_OPERATION_COMPONENT, toc);
        Entity opic3 = mockEntity(32L, opicDD);
        stubBelongsToField(opic3, L_OPERATION_COMPONENT, toc);

        OperationProductComponentHolder first = new OperationProductComponentHolder(opic1);
        OperationProductComponentHolder second = new OperationProductComponentHolder(opic2);
        OperationProductComponentHolder third = new OperationProductComponentHolder(opic3);

        // when & then
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertFalse(first.equals(third));
    }
}
