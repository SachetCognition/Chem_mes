package com.qcadoo.mes.productionCounting;

import com.qcadoo.mes.productionCounting.constants.OrderFieldsPC;
import com.qcadoo.mes.productionCounting.constants.ProductionCountingConstants;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.DataDefinitionService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ViewDefinitionState;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;

import static com.qcadoo.testing.model.EntityTestUtils.mockDataDefinition;
import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.util.ReflectionTestUtils.setField;

public class ProductionCountingServiceImplTest {

    private ProductionCountingServiceImpl productionCountingService;

    @Mock
    private DataDefinitionService dataDefinitionService;

    private DataDefinition productionTrackingDD;

    private DataDefinition productionBalanceDD;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);

        productionCountingService = new ProductionCountingServiceImpl();
        setField(productionCountingService, "dataDefinitionService", dataDefinitionService);

        productionTrackingDD = mockDataDefinition();
        productionBalanceDD = mockDataDefinition();

        given(dataDefinitionService.get(ProductionCountingConstants.PLUGIN_IDENTIFIER,
                ProductionCountingConstants.MODEL_PRODUCTION_TRACKING)).willReturn(productionTrackingDD);
        given(dataDefinitionService.get(ProductionCountingConstants.PLUGIN_IDENTIFIER,
                ProductionCountingConstants.MODEL_PRODUCTION_BALANCE)).willReturn(productionBalanceDD);
    }

    @Test
    public void shouldGetProductionTrackingById() {
        // given
        Entity productionTracking = mockEntity(7L, productionTrackingDD);
        given(productionTrackingDD.get(7L)).willReturn(productionTracking);

        // when & then
        assertSame(productionTracking, productionCountingService.getProductionTracking(7L));
        assertSame(productionTrackingDD, productionCountingService.getProductionTrackingDD());
    }

    @Test
    public void shouldGetProductionBalanceById() {
        // given
        Entity productionBalance = mockEntity(8L, productionBalanceDD);
        given(productionBalanceDD.get(8L)).willReturn(productionBalance);

        // when & then
        assertSame(productionBalance, productionCountingService.getProductionBalance(8L));
        assertSame(productionBalanceDD, productionCountingService.getProductionBalanceDD());
    }

    @Test
    public void shouldRecognizeTypesOfProductionRecording() {
        // when & then
        assertTrue(productionCountingService.isTypeOfProductionRecordingBasic("01basic"));
        assertFalse(productionCountingService.isTypeOfProductionRecordingBasic("02cumulated"));

        assertTrue(productionCountingService.isTypeOfProductionRecordingCumulated("02cumulated"));
        assertFalse(productionCountingService.isTypeOfProductionRecordingCumulated("03forEach"));

        assertTrue(productionCountingService.isTypeOfProductionRecordingForEach("03forEach"));
        assertFalse(productionCountingService.isTypeOfProductionRecordingForEach("01basic"));
    }

    @Test
    public void shouldCheckIfTypeOfProductionRecordingIsEmptyOrBasic() {
        // when & then
        assertTrue(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic(null));
        assertTrue(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic(""));
        assertTrue(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic("01basic"));
        assertFalse(productionCountingService.checkIfTypeOfProductionRecordingIsEmptyOrBasic("02cumulated"));
    }

    @Test
    public void shouldValidateOrderFailWhenOrderIsMissing() {
        // given
        DataDefinition productionBalanceModelDD = mockDataDefinition();
        FieldDefinition orderFieldDefinition = mock(FieldDefinition.class);
        given(productionBalanceModelDD.getField("order")).willReturn(orderFieldDefinition);

        Entity productionBalance = mockEntity(productionBalanceModelDD);
        stubBelongsToField(productionBalance, "order", null);

        // when
        boolean isValid = productionCountingService.validateOrder(productionBalanceModelDD, productionBalance);

        // then
        assertFalse(isValid);
        verify(productionBalance).addError(orderFieldDefinition,
                "productionCounting.productionBalance.report.error.orderWithoutRecordingType");
    }

    @Test
    public void shouldValidateOrderFailWhenTypeOfProductionRecordingIsBasic() {
        // given
        DataDefinition productionBalanceModelDD = mockDataDefinition();
        FieldDefinition orderFieldDefinition = mock(FieldDefinition.class);
        given(productionBalanceModelDD.getField("order")).willReturn(orderFieldDefinition);

        Entity order = mockEntity(1L);
        stubStringField(order, OrderFieldsPC.TYPE_OF_PRODUCTION_RECORDING, "01basic");

        Entity productionBalance = mockEntity(productionBalanceModelDD);
        stubBelongsToField(productionBalance, "order", order);

        // when
        boolean isValid = productionCountingService.validateOrder(productionBalanceModelDD, productionBalance);

        // then
        assertFalse(isValid);
        verify(productionBalance).addError(orderFieldDefinition,
                "productionCounting.productionBalance.report.error.orderWithoutRecordingType");
    }

    @Test
    public void shouldSetComponentsState() {
        // given
        ViewDefinitionState view = mock(ViewDefinitionState.class);
        ComponentState firstComponent = mock(ComponentState.class);
        given(view.getComponentByReference("first")).willReturn(firstComponent);
        given(view.getComponentByReference("missing")).willReturn(null);

        // when
        productionCountingService.setComponentsState(view, Arrays.asList("first", "missing"), true, false);

        // then
        verify(firstComponent).setEnabled(true);
    }

    @Test
    public void shouldSetComponentsVisibility() {
        // given
        ViewDefinitionState view = mock(ViewDefinitionState.class);
        ComponentState component = mock(ComponentState.class);
        given(view.getComponentByReference("component")).willReturn(component);

        // when
        productionCountingService.setComponentsState(view, Arrays.asList("component"), false, true);

        // then
        verify(component).setEnabled(false);
    }
}
