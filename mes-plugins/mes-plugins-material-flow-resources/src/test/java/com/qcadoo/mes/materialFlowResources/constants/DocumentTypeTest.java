package com.qcadoo.mes.materialFlowResources.constants;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import org.junit.Test;

import com.qcadoo.model.api.Entity;

public class DocumentTypeTest {

    @Test
    public void shouldParseAllStringValues() {
        assertEquals(DocumentType.RECEIPT, DocumentType.parseString("01receipt"));
        assertEquals(DocumentType.INTERNAL_INBOUND, DocumentType.parseString("02internalInbound"));
        assertEquals(DocumentType.INTERNAL_OUTBOUND, DocumentType.parseString("03internalOutbound"));
        assertEquals(DocumentType.RELEASE, DocumentType.parseString("04release"));
        assertEquals(DocumentType.TRANSFER, DocumentType.parseString("05transfer"));
    }

    @Test
    public void shouldParseIgnoringCase() {
        assertEquals(DocumentType.RECEIPT, DocumentType.parseString("01RECEIPT"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForUnknownType() {
        DocumentType.parseString("unknownType");
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullType() {
        DocumentType.parseString(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullEntity() {
        DocumentType.of(null);
    }

    @Test
    public void shouldGetTypeOfDocumentEntity() {
        // given
        Entity document = mock(Entity.class);
        given(document.getStringField(DocumentFields.TYPE)).willReturn("05transfer");

        // when
        DocumentType result = DocumentType.of(document);

        // then
        assertEquals(DocumentType.TRANSFER, result);
    }

    @Test
    public void shouldRecognizeInboundTypes() {
        assertTrue(DocumentType.isInbound("01receipt"));
        assertTrue(DocumentType.isInbound("02internalInbound"));
        assertTrue(DocumentType.isInbound("05transfer"));
        assertFalse(DocumentType.isInbound("03internalOutbound"));
        assertFalse(DocumentType.isInbound("04release"));
    }

    @Test
    public void shouldRecognizeOutboundTypes() {
        assertTrue(DocumentType.isOutbound("03internalOutbound"));
        assertTrue(DocumentType.isOutbound("04release"));
        assertTrue(DocumentType.isOutbound("05transfer"));
        assertFalse(DocumentType.isOutbound("01receipt"));
        assertFalse(DocumentType.isOutbound("02internalInbound"));
    }

    @Test
    public void shouldReturnStringValues() {
        assertEquals("01receipt", DocumentType.RECEIPT.getStringValue());
        assertEquals("02internalInbound", DocumentType.INTERNAL_INBOUND.getStringValue());
        assertEquals("03internalOutbound", DocumentType.INTERNAL_OUTBOUND.getStringValue());
        assertEquals("04release", DocumentType.RELEASE.getStringValue());
        assertEquals("05transfer", DocumentType.TRANSFER.getStringValue());
    }

}
