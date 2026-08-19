package com.qcadoo.mes.productionScheduling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.eq;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basicProductionCounting.BasicProductionCountingService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.mes.technologies.ProductionLinesService;
import com.qcadoo.mes.technologies.TechnologyService;
import com.qcadoo.mes.technologies.constants.TechnologyFields;
import com.qcadoo.mes.timeNormsForOperations.NormService;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.testing.model.EntityListMock;

/**
 * Performance smoke test for order time calculations: estimating the total work time for a large order (many operation
 * components) must complete well within a generous time bound.
 */
public class SchedulingPerformanceSmokeTest {

    private static final int OPERATION_COMPONENTS_COUNT = 5000;

    private static final long TIME_BOUND_MILLIS = TimeUnit.SECONDS.toMillis(5);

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
    private Entity order, technology, operationComponent;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(numberService.getMathContext()).willReturn(MathContext.DECIMAL64);
    }

    @Test
    public void shouldEstimateTotalWorkTimeForLargeOrderWithinTimeBound() {
        // given
        OperationWorkTime operationWorkTime = new OperationWorkTime();
        operationWorkTime.setLaborWorkTime(1);
        operationWorkTime.setMachineWorkTime(2);
        operationWorkTime.setDuration(3);

        List<Entity> operationComponents = new ArrayList<>(OPERATION_COMPONENTS_COUNT);
        for (int i = 0; i < OPERATION_COMPONENTS_COUNT; i++) {
            operationComponents.add(operationComponent);
        }

        given(order.getBelongsToField(OrderFields.TECHNOLOGY)).willReturn(technology);
        given(technology.getHasManyField(TechnologyFields.OPERATION_COMPONENTS))
                .willReturn(EntityListMock.create(operationComponents));
        given(operationComponent.getBooleanField(TechnologyOperationComponentFieldsTNFO.TJ_DECREASES_FOR_ENLARGED_STAFF))
                .willReturn(false);
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent)).willReturn(BigDecimal.ONE);
        given(operationWorkTimeService.estimateOperationWorkTime(eq(order), eq(operationComponent), any(BigDecimal.class),
                anyBoolean(), anyBoolean(), anyBoolean(), any(BigDecimal.class))).willReturn(operationWorkTime);

        // when
        long start = System.nanoTime();
        OperationWorkTime totalWorkTime = orderRealizationTimeService.estimateTotalWorkTimeForOrder(order, true, true, false);
        long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        // then
        assertEquals(Integer.valueOf(OPERATION_COMPONENTS_COUNT), totalWorkTime.getLaborWorkTime());
        assertEquals(Integer.valueOf(2 * OPERATION_COMPONENTS_COUNT), totalWorkTime.getMachineWorkTime());
        assertEquals(Integer.valueOf(3 * OPERATION_COMPONENTS_COUNT), totalWorkTime.getDuration());
        assertTrue("estimateTotalWorkTimeForOrder for " + OPERATION_COMPONENTS_COUNT + " operation components took "
                + elapsedMillis + " ms (bound: " + TIME_BOUND_MILLIS + " ms)", elapsedMillis < TIME_BOUND_MILLIS);
    }

}
