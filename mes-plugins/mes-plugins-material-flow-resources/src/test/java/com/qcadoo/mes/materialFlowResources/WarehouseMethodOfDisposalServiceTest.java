package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import com.qcadoo.mes.materialFlowResources.constants.DocumentFields;
import com.qcadoo.mes.materialFlowResources.constants.LocationFieldsMFR;
import com.qcadoo.mes.materialFlowResources.constants.MaterialFlowResourcesConstants;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;

@RunWith(MockitoJUnitRunner.class)
public class WarehouseMethodOfDisposalServiceTest {

    private static final long DOCUMENT_ID = 1L;

    @InjectMocks
    private WarehouseMethodOfDisposalService warehouseMethodOfDisposalService;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private DataDefinition documentDD;

    @Mock
    private Entity document, locationFrom;

    @Before
    public void init() {
        given(dataDefinitionService.get(MaterialFlowResourcesConstants.PLUGIN_IDENTIFIER,
                MaterialFlowResourcesConstants.MODEL_DOCUMENT)).willReturn(documentDD);
        given(documentDD.get(DOCUMENT_ID)).willReturn(document);
        given(document.getBelongsToField(DocumentFields.LOCATION_FROM)).willReturn(locationFrom);
    }

    private void mockAlgorithm(final String algorithm) {
        given(locationFrom.getStringField(LocationFieldsMFR.ALGORITHM)).willReturn(algorithm);
    }

    @Test
    public void shouldBuildConditionForResourceLookupPerAlgorithm() {
        mockAlgorithm("03fefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResourceLookup(DOCUMENT_ID)
                .contains("min(expirationdate)"));

        mockAlgorithm("01fifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResourceLookup(DOCUMENT_ID).contains("min(time)"));

        mockAlgorithm("04lefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResourceLookup(DOCUMENT_ID)
                .contains("max(expirationdate)"));

        mockAlgorithm("02lifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResourceLookup(DOCUMENT_ID).contains("max(time)"));
    }

    @Test
    public void shouldBuildConditionForResourcePerAlgorithm() {
        mockAlgorithm("03fefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResource(DOCUMENT_ID)
                .contains("select min(expirationdate)"));

        mockAlgorithm("01fifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResource(DOCUMENT_ID).contains("select min(time)"));

        mockAlgorithm("04lefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResource(DOCUMENT_ID)
                .contains("select max(expirationdate)"));

        mockAlgorithm("02lifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlConditionForResource(DOCUMENT_ID).contains("select max(time)"));
    }

    @Test
    public void shouldBuildOrderByPerAlgorithm() {
        mockAlgorithm("03fefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlOrderByForResource(DOCUMENT_ID)
                .contains("order by expirationdate asc"));

        mockAlgorithm("01fifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlOrderByForResource(DOCUMENT_ID).contains("order by time asc"));

        mockAlgorithm("04lefo");
        assertTrue(warehouseMethodOfDisposalService.getSqlOrderByForResource(DOCUMENT_ID)
                .contains("order by expirationdate desc"));

        mockAlgorithm("02lifo");
        assertTrue(warehouseMethodOfDisposalService.getSqlOrderByForResource(DOCUMENT_ID).contains("order by time desc"));
    }

    @Test
    public void shouldFallBackToFifoConditionForUnknownAlgorithm() {
        mockAlgorithm("unknown");
        assertTrue(warehouseMethodOfDisposalService.getSqlOrderByForResource(DOCUMENT_ID).contains("order by time asc"));
    }

}
