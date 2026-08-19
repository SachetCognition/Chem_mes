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
import com.qcadoo.mes.productionScheduling.constants.OrderFieldsPS;
import com.qcadoo.mes.productionScheduling.criteriaModifiers.OperCompTimeCalculationsCM;
import com.qcadoo.model.api.Entity;
import com.qcadoo.view.api.ViewDefinitionState;
import com.qcadoo.view.api.components.CheckBoxComponent;
import com.qcadoo.view.api.components.FormComponent;
import com.qcadoo.view.api.components.GridComponent;
import com.qcadoo.view.api.components.LookupComponent;
import com.qcadoo.view.api.components.lookup.FilterValueHolder;
import com.qcadoo.view.constants.QcadooViewConstants;

public class OrderTimePredictionHooksTest {

    private static final String L_TECHNOLOGY = "technology";

    private static final String L_OPER_COMP_TIME_CALCULATIONS_GRID = "operCompTimeCalculationsGrid";

    @InjectMocks
    private OrderTimePredictionHooks orderTimePredictionHooks;

    @Mock
    private ParameterService parameterService;

    @Mock
    private ViewDefinitionState view;

    @Mock
    private FormComponent form;

    @Mock
    private CheckBoxComponent includeTpzField;

    @Mock
    private CheckBoxComponent includeAdditionalTimeField;

    @Mock
    private LookupComponent technologyLookup;

    @Mock
    private GridComponent grid;

    @Mock
    private FilterValueHolder filterValueHolder;

    @Mock
    private Entity parameter, technology;

    @Before
    public void init() {
        MockitoAnnotations.initMocks(this);

        given(view.getComponentByReference(QcadooViewConstants.L_FORM)).willReturn(form);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_TPZ)).willReturn(includeTpzField);
        given(view.getComponentByReference(OrderFieldsPS.INCLUDE_ADDITIONAL_TIME)).willReturn(includeAdditionalTimeField);
        given(view.getComponentByReference(L_TECHNOLOGY)).willReturn(technologyLookup);
        given(view.getComponentByReference(L_OPER_COMP_TIME_CALCULATIONS_GRID)).willReturn(grid);
        given(grid.getFilterValue()).willReturn(filterValueHolder);
        given(parameterService.getParameter()).willReturn(parameter);
    }

    @Test
    public void shouldInitializeCheckboxesFromParametersOnFirstRender() {
        // given
        given(form.getEntityId()).willReturn(null);
        given(view.isViewAfterRedirect()).willReturn(true);
        given(parameter.getBooleanField("includeTpzPS")).willReturn(true);
        given(parameter.getBooleanField("includeAdditionalTimePS")).willReturn(false);
        given(technologyLookup.getEntity()).willReturn(null);
        given(filterValueHolder.has(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(false);

        // when
        orderTimePredictionHooks.onBeforeRender(view);

        // then
        verify(includeTpzField).setChecked(true);
        verify(includeTpzField).requestComponentUpdateState();
        verify(includeAdditionalTimeField).setChecked(false);
        verify(includeAdditionalTimeField).requestComponentUpdateState();
        verify(grid, never()).setFilterValue(filterValueHolder);
    }

    @Test
    public void shouldSetTechnologyFilterParameterWhenTechnologyIsSelected() {
        // given
        given(form.getEntityId()).willReturn(1L);
        given(technologyLookup.getEntity()).willReturn(technology);
        given(technology.getId()).willReturn(77L);

        // when
        orderTimePredictionHooks.onBeforeRender(view);

        // then
        verify(includeTpzField, never()).setChecked(true);
        verify(filterValueHolder).put(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER, 77L);
        verify(grid).setFilterValue(filterValueHolder);
    }

    @Test
    public void shouldRemoveTechnologyFilterParameterWhenTechnologyIsMissing() {
        // given
        given(form.getEntityId()).willReturn(1L);
        given(technologyLookup.getEntity()).willReturn(null);
        given(filterValueHolder.has(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER)).willReturn(true);

        // when
        orderTimePredictionHooks.onBeforeRender(view);

        // then
        verify(filterValueHolder).remove(OperCompTimeCalculationsCM.TECHNOLOGY_PARAMETER);
        verify(grid).setFilterValue(filterValueHolder);
    }

}
