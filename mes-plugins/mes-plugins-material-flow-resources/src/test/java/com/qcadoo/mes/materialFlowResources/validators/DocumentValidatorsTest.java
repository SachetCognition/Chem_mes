package com.qcadoo.mes.materialFlowResources.validators;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import com.qcadoo.mes.materialFlowResources.PalletValidatorService;
import com.qcadoo.mes.materialFlowResources.constants.DocumentFields;
import com.qcadoo.mes.materialFlowResources.service.DocumentService;
import com.qcadoo.mes.materialFlowResources.service.ResourceManagementService;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.EntityList;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.view.api.ComponentState;

@RunWith(MockitoJUnitRunner.class)
public class DocumentValidatorsTest {

    @InjectMocks
    private DocumentValidators documentValidators;

    @Mock
    private DocumentService documentService;

    @Mock
    private ResourceManagementService resourceManagementService;

    @Mock
    private PalletValidatorService palletValidatorService;

    @Mock
    private DataDefinition documentDD;

    @Mock
    private Entity document, locationFrom, locationTo, linkedDocumentLocation;

    @Mock
    private FieldDefinition fieldDefinition;

    @Mock
    private ComponentState documentForm;

    @Mock
    private EntityList positions;

    @Before
    public void init() {
        given(documentDD.getField(anyString())).willReturn(fieldDefinition);
        given(locationFrom.getId()).willReturn(1L);
        given(locationTo.getId()).willReturn(2L);
    }

    @Test
    public void shouldPassValidatesWithForNonReleaseDocument() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("01receipt");
        given(document.getBooleanField(DocumentFields.CREATE_LINKED_DOCUMENT)).willReturn(true);

        // when
        boolean result = documentValidators.validatesWith(documentDD, document);

        // then
        assertTrue(result);
        verify(document, never()).addError(eq(fieldDefinition), anyString());
    }

    @Test
    public void shouldRejectReleaseWithLinkedDocumentAndNoLocation() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("04release");
        given(document.getBooleanField(DocumentFields.CREATE_LINKED_DOCUMENT)).willReturn(true);
        given(document.getBelongsToField(DocumentFields.LINKED_DOCUMENT_LOCATION)).willReturn(null);

        // when
        boolean result = documentValidators.validatesWith(documentDD, document);

        // then
        assertFalse(result);
        verify(document).addError(fieldDefinition, "qcadooView.validate.field.error.missing");
    }

    @Test
    public void shouldRejectReleaseWithLinkedDocumentLocationEqualToLocationFrom() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("04release");
        given(document.getBooleanField(DocumentFields.CREATE_LINKED_DOCUMENT)).willReturn(true);
        given(document.getBelongsToField(DocumentFields.LINKED_DOCUMENT_LOCATION)).willReturn(linkedDocumentLocation);
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);
        given(linkedDocumentLocation.getId()).willReturn(1L);

        // when
        boolean result = documentValidators.validatesWith(documentDD, document);

        // then
        assertFalse(result);
        verify(document).addError(fieldDefinition,
                "materialFlowResources.document.error.linkedDocumentLocationEqualsFrom");
    }

    @Test
    public void shouldRejectTransferWithSameWarehouses() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("05transfer");
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);
        given(document.getBelongsToField(DocumentFields.LOCATION_TO)).willReturn(locationFrom);

        // when
        boolean result = documentValidators.hasDifferentWarehouses(documentDD, document);

        // then
        assertFalse(result);
        verify(document).addGlobalError("materialFlow.error.document.warehouse.sameForTransfer");
    }

    @Test
    public void shouldAcceptTransferWithDifferentWarehouses() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("05transfer");
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);
        given(document.getBelongsToField(DocumentFields.LOCATION_TO)).willReturn(locationTo);

        // when
        boolean result = documentValidators.hasDifferentWarehouses(documentDD, document);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAcceptTransferWithMissingWarehouseInDifferentWarehousesCheck() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("05transfer");
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(null);

        // when
        boolean result = documentValidators.hasDifferentWarehouses(documentDD, document);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAcceptNonTransferDocumentInDifferentWarehousesCheck() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("01receipt");

        // when
        boolean result = documentValidators.hasDifferentWarehouses(documentDD, document);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldRequireLocationToForReceipt() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("01receipt");
        given(document.getBelongsToField(DocumentFields.LOCATION_TO)).willReturn(null);

        // when
        boolean result = documentValidators.hasWarehouses(documentDD, document);

        // then
        assertFalse(result);
        verify(document).addError(fieldDefinition, "materialFlow.error.document.warehouse.required");
    }

    @Test
    public void shouldRequireBothLocationsForTransfer() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("05transfer");
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);
        given(document.getBelongsToField(DocumentFields.LOCATION_TO)).willReturn(null);

        // when
        boolean result = documentValidators.hasWarehouses(documentDD, document);

        // then
        assertFalse(result);
        verify(document).addError(fieldDefinition, "materialFlow.error.document.warehouse.required");
    }

    @Test
    public void shouldAcceptReleaseWithLocationFrom() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("04release");
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);

        // when
        boolean result = documentValidators.hasWarehouses(documentDD, document);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldValidateDocumentWithWarehouses() {
        // given
        given(document.getStringField(DocumentFields.TYPE)).willReturn("02internalInbound");
        given(document.getBelongsToField(DocumentFields.LOCATION_TO)).willReturn(locationTo);
        given(document.getId()).willReturn(null);
        given(document.isValid()).willReturn(true);

        // when
        boolean result = documentValidators.validate(documentDD, document);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldMarkDocumentNotValidWhenPositionsAreEmpty() {
        // given
        given(document.getHasManyField(DocumentFields.POSITIONS)).willReturn(positions);
        given(positions.isEmpty()).willReturn(true);
        given(document.getStringField(DocumentFields.NUMBER)).willReturn("DOC-1");

        // when
        documentValidators.validatePositionsAndCreateResources(documentForm, document);

        // then
        verify(document).setNotValid();
        verify(documentForm).addMessage("materialFlow.document.validate.global.error.emptyPositions",
                ComponentState.MessageType.FAILURE, "DOC-1");
    }

    @Test
    public void shouldCreateResourcesWhenPositionsAreValidAndNoBlockedResources() {
        // given
        given(document.getHasManyField(DocumentFields.POSITIONS)).willReturn(positions);
        given(positions.isEmpty()).willReturn(false);
        given(document.getId()).willReturn(null);
        given(documentService.getBlockedResources(document)).willReturn(null);

        // when
        documentValidators.validatePositionsAndCreateResources(documentForm, document);

        // then
        verify(resourceManagementService).createResources(document);
        verify(document, never()).setNotValid();
    }

    @Test
    public void shouldMarkDocumentNotValidWhenResourcesAreBlocked() {
        // given
        given(document.getHasManyField(DocumentFields.POSITIONS)).willReturn(positions);
        given(positions.isEmpty()).willReturn(false);
        given(document.getId()).willReturn(null);
        given(document.getStringField(DocumentFields.NUMBER)).willReturn("DOC-1");
        given(documentService.getBlockedResources(document)).willReturn("RES-1");

        // when
        documentValidators.validatePositionsAndCreateResources(documentForm, document);

        // then
        verify(document).setNotValid();
        verify(documentForm).addMessage(
                "materialFlow.document.validate.global.error.positionsBlockedForQualityControl",
                ComponentState.MessageType.FAILURE, "DOC-1", "RES-1");
    }

}
