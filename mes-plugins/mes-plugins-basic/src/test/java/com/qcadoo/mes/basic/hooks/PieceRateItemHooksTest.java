package com.qcadoo.mes.basic.hooks;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubId;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;

import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;
import org.springframework.test.util.ReflectionTestUtils;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.constants.BasicConstants;
import com.qcadoo.mes.basic.constants.PieceRateItemFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchOrder;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.api.search.SearchResult;

@RunWith(PowerMockRunner.class)
@PrepareForTest(SearchRestrictions.class)
public class PieceRateItemHooksTest {

    private PieceRateItemHooks pieceRateItemHooks;

    private DataDefinitionService dataDefinitionService;

    private DataDefinition dataDefinition;

    private DataDefinition pieceRateItemDD;

    private SearchCriteriaBuilder searchCriteriaBuilder;

    private SearchResult searchResult;

    private FieldDefinition fieldDefinition;

    private Entity entity;

    private Entity pieceRate;

    @Before
    public void init() {
        pieceRateItemHooks = new PieceRateItemHooks();

        PowerMockito.mockStatic(SearchRestrictions.class);

        dataDefinitionService = mock(DataDefinitionService.class);
        dataDefinition = mock(DataDefinition.class);
        pieceRateItemDD = mock(DataDefinition.class);
        searchCriteriaBuilder = mock(SearchCriteriaBuilder.class);
        searchResult = mock(SearchResult.class);
        fieldDefinition = mock(FieldDefinition.class);

        ReflectionTestUtils.setField(pieceRateItemHooks, "dataDefinitionService", dataDefinitionService);

        when(dataDefinitionService.get(BasicConstants.PLUGIN_IDENTIFIER, BasicConstants.MODEL_PIECE_RATE_ITEM))
                .thenReturn(pieceRateItemDD);
        when(pieceRateItemDD.find()).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.addOrder(any(SearchOrder.class))).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.add(any(SearchCriterion.class))).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.list()).thenReturn(searchResult);
        when(searchResult.getEntities()).thenReturn(Collections.<Entity> emptyList());
        when(dataDefinition.getField(anyString())).thenReturn(fieldDefinition);

        entity = mockEntity();
        stubId(entity, null);
        pieceRate = mockEntity(50L);
        stubBelongsToField(entity, PieceRateItemFields.PIECE_RATE, pieceRate);
    }

    @Test
    public void shouldPassValidationWhenDateToIsNull() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, new Date());
        stubDateField(entity, PieceRateItemFields.DATE_TO, null);

        boolean result = pieceRateItemHooks.validatesWith(dataDefinition, entity);

        assertTrue(result);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldPassValidationWhenDateToIsAfterDateFrom() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, PieceRateItemFields.DATE_TO, DateTime.now().minusDays(1).toDate());

        boolean result = pieceRateItemHooks.validatesWith(dataDefinition, entity);

        assertTrue(result);
    }

    @Test
    public void shouldFailValidationWhenDateToIsBeforeDateFrom() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, DateTime.now().minusDays(1).toDate());
        stubDateField(entity, PieceRateItemFields.DATE_TO, DateTime.now().minusDays(2).toDate());

        boolean result = pieceRateItemHooks.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.technologicalProcessRateItem.validation.datesInvalid");
    }

    @Test
    public void shouldNotAllowDeleteWhenBothDatesAreSet() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, PieceRateItemFields.DATE_TO, DateTime.now().minusDays(1).toDate());

        boolean result = pieceRateItemHooks.onDelete(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addGlobalError("basic.technologicalProcessRateItem.onDelete.hasDates");
    }

    @Test
    public void shouldAllowDeleteAndClearPreviousDateToWhenPreviousExists() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, PieceRateItemFields.DATE_TO, null);

        Entity previous = mockEntity(60L);
        when(searchResult.getEntities()).thenReturn(Lists.newArrayList(previous));

        boolean result = pieceRateItemHooks.onDelete(dataDefinition, entity);

        assertTrue(result);
        verify(previous).setField(PieceRateItemFields.DATE_TO, null);
        verify(dataDefinition).save(previous);
    }

    @Test
    public void shouldAllowDeleteWhenNoPreviousExists() {
        stubDateField(entity, PieceRateItemFields.DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, PieceRateItemFields.DATE_TO, null);

        boolean result = pieceRateItemHooks.onDelete(dataDefinition, entity);

        assertTrue(result);
        verify(dataDefinition, never()).save(any(Entity.class));
    }

    @Test
    public void shouldClosePreviousPeriodOnSave() {
        Date dateFrom = new DateTime(2024, 5, 10, 0, 0).toDate();
        stubDateField(entity, PieceRateItemFields.DATE_FROM, dateFrom);
        stubDateField(entity, PieceRateItemFields.DATE_TO, null);

        Entity previous = mockEntity(60L);
        stubDateField(previous, PieceRateItemFields.DATE_TO, null);
        when(searchResult.getEntities()).thenReturn(Lists.newArrayList(previous));

        Entity savedPrevious = mockEntity(60L);
        when(savedPrevious.isValid()).thenReturn(true);
        when(dataDefinition.save(previous)).thenReturn(savedPrevious);

        when(pieceRateItemDD.count(any(SearchCriterion.class))).thenReturn(0L);

        pieceRateItemHooks.onSave(dataDefinition, entity);

        verify(previous).setField(PieceRateItemFields.DATE_TO, new DateTime(dateFrom).minusDays(1).toDate());
        verify(dataDefinition).save(previous);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAddErrorOnSaveWhenRateForGivenTimeExists() {
        Date dateFrom = new DateTime(2024, 5, 10, 0, 0).toDate();
        stubDateField(entity, PieceRateItemFields.DATE_FROM, dateFrom);
        stubDateField(entity, PieceRateItemFields.DATE_TO, null);

        when(pieceRateItemDD.count(any(SearchCriterion.class))).thenReturn(1L);

        pieceRateItemHooks.onSave(dataDefinition, entity);

        verify(entity).addError(fieldDefinition, "basic.technologicalProcessRateItem.validation.otherComponentsExist");
        Mockito.verify(dataDefinition, never()).save(any(Entity.class));
    }

}
