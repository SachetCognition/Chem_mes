package com.qcadoo.mes.productionCounting.hooks.helpers;

import com.qcadoo.mes.basicProductionCounting.constants.ProductionCountingQuantityFields;
import com.qcadoo.mes.basicProductionCounting.constants.ProductionCountingQuantityRole;
import com.qcadoo.mes.productionCounting.constants.ProductionCountingConstants;
import com.qcadoo.mes.productionCounting.constants.TrackingOperationProductInComponentFields;
import com.qcadoo.mes.productionCounting.constants.TrackingOperationProductOutComponentFields;
import com.qcadoo.mes.technologies.dto.OperationProductComponentEntityType;
import com.qcadoo.mes.technologies.dto.OperationProductComponentHolder;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.util.ReflectionTestUtils.setField;

public class TrackingOperationComponentBuilderTest {

    private TrackingOperationComponentBuilder trackingOperationComponentBuilder;

    @Mock
    private DataDefinitionService dataDefinitionService;

    private DataDefinition trackingInDD;

    private DataDefinition trackingOutDD;

    private Entity trackingInComponent;

    private Entity trackingOutComponent;

    private Entity product;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        trackingOperationComponentBuilder = new TrackingOperationComponentBuilder();
        setField(trackingOperationComponentBuilder, "dataDefinitionService", dataDefinitionService);

        trackingInDD = mockDataDefinition();
        trackingOutDD = mockDataDefinition();
        trackingInComponent = mockEntity(trackingInDD);
        trackingOutComponent = mockEntity(trackingOutDD);
        given(trackingInDD.create()).willReturn(trackingInComponent);
        given(trackingOutDD.create()).willReturn(trackingOutComponent);

        given(dataDefinitionService.get(ProductionCountingConstants.PLUGIN_IDENTIFIER,
                ProductionCountingConstants.MODEL_TRACKING_OPERATION_PRODUCT_IN_COMPONENT)).willReturn(trackingInDD);
        given(dataDefinitionService.get(ProductionCountingConstants.PLUGIN_IDENTIFIER,
                ProductionCountingConstants.MODEL_TRACKING_OPERATION_PRODUCT_OUT_COMPONENT)).willReturn(trackingOutDD);

        product = mockEntity(11L, mockDataDefinition());
    }

    @Test
    public void shouldBuildInComponentFromUsedProduct() {
        // when
        Entity result = trackingOperationComponentBuilder.fromProduct(product, ProductionCountingQuantityRole.USED,
                "01component");

        // then
        assertSame(trackingInComponent, result);
        verify(trackingInComponent).setField(TrackingOperationProductInComponentFields.PRODUCT, product);
        verify(trackingInComponent).setField(TrackingOperationProductInComponentFields.TYPE_OF_MATERIAL, "01component");
    }

    @Test
    public void shouldBuildOutComponentFromProducedProduct() {
        // when
        Entity result = trackingOperationComponentBuilder.fromProduct(product, ProductionCountingQuantityRole.PRODUCED,
                "03finalProduct");

        // then
        assertSame(trackingOutComponent, result);
        verify(trackingOutComponent).setField(TrackingOperationProductOutComponentFields.PRODUCT, product);
        verify(trackingOutComponent).setField(TrackingOperationProductOutComponentFields.TYPE_OF_MATERIAL,
                "03finalProduct");
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowForNullRole() {
        // when
        trackingOperationComponentBuilder.fromProduct(product, null, "01component");
    }

    @Test
    public void shouldBuildComponentFromProductionCountingQuantity() {
        // given
        Entity productionCountingQuantity = mockEntity();
        stubBelongsToField(productionCountingQuantity, ProductionCountingQuantityFields.PRODUCT, product);
        stubStringField(productionCountingQuantity, ProductionCountingQuantityFields.ROLE,
                ProductionCountingQuantityRole.USED.getStringValue());
        stubStringField(productionCountingQuantity, ProductionCountingQuantityFields.TYPE_OF_MATERIAL, "01component");

        // when
        Entity result = trackingOperationComponentBuilder.fromProductionCountingQuantity(productionCountingQuantity);

        // then
        assertSame(trackingInComponent, result);
        verify(trackingInComponent).setField(TrackingOperationProductInComponentFields.PRODUCT, product);
    }

    @Test
    public void shouldBuildComponentsFromProductionCountingQuantities() {
        // given
        Entity usedQuantity = mockEntity();
        stubBelongsToField(usedQuantity, ProductionCountingQuantityFields.PRODUCT, product);
        stubStringField(usedQuantity, ProductionCountingQuantityFields.ROLE,
                ProductionCountingQuantityRole.USED.getStringValue());

        Entity producedQuantity = mockEntity();
        stubBelongsToField(producedQuantity, ProductionCountingQuantityFields.PRODUCT, product);
        stubStringField(producedQuantity, ProductionCountingQuantityFields.ROLE,
                ProductionCountingQuantityRole.PRODUCED.getStringValue());

        // when
        List<Entity> results = trackingOperationComponentBuilder.build(Arrays.asList(usedQuantity, producedQuantity));

        // then
        assertEquals(2, results.size());
        assertSame(trackingInComponent, results.get(0));
        assertSame(trackingOutComponent, results.get(1));
    }

    @Test
    public void shouldBuildComponentFromOperationProductComponentHolder() {
        // given
        DataDefinition productDD = mockDataDefinition();
        given(productDD.get(11L)).willReturn(product);

        OperationProductComponentHolder holder = new OperationProductComponentHolder(11L, 21L, productDD,
                mockDataDefinition(), OperationProductComponentEntityType.OPERATION_PRODUCT_IN_COMPONENT);

        // when
        Entity result = trackingOperationComponentBuilder.fromOperationProductComponentHolder(holder);

        // then
        assertSame(trackingInComponent, result);
        verify(trackingInComponent).setField(TrackingOperationProductInComponentFields.PRODUCT, product);
    }

    @Test
    public void shouldBuildInComponentFromOperationProductComponent() {
        // given
        DataDefinition opicDD = mockDataDefinition();
        given(opicDD.getName()).willReturn("operationProductInComponent");
        Entity opic = mockEntity(opicDD);
        stubBelongsToField(opic, "product", product);

        // when
        Entity result = trackingOperationComponentBuilder.fromOperationProductComponent(opic);

        // then
        assertSame(trackingInComponent, result);
        verify(trackingInComponent).setField(TrackingOperationProductInComponentFields.PRODUCT, product);
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowForUnsupportedOperationProductComponent() {
        // given
        DataDefinition unknownDD = mockDataDefinition();
        given(unknownDD.getName()).willReturn("someUnknownModel");
        Entity unknownComponent = mockEntity(unknownDD);

        // when
        trackingOperationComponentBuilder.fromOperationProductComponent(unknownComponent);
    }
}
