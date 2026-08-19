package com.qcadoo.mes.technologies.dto;

import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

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

public class OperationProductComponentWithQuantityContainerTest {

    private OperationProductComponentWithQuantityContainer container;

    private DataDefinition opicDD;

    private DataDefinition opocDD;

    private Entity toc;

    @Before
    public void setUp() {
        container = new OperationProductComponentWithQuantityContainer();

        opicDD = mockDataDefinition();
        given(opicDD.getName()).willReturn("operationProductInComponent");

        opocDD = mockDataDefinition();
        given(opocDD.getName()).willReturn("operationProductOutComponent");

        toc = mockEntity(21L, mockDataDefinition());
    }

    private Entity mockInComponent(final Long id, final Long productId) {
        Entity opic = mockEntity(id, opicDD);
        Entity product = mockEntity(productId, mockDataDefinition());
        stubBelongsToField(opic, "product", product);
        stubBelongsToField(opic, "operationComponent", toc);
        return opic;
    }

    private Entity mockOutComponent(final Long id, final Long productId) {
        Entity opoc = mockEntity(id, opocDD);
        Entity product = mockEntity(productId, mockDataDefinition());
        stubBelongsToField(opoc, "product", product);
        stubBelongsToField(opoc, "operationComponent", toc);
        stubBooleanField(opoc, "waste", false);
        return opoc;
    }

    @Test
    public void shouldPutAndGetQuantityForEntity() {
        // given
        Entity opic = mockInComponent(1L, 11L);

        // when
        container.put(opic, BigDecimal.TEN);

        // then
        assertEquals(BigDecimal.TEN, container.get(opic));
        assertTrue(container.containsKey(opic));
    }

    @Test
    public void shouldPutAndGetQuantityForEntityWithProduct() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        Entity otherProduct = mockEntity(12L, mockDataDefinition());

        // when
        container.put(opic, otherProduct, BigDecimal.ONE);

        // then
        assertEquals(BigDecimal.ONE, container.get(opic, otherProduct));
    }

    @Test
    public void shouldReturnNullForUnknownComponent() {
        // given
        Entity opic = mockInComponent(1L, 11L);

        // when & then
        assertNull(container.get(opic));
        assertFalse(container.containsKey(opic));
    }

    @Test
    public void shouldRemoveComponent() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        container.put(opic, BigDecimal.TEN);

        // when
        container.remove(opic);

        // then
        assertFalse(container.containsKey(opic));
        assertTrue(container.asMap().isEmpty());
    }

    @Test
    public void shouldRemoveBeSilentForUnknownComponent() {
        // given
        Entity opic = mockInComponent(1L, 11L);

        // when
        container.remove(opic);

        // then
        assertTrue(container.asMap().isEmpty());
    }

    @Test
    public void shouldAsMapReturnUnmodifiableView() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        container.put(opic, BigDecimal.TEN);

        // when
        Map<OperationProductComponentHolder, BigDecimal> map = container.asMap();

        // then
        assertEquals(1, map.size());
        try {
            map.put(new OperationProductComponentHolder(opic), BigDecimal.ONE);
            throw new AssertionError("expected UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void shouldFilterByEntityType() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        Entity opoc = mockOutComponent(2L, 12L);
        container.put(opic, BigDecimal.ONE);
        container.put(opoc, BigDecimal.TEN);

        // when
        OperationProductComponentWithQuantityContainer inComponents = container
                .getAllWithSameEntityType("operationProductInComponent");
        OperationProductComponentWithQuantityContainer outComponents = container
                .getAllWithSameEntityType("operationProductOutComponent");

        // then
        assertEquals(1, inComponents.asMap().size());
        assertEquals(BigDecimal.ONE, inComponents.get(opic));
        assertEquals(1, outComponents.asMap().size());
        assertEquals(BigDecimal.TEN, outComponents.get(opoc));
    }

    @Test
    public void shouldStoreMessagesSizeGroupsAndOrderedProduct() {
        // given
        List<Entity> sizeGroups = Arrays.asList(mockEntity(31L), mockEntity(32L));
        Entity orderedProduct = mockEntity(41L);

        // when
        container.setSizeGroups(sizeGroups);
        container.setOrderedProduct(orderedProduct);

        // then
        assertSame(sizeGroups, container.getSizeGroups());
        assertSame(orderedProduct, container.getOrderedProduct());
        assertTrue(container.getMessages().isEmpty());
    }

    @Test
    public void shouldContainersWithSameContentBeEqual() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        OperationProductComponentWithQuantityContainer other = new OperationProductComponentWithQuantityContainer();

        container.put(opic, BigDecimal.TEN);
        other.put(opic, BigDecimal.TEN);

        // when & then
        assertEquals(container, other);
        assertEquals(container.hashCode(), other.hashCode());
        assertEquals(container, container);
    }

    @Test
    public void shouldContainersWithDifferentContentNotBeEqual() {
        // given
        Entity opic = mockInComponent(1L, 11L);
        OperationProductComponentWithQuantityContainer other = new OperationProductComponentWithQuantityContainer();
        container.put(opic, BigDecimal.TEN);

        // when & then
        assertFalse(container.equals(other));
        assertFalse(container.equals("notAContainer"));
    }
}
