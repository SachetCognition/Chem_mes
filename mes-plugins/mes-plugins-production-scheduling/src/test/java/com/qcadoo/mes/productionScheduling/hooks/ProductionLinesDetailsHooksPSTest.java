package com.qcadoo.mes.productionScheduling.hooks;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.qcadoo.mes.basic.ParameterService;
import com.qcadoo.mes.productionLines.constants.ProductionLineFields;
import com.qcadoo.model.api.Entity;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.FieldComponent;
import com.qcadoo.view.api.components.GridComponent;
import com.qcadoo.view.constants.QcadooViewConstants;

public class ProductionLinesDetailsHooksPSTest {

    private static final String L_WORKSTATIONS_QUANTITY_FROM_PRODUCTION_LINE = "workstationsQuantityFromProductionLine";

    @InjectMocks
    private ProductionLinesDetailsHooksPS productionLinesDetailsHooksPS;

    @Mock
    private ParameterService parameterService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private Entity parameter;

    @Mock
    private FieldComponent quantityForOtherWorkstationTypesField;

    @Mock
    private GridComponent grid;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(parameterService.getParameter()).willReturn(parameter);
        given(view.getComponentByReference(ProductionLineFields.QUANTITY_FOR_OTHER_WORKSTATION_TYPES))
                .willReturn(quantityForOtherWorkstationTypesField);
        given(view.getComponentByReference(QcadooViewConstants.L_GRID)).willReturn(grid);
    }

    @Test
    public void shouldDisableWorkstationTypesTabWhenParameterIsNotSet() {
        // given
        given(parameter.getBooleanField(L_WORKSTATIONS_QUANTITY_FROM_PRODUCTION_LINE)).willReturn(false);

        // when
        productionLinesDetailsHooksPS.disabledWorkstationTypesTab(view);

        // then
        verify(quantityForOtherWorkstationTypesField).setEnabled(false);
        verify(grid).setEditable(false);
    }

    @Test
    public void shouldLeaveWorkstationTypesTabEditableWhenParameterIsSet() {
        // given
        given(parameter.getBooleanField(L_WORKSTATIONS_QUANTITY_FROM_PRODUCTION_LINE)).willReturn(true);

        // when
        productionLinesDetailsHooksPS.disabledWorkstationTypesTab(view);

        // then
        verify(quantityForOtherWorkstationTypesField, never()).setEnabled(false);
        verify(grid, never()).setEditable(false);
    }

}
