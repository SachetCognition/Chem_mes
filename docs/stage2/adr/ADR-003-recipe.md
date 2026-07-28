# ADR-003 — Canonical Recipe (ISA-88 master/control recipes)

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Recipe" (High mismatch), Part 6 "Split — flag" on BOM/recipe, Part 7 Implication 3; white-space capability #39 (ISA-88 recipe management).

## Context

- ERPNext `BOM` is a **costed flat bill plus routing**: items child table, operations, cost rollup (`bom.json` fields `item:107`, `quantity:150`, `operations:289`, `items:303`, H; costing `bom.py:996` `update_cost`, H). Lifecycle is only `is_active`/`is_default` — **no approval state machine**.
- MES `technology` is a **stateful operation tree**: `operationComponents` tree of TOCs (`technology.xml:54-55`, H) with materials attached to nodes (`operationProductInComponent.xml`, `operationProductOutComponent.xml`, H) and an approval lifecycle DRAFT/CHECKED/ACCEPTED/OUTDATED (`TechnologyState.java:33-69`, H) that gates order acceptance.
- Neither implements ISA-88 recipe management: no master-vs-control recipe distinction, no formula scaling beyond linear quantity math, no potency adjustment (dossier Part 6 white space, H). The only formula hook found in either codebase is the MES per-input `quantityFormula` string (`operationProductInComponent.xml:48`, H).

## Decision

Model recipes per ISA-88: a versioned, approval-gated **MasterRecipe** (formula + procedure), instantiated per production order as a **ControlRecipe** (scaled, order-scoped snapshot). Both source shapes map into MasterRecipe; ControlRecipe is new.

### MasterRecipe — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / code / version | | Explicit versioning (**new**: ERPNext versions via new BOM docs, MES via OUTDATED; canonical = code + monotonic version) |
| product | ref Product | Primary output |
| batch_size_nominal / min / max | decimal + UOM | Scaling envelope (**new**; nearest: WO `batch_size`, `work_order.json:565`, H) |
| formula | FormulaLine[] | product, base_qty, UOM, scaling_rule (fixed / linear / formula / potency-adjusted), attach_to_step |
| procedure | Step[] tree | Operation steps, self-referencing (MES TOC shape: `technologyOperationComponent.xml:32-39` parent/children/priority, H); workstation type, division, time norms |
| outputs | OutputLine[] | Co-/by-products & waste per step (MES OPOC; ERPNext scrap items `bom.json:410` exploded/scrap, H) |
| quality_spec | ref spec set | Links parameters to steps (in-process) and product (final) — feeds ADR-006 |
| state | enum: draft / in_review / approved / superseded / withdrawn | Superset of `TechnologyState` (draft/checked/accepted/outdated/declined) |
| cost_standard | derived | Cost rollup per ADR-007 |
| external_refs | map | `{erpnext_bom: …, mes_technology: …}` |

### ControlRecipe (new)

Order-scoped instantiation: `master_recipe (code+version)` + `scaled_batch_size` + resolved FormulaLines (after scaling/potency rules) + step schedule. Immutable once the ProductionOrder is released; deviations are recorded, not edited in.

### Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> InReview : submit for check
    InReview --> Draft : rework
    InReview --> Approved : approve (role-gated)
    Approved --> Superseded : new version approved
    Approved --> Withdrawn : withdraw
    Superseded --> [*]
    Withdrawn --> [*]
```

Order release requires an **Approved** master recipe — preserves the MES gate (orders require ACCEPTED technology, `OrderStateValidationService.java:44-61`, H) which ERPNext lacks.

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| product | `bom.json:107` `item` (H) | `technology.xml:40-42` `product` (H) | |
| version | new BOM doc + `is_default` (`bom.json:177`, H) | `master` flag + OUTDATED state (`technology.xml:48,57`, H) | Both collapse into code+version |
| formula lines | `BOM Item` rows (`bom.json:303` `items`, H) — flat, BOM-level | `operationProductInComponent.xml:36-42` product/quantity per **TOC node** (H) | **Tree-with-attached-materials vs flat bill** (dossier). Canonical: lines carry optional `attach_to_step`; ERPNext lines land with `attach_to_step = null` (root) |
| scaling_rule | — (linear only) | `operationProductInComponent.xml:48` `quantityFormula` (H) | Potency-adjusted scaling is **build** (white space) |
| procedure steps | `bom.json:289` `operations` + `routing:282` (flat, sequenced) (H) | TOC tree (`technologyOperationComponent.xml:34-39`, H) | Flat routing imports as single-branch tree; **TOC node identity has no ERPNext equivalent** — step ids are minted for ERPNext-origin recipes |
| outputs (co/by/waste) | scrap/process loss (`bom.json:540-546` process_loss, H) | OPOC per node; product `globalTypeOfMaterial` incl. `04waste` (`product.xml:40`, H) | |
| state | — (only `is_active` `bom.json:166`, H) | `technology.xml:57` state enum (H) | Approval gate adopted from MES |
| quality_spec | QI Template link on item/QI (`quality_inspection.json` `quality_inspection_template`, H) | `technology.xml:75` `qualityCard` (H) | Unified under ADR-006 |
| cost_standard | `bom.py:996` `update_cost` from valuation (H) | cost norms plugins (`costCalculation.xml`, H) | Basis per ADR-007 |
| batch_size envelope | WO `batch_size` only | `technology.xml:83` `minimalQuantity` (H) | Envelope is new |

## Consequences

- One recipe model serves both "costed bill" (ERP view) and "executable procedure" (MES view); the € boundary passes between MasterRecipe.cost_standard (ERP-visible) and ControlRecipe (execution-only).
- ControlRecipe gives batch-record traceability (which exact formula ran for which order/batch) — prerequisite for EBR later (dossier white space).
- Formula scaling and potency adjustment are green-field build items; the ISA-88 split isolates them in the instantiation step.

## Open questions

OQ-07 (are TOC trees deeper than one level in production data?), OQ-08 (potency/assay data source — LIMS? supplier CoA?), OQ-09 (who owns recipe approval today — quality or technology dept?).
