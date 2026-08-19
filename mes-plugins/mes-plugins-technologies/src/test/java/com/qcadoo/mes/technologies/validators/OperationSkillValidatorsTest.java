package com.qcadoo.mes.technologies.validators;

import com.qcadoo.mes.basic.constants.SkillFields;
import com.qcadoo.mes.technologies.constants.OperationFields;
import com.qcadoo.mes.technologies.constants.OperationSkillFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.util.Collections;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubHasManyField;
import static com.qcadoo.testing.model.EntityTestUtils.stubIntegerField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

public class OperationSkillValidatorsTest {

    private OperationSkillValidators operationSkillValidators;

    @Mock
    private DataDefinition operationSkillDD;

    @Mock
    private FieldDefinition skillFieldDefinition;

    @Mock
    private FieldDefinition requiredLevelFieldDefinition;

    private Entity operationSkill;

    private Entity operation;

    private Entity operationFromDB;

    private Entity skill;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        operationSkillValidators = new OperationSkillValidators();

        given(operationSkillDD.getField(OperationSkillFields.SKILL)).willReturn(skillFieldDefinition);
        given(operationSkillDD.getField(OperationSkillFields.REQUIRED_LEVEL)).willReturn(requiredLevelFieldDefinition);

        DataDefinition operationDD = mockDataDefinition();
        operation = mockEntity(1L, operationDD);
        operationFromDB = mockEntity(1L, operationDD);
        given(operationDD.get(1L)).willReturn(operationFromDB);

        skill = mockEntity(2L, mockDataDefinition());
        stubIntegerField(skill, SkillFields.MAXIMUM_LEVEL, 5);

        operationSkill = mockEntity(operationSkillDD);
        stubBelongsToField(operationSkill, OperationSkillFields.OPERATION, operation);
        stubBelongsToField(operationSkill, OperationSkillFields.SKILL, skill);
        stubHasManyField(operationFromDB, OperationFields.OPERATION_SKILLS, Collections.<Entity> emptyList());
    }

    @Test
    public void shouldPassWhenSkillIsNotAddedAndLevelIsValid() {
        // given
        stubIntegerField(operationSkill, OperationSkillFields.REQUIRED_LEVEL, 3);

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, operationSkill);

        // then
        assertTrue(isValid);
        verify(operationSkill, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldPassWhenRequiredLevelEqualsMaximumLevel() {
        // given
        stubIntegerField(operationSkill, OperationSkillFields.REQUIRED_LEVEL, 5);

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, operationSkill);

        // then
        assertTrue(isValid);
    }

    @Test
    public void shouldFailWhenRequiredLevelIsGreaterThanMaximumLevel() {
        // given
        stubIntegerField(operationSkill, OperationSkillFields.REQUIRED_LEVEL, 6);

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, operationSkill);

        // then
        assertFalse(isValid);
        verify(operationSkill).addError(requiredLevelFieldDefinition,
                "technologies.operationSkill.error.requiredLevel.greaterThanMaximumLevel");
    }

    @Test
    public void shouldFailWhenSkillIsAlreadyAdded() {
        // given
        Entity addedOperationSkill = mockEntity(9L);
        stubBelongsToField(addedOperationSkill, OperationSkillFields.SKILL, skill);
        stubHasManyField(operationFromDB, OperationFields.OPERATION_SKILLS,
                Collections.singletonList(addedOperationSkill));

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, operationSkill);

        // then
        assertFalse(isValid);
        verify(operationSkill).addError(skillFieldDefinition, "technologies.operationSkill.error.skill.alreadyAdded");
    }

    @Test
    public void shouldIgnoreItselfWhenCheckingForDuplicates() {
        // given
        Entity persistedOperationSkill = mockEntity(7L, operationSkillDD);
        stubBelongsToField(persistedOperationSkill, OperationSkillFields.OPERATION, operation);
        stubBelongsToField(persistedOperationSkill, OperationSkillFields.SKILL, skill);

        Entity addedOperationSkill = mockEntity(7L);
        stubBelongsToField(addedOperationSkill, OperationSkillFields.SKILL, skill);
        stubHasManyField(operationFromDB, OperationFields.OPERATION_SKILLS,
                Collections.singletonList(addedOperationSkill));

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, persistedOperationSkill);

        // then
        assertTrue(isValid);
        verify(persistedOperationSkill, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldPassWhenOperationOrSkillIsMissing() {
        // given
        Entity operationSkillWithoutRelations = mockEntity(operationSkillDD);
        stubBelongsToField(operationSkillWithoutRelations, OperationSkillFields.OPERATION, null);
        stubBelongsToField(operationSkillWithoutRelations, OperationSkillFields.SKILL, null);

        // when
        boolean isValid = operationSkillValidators.validatesWith(operationSkillDD, operationSkillWithoutRelations);

        // then
        assertTrue(isValid);
        Mockito.verify(operationSkillWithoutRelations, never()).addError(any(FieldDefinition.class), anyString());
    }
}
