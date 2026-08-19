package com.qcadoo.mes.deliveries.hooks;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import com.qcadoo.mes.deliveries.constants.DeliveredPackageFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.model.api.search.SearchCriteriaBuilder;
import com.qcadoo.model.api.search.SearchCriterion;
import com.qcadoo.model.api.search.SearchRestrictions;

@RunWith(PowerMockRunner.class)
@PrepareForTest(SearchRestrictions.class)
public class DeliveredPackageHooksTest {

    private DeliveredPackageHooks deliveredPackageHooks;

    private DataDefinition deliveredPackageDD;

    private SearchCriteriaBuilder searchCriteriaBuilder;

    private Entity deliveredPackage;

    private FieldDefinition productFieldDefinition;

    @Before
    public void init() {
        deliveredPackageHooks = new DeliveredPackageHooks();

        PowerMockito.mockStatic(SearchRestrictions.class);

        deliveredPackageDD = mock(DataDefinition.class);
        searchCriteriaBuilder = mock(SearchCriteriaBuilder.class);
        productFieldDefinition = mock(FieldDefinition.class);

        deliveredPackage = mockEntity();
        stubBelongsToField(deliveredPackage, DeliveredPackageFields.DELIVERY, mockEntity(1L));
        stubBelongsToField(deliveredPackage, DeliveredPackageFields.PRODUCT, mockEntity(2L));

        when(deliveredPackageDD.find()).thenReturn(searchCriteriaBuilder);
        when(deliveredPackageDD.getField(DeliveredPackageFields.PRODUCT)).thenReturn(productFieldDefinition);
        when(searchCriteriaBuilder.add(any(SearchCriterion.class))).thenReturn(searchCriteriaBuilder);
        when(searchCriteriaBuilder.setMaxResults(1)).thenReturn(searchCriteriaBuilder);
    }

    @Test
    public void shouldPassWhenNoDuplicateExists() {
        when(deliveredPackage.getId()).thenReturn(null);
        when(searchCriteriaBuilder.uniqueResult()).thenReturn(null);

        boolean result = deliveredPackageHooks.validatesWith(deliveredPackageDD, deliveredPackage);

        assertTrue(result);
        verify(deliveredPackage, never()).addError(any(FieldDefinition.class), any(String.class));
    }

    @Test
    public void shouldFailAndAddErrorWhenDuplicateExists() {
        when(deliveredPackage.getId()).thenReturn(null);
        Entity duplicate = mockEntity(3L);
        when(searchCriteriaBuilder.uniqueResult()).thenReturn(duplicate);

        boolean result = deliveredPackageHooks.validatesWith(deliveredPackageDD, deliveredPackage);

        assertFalse(result);
        verify(deliveredPackage).addError(productFieldDefinition, "deliveries.deliveredPackage.error.productAlreadyExists");
    }

    @Test
    public void shouldExcludeItselfWhenEntityHasId() {
        when(deliveredPackage.getId()).thenReturn(5L);
        when(searchCriteriaBuilder.uniqueResult()).thenReturn(null);

        boolean result = deliveredPackageHooks.validatesWith(deliveredPackageDD, deliveredPackage);

        assertTrue(result);
        verify(searchCriteriaBuilder, org.mockito.Mockito.times(3)).add(any(SearchCriterion.class));
    }

}
