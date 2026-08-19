package com.qcadoo.mes.deliveries.states;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDecimalField;
import static com.qcadoo.testing.model.EntityTestUtils.stubField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.anyVararg;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basic.constants.ProductFields;
import com.qcadoo.mes.deliveries.ProductSynchronizationService;
import com.qcadoo.mes.deliveries.constants.DeliveredProductFields;
import com.qcadoo.mes.deliveries.constants.DeliveryFields;
import com.qcadoo.mes.deliveries.constants.OrderedProductFields;
import com.qcadoo.mes.deliveries.constants.ParameterFieldsD;
import com.qcadoo.mes.deliveries.states.constants.DeliveryStateStringValues;
import com.qcadoo.mes.materialFlowResources.PalletValidatorService;
import com.qcadoo.mes.states.StateChangeContext;
import com.qcadoo.model.api.Entity;
import com.qcadoo.plugin.api.PluginManager;

public class DeliveryStateValidationServiceTest {

    private DeliveryStateValidationService deliveryStateValidationService;

    private ParameterService parameterService;

    private PluginManager pluginManager;

    private ProductSynchronizationService productSynchronizationService;

    private PalletValidatorService palletValidatorService;

    private StateChangeContext stateChangeContext;

    private Entity delivery;

    private Entity parameter;

    @Before
    public void init() {
        deliveryStateValidationService = new DeliveryStateValidationService();

        parameterService = mock(ParameterService.class);
        pluginManager = mock(PluginManager.class);
        productSynchronizationService = mock(ProductSynchronizationService.class);
        palletValidatorService = mock(PalletValidatorService.class);
        stateChangeContext = mock(StateChangeContext.class);

        ReflectionTestUtils.setField(deliveryStateValidationService, "parameterService", parameterService);
        ReflectionTestUtils.setField(deliveryStateValidationService, "pluginManager", pluginManager);
        ReflectionTestUtils.setField(deliveryStateValidationService, "productSynchronizationService",
                productSynchronizationService);
        ReflectionTestUtils.setField(deliveryStateValidationService, "palletValidatorService", palletValidatorService);

        delivery = mockEntity(1L);
        when(stateChangeContext.getOwner()).thenReturn(delivery);

        parameter = mockEntity(2L);
        when(parameterService.getParameter()).thenReturn(parameter);
        stubBooleanField(parameter, ParameterFieldsD.ACCEPTANCE_OF_DELIVERY, false);
        stubBooleanField(parameter, ParameterFieldsD.POSITIVE_PURCHASE_PRICE, false);

        when(pluginManager.isPluginEnabled("integration")).thenReturn(false);

        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS, Collections.<Entity> emptyList());
        stubHasManyField(delivery, DeliveryFields.DELIVERED_PRODUCTS, Collections.<Entity> emptyList());
        stubHasManyField(delivery, DeliveryFields.DELIVERED_PACKAGES, Collections.<Entity> emptyList());
    }

    private Entity mockProduct(final String number) {
        Entity product = mockEntity();
        stubStringField(product, ProductFields.NUMBER, number);
        return product;
    }

    private Entity mockOrderedProduct(final String productNumber, final BigDecimal orderedQuantity) {
        Entity orderedProduct = mockEntity();
        stubBelongsToField(orderedProduct, OrderedProductFields.PRODUCT, mockProduct(productNumber));
        stubDecimalField(orderedProduct, OrderedProductFields.ORDERED_QUANTITY, orderedQuantity);
        return orderedProduct;
    }

    @Test
    public void shouldAddErrorsForMissingRequiredFieldsOnApproved() {
        stubField(delivery, DeliveryFields.DELIVERY_DATE, (Object) null);
        stubField(delivery, DeliveryFields.SUPPLIER, (Object) null);

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext).addFieldValidationError(eq(DeliveryFields.DELIVERY_DATE),
                eq("deliveries.delivery.deliveryStates.fieldRequired"), anyVararg());
        verify(stateChangeContext).addFieldValidationError(eq(DeliveryFields.SUPPLIER),
                eq("deliveries.delivery.deliveryStates.fieldRequired"), anyVararg());
    }

    @Test
    public void shouldNotAddErrorsWhenRequiredFieldsArePresentOnApproved() {
        stubField(delivery, DeliveryFields.DELIVERY_DATE, new Date());
        stubField(delivery, DeliveryFields.SUPPLIER, mockEntity());
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("P1", BigDecimal.TEN)));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext, never()).addFieldValidationError(anyString(), anyString(), anyVararg());
        verify(stateChangeContext, never()).addValidationError(anyString(), anyVararg());
        verify(stateChangeContext, never()).addValidationError(anyString(), anyBoolean(), anyVararg());
    }

    @Test
    public void shouldAddErrorForOrderedProductsWithoutQuantitiesOnApproved() {
        stubField(delivery, DeliveryFields.DELIVERY_DATE, new Date());
        stubField(delivery, DeliveryFields.SUPPLIER, mockEntity());
        stubHasManyField(delivery, DeliveryFields.ORDERED_PRODUCTS,
                Lists.newArrayList(mockOrderedProduct("P1", null), mockOrderedProduct("P2", BigDecimal.ONE)));

        deliveryStateValidationService.validationOnApproved(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.orderedProducts.orderedQuantity.isRequired", false, "P1");
    }

    @Test
    public void shouldAddErrorWhenDeliveredProductsListIsEmptyOnReceived() {
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.deliveredProducts.deliveredProductsList.isEmpty");
    }

    @Test
    public void shouldAddErrorWhenLocationIsMissingOnReceived() {
        stubField(delivery, DeliveryFields.LOCATION, (Object) null);
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addFieldValidationError(eq(DeliveryFields.LOCATION),
                eq("deliveries.delivery.deliveryStates.fieldRequired"), anyVararg());
    }

    @Test
    public void shouldAddErrorWhenAcceptanceOfDeliveryIsRequiredOnReceived() {
        stubBooleanField(parameter, ParameterFieldsD.ACCEPTANCE_OF_DELIVERY, true);
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, DeliveryStateStringValues.APPROVED);

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError(eq("deliveries.delivery.error.acceptanceIsRequired"));
    }

    @Test
    public void shouldAddErrorForDeliveredProductWithoutQuantityOnReceived() {
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        Entity product = mockProduct("P3");
        stubBooleanField(product, ProductFields.BATCH_EVIDENCE, false);
        stubBooleanField(product, ProductFields.EXPIRATION_DATE_EVIDENCE, false);

        Entity deliveredProduct = mockEntity();
        stubBelongsToField(deliveredProduct, DeliveredProductFields.PRODUCT, product);
        stubDecimalField(deliveredProduct, DeliveredProductFields.DELIVERED_QUANTITY, null);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.BATCH, null);
        stubDateField(deliveredProduct, DeliveredProductFields.EXPIRATION_DATE, null);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.STORAGE_LOCATION, null);

        stubHasManyField(delivery, DeliveryFields.DELIVERED_PRODUCTS, Lists.newArrayList(deliveredProduct));

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.deliveredProducts.deliveredQuantity.isRequired", false, "P3");
    }

    @Test
    public void shouldAddErrorForDeliveredProductWithoutBatchWhenBatchEvidenceIsSet() {
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        Entity product = mockProduct("P4");
        stubBooleanField(product, ProductFields.BATCH_EVIDENCE, true);
        stubBooleanField(product, ProductFields.EXPIRATION_DATE_EVIDENCE, false);

        Entity deliveredProduct = mockEntity();
        stubBelongsToField(deliveredProduct, DeliveredProductFields.PRODUCT, product);
        stubDecimalField(deliveredProduct, DeliveredProductFields.DELIVERED_QUANTITY, BigDecimal.ONE);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.BATCH, null);
        stubDateField(deliveredProduct, DeliveredProductFields.EXPIRATION_DATE, null);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.STORAGE_LOCATION, null);

        stubHasManyField(delivery, DeliveryFields.DELIVERED_PRODUCTS, Lists.newArrayList(deliveredProduct));

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.deliveredProducts.batch.isRequired", false, "P4");
    }

    @Test
    public void shouldAddErrorForDeliveredProductWithoutExpirationDateWhenEvidenceIsSet() {
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        Entity product = mockProduct("P5");
        stubBooleanField(product, ProductFields.BATCH_EVIDENCE, false);
        stubBooleanField(product, ProductFields.EXPIRATION_DATE_EVIDENCE, true);

        Entity deliveredProduct = mockEntity();
        stubBelongsToField(deliveredProduct, DeliveredProductFields.PRODUCT, product);
        stubDecimalField(deliveredProduct, DeliveredProductFields.DELIVERED_QUANTITY, BigDecimal.ONE);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.BATCH, null);
        stubDateField(deliveredProduct, DeliveredProductFields.EXPIRATION_DATE, null);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.STORAGE_LOCATION, null);

        stubHasManyField(delivery, DeliveryFields.DELIVERED_PRODUCTS, Lists.newArrayList(deliveredProduct));

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.deliveredProducts.expirationDate.isRequired", false, "P5");
    }

    @Test
    public void shouldAddErrorForDeliveredProductWithoutPriceWhenPositivePurchasePriceIsSet() {
        stubBooleanField(parameter, ParameterFieldsD.POSITIVE_PURCHASE_PRICE, true);
        stubField(delivery, DeliveryFields.LOCATION, mockEntity());
        stubStringField(delivery, DeliveryFields.STATE, "05received");

        Entity product = mockProduct("P6");
        stubBooleanField(product, ProductFields.BATCH_EVIDENCE, false);
        stubBooleanField(product, ProductFields.EXPIRATION_DATE_EVIDENCE, false);

        Entity deliveredProduct = mockEntity();
        stubBelongsToField(deliveredProduct, DeliveredProductFields.PRODUCT, product);
        stubDecimalField(deliveredProduct, DeliveredProductFields.DELIVERED_QUANTITY, BigDecimal.ONE);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.BATCH, null);
        stubDateField(deliveredProduct, DeliveredProductFields.EXPIRATION_DATE, null);
        stubBelongsToField(deliveredProduct, DeliveredProductFields.STORAGE_LOCATION, null);
        stubDecimalField(deliveredProduct, DeliveredProductFields.PRICE_PER_UNIT, null);

        stubHasManyField(delivery, DeliveryFields.DELIVERED_PRODUCTS, Lists.newArrayList(deliveredProduct));

        deliveryStateValidationService.validationOnReceived(stateChangeContext);

        verify(stateChangeContext).addValidationError("deliveries.deliveredProducts.deliveredPurchasePrice.isRequired", false,
                "P6");
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullStateChangeContextInCheckRequired() {
        deliveryStateValidationService.checkRequired(null, Lists.newArrayList(DeliveryFields.LOCATION));
    }

}
