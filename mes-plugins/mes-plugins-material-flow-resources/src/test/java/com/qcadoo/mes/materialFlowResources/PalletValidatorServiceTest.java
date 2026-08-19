package com.qcadoo.mes.materialFlowResources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Matchers.anyMap;
import static org.mockito.Matchers.anyString;
import static org.mockito.Matchers.contains;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import com.qcadoo.mes.materialFlowResources.constants.ResourceFields;
import com.qcadoo.mes.materialFlowResources.constants.StorageLocationFields;
import com.qcadoo.model.api.DataDefinition;
import com.qcadoo.model.api.Entity;
import com.qcadoo.model.api.FieldDefinition;

@RunWith(MockitoJUnitRunner.class)
public class PalletValidatorServiceTest {

    @InjectMocks
    private PalletValidatorService palletValidatorService;

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Mock
    private Entity resource, location, storageLocation, palletNumber, typeOfLoadUnit;

    @Mock
    private DataDefinition resourceDD;

    @Mock
    private FieldDefinition fieldDefinition;

    @Before
    public void init() {
        given(resource.getDataDefinition()).willReturn(resourceDD);
        given(resourceDD.getName()).willReturn("resource");
        given(resourceDD.getField(anyString())).willReturn(fieldDefinition);
        given(location.getId()).willReturn(1L);
        given(storageLocation.getId()).willReturn(2L);
        given(palletNumber.getId()).willReturn(3L);
        given(storageLocation.getStringField(StorageLocationFields.NUMBER)).willReturn("SL-1");
        given(palletNumber.getStringField("number")).willReturn("PAL-1");
        given(typeOfLoadUnit.getStringField("name")).willReturn("pallet");
    }

    private void mockResourceFields(final Entity storageLocationEntity, final Entity palletNumberEntity) {
        given(resource.getBelongsToField(ResourceFields.LOCATION)).willReturn(location);
        given(resource.getBelongsToField(ResourceFields.STORAGE_LOCATION)).willReturn(storageLocationEntity);
        given(resource.getBelongsToField(ResourceFields.PALLET_NUMBER)).willReturn(palletNumberEntity);
        given(resource.getBelongsToField(ResourceFields.TYPE_OF_LOAD_UNIT)).willReturn(typeOfLoadUnit);
    }

    @Test
    public void shouldSkipValidationWhenValidatePalletFlagIsFalse() {
        // given
        mockResourceFields(storageLocation, palletNumber);
        given(resource.getField("validatePallet")).willReturn(Boolean.FALSE);
        given(resource.getBooleanField("validatePallet")).willReturn(false);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertTrue(result);
        verify(resource, never()).addError(eq(fieldDefinition), anyString());
    }

    @Test
    public void shouldFailWhenPalletNumberGivenWithoutStorageLocation() {
        // given
        mockResourceFields(null, palletNumber);
        given(resource.getField("validatePallet")).willReturn(null);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertFalse(result);
        verify(resource).addError(fieldDefinition, "qcadooView.validate.field.error.missing");
    }

    @Test
    public void shouldFailWhenPlaceStorageLocationRequiresPalletNumber() {
        // given
        mockResourceFields(storageLocation, null);
        given(resource.getField("validatePallet")).willReturn(null);
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertFalse(result);
        verify(resource).addError(fieldDefinition, "qcadooView.validate.field.error.missing");
    }

    @Test
    public void shouldValidateResourceWhenNoConflictingResourcesExist() {
        // given
        mockResourceFields(storageLocation, palletNumber);
        given(resource.getField("validatePallet")).willReturn(null);
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(0L);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertTrue(result);
        verify(resource, never()).addError(eq(fieldDefinition), anyString(), anyString());
    }

    @Test
    public void shouldFailWhenOtherResourceForPalletExistsOnOtherLocation() {
        // given
        mockResourceFields(storageLocation, palletNumber);
        given(resource.getField("validatePallet")).willReturn(null);
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("location_id <> :locationId"), anyMap(), eq(Long.class))).willReturn(1L);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertFalse(result);
        verify(resource).addError(fieldDefinition, "documentGrid.error.position.existsOtherResourceForPallet", "PAL-1");
    }

    @Test
    public void shouldFailWhenOtherResourceForPalletExistsWithDifferentStorageLocation() {
        // given
        mockResourceFields(storageLocation, palletNumber);
        given(resource.getField("validatePallet")).willReturn(null);
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("location_id <> :locationId"), anyMap(), eq(Long.class))).willReturn(0L);
        given(jdbcTemplate.queryForObject(contains("storageLocation.number <> :storageLocationNumber"), anyMap(),
                eq(Long.class))).willReturn(1L);

        // when
        boolean result = palletValidatorService.validatePalletForResource(resource);

        // then
        assertFalse(result);
        verify(resource).addError(fieldDefinition,
                "documentGrid.error.position.existsOtherResourceForPalletAndStorageLocation", "PAL-1");
    }

    @Test
    public void shouldCheckExistsOtherResourceForPalletNumberQueries() {
        // given
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(1L);

        // when
        boolean withResourceId = palletValidatorService.existsOtherResourceForPalletNumberOnOtherLocations(1L, "PAL-1", 7L);
        boolean withoutResourceId = palletValidatorService.existsOtherResourceForPalletNumberOnOtherLocations(1L, "PAL-1",
                null);

        // then
        assertTrue(withResourceId);
        assertTrue(withoutResourceId);
    }

    @Test
    public void shouldCheckExistsOtherResourceForPalletNumberWithDifferentType() {
        // given
        given(jdbcTemplate.queryForObject(contains("typeofloadunit.name <> :typeOfLoadUnitName"), anyMap(), eq(Long.class)))
                .willReturn(1L);
        given(jdbcTemplate.queryForObject(contains("COALESCE(typeofloadunit.name, '') <> ''"), anyMap(), eq(Long.class)))
                .willReturn(0L);

        // when
        boolean withType = palletValidatorService.existsOtherResourceForPalletNumberWithDifferentType(1L, "PAL-1", "pallet",
                null);
        boolean withoutType = palletValidatorService.existsOtherResourceForPalletNumberWithDifferentType(1L, "PAL-1", null,
                5L);

        // then
        assertTrue(withType);
        assertFalse(withoutType);
    }

    @Test
    public void shouldCheckExistsOtherPositionForPalletNumber() {
        // given
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(0L);

        // when
        boolean result = palletValidatorService.existsOtherPositionForPalletNumber(1L, "SL-1", "PAL-1", "pallet", 9L, 10L);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldCheckExistsOtherTrackingOperationProductOutComponentForPalletNumber() {
        // given
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(1L);

        // when
        boolean endOfTheOrder = palletValidatorService.existsOtherTrackingOperationProductOutComponentForPalletNumber("SL-1",
                "PAL-1", "pallet", 2L, 3L, 4L, "02endOfTheOrder");
        boolean onEachRegistration = palletValidatorService.existsOtherTrackingOperationProductOutComponentForPalletNumber(
                "SL-1", "PAL-1", null, null, 3L, 4L, "01onEachRegistration");

        // then
        assertTrue(endOfTheOrder);
        assertTrue(onEachRegistration);
    }

    @Test
    public void shouldNotReportTooManyPalletsWhenStorageLocationIsNotPlaceStorageLocation() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(false);

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndPositions("SL-1", "PAL-1", 1L, 2L);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldNotReportTooManyPalletsForNullStorageLocationOrPalletNumber() {
        // when
        boolean nullStorageLocation = palletValidatorService.tooManyPalletsInStorageLocationAndPositions(null, "PAL-1", 1L,
                2L);
        boolean nullPalletNumber;
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        nullPalletNumber = palletValidatorService.tooManyPalletsInStorageLocationAndPositions("SL-1", null, 1L, 2L);

        // then
        assertFalse(nullStorageLocation);
        assertFalse(nullPalletNumber);
    }

    @Test
    public void shouldReportTooManyPalletsInStorageLocationAndPositions() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("COUNT(DISTINCT palletsInStorageLocation.palletnumber_id)"), anyMap(),
                eq(Long.class))).willReturn(2L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("2"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndPositions("SL-1", "PAL-1", null, 2L);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldNotReportTooManyPalletsWhenLimitNotExceeded() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("COUNT(DISTINCT palletsInStorageLocation.palletnumber_id)"), anyMap(),
                eq(Long.class))).willReturn(1L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("5"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndPositions("SL-1", "PAL-1", 1L, 2L);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldReportTooManyPalletsForTransfer() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("COUNT(DISTINCT palletsInStorageLocation.palletnumber_id)"), anyMap(),
                eq(Long.class))).willReturn(3L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("3"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndPositionsForTransfer("SL-1", "PAL-1", null,
                2L);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldReportTooManyPalletsForRepacking() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("COUNT(DISTINCT palletsInStorageLocation.palletnumber_id)"), anyMap(),
                eq(Long.class))).willReturn(5L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("2"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndRepacking("SL-1", "PAL-1");

        // then
        assertTrue(result);
    }

    @Test
    public void shouldReportTooManyPalletsForStocktaking() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("stocktakingdifference"), anyMap(), eq(Long.class))).willReturn(4L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("3"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndStocktaking("SL-1", 6L);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldReportTooManyPalletsForOrderGroup() {
        // given
        given(jdbcTemplate.queryForObject(contains("placestoragelocation"), anyMap(), eq(Boolean.class))).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("ordersgroups_ordersgroupproducedproduct"), anyMap(), eq(Long.class)))
                .willReturn(4L);
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("3"));

        // when
        boolean result = palletValidatorService.tooManyPalletsInStorageLocationAndOrderGroup("SL-1", 8L);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldCheckMaximumNumberOfPalletsExceeded() {
        // given
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(storageLocation.getDecimalField(StorageLocationFields.MAXIMUM_NUMBER_OF_PALLETS))
                .willReturn(new BigDecimal("2"));
        given(resource.getId()).willReturn(4L);
        given(resource.getBelongsToField(ResourceFields.PALLET_NUMBER)).willReturn(palletNumber);
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(2L);

        // when
        boolean result = palletValidatorService.checkMaximumNumberOfPallets(storageLocation, resource);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldCheckMaximumNumberOfPalletsWithPalletsCount() {
        // given
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(storageLocation.getDecimalField(StorageLocationFields.MAXIMUM_NUMBER_OF_PALLETS))
                .willReturn(new BigDecimal("10"));
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Long.class))).willReturn(2L);

        // when
        boolean result = palletValidatorService.checkMaximumNumberOfPallets(storageLocation, 3L);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldNotCheckMaximumNumberOfPalletsForNullStorageLocation() {
        // when
        boolean result = palletValidatorService.checkMaximumNumberOfPallets(null, 1L);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldCheckPalletNumbersInStorageLocation() {
        // given
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(true);
        given(jdbcTemplate.queryForObject(contains("palletnumber_id IS NULL"), anyMap(), eq(Long.class))).willReturn(1L);

        // when
        boolean result = palletValidatorService.checkPalletNumbersInStorageLocation(storageLocation);

        // then
        assertTrue(result);
    }

    @Test
    public void shouldReturnFalseForPalletNumbersCheckWhenNotPlaceStorageLocation() {
        // given
        given(storageLocation.getBooleanField(StorageLocationFields.PLACE_STORAGE_LOCATION)).willReturn(false);

        // when
        boolean result = palletValidatorService.checkPalletNumbersInStorageLocation(storageLocation);

        // then
        assertFalse(result);
    }

    @Test
    public void shouldReturnFalseWhenStorageLocationDoesNotExist() {
        // given
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(Boolean.class)))
                .willThrow(new EmptyResultDataAccessException(1));

        // when
        boolean result = palletValidatorService.isPlaceStorageLocation("MISSING");

        // then
        assertFalse(result);
    }

    @Test
    public void shouldReturnNullMaximumNumberOfPalletsWhenStorageLocationDoesNotExist() {
        // given
        given(jdbcTemplate.queryForObject(anyString(), anyMap(), eq(BigDecimal.class)))
                .willThrow(new EmptyResultDataAccessException(1));

        // when
        BigDecimal result = palletValidatorService.getMaximumNumberOfPallets("MISSING");

        // then
        assertNull(result);
    }

    @Test
    public void shouldReturnMaximumNumberOfPallets() {
        // given
        given(jdbcTemplate.queryForObject(contains("maximumnumberofpallets"), anyMap(), eq(BigDecimal.class)))
                .willReturn(new BigDecimal("7"));

        // when
        BigDecimal result = palletValidatorService.getMaximumNumberOfPallets("SL-1");

        // then
        assertEquals(new BigDecimal("7"), result);
    }

}
