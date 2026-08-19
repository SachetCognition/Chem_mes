package com.qcadoo.mes.productionScheduling;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basicProductionCounting.BasicProductionCountingService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.operationTimeCalculations.constants.OperCompTimeCalculationsFields;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.technologies.ProductionLinesService;
import com.qcadoo.mes.technologies.TechnologyService;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.mes.technologies.constants.TechnologyOperationComponentFields;
import com.qcadoo.mes.timeNormsForOperations.NormService;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.testing.model.EntityListMock;

import java.util.Optional;

import com.qcadoo.mes.technologies.dto.ProductQuantitiesHolder;

public class OrderRealizationTimeServiceImplTest {

    @InjectMocks
    private OrderRealizationTimeServiceImpl orderRealizationTimeService;

    @Mock
    private NumberService numberService;

    @Mock
    private ProductionLinesService productionLinesService;

    @Mock
    private ParameterService parameterService;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private NormService normService;

    @Mock
    private TechnologyService technologyService;

    @Mock
    private BasicProductionCountingService basicProductionCountingService;

    @Mock
    private Entity order, technology, operationComponent, productionLine, parameter, operCompTimeCalculation;

    @Mock
    private DataDefinition operCompTimeCalculationDD;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(numberService.getMathContext()).willReturn(MathContext.DECIMAL64);
        given(parameterService.getParameter()).willReturn(parameter);
        given(normService.getStaffFactor(any(Entity.class), any(Integer.class))).willReturn(BigDecimal.ONE);
    }

    private void stubOperationComponent(final Entity component, final Integer tj, final Integer tpz,
            final Integer timeNextOperation, final Integer workstationsCount, final boolean isTjDivisible) {
        given(component.getBooleanField(TechnologyOperationComponentFieldsTNFO.IS_TJ_DIVISIBLE)).willReturn(isTjDivisible);
        given(component.getField(TechnologyOperationComponentFieldsTNFO.TJ)).willReturn(tj);
        given(component.getField(TechnologyOperationComponentFieldsTNFO.TPZ)).willReturn(tpz);
        given(component.getField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(timeNextOperation);
        given(component.getIntegerField(TechnologyOperationComponentFields.QUANTITY_OF_WORKSTATIONS))
                .willReturn(workstationsCount);
        given(component.getHasManyField(TechnologyOperationComponentFields.CHILDREN)).willReturn(EntityListMock.create());
    }

    @Test
    public void shouldEstimateOperationTimeConsumptionForSingleOperation() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(3));
        given(parameter.getBooleanField("workstationsQuantityFromProductionLine")).willReturn(false);
        stubOperationComponent(operationComponent, 10, 5, 7, 2, false);
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(order, operationComponent))
                .willReturn(operCompTimeCalculation);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationDD);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, true, true,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then 3 cycles / 2 workstations -> ceil(1.5) = 2; 2 * tj(10) = 20; + tpz(5) + timeNextOperation(7) = 32
        assertEquals(32, time);
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.OPERATION_OFF_SET, 0);
        verify(operCompTimeCalculation).setField(OperCompTimeCalculationsFields.EFFECTIVE_OPERATION_REALIZATION_TIME, 32);
        verify(operCompTimeCalculationDD).save(operCompTimeCalculation);
    }

    @Test
    public void shouldMultiplyTpzAndAdditionalTimeByWorkstationsWhenNotMaxForWorkstation() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(4));
        given(parameter.getBooleanField("workstationsQuantityFromProductionLine")).willReturn(false);
        stubOperationComponent(operationComponent, 10, 5, 7, 2, true);
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(order, operationComponent))
                .willReturn(operCompTimeCalculation);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationDD);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, true, true,
                false, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then 4 cycles * tj(10) = 40; + tpz(5) * 2 + timeNextOperation(7) * 2 = 64
        assertEquals(64, time);
    }

    @Test
    public void shouldUseWorkstationsCountFromProductionLineWhenParameterIsSet() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(6));
        given(parameter.getBooleanField("workstationsQuantityFromProductionLine")).willReturn(true);
        given(productionLinesService.getWorkstationTypesCount(operationComponent, productionLine)).willReturn(3);
        stubOperationComponent(operationComponent, 10, 0, 0, 1, true);
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(order, operationComponent))
                .willReturn(operCompTimeCalculation);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationDD);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, false, false,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then 6 cycles / 3 workstations = 2; 2 * tj(10) = 20
        assertEquals(20, time);
        verify(productionLinesService).getWorkstationTypesCount(operationComponent, productionLine);
    }

    @Test
    public void shouldEstimateTotalWorkTimeForOrder() {
        // given
        OperationWorkTime operationWorkTime = new OperationWorkTime();
        operationWorkTime.setLaborWorkTime(10);
        operationWorkTime.setMachineWorkTime(20);
        operationWorkTime.setDuration(30);

        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(operationComponent, operationComponent)));
        given(operationComponent.getBooleanField(TechnologyOperationComponentFieldsTNFO.TJ_DECREASES_FOR_ENLARGED_STAFF))
                .willReturn(false);
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.ONE);
        given(operationWorkTimeService.estimateOperationWorkTime(eq(order), eq(operationComponent), any(BigDecimal.class),
                anyBoolean(), anyBoolean(), anyBoolean(), any(BigDecimal.class))).willReturn(operationWorkTime);

        // when
        OperationWorkTime totalWorkTime = orderRealizationTimeService.estimateTotalWorkTimeForOrder(order, true, true, false);

        // then
        assertEquals(Integer.valueOf(20), totalWorkTime.getLaborWorkTime());
        assertEquals(Integer.valueOf(40), totalWorkTime.getMachineWorkTime());
        assertEquals(Integer.valueOf(60), totalWorkTime.getDuration());
    }

    @Test
    public void shouldApplyStaffFactorWhenTjDecreasesForEnlargedStaff() {
        // given
        OperationWorkTime operationWorkTime = new OperationWorkTime();
        operationWorkTime.setLaborWorkTime(5);
        operationWorkTime.setMachineWorkTime(6);
        operationWorkTime.setDuration(7);

        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(Arrays.asList(operationComponent)));
        given(operationComponent.getBooleanField(TechnologyOperationComponentFieldsTNFO.TJ_DECREASES_FOR_ENLARGED_STAFF))
                .willReturn(true);
        given(operationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF)).willReturn(4);
        given(operationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.MIN_STAFF)).willReturn(2);
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.ONE);
        given(operationWorkTimeService.estimateOperationWorkTime(eq(order), eq(operationComponent), any(BigDecimal.class),
                anyBoolean(), anyBoolean(), anyBoolean(), eq(BigDecimal.valueOf(0.5)))).willReturn(operationWorkTime);

        // when
        OperationWorkTime totalWorkTime = orderRealizationTimeService.estimateTotalWorkTimeForOrder(order, false, false, false);

        // then
        assertEquals(Integer.valueOf(5), totalWorkTime.getLaborWorkTime());
        assertEquals(Integer.valueOf(6), totalWorkTime.getMachineWorkTime());
        assertEquals(Integer.valueOf(7), totalWorkTime.getDuration());
    }

}
