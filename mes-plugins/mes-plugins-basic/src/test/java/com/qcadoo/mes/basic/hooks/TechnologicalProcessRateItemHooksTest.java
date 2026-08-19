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
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;
import org.springframework.test.util.ReflectionTestUtils;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.constants.BasicConstants;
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
public class TechnologicalProcessRateItemHooksTest {

    private static final String L_DATE_FROM = "dateFrom";

    private static final String L_DATE_TO = "dateTo";

    private static final String L_TECHNOLOGICAL_PROCESS_RATE = "technologicalProcessRate";

    private TechnologicalProcessRateItemHooks technologicalProcessRateItemHooks;

    private DataDefinitionService dataDefinitionService;

    private DataDefinition dataDefinition;

    private DataDefinition rateItemDD;

    private SearchCriteriaBuilder searchCriteriaBuilder;

    private SearchResult searchResult;

    private FieldDefinition fieldDefinition;

    private Entity entity;

    @Before
    public void init() {
        technologicalProcessRateItemHooks = new TechnologicalProcessRateItemHooks();

        PowerMockito.mockStatic(SearchRestrictions.class);

        dataDefinitionService = mock(DataDefinitionService.class);
        dataDefinition = mock(DataDefinition.class);
        rateItemDD = mock(DataDefinition.class);
        searchCriteriaBuilder = mock(SearchCriteriaBuilder.class);
        searchResult = mock(SearchResult.class);
        fieldDefinition = mock(FieldDefinition.class);

        ReflectionTestUtils.setField(technologicalProcessRateItemHooks, "dataDefinitionService", dataDefinitionService);

        when(dataDefinitionService.get(BasicConstants.PLUGIN_IDENTIFIER, "technologicalProcessRateItem"))
                .thenReturn(rateItemDD);
        when(rateItemDD.find()).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.addOrder(any(SearchOrder.class))).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.add(any(SearchCriterion.class))).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.list()).thenReturn(searchResult);
        when(searchResult.getEntities()).thenReturn(Collections.<Entity> emptyList());
        when(dataDefinition.getField(anyString())).thenReturn(fieldDefinition);

        entity = mockEntity();
        stubId(entity, null);
        Entity technologicalProcessRate = mockEntity(70L);
        stubBelongsToField(entity, L_TECHNOLOGICAL_PROCESS_RATE, technologicalProcessRate);
    }

    @Test
    public void shouldPassValidationWhenDateToIsNull() {
        stubDateField(entity, L_DATE_FROM, new Date());
        stubDateField(entity, L_DATE_TO, null);

        boolean result = technologicalProcessRateItemHooks.validatesWith(dataDefinition, entity);

        assertTrue(result);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldFailValidationWhenDateToIsBeforeDateFrom() {
        stubDateField(entity, L_DATE_FROM, DateTime.now().minusDays(1).toDate());
        stubDateField(entity, L_DATE_TO, DateTime.now().minusDays(2).toDate());

        boolean result = technologicalProcessRateItemHooks.validatesWith(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addError(fieldDefinition, "basic.technologicalProcessRateItem.validation.datesInvalid");
    }

    @Test
    public void shouldNotAllowDeleteWhenBothDatesAreSet() {
        stubDateField(entity, L_DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, L_DATE_TO, DateTime.now().minusDays(1).toDate());

        boolean result = technologicalProcessRateItemHooks.onDelete(dataDefinition, entity);

        assertFalse(result);
        verify(entity).addGlobalError("basic.technologicalProcessRateItem.onDelete.hasDates");
    }

    @Test
    public void shouldAllowDeleteAndClearPreviousDateToWhenPreviousExists() {
        stubDateField(entity, L_DATE_FROM, DateTime.now().minusDays(2).toDate());
        stubDateField(entity, L_DATE_TO, null);

        Entity previous = mockEntity(80L);
        when(searchResult.getEntities()).thenReturn(Lists.newArrayList(previous));

        boolean result = technologicalProcessRateItemHooks.onDelete(dataDefinition, entity);

        assertTrue(result);
        verify(previous).setField(L_DATE_TO, null);
        verify(dataDefinition).save(previous);
    }

    @Test
    public void shouldClosePreviousPeriodOnSave() {
        Date dateFrom = new DateTime(2024, 5, 10, 0, 0).toDate();
        stubDateField(entity, L_DATE_FROM, dateFrom);
        stubDateField(entity, L_DATE_TO, null);

        Entity previous = mockEntity(80L);
        stubDateField(previous, L_DATE_TO, null);
        when(searchResult.getEntities()).thenReturn(Lists.newArrayList(previous));

        Entity savedPrevious = mockEntity(80L);
        when(savedPrevious.isValid()).thenReturn(true);
        when(dataDefinition.save(previous)).thenReturn(savedPrevious);

        when(rateItemDD.count(any(SearchCriterion.class))).thenReturn(0L);

        technologicalProcessRateItemHooks.onSave(dataDefinition, entity);

        verify(previous).setField(L_DATE_TO, new DateTime(dateFrom).minusDays(1).toDate());
        verify(dataDefinition).save(previous);
        verify(entity, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAddErrorOnSaveWhenRateForGivenTimeExists() {
        Date dateFrom = new DateTime(2024, 5, 10, 0, 0).toDate();
        stubDateField(entity, L_DATE_FROM, dateFrom);
        stubDateField(entity, L_DATE_TO, null);

        when(rateItemDD.count(any(SearchCriterion.class))).thenReturn(2L);

        technologicalProcessRateItemHooks.onSave(dataDefinition, entity);

        verify(entity).addError(fieldDefinition, "basic.technologicalProcessRateItem.validation.otherComponentsExist");
        verify(dataDefinition, never()).save(any(Entity.class));
    }

}
