package com.qcadoo.mes.materialFlowResources.helpers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.eq;

import java.math.BigDecimal;
import java.util.Locale;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import com.qcadoo.localization.api.TranslationService;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.NumberService;

@RunWith(MockitoJUnitRunner.class)
public class NotEnoughResourcesErrorMessageHolderTest {

    private NotEnoughResourcesErrorMessageHolder holder;

    @Mock
    private NumberService numberService;

    @Mock
    private TranslationService translationService;

    @Mock
    private Entity product, batch;

    @Before
    public void init() {
        holder = new NotEnoughResourcesErrorMessageHolder(numberService, translationService);

        given(product.getStringField("number")).willReturn("PROD-1");
        given(product.getStringField("name")).willReturn("Product one");
        given(product.getStringField("unit")).willReturn("szt");
        given(batch.getStringField("number")).willReturn("BATCH-1");

        given(numberService.format(any(BigDecimal.class))).willReturn("5");
        given(translationService.translate(eq("materialFlow.error.position.quantity.notEnoughResources.batch"),
                any(Locale.class), anyString())).willReturn("batch BATCH-1");
        given(translationService.translate(eq("materialFlow.error.position.quantity.notEnoughResources.resource"),
                any(Locale.class), anyString())).willReturn("resource RES-1");
        given(translationService.translate(eq("materialFlow.error.position.quantity.notEnoughResources.missing"),
                any(Locale.class))).willReturn("missing");
    }

    @Test
    public void shouldStartWithNoMessages() {
        assertTrue(holder.getErrorMessages().isEmpty());
        assertEquals("", holder.toString());
    }

    @Test
    public void shouldBuildMessageWithoutBatchAndResource() {
        // when
        holder.addErrorEntry(product, null, new BigDecimal("5"), null);

        // then
        assertEquals(1, holder.getErrorMessages().size());
        assertEquals("(PROD-1) Product one. missing 5 szt", holder.getErrorMessages().get(0));
    }

    @Test
    public void shouldBuildMessageWithBatchAndResource() {
        // when
        holder.addErrorEntry(product, batch, new BigDecimal("5"), "RES-1");

        // then
        assertEquals(1, holder.getErrorMessages().size());
        assertEquals("(PROD-1) Product one, batch BATCH-1, resource RES-1. missing 5 szt",
                holder.getErrorMessages().get(0));
    }

    @Test
    public void shouldJoinMessagesInToString() {
        // when
        holder.addErrorEntry(product, null, new BigDecimal("5"), null);
        holder.addErrorEntry(product, null, new BigDecimal("5"), null);

        // then
        assertEquals(2, holder.getErrorMessages().size());
        assertEquals("(PROD-1) Product one. missing 5 szt, (PROD-1) Product one. missing 5 szt", holder.toString());
    }

}
