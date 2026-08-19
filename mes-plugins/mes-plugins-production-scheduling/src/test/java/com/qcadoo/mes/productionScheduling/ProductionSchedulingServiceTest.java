package com.qcadoo.mes.productionScheduling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyMapOf;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.sql.Timestamp;
import java.util.Arrays;
import java.util.Date;
import java.util.Optional;

import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.qcadoo.mes.basic.ShiftsService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.operationTimeCalculations.constants.OperCompTimeCalculationsFields;
import com.qcadoo.mes.operationTimeCalculations.constants.OperationTimeCalculationsConstants;
import com.qcadoo.mes.operationTimeCalculations.constants.OrderTimeCalculationFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.productionScheduling.constants.OrderFieldsPS;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.search.JoinType;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchOrder;
import com.qcadoo.model.api.search.SearchResult;
import com.qcadoo.model.api.search.SearchRestrictions;
import com.qcadoo.model.internal.api.DataAccessService;

public class ProductionSchedulingServiceTest {

    @InjectMocks
    private ProductionSchedulingService productionSchedulingService;

    @Mock
    private ShiftsService shiftsService;

    @Mock
    private DataDefinitionService dataDefinitionService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Mock
    private DataDefinition operCompTimeCalculationDD, orderTimeCalculationDD, operCompTimeCalculationEntityDD;

    @Mock
    private SearchCriteriaBuilder operCompScb, orderTimeScb;

    @Mock
    private SearchResult operCompSearchResult;

    @Mock
    private Entity order, productionLine, operCompTimeCalculation, orderTimeCalculation, savedOrderTimeCalculation,
            technologyOperationComponent;

    @Mock
    private DataAccessService dataAccessService;

    @Before
    public void init() throws Exception {
        MockitoAnnotations.initMocks(this);

        Field dataAccessServiceField = SearchRestrictions.class.getDeclaredField("dataAccessService");
        dataAccessServiceField.setAccessible(true);
        dataAccessServiceField.set(null, dataAccessService);
        given(dataAccessService.convertToDatabaseEntity(any(Entity.class))).willReturn(new Object());

        given(dataDefinitionService.get(OperationTimeCalculationsConstants.PLUGIN_PRODUCTION_SCHEDULING_IDENTIFIER,
                OperationTimeCalculationsConstants.MODEL_OPER_COMP_TIME_CALCULATION)).willReturn(operCompTimeCalculationDD);
        given(dataDefinitionService.get(OperationTimeCalculationsConstants.PLUGIN_PRODUCTION_SCHEDULING_IDENTIFIER,
                OperationTimeCalculationsConstants.MODEL_ORDER_TIME_CALCULATION)).willReturn(orderTimeCalculationDD);

        given(operCompTimeCalculationDD.find()).willReturn(operCompScb);
        given(operCompScb.createAlias(anyString(), anyString(), any(JoinType.class))).willReturn(operCompScb);
        given(operCompScb.add(any(SearchCriterion.class))).willReturn(operCompScb);
        given(operCompScb.addOrder(any(SearchOrder.class))).willReturn(operCompScb);
        given(operCompScb.list()).willReturn(operCompSearchResult);

        given(orderTimeCalculationDD.find()).willReturn(orderTimeScb);
        given(orderTimeScb.add(any(SearchCriterion.class))).willReturn(orderTimeScb);
        given(orderTimeScb.setMaxResults(1)).willReturn(orderTimeScb);
    }

    @Test
    public void shouldReturnFinishDateFromShiftsService() {
        // given
        Date startDate = new Date();
        Date expectedFinishDate = new Date(startDate.getTime() + 10000L);
        given(shiftsService.findDateToForProductionLine(startDate, 100L, productionLine)).willReturn(expectedFinishDate);

        // when
        Date finishDate = productionSchedulingService.getFinishDate(productionLine, startDate, 100L);

        // then
        assertEquals(expectedFinishDate, finishDate);
    }

    @Test
    public void shouldReturnNearestWorkingDateAsStartDateWhenOffsetIsZero() {
        // given
        Date orderStartDate = new Date();
        DateTime nearestWorkingDate = new DateTime(orderStartDate).plusHours(2);
        given(shiftsService.getNearestWorkingDate(any(DateTime.class), eq(productionLine)))
                .willReturn(Optional.of(nearestWorkingDate));

        // when
        Date startDate = productionSchedulingService.getStartDate(productionLine, orderStartDate, 0);

        // then
        assertEquals(nearestWorkingDate.toDate(), startDate);
    }

    @Test
    public void shouldReturnNullStartDateWhenNoNearestWorkingDateFound() {
        // given
        Date orderStartDate = new Date();
        given(shiftsService.getNearestWorkingDate(any(DateTime.class), eq(productionLine)))
                .willReturn(Optional.<DateTime> empty());

        // when
        Date startDate = productionSchedulingService.getStartDate(productionLine, orderStartDate, 0);

        // then
        assertNull(startDate);
    }

    @Test
    public void shouldReturnShiftedStartDateWhenOffsetIsPositive() {
        // given
        Date orderStartDate = new Date();
        Date shiftedDate = new Date(orderStartDate.getTime() + 60000L);
        given(shiftsService.findDateToForProductionLine(orderStartDate, 60, productionLine)).willReturn(shiftedDate);

        // when
        Date startDate = productionSchedulingService.getStartDate(productionLine, orderStartDate, 60);

        // then
        assertEquals(shiftedDate, startDate);
    }

    @Test
    public void shouldReturnChildrenMaxEndTimeForOrder() {
        // given
        Timestamp maxEndTime = new Timestamp(System.currentTimeMillis());
        given(order.getId()).willReturn(1L);
        given(technologyOperationComponent.getId()).willReturn(2L);
        given(jdbcTemplate.queryForObject(anyString(), anyMapOf(String.class, Object.class), eq(Timestamp.class)))
                .willReturn(maxEndTime);

        // when
        Date childrenMaxEndTime = productionSchedulingService.getChildrenMaxEndTime(order, technologyOperationComponent);

        // then
        assertEquals(maxEndTime, childrenMaxEndTime);
    }

    @Test
    public void shouldReturnChildrenMaxEndTimeWithoutOrder() {
        // given
        Timestamp maxEndTime = new Timestamp(System.currentTimeMillis());
        given(technologyOperationComponent.getId()).willReturn(2L);
        given(jdbcTemplate.queryForObject(anyString(), anyMapOf(String.class, Object.class), eq(Timestamp.class)))
                .willReturn(maxEndTime);

        // when
        Date childrenMaxEndTime = productionSchedulingService.getChildrenMaxEndTime(null, technologyOperationComponent);

        // then
        assertEquals(maxEndTime, childrenMaxEndTime);
    }

    @Test
    public void shouldScheduleOrderAndSetGeneratedEndDate() {
        // given
        Date orderStartDate = new Date();
        Date effectiveDateTo = new Date(orderStartDate.getTime() + 3600000L);
        Date roundedEffectiveDateTo = new Date(orderStartDate.getTime() + 3600000L);

        given(order.getId()).willReturn(1L);
        given(order.getDateField(OrderFields.START_DATE)).willReturn(orderStartDate);
        given(order.getBelongsToField(OrderFields.PRODUCTION_LINE)).willReturn(productionLine);

        given(operCompSearchResult.getEntities()).willReturn(Arrays.asList(operCompTimeCalculation));
        given(operCompTimeCalculation.getIntegerField(OperCompTimeCalculationsFields.OPERATION_OFF_SET)).willReturn(0);
        given(operCompTimeCalculation.getIntegerField(OperCompTimeCalculationsFields.EFFECTIVE_OPERATION_REALIZATION_TIME))
                .willReturn(3600);
        given(operCompTimeCalculation.getBelongsToField(OperCompTimeCalculationsFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(technologyOperationComponent.getId()).willReturn(2L);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationEntityDD);

        given(shiftsService.getNearestWorkingDate(any(DateTime.class), eq(productionLine)))
                .willReturn(Optional.of(new DateTime(orderStartDate)));
        given(shiftsService.findDateToForProductionLine(orderStartDate, 3600L, productionLine)).willReturn(effectiveDateTo);
        given(jdbcTemplate.queryForObject(anyString(), anyMapOf(String.class, Object.class), eq(Timestamp.class)))
                .willReturn(null);

        given(orderTimeScb.uniqueResult()).willReturn(orderTimeCalculation);
        given(orderTimeCalculation.getDataDefinition()).willReturn(orderTimeCalculationDD);
        given(orderTimeCalculationDD.save(orderTimeCalculation)).willReturn(savedOrderTimeCalculation);
        given(savedOrderTimeCalculation.getDateField(OrderTimeCalculationFields.EFFECTIVE_DATE_TO)).willReturn(effectiveDateTo);
        given(operationWorkTimeService.setDateToField(effectiveDateTo)).willReturn(roundedEffectiveDateTo);

        // when
        productionSchedulingService.scheduleOrder(order);

        // then
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.EFFECTIVE_DATE_FROM, orderStartDate);
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.EFFECTIVE_DATE_TO, effectiveDateTo);
        verify(operCompTimeCalculationEntityDD).save(operCompTimeCalculation);
        verify(orderTimeCalculation).setField(OrderTimeCalculationFields.EFFECTIVE_DATE_FROM, orderStartDate);
        verify(orderTimeCalculation).setField(OrderTimeCalculationFields.EFFECTIVE_DATE_TO, effectiveDateTo);
        verify(order).setField(OrderFieldsPS.GENERATED_END_DATE, roundedEffectiveDateTo);
    }

}
