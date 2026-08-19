package com.qcadoo.mes.deliveries.states;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDecimalField;
import static com.qcadoo.testing.model.EntityTestUtils.stubField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.anyVararg;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basic.constants.ProductFields;
import com.qcadoo.mes.deliveries.constants.DeliveryFields;
import com.qcadoo.mes.deliveries.constants.OrderedProductFields;
import com.qcadoo.mes.deliveries.constants.ParameterFieldsD;
import com.qcadoo.mes.states.StateChangeContext;
import com.qcadoo.model.api.Entity;
import com.qcadoo.plugin.api.PluginManager;

/**
 * Boundary tests for ordered quantities: null, zero and negative values must be rejected.
 */
public class DeliveryQuantityValidationTest {

    private DeliveryStateValidationService deliveryStateValidationService;

    private StateChangeContext stateChangeContext;

    private Entity delivery;

    @Before
    public void init() {
        deliveryStateValidationService = new DeliveryStateValidationService();

        ParameterService parameterService = mock(ParameterService.class);
        PluginManager pluginManager = mock(PluginManager.class);

        ReflectionTestUtils.setField(deliveryStateValidationService, "parameterService", parameterService);
        ReflectionTestUtils.setField(deliveryStateValidationService, "pluginManager", pluginManager);

        Entity parameter = mockEntity();
        when(parameterService.getParameter()).thenReturn(parameter);
        stubBooleanField(parameter, ParameterFieldsD.ACCEPTANCE_OF_DELIVERY, false);
        stubBooleanField(parameter, ParameterFieldsD.POSITIVE_PURCHASE_PRICE, false);
        when(pluginManager.isPluginEnabled("integration")).thenReturn(false);

        stateChangeContext = mock(StateChangeContext.class);
        delivery = mockEntity(1L);
        when(stateChangeContext.getOwner()).thenReturn(delivery);

        stubField(delivery, DeliveryFields.DELIVERY_DATE, new Date());
        stubField(delivery, DeliveryFields.SUPPLIER, mockEntity());
    }

    private Entity mockOrderedProduct(final String productNumber, final BigDecimal orderedQuantity) {
        Entity product = mockEntity();
        stubStringField(product, ProductFields.NUMBER, productNumber);

        Entity orderedProduct = mockEntity();
        stubBelongsToField(orderedProduct, OrderedProductFields.PRODUCT, product);
        stubDecimalField(orderedProduct, OrderedProductFields.ORDERED_QUANTITY, orderedQuantity);

        return orderedProduct;
    }

    @Test
    public void shouldRejectNullOrderedQuantity() {
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("NULL-QTY", null)));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.orderedProducts.orderedQuantity.isRequired", false,
                "NULL-QTY");
    }

    @Test
    public void shouldRejectZeroOrderedQuantity() {
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("ZERO-QTY", BigDecimal.ZERO)));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.orderedProducts.orderedQuantity.isRequired", false,
                "ZERO-QTY");
    }

    @Test
    public void shouldRejectNegativeOrderedQuantity() {
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("NEG-QTY", new BigDecimal("-5"))));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.orderedProducts.orderedQuantity.isRequired", false,
                "NEG-QTY");
    }

    @Test
    public void shouldAcceptSmallestPositiveOrderedQuantity() {
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("MIN-QTY", new BigDecimal("0.00001"))));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext, never()).addValidationError(anyString(), anyVararg());
        verify(stateChangeContext, never()).addValidationError(anyString(), anyBoolean(), anyVararg());
    }

}
