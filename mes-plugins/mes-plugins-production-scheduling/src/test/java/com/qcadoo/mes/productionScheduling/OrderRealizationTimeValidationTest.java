package com.qcadoo.mes.productionScheduling;

import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basicProductionCounting.BasicProductionCountingService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.technologies.ProductionLinesService;
import com.qcadoo.mes.technologies.TechnologyService;
import com.qcadoo.mes.technologies.constants.TechnologyOperationComponentFields;
import com.qcadoo.mes.technologies.dto.ProductQuantitiesHolder;
import com.qcadoo.mes.timeNormsForOperations.NormService;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;
import com.qcadoo.testing.model.EntityListMock;

/**
 * Non-functional boundary tests: null time norms, zero cycles and missing optional data must not break time estimation.
 */
public class OrderRealizationTimeValidationTest {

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
    private Entity order, operationComponent, productionLine, parameter, operCompTimeCalculation;

    @Mock
    private DataDefinition operCompTimeCalculationDD;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(numberService.getMathContext()).willReturn(MathContext.DECIMAL64);
        given(parameterService.getParameter()).willReturn(parameter);
        given(parameter.getBooleanField("workstationsQuantityFromProductionLine")).willReturn(false);
        given(normService.getStaffFactor(any(Entity.class), any(Integer.class))).willReturn(BigDecimal.ONE);
        given(operationComponent.getHasManyField(TechnologyOperationComponentFields.CHILDREN))
                .willReturn(EntityListMock.create());
        given(operationComponent.getIntegerField(TechnologyOperationComponentFields.QUANTITY_OF_WORKSTATIONS)).willReturn(1);
        given(operationWorkTimeService.createOrGetOperCompTimeCalculation(order, operationComponent))
                .willReturn(operCompTimeCalculation);
        given(operCompTimeCalculation.getDataDefinition()).willReturn(operCompTimeCalculationDD);
    }

    @Test
    public void shouldTreatNullTimeNormsAsZero() {
        // given null TJ, TPZ and TIME_NEXT_OPERATION
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(5));
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TJ)).willReturn(null);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TPZ)).willReturn(null);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(null);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, true, true,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then
        assertEquals(0, time);
    }

    @Test
    public void shouldReturnZeroTimeForZeroCycles() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent)).willReturn(BigDecimal.ZERO);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TJ)).willReturn(100);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TPZ)).willReturn(null);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(null);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, true, true,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then
        assertEquals(0, time);
    }

    @Test
    public void shouldIncludeOnlyTpzWhenTjIsNull() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(2));
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TJ)).willReturn(null);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TPZ)).willReturn(15);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(null);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, true, false,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then
        assertEquals(15, time);
    }

    @Test
    public void shouldIgnoreTpzAndAdditionalTimeWhenNotRequested() {
        // given
        given(basicProductionCountingService.getOperationComponentRuns(order, operationComponent))
                .willReturn(BigDecimal.valueOf(2));
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TJ)).willReturn(10);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TPZ)).willReturn(15);
        given(operationComponent.getField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION)).willReturn(20);

        // when
        int time = orderRealizationTimeService.estimateOperationTimeConsumption(null, order, operationComponent, false, false,
                true, productionLine, Optional.<ProductQuantitiesHolder> empty());

        // then
        assertEquals(20, time);
    }

}
