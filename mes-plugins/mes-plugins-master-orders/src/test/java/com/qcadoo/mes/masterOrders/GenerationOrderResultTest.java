package com.qcadoo.mes.masterOrders;

import com.google.common.collect.Lists;
import com.qcadoo.localization.api.TranslationService;
import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.model.api.validators.ErrorMessage;
import com.qcadoo.view.api.ComponentState;
import com.qcadoo.view.api.ViewDefinitionState;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.context.i18n.LocaleContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

public class GenerationOrderResultTest {

    private GenerationOrderResult generationOrderResult;

    @Mock
    private TranslationService translationService;

    @Mock
    private ParameterService parameterService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private com.qcadoo.model.api.Entity parameter;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        generationOrderResult = new GenerationOrderResult(translationService, parameterService);

        given(parameterService.getParameter()).willReturn(parameter);
        given(view.getLocale()).willReturn(Locale.ENGLISH);
    }

    @Test
    public void shouldNotAddAnyMessageWhenResultIsEmpty() {
        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view, never()).addMessage(anyString(), any(ComponentState.MessageType.class), any(Boolean.class), any(String[].class));
    }

    @Test
    public void shouldShowMessageForGeneratedOrderNumbers() {
        // given
        generationOrderResult.addGeneratedOrderNumber("ORD-001");
        generationOrderResult.addGeneratedOrderNumber("ORD-002");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.generatedOrderNumbers",
                ComponentState.MessageType.INFO, false, "ORD-001, ORD-002");
    }

    @Test
    public void shouldShowMessageForRealizationFromStock() {
        // given
        generationOrderResult.addRealizationFromStock("ORD-003");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.realizationFromStockNumbers",
                ComponentState.MessageType.INFO, false, "ORD-003");
    }

    @Test
    public void shouldShowMessageForOrdersWithoutPps() {
        // given
        generationOrderResult.addOrderWithoutPps("ORD-004");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.ordersWithoutPps", ComponentState.MessageType.INFO,
                false, "ORD-004");
    }

    @Test
    public void shouldShowMessageForOrdersWithoutGeneratedSubOrders() {
        // given
        generationOrderResult.addOrderWithoutGeneratedSubOrders(new SubOrderErrorHolder("ORD-005", "error.key", "PROD-01"));

        given(translationService.translate(eq("error.key"), any(Locale.class), eq("PROD-01"))).willReturn("translated error");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.ordersWithoutGeneratedSubOrders",
                ComponentState.MessageType.INFO, false, "ORD-005", "translated error");
    }

    @Test
    public void shouldShowMessageForProductsWithoutAcceptedTechnologies() {
        // given
        generationOrderResult.addProductWithoutAcceptedTechnology("PROD-02");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.productsWithoutAcceptedTechnologies",
                ComponentState.MessageType.INFO, false, "PROD-02");
    }

    @Test
    public void shouldShowMessageForProductOrderSimpleErrors() {
        // given
        generationOrderResult.addProductOrderSimpleError("PROD-03");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.productOrderSimpleError",
                ComponentState.MessageType.INFO, false, "PROD-03");
    }

    @Test
    public void shouldNotShowMessageForOrdersWithNoGeneratedSubOrdersWhenParameterIsOff() {
        // given
        generationOrderResult.addOrderWithNoGeneratedSubOrders("ORD-006");

        given(parameter.getBooleanField("automaticallyGenerateOrdersForComponents")).willReturn(false);

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view, never()).addMessage(eq("masterOrders.masterOrder.generationOrder.ordersWithNoGeneratedSubOrders"),
                any(ComponentState.MessageType.class), eq(false), anyString());
    }

    @Test
    public void shouldShowMessageForOrdersWithNoGeneratedSubOrdersWhenParameterIsOn() {
        // given
        generationOrderResult.addOrderWithNoGeneratedSubOrders("ORD-006");

        given(parameter.getBooleanField("automaticallyGenerateOrdersForComponents")).willReturn(true);

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addMessage("masterOrders.masterOrder.generationOrder.ordersWithNoGeneratedSubOrders",
                ComponentState.MessageType.INFO, false, "ORD-006");
    }

    @Test
    public void shouldShowTranslatedMessageForProductOrderErrors() {
        // given
        MasterOrderProductErrorContainer errorContainer = new MasterOrderProductErrorContainer();
        errorContainer.setProduct("PROD-04");
        errorContainer.setMasterOrder("MO-01");
        errorContainer.setQuantity(BigDecimal.TEN);
        errorContainer.setErrorMessages(Lists.newArrayList(new ErrorMessage("some.error.key")));

        generationOrderResult.addNotGeneratedProductError(errorContainer);

        given(translationService.translate(eq("masterOrders.masterOrder.generationOrder.productNumbersForNotGeneratedOrders"),
                any(Locale.class), eq("PROD-04"), eq("MO-01"), eq("10"))).willReturn("header");
        given(translationService.translate(eq("some.error.key"), any(Locale.class))).willReturn("error detail");

        // when
        generationOrderResult.showMessage(view);

        // then
        verify(view).addTranslatedMessage("header</br>error detail", ComponentState.MessageType.INFO, false);
    }

    @Test
    public void shouldExtractMessagesReturnEmptyListWhenNoResults() {
        // when
        List<String> messages = generationOrderResult.extractMessages();

        // then
        assertTrue(messages.isEmpty());
        verifyNoMoreInteractions(translationService);
    }

    @Test
    public void shouldExtractMessagesForGeneratedOrderNumbers() {
        // given
        generationOrderResult.addGeneratedOrderNumber("ORD-007");

        given(translationService.translate("masterOrders.masterOrder.generationOrder.generatedOrderNumbers",
                LocaleContextHolder.getLocale(), "ORD-007")).willReturn("generated: ORD-007");

        // when
        List<String> messages = generationOrderResult.extractMessages();

        // then
        assertEquals(1, messages.size());
        assertEquals("generated: ORD-007", messages.get(0));
    }

    @Test
    public void shouldExtractMessagesForRealizationFromStock() {
        // given
        generationOrderResult.setRealizationFromStock(Lists.newArrayList("ORD-008"));

        given(translationService.translate("masterOrders.masterOrder.generationOrder.realizationFromStockNumbers",
                LocaleContextHolder.getLocale(), "ORD-008")).willReturn("from stock: ORD-008");

        // when
        List<String> messages = generationOrderResult.extractMessages();

        // then
        assertEquals(1, messages.size());
        assertEquals("from stock: ORD-008", messages.get(0));
        assertEquals(Lists.newArrayList("ORD-008"), generationOrderResult.getRealizationFromStock());
    }

    @Test
    public void shouldExtractMessagesUseCurrentLocale() {
        // given
        Locale previousLocale = LocaleContextHolder.getLocale();

        try {
            LocaleContextHolder.setLocale(new Locale("pl", "PL"));

            generationOrderResult.addOrderWithoutPps("ORD-009");

            given(translationService.translate("masterOrders.masterOrder.generationOrder.ordersWithoutPps",
                    new Locale("pl", "PL"), "ORD-009")).willReturn("brak PPS: ORD-009");

            // when
            List<String> messages = generationOrderResult.extractMessages();

            // then
            assertEquals(1, messages.size());
            assertEquals("brak PPS: ORD-009", messages.get(0));
        } finally {
            LocaleContextHolder.setLocale(previousLocale);
        }
    }
}
