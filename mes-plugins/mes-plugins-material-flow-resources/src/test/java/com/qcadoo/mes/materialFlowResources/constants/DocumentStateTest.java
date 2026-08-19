package com.qcadoo.mes.materialFlowResources.constants;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import org.junit.Test;

import com.qcadoo.model.api.Entity;

public class DocumentStateTest {

    @Test
    public void shouldParseStringValues() {
        assertEquals(DocumentState.DRAFT, DocumentState.parseString("01draft"));
        assertEquals(DocumentState.ACCEPTED, DocumentState.parseString("02accepted"));
    }

    @Test
    public void shouldParseIgnoringCase() {
        assertEquals(DocumentState.DRAFT, DocumentState.parseString("01DRAFT"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForUnknownState() {
        DocumentState.parseString("03unknown");
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullEntity() {
        DocumentState.of(null);
    }

    @Test
    public void shouldGetStateOfDocumentEntity() {
        // given
        Entity document = mock(Entity.class);
        given(document.getStringField(DocumentFields.STATE)).willReturn("02accepted");

        // when
        DocumentState result = DocumentState.of(document);

        // then
        assertEquals(DocumentState.ACCEPTED, result);
    }

    @Test
    public void shouldReturnStringValues() {
        assertEquals("01draft", DocumentState.DRAFT.getStringValue());
        assertEquals("02accepted", DocumentState.ACCEPTED.getStringValue());
    }

}
