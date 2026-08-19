package com.qcadoo.mes.basic.hooks;

import static com.qcadoo.testing.model.EntityTestUtils.mockEntity;
import static com.qcadoo.testing.model.EntityTestUtils.stubBelongsToField;
import static com.qcadoo.testing.model.EntityTestUtils.stubStringField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.Before;
import org.junit.Test;

import com.qcadoo.mes.basic.constants.CompanyFields;
import com.qcadoo.mes.basic.constants.CountryFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

/**
 * Input validation / boundary tests for company tax (NIP) number validation: nulls, malformed values, wrong lengths, non-numeric
 * input and checksum verification.
 */
public class CompanyTaxValidationTest {

    private static final String L_VALID_NIP = "5261040828";

    private CompanyHooks companyHooks;

    private DataDefinition companyDD;

    private FieldDefinition fieldDefinition;

    private Entity company;

    private Entity plCountry;

    @Before
    public void init() {
        companyHooks = new CompanyHooks();

        companyDD = mock(DataDefinition.class);
        fieldDefinition = mock(FieldDefinition.class);
        when(companyDD.getField(anyString())).thenReturn(fieldDefinition);

        company = mockEntity();
        plCountry = mockEntity(1L);
        stubStringField(plCountry, CountryFields.CODE, "PL");
    }

    private void stubCompany(final Entity taxCountryCode, final String tax) {
        stubBelongsToField(company, CompanyFields.TAX_COUNTRY_CODE, taxCountryCode);
        stubStringField(company, CompanyFields.TAX, tax);
    }

    @Test
    public void shouldAcceptValidPolishTaxNumber() {
        stubCompany(plCountry, L_VALID_NIP);

        assertTrue(companyHooks.validatesWith(companyDD, company));
        verify(company, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAcceptValidPolishTaxNumberWithDashes() {
        stubCompany(plCountry, "526-104-08-28");

        assertTrue(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldAcceptNullTaxNumber() {
        stubCompany(plCountry, null);

        assertTrue(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldRejectTaxNumberWithInvalidChecksum() {
        stubCompany(plCountry, "5261040829");

        assertFalse(companyHooks.validatesWith(companyDD, company));
        verify(company).addError(fieldDefinition, "basic.company.tax.error.taxIsNotValid");
    }

    @Test
    public void shouldRejectTooShortTaxNumber() {
        stubCompany(plCountry, "12345");

        assertFalse(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldRejectOversizedTaxNumber() {
        stubCompany(plCountry, "52610408285261040828526104082852610408285261040828");

        assertFalse(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldRejectNonNumericTaxNumber() {
        stubCompany(plCountry, "ABCDEFGHIJ");

        assertFalse(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldRejectEmptyTaxNumber() {
        stubCompany(plCountry, "");

        assertFalse(companyHooks.validatesWith(companyDD, company));
    }

    @Test
    public void shouldAcceptAnyTaxNumberForNonPolishCountry() {
        Entity deCountry = mockEntity(2L);
        stubStringField(deCountry, CountryFields.CODE, "DE");
        stubCompany(deCountry, "not-a-number");

        assertTrue(companyHooks.validatesWith(companyDD, company));
        verify(company, never()).addError(any(FieldDefinition.class), anyString());
    }

    @Test
    public void shouldAcceptWhenTaxCountryCodeIsMissing() {
        stubCompany(null, "whatever");

        assertTrue(companyHooks.validatesWith(companyDD, company));
    }

}
