package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyMap;
import static org.mockito.Matchers.anyString;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.qcadoo.mes.basic.BasicException;

@RunWith(MockitoJUnitRunner.class)
public class DocumentPositionValidatorValidationTest {

    @InjectMocks
    private DocumentPositionValidator documentPositionValidator;

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    private DocumentDTO document;

    private DocumentPositionDTO position;

    @Before
    public void init() {
        document = new DocumentDTO();
        document.setId(1L);
        document.setState("01draft");
        document.setType("01receipt");
        document.setAcceptationInProgress(false);

        position = new DocumentPositionDTO();
        position.setDocument(1L);

        given(jdbcTemplate.queryForObject(anyString(), anyMap(), any(BeanPropertyRowMapper.class))).willReturn(document);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRequireDocumentPosition() {
        documentPositionValidator.validateAndTryMapBeforeCreate(null);
    }

    @Test(expected = NullPointerException.class)
    public void shouldRequireDocumentOnPosition() {
        documentPositionValidator.validateAndTryMapBeforeCreate(new DocumentPositionDTO());
    }

    @Test
    public void shouldRejectPositionForAcceptedDocument() {
        // given
        document.setState("02accepted");

        // when
        try {
            documentPositionValidator.validateAndTryMapBeforeCreate(position);
            fail("expected BasicException");
        } catch (BasicException e) {
            // then
            assertTrue(e.getMessage().contains("documentGrid.error.position.documentAccepted"));
        }
    }

    @Test
    public void shouldRejectPositionWhenDocumentAcceptationIsInProgress() {
        // given
        document.setAcceptationInProgress(true);

        // when
        try {
            documentPositionValidator.validateAndTryMapBeforeUpdate(position);
            fail("expected BasicException");
        } catch (BasicException e) {
            // then
            assertTrue(e.getMessage().contains("documentGrid.error.position.documentAcceptationInProgress"));
        }
    }

}
