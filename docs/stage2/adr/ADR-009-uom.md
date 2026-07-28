# ADR-009 — Canonical UnitOfMeasure and conversions

**Status:** Proposed (v1) · **Decision drivers:** dossier rows 2/20 (Additional-Unit semantics); instance-level conversion mismatch surfaced in ADR-001.

## Context

- ERPNext: first-class `UOM` doctype (whole-number flag, symbol, common code, category — `uom.json`, H), `UOM Conversion Detail` child table per item (`uom_conversion_detail.json`: uom + conversion_factor, H), resolution logic with variant fallback (`get_item_details.py:1503-1512`, H). Conversions are **master data**.
- MES: units are a **dictionary** (`product.xml:46` `unit` required, H); products may carry an `additionalUnit` (`product.xml:68`, H) with per-product conversions via the framework's `unitConversionItem` model extended by the basic plugin (`mes-plugins-basic/src/main/resources/qcadoo-plugin.xml:660`, H). Crucially, **conversion factors also live per stock instance and per document line** (`resource.xml:63`, `position.xml:64` `conversion`, H) — e.g. drums whose kg-per-drum varies by lot.

## Decision

Canonical model has three conversion tiers, most-specific wins:

1. **Global UOM registry** (ERPNext shape): code, symbol, category (mass/volume/count…), whole-number flag, common code (UNECE) — the common code matters for EDI/CoA/transport documents.
2. **Product-level conversions**: product ↔ alternative UOM factors (both sources agree this exists).
3. **Instance-level conversion** (MES-only shape, kept): a StockUnit/DocumentLine may carry its own factor between stock UOM and its "given unit", overriding tier 2 — this is the dual-unit reality of chemical packaging (per-lot fill weights).

### Canonical fields

| Entity | Fields |
|---|---|
| UnitOfMeasure | code, name, symbol, category, must_be_whole_number, common_code (UNECE), enabled |
| ProductUOMConversion | product, from_uom, to_uom, factor |
| (on StockUnit / DocumentLine) | given_uom, given_qty, conversion_factor (nullable → falls back to tier 2) |

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| UOM registry | `uom.json` fields uom_name/symbol/common_code/category (H) | `units` dictionary (no attributes) (H) | MES dictionary values enrolled into registry; attributes backfilled |
| product stock UOM | `item.json:208` `stock_uom` (H) | `product.xml:46` `unit` (H) | |
| product conversions | `item.json:442` `uoms` table (H) | `product.xml:68-69` additionalUnit + conversion; `qcadoo-plugin.xml:660` unitConversionItem extension (H) | ERPNext allows n alternates; MES one additional unit — canonical allows n |
| instance conversion | **Absent** | `resource.xml:58-63`, `position.xml:64` (H) | Kept as nullable override — the semantic MES capability ERPNext cannot express |
| whole-number rule | `uom.json` `must_be_whole_number` (H) | — | Enforced at line entry |
| rate normalisation | buying rates normalised to stock UOM (`stock_controller.py:347-351`, H) | given/quantity pairs on positions (H) | Canonical: prices always in stock UOM; given-unit is display/handling |

## Consequences

- No loss of the MES per-lot dual-unit capability; ERPNext-origin data simply has null instance factors.
- UNECE common codes position the model for CoA/EDI/transport (hazmat) documents.
- Migration must reconcile unit spellings between the ERPNext UOM list and the MES `units` dictionary (OQ-18).

## Open questions

OQ-18 (unit-code reconciliation table; which unusual units are in live data?).
