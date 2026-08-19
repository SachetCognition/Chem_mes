package com.qcadoo.mes.technologies.validators;

import com.qcadoo.mes.technologies.constants.OperationProductInComponentFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Non-functional validation tests for quantity formula parsing: blank input, locale-style decimal separators and malformed
 * expressions.
 */
public class TechnologyTreeFormulaValidationTest {

    private static final String L_ERROR_MESSAGE = "technologies.operationProductInComponent.validate.error.badFormula";

    private TechnologyTreeValidators technologyTreeValidators;

    @Mock
    private DataDefinition dataDefinition;

    private DataDefinition entityDD;

    private Entity entity;

    private FieldDefinition formulaFieldDefinition;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        technologyTreeValidators = new TechnologyTreeValidators();

        entityDD = mockDataDefinition();
        formulaFieldDefinition = mock(FieldDefinition.class);
        given(entityDD.getField(OperationProductInComponentFields.QUANTITY_FORMULA)).willReturn(formulaFieldDefinition);

        entity = mockEntity(entityDD);
    }

    @Test
    public void shouldPassWhenFormulaIsBlank() {
        // given
        stubStringField(entity, OperationProductInComponentFields.QUANTITY_FORMULA, null);

        // when & then
        assertTrue(technologyTreeValidators.invalidateIfWrongFormula(dataDefinition, entity));
        verify(entity, never()).addGlobalError(L_ERROR_MESSAGE);
    }

    @Test
    public void shouldPassWhenFormulaIsValid() {
        // given
        stubStringField(entity, OperationProductInComponentFields.QUANTITY_FORMULA, "2 * 3 + 4");

        // when & then
        assertTrue(technologyTreeValidators.invalidateIfWrongFormula(dataDefinition, entity));
        verify(entity, never()).addGlobalError(L_ERROR_MESSAGE);
    }

    @Test
    public void shouldPassWhenFormulaUsesCommaAsDecimalSeparator() {
        // given
        stubStringField(entity, OperationProductInComponentFields.QUANTITY_FORMULA, "1,5 * 2");

        // when & then
        assertTrue(technologyTreeValidators.invalidateIfWrongFormula(dataDefinition, entity));
    }

    @Test
    public void shouldFailWhenFormulaIsInvalid() {
        // given
        stubStringField(entity, OperationProductInComponentFields.QUANTITY_FORMULA, "2 +* 3((");

        // when
        boolean isValid = technologyTreeValidators.invalidateIfWrongFormula(dataDefinition, entity);

        // then
        assertFalse(isValid);
        verify(entity).addGlobalError(L_ERROR_MESSAGE);
        verify(entity).addError(formulaFieldDefinition, L_ERROR_MESSAGE);
    }

    @Test
    public void shouldFailWhenFormulaContainsUnknownVariables() {
        // given
        stubStringField(entity, OperationProductInComponentFields.QUANTITY_FORMULA, "someUnknownVariable + 1");

        // when
        boolean isValid = technologyTreeValidators.invalidateIfWrongFormula(dataDefinition, entity);

        // then
        assertFalse(isValid);
        verify(entity).addGlobalError(L_ERROR_MESSAGE);
    }
}
