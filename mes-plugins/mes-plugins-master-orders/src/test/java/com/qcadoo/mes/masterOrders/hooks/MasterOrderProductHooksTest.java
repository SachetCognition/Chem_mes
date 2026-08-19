package com.qcadoo.mes.masterOrders.hooks;

import com.qcadoo.mes.masterOrders.constants.MasterOrderProductFields;
import com.qcadoo.mes.masterOrders.util.MasterOrderOrdersDataProvider;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.search.SearchCriterion;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;
import org.springframework.test.util.ReflectionTestUtils;

import com.qcadoo.model.api.search.SearchRestrictions;

import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RunWith(PowerMockRunner.class)
@PrepareForTest(SearchRestrictions.class)
public class MasterOrderProductHooksTest {

    private MasterOrderProductHooks masterOrderProductHooks;

    @Mock
    private MasterOrderOrdersDataProvider masterOrderOrdersDataProvider;

    @Mock
    private DataDefinition masterOrderProductDD;

    @Mock
    private Entity masterOrderProduct, masterOrder, product;

    @Before
    public void init() {
        masterOrderProductHooks = new MasterOrderProductHooks();

        MockitoAnnotations.initMocks(this);

        PowerMockito.mockStatic(SearchRestrictions.class);

        ReflectionTestUtils.setField(masterOrderProductHooks, "masterOrderOrdersDataProvider",
                masterOrderOrdersDataProvider);
    }

    @Test
    public void shouldOnDeleteReturnTrueForNewEntity() {
        // given
        given(masterOrderProduct.getId()).willReturn(null);

        // when
        boolean result = masterOrderProductHooks.onDelete(masterOrderProductDD, masterOrderProduct);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addGlobalError("masterOrders.masterOrderProduct.delete.existsAssignedOrder");
    }

    @Test
    public void shouldOnDeleteReturnTrueWhenNoOrdersAreAssigned() {
        // given
        given(masterOrderProduct.getId()).willReturn(1L);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubStringField(masterOrderProduct, MasterOrderProductFields.VENDOR_INFO, null);

        given(masterOrderOrdersDataProvider.countBelongingOrders(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(0L);

        // when
        boolean result = masterOrderProductHooks.onDelete(masterOrderProductDD, masterOrderProduct);

        // then
        assertTrue(result);
        verify(masterOrderProduct, never()).addGlobalError("masterOrders.masterOrderProduct.delete.existsAssignedOrder");
    }

    @Test
    public void shouldOnDeleteReturnFalseWhenOrdersAreAssigned() {
        // given
        given(masterOrderProduct.getId()).willReturn(1L);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubStringField(masterOrderProduct, MasterOrderProductFields.VENDOR_INFO, null);

        given(masterOrderOrdersDataProvider.countBelongingOrders(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(2L);

        // when
        boolean result = masterOrderProductHooks.onDelete(masterOrderProductDD, masterOrderProduct);

        // then
        assertFalse(result);
        verify(masterOrderProduct).addGlobalError("masterOrders.masterOrderProduct.delete.existsAssignedOrder");
    }

    @Test
    public void shouldOnDeleteReturnFalseWhenOrdersAreAssignedForVendorInfo() {
        // given
        given(masterOrderProduct.getId()).willReturn(1L);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.MASTER_ORDER, masterOrder);
        stubBelongsToField(masterOrderProduct, MasterOrderProductFields.PRODUCT, product);
        stubStringField(masterOrderProduct, MasterOrderProductFields.VENDOR_INFO, "vendor");

        given(masterOrderOrdersDataProvider.countBelongingOrders(eq(masterOrder), any(SearchCriterion.class)))
                .willReturn(1L);

        // when
        boolean result = masterOrderProductHooks.onDelete(masterOrderProductDD, masterOrderProduct);

        // then
        assertFalse(result);
        verify(masterOrderProduct).addGlobalError("masterOrders.masterOrderProduct.delete.existsAssignedOrder");
    }
}
