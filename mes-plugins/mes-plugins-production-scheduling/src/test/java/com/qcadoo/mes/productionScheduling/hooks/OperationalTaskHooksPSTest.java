package com.qcadoo.mes.productionScheduling.hooks;

import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.basic.ShiftsService;
import com.qcadoo.mes.basicProductionCounting.BasicProductionCountingService;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTime;
import com.qcadoo.mes.operationTimeCalculations.OperationWorkTimeService;
import com.qcadoo.mes.orders.constants.OperationalTaskFields;
import com.qcadoo.mes.timeNormsForOperations.NormService;
import com.qcadoo.mes.timeNormsForOperations.constants.TechnologyOperationComponentFieldsTNFO;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.testing.model.EntityListMock;

public class OperationalTaskHooksPSTest {

    @InjectMocks
    private OperationalTaskHooksPS operationalTaskHooksPS;

    @Mock
    private OperationWorkTimeService operationWorkTimeService;

    @Mock
    private ShiftsService shiftsService;

    @Mock
    private NormService normService;

    @Mock
    private ParameterService parameterService;

    @Mock
    private BasicProductionCountingService basicProductionCountingService;

    @Mock
    private DataDefinition operationalTaskDD;

    @Mock
    private Entity operationalTask, operationalTaskDB, technologyOperationComponent, staff, worker1, worker2, order, parameter;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void shouldSetActualStaffFromOptimalStaffWhenNull() {
        // given
        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF)).willReturn(3);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(null);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS)).willReturn(EntityListMock.create());
        given(operationalTask.getId()).willReturn(null);
        given(technologyOperationComponent
                .getBooleanField(TechnologyOperationComponentFieldsTNFO.TJ_DECREASES_FOR_ENLARGED_STAFF)).willReturn(false);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.ACTUAL_STAFF, 3);
        verify(operationalTask).addGlobalMessage("orders.operationalTask.error.workersQuantityDifferentThanActualStaff");
    }

    @Test
    public void shouldDefaultOptimalStaffToOneWithoutOperationComponent() {
        // given
        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT)).willReturn(null);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(null);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1)));
        given(operationalTask.getBelongsToField(OperationalTaskFields.STAFF)).willReturn(staff);
        given(operationalTask.getId()).willReturn(null);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.ACTUAL_STAFF, 1);
        verify(operationalTask).setField(OperationalTaskFields.WORKERS, Collections.singletonList(staff));
        verify(operationalTask, never()).addGlobalMessage(anyString());
    }

    @Test
    public void shouldClearStaffWhenMoreThanOneWorker() {
        // given
        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT)).willReturn(null);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(2);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1, worker2)));
        given(operationalTask.getBelongsToField(OperationalTaskFields.STAFF)).willReturn(staff);
        given(operationalTask.getId()).willReturn(null);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.STAFF, null);
        verify(operationalTask, never()).addGlobalMessage(anyString());
    }

    @Test
    public void shouldSetStaffFromSingleWorkerWhenDbTaskHadDifferentWorkers() {
        // given
        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT)).willReturn(null);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(1);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1)));
        given(operationalTask.getBelongsToField(OperationalTaskFields.STAFF)).willReturn(null);
        given(operationalTask.getId()).willReturn(10L);
        given(operationalTaskDD.get(10L)).willReturn(operationalTaskDB);
        given(operationalTaskDB.getManyToManyField(OperationalTaskFields.WORKERS)).willReturn(EntityListMock.create());
        given(operationalTaskDB.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(1);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.STAFF, worker1);
    }

    @Test
    public void shouldClearWorkersWhenSingleWorkerMatchesDbTask() {
        // given
        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT)).willReturn(null);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(1);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1)));
        given(operationalTask.getBelongsToField(OperationalTaskFields.STAFF)).willReturn(null);
        given(operationalTask.getId()).willReturn(10L);
        given(operationalTaskDD.get(10L)).willReturn(operationalTaskDB);
        given(operationalTaskDB.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1)));
        given(operationalTaskDB.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(1);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.WORKERS, Collections.emptyList());
    }

    @Test
    public void shouldUpdateFinishDateWhenTjDecreasesForEnlargedStaff() {
        // given
        Date startDate = new Date();
        Date finishDate = new Date(startDate.getTime() + 7200000L);

        given(operationalTask.getBelongsToField(OperationalTaskFields.TECHNOLOGY_OPERATION_COMPONENT))
                .willReturn(technologyOperationComponent);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.OPTIMAL_STAFF)).willReturn(2);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.MIN_STAFF)).willReturn(1);
        given(technologyOperationComponent
                .getBooleanField(TechnologyOperationComponentFieldsTNFO.TJ_DECREASES_FOR_ENLARGED_STAFF)).willReturn(true);
        given(technologyOperationComponent.getIntegerField(TechnologyOperationComponentFieldsTNFO.TIME_NEXT_OPERATION))
                .willReturn(60);
        given(operationalTask.getIntegerField(OperationalTaskFields.ACTUAL_STAFF)).willReturn(null, 2);
        given(operationalTask.getManyToManyField(OperationalTaskFields.WORKERS))
                .willReturn(EntityListMock.create(Arrays.asList(worker1, worker2)));
        given(operationalTask.getId()).willReturn(null);
        given(operationalTask.getBelongsToField(OperationalTaskFields.ORDER)).willReturn(order);
        given(operationalTask.getBelongsToField(OperationalTaskFields.WORKSTATION)).willReturn(null);
        given(operationalTask.getDateField(OperationalTaskFields.START_DATE)).willReturn(startDate);

        given(parameterService.getParameter()).willReturn(parameter);
        given(parameter.getBooleanField("includeTpzSG")).willReturn(true);
        given(parameter.getBooleanField("includeAdditionalTimeSG")).willReturn(true);

        given(basicProductionCountingService.getOperationComponentRuns(order, technologyOperationComponent))
                .willReturn(BigDecimal.ONE);
        given(normService.getStaffFactor(any(Entity.class), any(Integer.class))).willReturn(BigDecimal.ONE);

        OperationWorkTime operationWorkTime = new OperationWorkTime();
        operationWorkTime.setMachineWorkTime(3600);
        given(operationWorkTimeService.estimateOperationWorkTime(any(Entity.class), any(Entity.class), any(BigDecimal.class),
                any(Boolean.class), any(Boolean.class), any(Boolean.class), any(BigDecimal.class)))
                .willReturn(operationWorkTime);
        given(normService.getTechOperCompWorkstationTime(any(Entity.class), any(Long.class)))
                .willReturn(Optional.<Entity> empty());
        given(shiftsService.findDateToForProductionLine(startDate, 3600, null)).willReturn(finishDate);

        // when
        operationalTaskHooksPS.setStaff(operationalTaskDD, operationalTask);

        // then
        verify(operationalTask).setField(OperationalTaskFields.FINISH_DATE,
                Date.from(finishDate.toInstant().plusSeconds(60)));
    }

}
