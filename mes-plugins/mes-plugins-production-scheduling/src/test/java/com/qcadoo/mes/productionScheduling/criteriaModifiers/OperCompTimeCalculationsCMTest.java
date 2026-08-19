package com.qcadoo.mes.productionScheduling.criteriaModifiers;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.operationTimeCalculations.constants.OperationTimeCalculationsConstants;
import com.qcadoo.mes.technologies.constants.TechnologiesConstants;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.search.JoinType;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.internal.api.DataAccessService;
import com.qcadoo.model.internal.api.InternalDataDefinition;
import com.qcadoo.testing.model.EntityListMock;
import com.qcadoo.view.api.components.lookup.FilterValueHolder;

public class OperCompTimeCalculationsCMTest {

    @InjectMocks
    private OperCompTimeCalculationsCM operCompTimeCalculationsCM;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private DataDefinition orderTimeCalculationDD, technologyDD;

    @Mock
    private SearchCriteriaBuilder scb, findScb;

    @Mock
    private FilterValueHolder filterValueHolder;

    @Mock
    private Entity orderTimeCalculation, technology, operationComponent;

    @Mock
    private DataAccessService dataAccessService;

    @Mock
    private InternalDataDefinition internalDataDefinition;

    @Mock
    private Entity referencedEntity;

    @Before
    public void init() throws Exception {
        MockitoAnnotations.initMocks(this);

        Field dataAccessServiceField = SearchRestrictions.class.getDeclaredField("dataAccessService");
        dataAccessServiceField.setAccessible(true);
        dataAccessServiceField.set(null, dataAccessService);
        given(dataAccessService.getDataDefinition(Mockito.anyString(), Mockito.anyString()))
                .willReturn(internalDataDefinition);
        given(dataAccessService.get(any(InternalDataDefinition.class), Mockito.anyLong())).willReturn(referencedEntity);
        given(dataAccessService.convertToDatabaseEntity(any(Entity.class))).willReturn(new Object());

        given(dataDefinitionService.get(OperationTimeCalculationsConstants.PLUGIN_PRODUCTION_SCHEDULING_IDENTIFIER,
                OperationTimeCalculationsConstants.MODEL_ORDER_TIME_CALCULATION)).willReturn(orderTimeCalculationDD);
        given(dataDefinitionService.get(TechnologiesConstants.PLUGIN_IDENTIFIER, TechnologiesConstants.MODEL_TECHNOLOGY))
                .willReturn(technologyDD);
        given(orderTimeCalculationDD.find()).willReturn(findScb);
        given(findScb.add(any(SearchCriterion.class))).willReturn(findScb);
        given(findScb.setMaxResults(1)).willReturn(findScb);
    }

    @Test
    public void shouldRestrictToNothingWhenOrderParameterIsMissing() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.ORDER_PARAMETER)).willReturn(false);

        // when
        operCompTimeCalculationsCM.showEntriesForOrder(scb, filterValueHolder);

        // then
        verify(scb).add(any(SearchCriterion.class));
    }

    @Test
    public void shouldRestrictToNothingWhenOrderTimeCalculationIsMissing() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.ORDER_PARAMETER)).willReturn(true);
        given(filterValueHolder.getLong(OperCompTimeCalculationsCM.ORDER_PARAMETER)).willReturn(11L);
        given(findScb.uniqueResult()).willReturn(null);

        // when
        operCompTimeCalculationsCM.showEntriesForOrder(scb, filterValueHolder);

        // then
        verify(scb).add(any(SearchCriterion.class));
    }

    @Test
    public void shouldRestrictToOrderTimeCalculationWhenItExists() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.ORDER_PARAMETER)).willReturn(true);
        given(filterValueHolder.getLong(OperCompTimeCalculationsCM.ORDER_PARAMETER)).willReturn(11L);
        given(findScb.uniqueResult()).willReturn(orderTimeCalculation);

        // when
        operCompTimeCalculationsCM.showEntriesForOrder(scb, filterValueHolder);

        // then
        verify(scb).add(any(SearchCriterion.class));
    }

    @Test
    public void shouldRestrictToNothingWhenTechnologyParameterIsMissing() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(false);

        // when
        operCompTimeCalculationsCM.showEntriesForTechnology(scb, filterValueHolder);

        // then
        verify(scb).add(any(SearchCriterion.class));
        verify(scb, never()).createAlias(Mockito.anyString(), Mockito.anyString(), any(JoinType.class));
    }

    @Test
    public void shouldRestrictToNothingWhenTechnologyHasNoOperationComponents() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(true);
        given(filterValueHolder.getLong(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(21L);
        given(technologyDD.get(21L)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS)).willReturn(EntityListMock.create());

        // when
        operCompTimeCalculationsCM.showEntriesForTechnology(scb, filterValueHolder);

        // then
        verify(scb).add(any(SearchCriterion.class));
        verify(scb, never()).createAlias(Mockito.anyString(), Mockito.anyString(), any(JoinType.class));
    }

    @Test
    public void shouldRestrictToTechnologyOperationComponents() {
        // given
        given(filterValueHolder.has(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(true);
        given(filterValueHolder.getLong(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(21L);
        given(technologyDD.get(21L)).willReturn(technology);
        given(operationComponent.getId()).willReturn(31L);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(operationComponent)));

        // when
        operCompTimeCalculationsCM.showEntriesForTechnology(scb, filterValueHolder);

        // then
        verify(scb).createAlias(Mockito.anyString(), Mockito.anyString(), any(JoinType.class));
        verify(scb, Mockito.times(2)).add(any(SearchCriterion.class));
    }

}
