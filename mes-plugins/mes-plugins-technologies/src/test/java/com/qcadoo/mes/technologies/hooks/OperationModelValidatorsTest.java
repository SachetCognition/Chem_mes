package com.qcadoo.mes.technologies.hooks;

import com.qcadoo.mes.technologies.constants.OperationFields;
import com.qcadoo.mes.technologies.constants.ProductComponentFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public class OperationModelValidatorsTest {

    private OperationModelValidators operationModelValidators;

    private DataDefinition operationDD;

    private DataDefinition productComponentDD;

    private FieldDefinition productFieldDefinition;

    private Entity operation;

    @Before
    public void setUp() {
        operationModelValidators = new OperationModelValidators();

        operationDD = mockDataDefinition();
        productComponentDD = mockDataDefinition();
        productFieldDefinition = mock(FieldDefinition.class);
        given(productComponentDD.getField(ProductComponentFields.PRODUCT)).willReturn(productFieldDefinition);

        operation = mockEntity(operationDD);
        stubHasManyField(operation, OperationFields.PRODUCT_IN_COMPONENTS, Collections.<Entity> emptyList());
        stubHasManyField(operation, OperationFields.PRODUCT_OUT_COMPONENTS, Collections.<Entity> emptyList());
    }

    private Entity mockProductComponent(final Entity product) {
        Entity productComponent = mockEntity(productComponentDD);
        stubBelongsToField(productComponent, ProductComponentFields.PRODUCT, product);
        return productComponent;
    }

    @Test
    public void shouldPassForOperationWithoutComponents() {
        // when & then
        assertTrue(operationModelValidators.checkIfProductsInProductComponentsAreDistinct(operationDD, operation));
    }

    @Test
    public void shouldPassWhenProductsAreDistinct() {
        // given
        Entity firstProduct = mockEntity(1L);
        Entity secondProduct = mockEntity(2L);
        stubHasManyField(operation, OperationFields.PRODUCT_IN_COMPONENTS,
                Arrays.asList(mockProductComponent(firstProduct), mockProductComponent(secondProduct)));

        // when & then
        assertTrue(operationModelValidators.checkIfProductsInProductComponentsAreDistinct(operationDD, operation));
    }

    @Test
    public void shouldFailWhenTheSameProductIsAddedTwiceToInComponents() {
        // given
        Entity product = mockEntity(1L);
        Entity firstComponent = mockProductComponent(product);
        Entity secondComponent = mockProductComponent(product);
        stubHasManyField(operation, OperationFields.PRODUCT_IN_COMPONENTS,
                Arrays.asList(firstComponent, secondComponent));

        // when
        boolean isValid = operationModelValidators.checkIfProductsInProductComponentsAreDistinct(operationDD, operation);

        // then
        assertFalse(isValid);
        verify(firstComponent).addError(productFieldDefinition, "technologies.productComponent.error.productAlreadyAdded");
        verify(secondComponent).addError(productFieldDefinition, "technologies.productComponent.error.productAlreadyAdded");
    }

    @Test
    public void shouldFailWhenTheSameProductIsAddedTwiceToOutComponents() {
        // given
        Entity product = mockEntity(1L);
        stubHasManyField(operation, OperationFields.PRODUCT_OUT_COMPONENTS,
                Arrays.asList(mockProductComponent(product), mockProductComponent(product)));

        // when & then
        assertFalse(operationModelValidators.checkIfProductsInProductComponentsAreDistinct(operationDD, operation));
    }

    @Test
    public void shouldIgnoreComponentsWithoutProduct() {
        // given
        stubHasManyField(operation, OperationFields.PRODUCT_IN_COMPONENTS,
                Arrays.asList(mockProductComponent(null), mockProductComponent(null)));

        // when & then
        assertTrue(operationModelValidators.checkIfProductsInProductComponentsAreDistinct(operationDD, operation));
    }
}
