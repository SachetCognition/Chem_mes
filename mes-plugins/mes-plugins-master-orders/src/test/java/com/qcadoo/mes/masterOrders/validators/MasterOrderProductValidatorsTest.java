package com.qcadoo.mes.masterOrders.validators;

import com.google.common.collect.Lists;
import com.qcadoo.mes.masterOrders.constants.MasterOrderProductFields;
import com.qcadoo.mes.masterOrders.util.MasterOrderOrdersDataProvider;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.model.api.search.SearchCriterion;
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

import java.util.Collection;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubBooleanField;
import static com.qcadoo.testing.model.EntityTestUtils.stubId;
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
public class MasterOrderProductValidatorsTest {

    private static final Long MASTER_ORDER_PRODUCT_ID = 1L;

    private MasterOrderProductValidators masterOrderProductValidators;

    @Mock
    private DataDefinition masterOrderProductDD;

    @Mock
    private FieldDefinition fieldDefinition;

    @Mock
    private Entity masterOrderProduct, masterOrder, product, oldTechnology, newTechnology;

    @Mock
    private MasterOrderOrdersDataProvider masterOrderOrdersDataProvider;

    @Before
    public void init() {
        masterOrderProductValidators = new MasterOrderProductValidators();

        MockitoAnnotations.initMocks(this);

        ReflectionTestUtils.setField(masterOrderProductValidators, "masterOrderOrdersDataProvider",
                masterOrderOrdersDataProvider);

        PowerMockito.mockStatic(SearchRestrictions.class);
    }

    @Test
    public void shouldAllowTechnologyChangeForNewlyCreatedMasterOrderProduct() {
        // given
        stubId(masterOrderProduct, null);

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, newTechnology);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowTechnologyChangeWhenUpdateTechnologiesOnPendingOrdersIsSet() {
        // given
        stubId(masterOrderProduct, MASTER_ORDER_PRODUCT_ID);
        stubBooleanField(masterOrderProduct, "isUpdateTechnologiesOnPendingOrders", true);

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, newTechnology);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowTechnologyChangeWhenNewTechnologyIsNull() {
        // given
        stubId(masterOrderProduct, MASTER_ORDER_PRODUCT_ID);
        stubBooleanField(masterOrderProduct, "isUpdateTechnologiesOnPendingOrders", false);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, null);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowTechnologyChangeWhenTechnologyDoesNotChange() {
        // given
        stubId(masterOrderProduct, MASTER_ORDER_PRODUCT_ID);
        stubBooleanField(masterOrderProduct, "isUpdateTechnologiesOnPendingOrders", false);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);

        stubId(oldTechnology, 100L);
        stubId(newTechnology, 100L);

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, newTechnology);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAllowTechnologyChangeWhenNoOrderUsesDifferentTechnology() {
        // given
        stubId(masterOrderProduct, MASTER_ORDER_PRODUCT_ID);
        stubBooleanField(masterOrderProduct, "isUpdateTechnologiesOnPendingOrders", false);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);

        stubId(oldTechnology, 100L);
        stubId(newTechnology, 200L);

        given(masterOrderOrdersDataProvider.findBelongingOrderNumbers(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(Lists.<String> newArrayList());

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, newTechnology);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldNotAllowTechnologyChangeWhenOrdersUseDifferentTechnology() {
        // given
        stubId(masterOrderProduct, MASTER_ORDER_PRODUCT_ID);
        stubBooleanField(masterOrderProduct, "isUpdateTechnologiesOnPendingOrders", false);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);

        stubId(oldTechnology, 100L);
        stubId(newTechnology, 200L);

        Collection<String> unsupportedOrderNumbers = Lists.newArrayList("ORD-001", "ORD-002");
        given(masterOrderOrdersDataProvider.findBelongingOrderNumbers(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(unsupportedOrderNumbers);

        // when
        boolean result = masterOrderProductValidators.checkIfCanChangeTechnology(masterOrderProductDD, fieldDefinition,
                masterOrderProduct, oldTechnology, newTechnology);

        // then
        assertFalse(result);
        verify(masterOrderProduct).addError(fieldDefinition, "masterOrders.masterOrder.technology.wrongTechnology",
                "ORD-001, ORD-002");
    }
}
