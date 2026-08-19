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

import com.qcadoo.mes.materialFlowResources.constants.LocationFieldsMFR;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

@RunWith(MockitoJUnitRunner.class)
public class LocationValidatorsTest {

    @InjectMocks
    private LocationValidators locationValidators;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private DataDefinition locationDD;

    @Mock
    private Entity location;

    @Mock
    private FieldDefinition fieldDefinition;

    @Before
    public void init() {
        given(locationDD.getField(anyString())).willReturn(fieldDefinition);
    }

    @Test
    public void shouldRejectMissingAlgorithm() {
        // given
        given(location.getStringField(LocationFieldsMFR.ALGORITHM)).willReturn("");

        // when
        boolean result = locationValidators.hasAlgorithm(locationDD, location);

        // then
        assertFalse(result);
        verify(location).addError(fieldDefinition, "qcadooView.validate.field.error.missing");
    }

    @Test
    public void shouldRejectNullAlgorithm() {
        // given
        given(location.getStringField(LocationFieldsMFR.ALGORITHM)).willReturn(null);

        // when
        boolean result = locationValidators.hasAlgorithm(locationDD, location);

        // then
        assertFalse(result);
        verify(location).addError(fieldDefinition, "qcadooView.validate.field.error.missing");
    }

    @Test
    public void shouldAcceptEntityWithAlgorithm() {
        // given
        given(location.getStringField(LocationFieldsMFR.ALGORITHM)).willReturn("01fifo");

        // when
        boolean result = locationValidators.hasAlgorithm(locationDD, location);

        // then
        assertTrue(result);
        verify(location, never()).addError(eq(fieldDefinition), anyString());
    }

    @Test
    public void shouldPassForNewEntityWithDraftMakesReservation() {
        // given
        given(location.getId()).willReturn(null);
        given(location.getBooleanField("draftMakesReservation")).willReturn(true);

        // when
        boolean result = locationValidators.validatesWith(locationDD, location);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldReportNoReservationForNewEntity() {
        // given
        given(location.getId()).willReturn(null);

        // when / then
        assertTrue(locationValidators.noReservationExists(location));
        assertTrue(locationValidators.noDraftDocumentExists(location));
    }

}
