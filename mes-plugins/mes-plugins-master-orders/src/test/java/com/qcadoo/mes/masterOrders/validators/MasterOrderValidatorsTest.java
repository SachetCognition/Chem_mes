package com.qcadoo.mes.masterOrders.validators;

import com.google.common.collect.Lists;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.masterOrders.constants.MasterOrderFields;
import com.qcadoo.mes.masterOrders.util.MasterOrderOrdersDataProvider;
import com.qcadoo.mes.orders.constants.OrderFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchRestrictions;
import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collection;
import java.util.Date;

import static com.qcadoo.mes.masterOrders.constants.ParameterFieldsMO.ALLOW_MASTER_ORDER_DEADLINE_CHANGE;
import static com.qcadoo.mes.orders.constants.ParameterFieldsO.DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static com.qcadoo.testing.model.EntityTestUtils.stubDateField;
import static com.qcadoo.testing.model.EntityTestUtils.stubId;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RunWith(PowerMockRunner.class)
@PrepareForTest(SearchRestrictions.class)
public class MasterOrderValidatorsTest {

    private static final Long MASTER_ORDER_ID = 1L;

    private MasterOrderValidators masterOrderValidators;

    @Mock
    private DataDefinition masterOrderDD;

    @Mock
    private FieldDefinition fieldDefinition, finishDateFieldDefinition;

    @Mock
    private Entity masterOrder, parameter, order1, order2, oldCompany, newCompany;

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

        given(parameterService.getParameter()).willReturn(parameter);
        given(masterOrderDD.getField(OrderFields.FINISH_DATE)).willReturn(finishDateFieldDefinition);
    }

    @Test
    public void shouldDatesBeOkWhenBothAreNull() {
        // given
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldDatesBeOkWhenFinishDateIsAfterStartDate() {
        // given
        DateTime now = DateTime.now();

        stubDateField(masterOrder, MasterOrderFields.START_DATE, now.toDate());
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, now.plusDays(1).toDate());

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldDatesNotBeOkWhenFinishDateIsBeforeStartDate() {
        // given
        DateTime now = DateTime.now();

        stubDateField(masterOrder, MasterOrderFields.START_DATE, now.toDate());
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, now.minusDays(1).toDate());

        // when
        boolean result = masterOrderValidators.checkIfDatesAreOk(masterOrderDD, masterOrder);

        // then
        assertFalse(result);
        verify(masterOrder).addError(finishDateFieldDefinition, "masterOrders.masterOrder.finishDate.isBeforeStartDate");
    }

    @Test
    public void shouldOnValidateBeTrueForNewlyCreatedMasterOrderWithCorrectDates() {
        // given
        stubId(masterOrder, null);
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);
        stubBooleanField(masterOrder, MasterOrderFields.ADD_MASTER_PREFIX_TO_NUMBER, true);

        // when
        boolean result = masterOrderValidators.onValidate(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldOnValidateBeTrueWhenAllOrderNumbersStartWithMasterOrderNumber() {
        // given
        stubId(masterOrder, MASTER_ORDER_ID);
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);
        stubBooleanField(masterOrder, MasterOrderFields.ADD_MASTER_PREFIX_TO_NUMBER, true);
        stubStringField(masterOrder, MasterOrderFields.NUMBER, "MO-01");

        given(masterOrderOrdersDataProvider.findBelongingOrderNumbers(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(Lists.<String> newArrayList());

        // when
        boolean result = masterOrderValidators.onValidate(masterOrderDD, masterOrder);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldOnValidateBeFalseWhenSomeOrderNumbersDoNotStartWithMasterOrderNumber() {
        // given
        stubId(masterOrder, MASTER_ORDER_ID);
        stubDateField(masterOrder, MasterOrderFields.START_DATE, null);
        stubDateField(masterOrder, MasterOrderFields.FINISH_DATE, null);
        stubBooleanField(masterOrder, MasterOrderFields.ADD_MASTER_PREFIX_TO_NUMBER, true);
        stubStringField(masterOrder, MasterOrderFields.NUMBER, "MO-01");

        given(masterOrder.getDataDefinition()).willReturn(masterOrderDD);
        given(masterOrderDD.getField(MasterOrderFields.NUMBER)).willReturn(fieldDefinition);

        Collection<String> unsupportedNumbers = Lists.newArrayList("OTHER-01");
        given(masterOrderOrdersDataProvider.findBelongingOrderNumbers(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(unsupportedNumbers);

        // when
        boolean result = masterOrderValidators.onValidate(masterOrderDD, masterOrder);

        // then
        assertFalse(result);
        verify(masterOrder).addError(fieldDefinition, "masterOrders.order.number.alreadyExistsOrderWithWrongNumber", "OTHER-01");
    }

    @Test
    public void shouldAllowCompanyChangeForNewlyCreatedMasterOrder() {
        // given
        stubId(masterOrder, null);

        // when
        boolean result = masterOrderValidators.checkIfCanChangeCompany(masterOrderDD, fieldDefinition, masterOrder, oldCompany,
                newCompany);

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowCompanyChangeWhenCompanyDoesNotChange() {
        // given
        stubId(masterOrder, MASTER_ORDER_ID);
        stubId(oldCompany, 10L);
        stubId(newCompany, 10L);

        // when
        boolean result = masterOrderValidators.checkIfCanChangeCompany(masterOrderDD, fieldDefinition, masterOrder, oldCompany,
                newCompany);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldNotAllowCompanyChangeWhenBelongingOrderHasDifferentCompany() {
        // given
        stubId(masterOrder, MASTER_ORDER_ID);
        stubId(oldCompany, 10L);
        stubId(newCompany, 20L);

        Entity companyInOrder = order2;
        stubId(companyInOrder, 30L);
        stubBelongsToField(order1, OrderFields.COMPANY, companyInOrder);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanChangeCompany(masterOrderDD, fieldDefinition, masterOrder, oldCompany,
                newCompany);

        // then
        assertFalse(result);
        verify(masterOrder).addError(fieldDefinition, "masterOrders.masterOrder.company.orderAlreadyExists");
    }

    @Test
    public void shouldAllowSetCompanyWhenThereAreNoBelongingOrders() {
        // given
        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.<Entity> newArrayList());

        // when
        boolean result = masterOrderValidators.checkIfCanSetCompany(masterOrder, newCompany);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAllowSetCompanyWhenNewCompanyIsNull() {
        // given
        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanSetCompany(masterOrder, null);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldNotAllowSetCompanyWhenOrderHasNoCompany() {
        // given
        stubId(newCompany, 20L);
        stubBelongsToField(order1, OrderFields.COMPANY, null);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanSetCompany(masterOrder, newCompany);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldAllowDeadlineChangeWhenParameterAllowsIt() {
        // given
        stubBooleanField(parameter, ALLOW_MASTER_ORDER_DEADLINE_CHANGE, true);

        // when
        boolean result = masterOrderValidators.checkIfCanChangeDeadline(masterOrderDD, fieldDefinition, masterOrder, new Date(),
                new Date());

        // then
        assertTrue(result);
        verify(masterOrder, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowDeadlineChangeWhenValueDoesNotChange() {
        // given
        Date deadline = new Date();

        stubBooleanField(parameter, ALLOW_MASTER_ORDER_DEADLINE_CHANGE, false);
        stubId(masterOrder, MASTER_ORDER_ID);

        // when
        boolean result = masterOrderValidators.checkIfCanChangeDeadline(masterOrderDD, fieldDefinition, masterOrder, deadline,
                deadline);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldNotAllowDeadlineChangeWhenBelongingOrderHasDifferentDeadline() {
        // given
        DateTime now = DateTime.now();

        stubBooleanField(parameter, ALLOW_MASTER_ORDER_DEADLINE_CHANGE, false);
        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, false);
        stubId(masterOrder, MASTER_ORDER_ID);

        given(masterOrderOrdersDataProvider.countBelongingOrders(eq(masterOrder), any(SearchCriterion.class))).willReturn(1L);

        stubDateField(order1, OrderFields.DEADLINE, now.minusDays(1).toDate());

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanChangeDeadline(masterOrderDD, fieldDefinition, masterOrder,
                now.minusDays(1).toDate(), now.toDate());

        // then
        assertFalse(result);
        verify(masterOrder).addError(fieldDefinition, "masterOrders.masterOrder.deadline.orderAlreadyExists");
    }

    @Test
    public void shouldAllowSetDeadlineWhenDeadlineIsBasedOnDeliveryDate() {
        // given
        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, true);

        // when
        boolean result = masterOrderValidators.checkIfCanSetDeadline(masterOrder, new Date());

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAllowSetDeadlineWhenThereAreNoBelongingOrders() {
        // given
        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, false);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.<Entity> newArrayList());

        // when
        boolean result = masterOrderValidators.checkIfCanSetDeadline(masterOrder, new Date());

        // then
        assertTrue(result);
    }

    @Test
    public void shouldAllowSetDeadlineWhenNewDeadlineIsNull() {
        // given
        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, false);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanSetDeadline(masterOrder, null);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldNotAllowSetDeadlineWhenOrderHasNoDeadline() {
        // given
        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, false);

        stubDateField(order1, OrderFields.DEADLINE, null);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1));

        // when
        boolean result = masterOrderValidators.checkIfCanSetDeadline(masterOrder, new Date());

        // then
        assertFalse(result);
    }

    @Test
    public void shouldAllowSetDeadlineWhenAllOrdersHaveSameDeadline() {
        // given
        Date deadline = new Date();

        stubBooleanField(parameter, DEADLINE_FOR_ORDER_BASED_ON_DELIVERY_DATE, false);

        stubDateField(order1, OrderFields.DEADLINE, deadline);
        stubDateField(order2, OrderFields.DEADLINE, deadline);

        given(masterOrderOrdersDataProvider.findBelongingOrders(masterOrder, null, null, null)).willReturn(
                Lists.newArrayList(order1, order2));

        // when
        boolean result = masterOrderValidators.checkIfCanSetDeadline(masterOrder, deadline);

        // then
        assertTrue(result);
    }
}
