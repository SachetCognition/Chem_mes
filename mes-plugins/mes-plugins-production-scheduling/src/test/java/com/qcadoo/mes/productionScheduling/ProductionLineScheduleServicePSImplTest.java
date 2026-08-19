package com.qcadoo.mes.productionScheduling;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.google.common.collect.Maps;
import com.qcadoo.mes.lineChangeoverNormsForOrders.LineChangeoverNormsForOrdersService;
import com.qcadoo.mes.lineChangeoverNormsForOrders.constants.ProductionLineSchedulePositionFieldsLCNFO;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.operationTimeCalculations.constants.OperationTimeCalculationsConstants;
import com.qcadoo.mes.operationTimeCalculations.constants.OrderTimeCalculationFields;
import com.qcadoo.mes.orders.constants.ProductionLineSchedulePositionFields;
import com.qcadoo.mes.orders.listeners.ProductionLinePositionNewData;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.EntityTree;
import com.qcadoo.model.api.EntityTreeNode;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.api.search.SearchResult;
import com.qcadoo.model.internal.api.DataAccessService;
import com.qcadoo.testing.model.EntityListMock;

public class ProductionLineScheduleServicePSImplTest {

    @InjectMocks
    private ProductionLineScheduleServicePSImpl productionLineScheduleServicePS;

    @Mock
    private ProductionSchedulingService productionSchedulingService;

    @Mock
    private LineChangeoverNormsForOrdersService lineChangeoverNormsForOrdersService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private OrderRealizationTimeService orderRealizationTimeService;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private DataAccessService dataAccessService;

    @Mock
    private DataDefinition planOrderTimeCalculationDD, positionDD;

    @Mock
    private SearchCriteriaBuilder planScb, deleteScb;

    @Mock
    private SearchResult deleteResult;

    @Mock
    private Entity productionLine, position, technology, previousOrder, productionLineSchedule, order, changeover,
            orderTimeCalculation;

    @Mock
    private EntityTree operationComponents;

    @Mock
    private EntityTreeNode rootComponent;

    @Before
    public void init() throws Exception {
        MockitoAnnotations.initMocks(this);

        Field dataAccessServiceField = SearchRestrictions.class.getDeclaredField("dataAccessService");
        dataAccessServiceField.setAccessible(true);
        dataAccessServiceField.set(null, dataAccessService);
        given(dataAccessService.convertToDatabaseEntity(any(Entity.class))).willReturn(new Object());

        given(position.getBelongsToField(ProductionLineSchedulePositionFields.PRODUCTION_LINE_SCHEDULE))
                .willReturn(productionLineSchedule);
        given(position.getBelongsToField(ProductionLineSchedulePositionFields.ORDER)).willReturn(order);
        given(technology.getTreeField(TechnologyFields.OPERATION_COMPONENTS)).willReturn(operationComponents);
        given(operationComponents.getRoot()).willReturn(rootComponent);
    }

    @Test
    public void shouldSavePositionWithChangeover() {
        // given
        ProductionLinePositionNewData newData = new ProductionLinePositionNewData(new Date(), new Date(), changeover);
        given(position.getDataDefinition()).willReturn(positionDD);

        // when
        productionLineScheduleServicePS.savePosition(position, newData);

        // then
        verify(position).setField(ProductionLineSchedulePositionFieldsLCNFO.LINE_CHANGEOVER_NORM, changeover);
        verify(positionDD).fastSave(position);
    }

    @Test
    public void shouldNotCreatePositionNewDataWhenPathTimeIsZero() {
        // given
        Map<Long, ProductionLinePositionNewData> newDataMap = Maps.newHashMap();
        given(orderRealizationTimeService.estimateOperationTimeConsumption(productionLineSchedule, order, rootComponent,
                true, true, true, productionLine, Optional.empty())).willReturn(0);

        // when
        productionLineScheduleServicePS.createProductionLinePositionNewData(newDataMap, productionLine, new Date(),
                position, technology, previousOrder);

        // then
        Assert.assertTrue(newDataMap.isEmpty());
        verify(productionSchedulingService, never()).scheduleOperationsInOrder(any(Entity.class), any(Entity.class),
                any(Date.class), any(Entity.class));
    }

    @Test
    public void shouldCreatePositionNewDataWithoutChangeover() {
        // given
        Map<Long, ProductionLinePositionNewData> newDataMap = Maps.newHashMap();
        Date finishDate = new Date();
        Date effectiveFrom = new Date(finishDate.getTime() - 3600000L);
        given(orderRealizationTimeService.estimateOperationTimeConsumption(productionLineSchedule, order, rootComponent,
                true, true, true, productionLine, Optional.empty())).willReturn(3600);
        given(lineChangeoverNormsForOrdersService.getChangeover(previousOrder, technology, productionLine))
                .willReturn(null);
        given(productionSchedulingService.scheduleOperationsInOrder(productionLineSchedule, order, finishDate,
                productionLine)).willReturn(orderTimeCalculation);
        given(orderTimeCalculation.getDateField(OrderTimeCalculationFields.EFFECTIVE_DATE_FROM)).willReturn(effectiveFrom);
        given(orderTimeCalculation.getDateField(OrderTimeCalculationFields.EFFECTIVE_DATE_TO)).willReturn(finishDate);
        given(productionLine.getId()).willReturn(7L);

        // when
        productionLineScheduleServicePS.createProductionLinePositionNewData(newDataMap, productionLine, finishDate,
                position, technology, previousOrder);

        // then
        verify(operationWorkTimeService).deletePlanOperCompTimeCalculations(productionLineSchedule, order, productionLine);
        Assert.assertTrue(newDataMap.containsKey(7L));
        Assert.assertNull(newDataMap.get(7L).getChangeover());
    }

    @Test
    public void shouldOnlyDeletePlanCalculationsWhenNoPlanOrderTimeCalculationExists() {
        // given
        given(dataDefinitionService.get(OperationTimeCalculationsConstants.PLUGIN_PRODUCTION_SCHEDULING_IDENTIFIER,
                OperationTimeCalculationsConstants.MODEL_PLAN_ORDER_TIME_CALCULATION)).willReturn(planOrderTimeCalculationDD);
        given(planOrderTimeCalculationDD.find()).willReturn(planScb);
        given(planScb.add(any(SearchCriterion.class))).willReturn(planScb);
        given(planScb.setMaxResults(1)).willReturn(planScb);
        given(planScb.uniqueResult()).willReturn(null);
        given(planScb.list()).willReturn(deleteResult);
        given(deleteResult.getEntities()).willReturn(EntityListMock.create());

        // when
        productionLineScheduleServicePS.copyPS(productionLineSchedule, order, productionLine);

        // then
        verify(operationWorkTimeService, never()).deleteOperCompTimeCalculations(order);
        verify(planOrderTimeCalculationDD).delete(new Long[] {});
    }

}
