# ADR-005 — Canonical WarehouseDocument

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Warehouse document" (High mismatch — "No cancel in MES documents; reversal semantics differ fundamentally"), Part 7 Implication 4.

## Context

- ERPNext: Stock Entry / Purchase Receipt / Delivery Note under docstatus 0/1/2; **cancel posts reversing ledger entries** (`stock_controller.py:281` `make_gl_entries_on_cancel`, H); Stock Entry carries 13 purposes (`stock_entry.json:149`, H).
- MES: `document` with types `01receipt,02internalInbound,03internalOutbound,04release,05transfer` (`document.xml:36`, H) and only two states `01draft,02accepted` (`document.xml:38`, H); acceptance materialises/consumes resources (`ResourceManagementServiceImpl.java:119-135`, H); **accepted documents are immutable — corrections are separate entities** (`resourceCorrection`, dossier §5.4).

## Decision

Adopt **immutable-plus-correction** (MES) as the user-facing model: an accepted document is never cancelled in place. Reversal is achieved by generating a linked **reversal document** (system-generated, references the original), which posts offsetting StockMovements — preserving the ERPNext property that the ledger is complete and reconstructible while keeping MES audit semantics.

### WarehouseDocument — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / number / name | | Number per type series |
| type | enum: receipt / issue / transfer / internal_inbound / internal_outbound / production_consumption / production_output / repack / stocktaking_adjustment / reversal | Superset of MES 5 types + ERPNext purposes that are genuine document kinds |
| state | enum: draft / accepted / reversed | `reversed` = a reversal document exists against it; original stays immutable |
| location_from / location_to | ref Location | MES `document.xml:39-40` (H) |
| party / address | ref Party | For external receipt/issue (`document.xml:41-42`, H) |
| order_ref / delivery_ref / stocktaking_ref | refs | Cause documents (`document.xml:64` stocktaking, H; ERPNext WO link on Stock Entry) |
| reverses / reversed_by | ref WarehouseDocument | Reversal chain (**new**) |
| lines | DocumentLine[] | Below |
| user / staff, time | | Actor + effective time (`document.xml:37,43-44`, H) |
| state_changes | audit rows | MES `documentStateChange` (`document.xml:58-59`, H) |
| external_refs | map | `{erpnext_voucher: type+no, mes_document: …}` |

### DocumentLine — canonical fields

product, qty (+given UOM/conversion), batch, stock_unit (resolved at acceptance by picking strategy), storage_location/pallet from/to, price, expiry/production dates (inbound), quality_status at receipt, reservations. Source: MES `position.xml` (batch:50, expiration:56, resource:58, storageLocation:62, pallet:65, reservations:68, H); ERPNext row + SABB bundle (`serial_and_batch_entry.json`, H).

### Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Accepted : accept (posts StockMovements, resolves StockUnits)
    Draft --> [*] : discard
    Accepted --> Reversed : reversal document accepted
    Reversed --> [*]
    Accepted --> [*]
```

Draft behaviour: per-warehouse `draft_makes_reservation` parameter kept (MES `LocationFieldsMFR.java:34`; `ReservationsService.java:66-68`, H).

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| type | Stock Entry `purpose` (13 values, `stock_entry.json:149`, H) + separate doctypes PR/DN | `document.xml:36` 5 types (H) | ERPNext purposes like Manufacture/Repack become type + order_ref; commercial PR/DN stay as ERP-side documents feeding receipt/issue (€ boundary) |
| state | docstatus 0/1/2 + business status | `document.xml:38` draft/accepted (H) | **Cancel vs correction**: ERPNext cancels map to reversal documents at migration; MES corrections stay corrections |
| lines.batch | SABB entries (H) | `position.xml:50` batch (H) | |
| lines.stock_unit | — (no instance) | `position.xml:58` resource (H) | ERPNext-origin lines get units resolved retroactively only where SABB detail allows (OQ-02) |
| picking | Pick List + FIFO/Expiry preference (`stock_settings.json:369`, H) | per-warehouse FEFO/FIFO/LIFO/LEFO (`WarehouseMethodOfDisposalService.java:23-36`, H) | Adopt MES per-warehouse algorithm; keep manual override |
| QI gating | submit-time gate (`quality_inspection_service.py:70-120`, H) | — (stock blocking only) | Canonical keeps **both** layers (dossier Implication 10): acceptance blocked for quarantined/blocked batches and by required-inspection flags |
| GL posting | perpetual inventory postings (`stock_controller.py:178-281`, H) | — (no GL) | Posting is an ERP-boundary event emitted on acceptance/reversal (ADR-007) |
| WMS sync | — | `document.xml:52-53` wms/stateInWMS (H) | Retire-candidate (OQ-12) |

## Consequences

- Users keep one mental model (never edit accepted paper); auditors keep a complete movement ledger with explicit reversal chains.
- Historical migration: ERPNext cancelled vouchers → original+reversal pairs; MES corrections → correction documents; both reproducible.
- The QI gate becomes uniform across inbound flows — stricter than today's MES (OQ-13 confirms tolerance for this).

## Open questions

OQ-02, OQ-12 (external WMS sync in use?), OQ-13 (acceptance-time quality gating acceptable operationally?).
