# ADR-006 — Canonical QualityRecord (and CoA)

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Quality record" (Medium mismatch — "ERPNext inspects transactions; MES qualifies definitions and blocks stock"), Part 7 Implication 10; white-space capability #40 (CoA).

## Context

- ERPNext `Quality Inspection`: parametric readings (value list / numeric min-max / Python formula, `quality_inspection.py:265-311`, H) against templates; typed Incoming/Outgoing/In Process (`quality_inspection.json` `inspection_type`, H); gates document submission (`quality_inspection_service.py:70-120`, H).
- MES: `qualityCard` qualifies **technologies** (new/accepted/rejected + sampling dictionary, `basic/model/qualityCard.xml`, H; linked `technology.xml:75`, H); stock-level blocking via batch state and `resource.blockedForQualityControl` (`resource.xml:89`, H). No readings engine.
- Neither produces a **certificate of analysis**: no CoA entity/report exists in either repo (searched both; dossier white space, H).

## Decision

One canonical **QualityRecord** = a judged set of parametric results against a specification, always bound to a **Batch** (and optionally a transaction/step). Its outcome drives Batch disposition (ADR-002) and document acceptance (ADR-005) — covering both source layers. **CoA** is a published projection of released QualityRecords.

### QualitySpecification (definition side)

parameters (name, method, unit, target, min/max or value list or formula — ERPNext reading semantics adopted), sampling plan (MES qualityCard sampling dictionary), scope (product / recipe step / customer-specific), version + approval state (aligned with MasterRecipe lifecycle).

### QualityRecord — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / number, date | | |
| type | enum: incoming / in_process / final / retest / stability | Superset of ERPNext 3 types |
| batch | ref Batch | **Required** (strengthens ERPNext, where QI can reference only item+document) |
| stock_units | refs | Sampled units (MES stock-level granularity) |
| trigger_ref | document line / production order step | What caused the inspection |
| specification (+version) | ref QualitySpecification | |
| readings | Reading[] | parameter, sampled values 1..n, result value, per-reading status (ERPNext `quality_inspection_reading.json` fields, H) |
| outcome | enum: accepted / rejected / accepted_with_deviation | `accepted_with_deviation` is new (links NC record) |
| inspected_by / verified_by | refs | ERPNext `quality_inspection.json` fields (H) |
| nc_ref | ref Non-Conformance | ERPNext QMS module objects adopted (dossier row 18) |
| state | draft / submitted / cancelled-superseded | |
| external_refs | map | `{erpnext_qi: …, mes_qualitycard: …}` |

### CoA (new, build)

| Field | Semantics |
|---|---|
| batch, customer (optional), spec version | Scope |
| result lines | Projected from released QualityRecords (final + relevant in-process) |
| declared values vs spec limits | Rendered per customer/regulatory template |
| issued_by / issue_date / revision | Controlled document |

### Enforcement (two layers, unified)

1. **Transaction layer** (from ERPNext): required-inspection flags per product/flow block document acceptance without a submitted, accepted QualityRecord (`quality_inspection_service.py:21-64` mapping adopted, H).
2. **Stock layer** (from MES): Batch disposition + StockUnit quality_status make quarantined/blocked material unpickable regardless of documents (FEFO picking already excludes via status).

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| readings engine | `quality_inspection_reading.json`: min/max, value, `acceptance_formula`, numeric flag (H) | — | Adopt ERPNext wholesale |
| sampling plan | `sample_size` (`quality_inspection.json`, H) | qualityCard sampling dictionary (`qualityCard.xml:40-45`, H) | Merge: size + plan |
| spec-to-recipe link | QI Template ← item (M) | `technology.xml:75` qualityCard (H) | Canonical spec scopes to product **and** recipe step |
| batch binding | `batch_no` optional on QI (H) | blocking on batch/resource (H) | Canonical makes batch mandatory |
| outcome → stock effect | Rejected QI blocks submission (`QualityInspectionRejectedError`, H) | manual TRACKED→BLOCKED (`BatchState.java`, H) | Canonical: outcome drives Batch disposition automatically (OQ-04) |
| NC/CAPA | `quality_management` module doctypes (H) | Absent (H) | Adopt ERPNext QMS |
| CoA | Absent | Absent | Build |

## Consequences

- One record type serves incoming, in-process and final QC, and the release decision is data-linked (Batch.released_by).
- CoA generation becomes a reporting projection, not a manual document — depends on specs being versioned and records batch-bound from day one.
- MES historical data yields only coarse records (blocked/rating, no readings); migrated as outcome-only records flagged `legacy`.

## Open questions

OQ-04, OQ-08, OQ-14 (customer-specific CoA formats and regulatory templates required?), OQ-15 (is there an external LIMS supplying readings?).
