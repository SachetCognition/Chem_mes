# ADR-004 — Canonical ProductionOrder

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Production order" (Medium mismatch); §5.4 gating divergence.

## Context

- ERPNext `Work Order`: derived status engine (Draft…Completed incl. Stock Reserved states, `work_order.json:124`, H; `services/status.py:107-144`, H); quantities rolled up from submitted Stock Entries, not hand-entered (`services/status.py:193-233`, H); gates on **stock** (reservation/transfer) and over-production allowances (`services/status.py:29-47,208-226`, H).
- MES `order`: explicit guarded transitions PENDING→ACCEPTED→IN_PROGRESS→COMPLETED / DECLINED / INTERRUPTED / ABANDONED (`OrderState.java:33-81`, H); gates on **technology state** and date/line prerequisites (`OrderStateValidationService.java:44-61`, H); rich planned/corrected/effective date and quantity-deviation fields (`orders/model/order.xml:54-72,87-143`, H).

## Decision

Canonical ProductionOrder adopts the **MES explicit lifecycle** (auditable, role-gated transitions with persisted state changes) and adds the **ERPNext derived-quantities discipline** (produced/consumed quantities are always rollups from posted documents/trackings, never hand-set). It gates on **both**: approved ControlRecipe (ADR-003) and material availability/reservation (ADR-001).

### ProductionOrder — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / number / name | | |
| product | ref Product | Primary output |
| control_recipe | ref ControlRecipe | **Required at release** — carries recipe code+version |
| production_line / workcenter | ref | MES `productionLine`; ERPNext workstations per operation |
| demand_ref | ref (sales order / master order / plan) | Both sources support (WO `sales_order`, `work_order.json:241`, H; MES master order → order) |
| planned_qty (+UOM) | decimal | WO `qty` (`work_order.json:211`, H); MES `plannedQuantity` (`order.xml:87`, H) |
| produced_qty, wastes_qty, process_loss_qty | derived decimals | Rollups only (ERPNext rule); MES fields `doneQuantity`, `wastesQuantity` (`order.xml:99,133`, H) |
| transferred_qty | derived | WO `material_transferred_for_manufacturing` (`work_order.json:222`, H) |
| dates: planned from/to, corrected from/to, effective from/to, deadline | datetimes | Adopt the MES three-layer date model (`order.xml:54-65`, H); ERPNext has planned/actual only |
| state | enum (below) | |
| state_changes | audit rows | MES `orderStateChange` pattern (`order.xml:113`, H) |
| produced_batches | via GenealogyLink / trackings | Output lots (ADR-002) |
| operations | OperationTask[] | Per-step execution (job card / operational task / production tracking) |
| external_refs | map | `{erpnext_work_order: …, mes_order: …}` |

### Lifecycle (superset, explicitly transitioned)

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Accepted : release checks (approved ControlRecipe, dates, line)
    Draft --> Declined
    Accepted --> ReadyToStart : materials reserved / transferred
    Accepted --> InProgress : start (skip-reservation allowed by parameter)
    ReadyToStart --> InProgress : start
    InProgress --> Interrupted : interrupt
    Interrupted --> InProgress : resume
    InProgress --> Completed : produced+loss >= planned (tolerance)
    InProgress --> Abandoned : abandon
    Interrupted --> Abandoned : abandon
    Completed --> Closed : close (sticky)
    Declined --> [*]
    Abandoned --> [*]
    Closed --> [*]
```

Mapping: ERPNext Not Started→Accepted/ReadyToStart, Stock (Partially) Reserved→ReadyToStart, Stopped→Interrupted, Closed→Closed (sticky rule kept, `services/status.py:96-101`, H); MES states map 1:1; DECLINED and ABANDONED have no WO equivalent and are kept.

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| product | `work_order.json:130` `production_item` (H) | `order.xml:79-81` `product` (H) | |
| control_recipe | `work_order.json:161` `bom_no` (H) — no version pin beyond doc id | `order.xml:82` `technology` (H) — state-gated | Canonical pins code+version via ControlRecipe |
| planned_qty | `work_order.json:211` `qty` (H) | `order.xml:87` `plannedQuantity` (H) | MES adds commissioned/corrected planned qty (`order.xml:116-127`, H) → kept as plan-revision fields |
| produced_qty | `work_order.json:231` `produced_qty`, rollup (`services/status.py:193-233`, H) | `order.xml:99` `doneQuantity` + `reportedProductionQuantity` (H) | MES doneQuantity is settable at completion (validated `>0`); canonical makes it derived — behaviour change (OQ-10) |
| material transfer gating | `material_transferred_for_manufacturing` + skip_transfer (`services/status.py:129-173`, H) | warehouse issue plugin (`WarehouseIssueState.java`, H) | Both map to ReadyToStart via reservations |
| over-production tolerance | allowance %s + `OverProductionError` (`services/status.py:29-47,208-226`, H) | — (deviation *reasons* recorded instead, `order.xml:144-155`, H) | Canonical keeps tolerance gate **and** deviation-reason capture |
| dates | planned_start (`work_order.json:315`) / actual | planned/corrected/effective/deadline (`order.xml:54-72`, H) | Adopt MES 3-layer model |
| state audit | timeline comments (`status_updater.py:211-213`, H) | `orderStateChange` entities (H) | Adopt MES persisted audit |
| expiry of output | — | `order.xml:72` `expirationDate` (H) | Feeds produced Batch declared_expiry |

## Consequences

- Execution keeps MES process discipline (role-gated transitions, state audit) — compliance-friendly.
- Quantities become reconstructible from documents (ERPNext property), eliminating the MES hand-entered `doneQuantity` risk; production trackings are the posting source.
- ControlRecipe pinning makes every order's exact formula auditable (batch-record prerequisite).

## Open questions

OQ-10 (is MES doneQuantity hand-entry an operational necessity on the shop floor?), OQ-11 (are INTERRUPTED/ABANDONED used in practice?).
