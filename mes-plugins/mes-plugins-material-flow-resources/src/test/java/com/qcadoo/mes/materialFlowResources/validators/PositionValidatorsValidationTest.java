package com.qcadoo.mes.materialFlowResources.validators;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import com.qcadoo.mes.basic.constants.ProductFields;
import com.qcadoo.mes.materialFlowResources.constants.DocumentFields;
import com.qcadoo.mes.materialFlowResources.constants.PositionFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

@RunWith(MockitoJUnitRunner.class)
public class PositionValidatorsValidationTest {

    @InjectMocks
    private PositionValidators positionValidators;

    @Mock
    private DataDefinition positionDD;

    @Mock
    private Entity position, document, product;

    @Mock
    private FieldDefinition fieldDefinition;

    @Before
    public void init() {
        given(positionDD.getField(anyString())).willReturn(fieldDefinition);
        given(position.getBelongsToField(PositionFields.DOCUMENT)).willReturn(document);
        given(position.getBelongsToField(PositionFields.PRODUCT)).willReturn(product);
    }

    @Test
    public void shouldPassAttributesRequirementWhenDocumentIsNull() {
        // given
        given(position.getBelongsToField(PositionFields.DOCUMENT)).willReturn(null);

        // when
        boolean result = positionValidators.checkAttributesRequirement(positionDD, position);

        // then
        assertTrue(result);
        verify(position, never()).addError(eq(fieldDefinition), anyString());
    }

    @Test
    public void shouldPassAttributesRequirementForOutboundDocument() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("04release");

        // when
        boolean result = positionValidators.checkAttributesRequirement(positionDD, position);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldRequireBatchForInboundDocumentWithBatchEvidence() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("01receipt");
        given(product.getBooleanField(ProductFields.BATCH_EVIDENCE)).willReturn(true);
        given(position.getField(PositionFields.BATCH)).willReturn(null);

        // when
        boolean result = positionValidators.checkAttributesRequirement(positionDD, position);

        // then
        assertFalse(result);
        verify(position).addError(fieldDefinition, "materialFlow.error.position.batch.required");
    }

    @Test
    public void shouldRequireExpirationDateForInboundDocumentWithExpirationDateEvidence() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("02internalInbound");
        given(product.getBooleanField(ProductFields.EXPIRATION_DATE_EVIDENCE)).willReturn(true);
        given(position.getField(PositionFields.EXPIRATION_DATE)).willReturn(null);

        // when
        boolean result = positionValidators.checkAttributesRequirement(positionDD, position);

        // then
        assertFalse(result);
        verify(position).addError(fieldDefinition, "materialFlow.error.position.expirationDate.required");
    }

    @Test
    public void shouldPassAttributesRequirementWhenRequiredFieldsAreSet() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("01receipt");
        given(product.getBooleanField(ProductFields.BATCH_EVIDENCE)).willReturn(true);
        given(product.getBooleanField(ProductFields.EXPIRATION_DATE_EVIDENCE)).willReturn(true);
        given(position.getField(PositionFields.BATCH)).willReturn("batch");
        given(position.getField(PositionFields.EXPIRATION_DATE)).willReturn(new Date());

        // when
        boolean result = positionValidators.checkAttributesRequirement(positionDD, position);

        // then
        assertTrue(result);
        verify(position, never()).addError(eq(fieldDefinition), anyString());
    }

    @Test
    public void shouldRejectExpirationDateBeforeProductionDate() {
        // given
        Date productionDate = new Date(1000000L);
        Date expirationDate = new Date(productionDate.getTime() - 1000L);
        given(position.getDateField(PositionFields.PRODUCTION_DATE)).willReturn(productionDate);
        given(position.getDateField(PositionFields.EXPIRATION_DATE)).willReturn(expirationDate);

        // when
        boolean result = positionValidators.validateDates(positionDD, position);

        // then
        assertFalse(result);
        verify(position).addError(fieldDefinition, "materialFlow.error.position.expirationDate.lessThenProductionDate");
    }

    @Test
    public void shouldAcceptExpirationDateEqualToProductionDate() {
        // given
        Date date = new Date(1000000L);
        given(position.getDateField(PositionFields.PRODUCTION_DATE)).willReturn(date);
        given(position.getDateField(PositionFields.EXPIRATION_DATE)).willReturn(new Date(date.getTime()));

        // when
        boolean result = positionValidators.validateDates(positionDD, position);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAcceptNullDates() {
        // given
        given(position.getDateField(PositionFields.PRODUCTION_DATE)).willReturn(null);
        given(position.getDateField(PositionFields.EXPIRATION_DATE)).willReturn(null);

        // when
        boolean result = positionValidators.validateDates(positionDD, position);

        // then
        assertTrue(result);
    }

}
