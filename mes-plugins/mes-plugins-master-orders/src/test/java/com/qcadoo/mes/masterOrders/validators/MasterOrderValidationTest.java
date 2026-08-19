package com.qcadoo.mes.masterOrders.validators;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.masterOrders.constants.MasterOrderFields;
import com.qcadoo.mes.masterOrders.util.MasterOrderOrdersDataProvider;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.model.api.search.SearchRestrictions;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Non-functional validation tests: nulls, boundary values and extreme dates.
 */
@RunWith(PowerMockRunner.class)
@PrepareForTest(SearchRestrictions.class)
public class MasterOrderValidationTest {

    private MasterOrderValidators masterOrderValidators;

    @Mock
    private DataDefinition masterOrderDD;

    @Mock
    private FieldDefinition finishDateFieldDefinition;

    @Mock
    private Entity masterOrder;

    @Mock
    private ParameterService parameterService;

    @Mock
    private MasterOrderOrdersDataProvider masterOrderOrdersDataProvider;

    @Before
    public void init() {
        masterOrderValidators = new MasterOrderValidators();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(masterOrderValidators, "parameterService", parameterService);
        ReflectionTestUtils.setField(masterOrderValidators, "masterOrderOrdersDataProvider", masterOrderOrdersDataProvider);

        PowerMockito.mockStatic(SearchRestrictions.class);

        org.mockito.BDDMockito.given(masterOrderDD.getField(OrderFields.FINISH_DATE)).willReturn(finishDateFieldDefinition);
    }

    @Test
    public void shouldAcceptNullStartDateWithNonNullFinishDate() {
        // given
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, new Date());

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAcceptNonNullStartDateWithNullFinishDate() {
        // given
        stubDateField(masterOrder, MasterOrderFields.START_DATE, new Date());
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAcceptEqualStartAndFinishDates() {
        // given
        Date sameMoment = new Date(1500000000000L);

        stubDateField(masterOrder, MasterOrderFields.START_DATE, sameMoment);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, new Date(sameMoment.getTime()));

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldRejectFinishDateOneMillisecondBeforeStartDate() {
        // given
        Date startDate = new Date(1500000000000L);
        Date finishDate = new Date(startDate.getTime() - 1L);

        stubDateField(masterOrder, MasterOrderFields.START_DATE, startDate);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, finishDate);

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertFalse(result);
        verify(masterOrder).addError(finishDateFieldDefinition, "masterOrders.masterOrder.finishDate.isBeforeStartDate");
    }

    @Test
    public void shouldHandleExtremeDateBoundaries() {
        // given
        stubDateField(masterOrder, MasterOrderFields.START_DATE, new Date(0L));
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, new Date(Long.MAX_VALUE));

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldRejectReversedExtremeDateBoundaries() {
        // given
        stubDateField(masterOrder, MasterOrderFields.START_DATE, new Date(Long.MAX_VALUE));
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, new Date(0L));

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertFalse(result);
    }
}
