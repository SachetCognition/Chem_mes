# ADR-001 — Canonical StockUnit (stock quantum) and StockMovement ledger

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Stock quantum" (High mismatch), Part 7 Implication 1

## Context

- ERPNext models stock as **aggregates plus an append-only ledger**: `Bin` (per item-warehouse), `Stock Ledger Entry` (SLE, immutable movement; `erpnext/stock/stock_ledger.py:104` `make_sl_entries`, H), with serial/batch detail in `Serial and Batch Bundle` child rows (`serial_and_batch_bundle.py:56`, H).
- The MES models stock as **physical instances**: one `resource` row per lot-at-location with batch, expiry, pallet, storage location, price and reservations (`materialFlowResources/model/resource.xml:33-93`, H).
- Migrating MES resources into ERPNext means synthesising SLEs/SABBs or losing pallet identity (dossier §5.2). Neither source model alone satisfies both traceability and audit.

## Decision

Adopt an **instance-based StockUnit** (MES shape) as the operational stock quantum, and require every change to it to be posted through an **append-only StockMovement ledger** (ERPNext property). Aggregates (per product/location) are derived views, never masters.

### StockUnit — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / code | surrogate / unique number | Instance identity (MES `resource.number` pattern) |
| product | ref Product | Required |
| batch | ref Batch (ADR-002) | Required when product is batch-controlled; optional otherwise |
| serial_no | ref Serial (optional) | ERPNext-only concept, kept as optional dimension |
| location | ref Location (ADR-010) | Warehouse required; storage_location + pallet + load_unit_type optional |
| quantity (stock UOM) | decimal > 0 | Zero-quantity units are closed, not stored |
| quantity_alt / alt_uom / conversion | decimal / ref UOM | Dual-unit support (ADR-009) |
| expiry_date, production_date | date | **Physical state lives here**, may differ per unit within a batch (see mismatch) |
| valuation_rate / price | decimal | Basis per ADR-007 |
| reserved_qty, available_qty | decimal (derived) | Maintained from Reservations |
| quality_status | enum: available / quarantined / blocked / waste | Projection of Batch state + unit-level block (MES `blockedForQualityControl`) |
| external_refs | map | e.g. `{mes_resource: …, erpnext_bin: …, erpnext_sabb: …}` |

### StockMovement — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id, posting_datetime | | Append-only; corrections post new rows (`is_correction`, `corrects_id`) |
| stock_unit, product, batch, location | refs | Denormalised for query performance (ERPNext SLE pattern) |
| qty_delta (stock UOM) | signed decimal | |
| document_line | ref WarehouseDocument line (ADR-005) | Every movement is document-caused |
| rates (in/out), value_delta | decimal | Valuation trail (ERPNext `stock_ledger_entry.json` fields `incoming_rate`/`outgoing_rate`/`stock_value_difference`, H) |
| is_cancelled / is_correction | bool | Reversal is a new posting, never an update |

### Lifecycle

StockUnit: `open → (quantity mutations via movements) → closed (qty 0)`; block/unblock via quality_status. No deletion; corrections via MES-style correction records (`resource.xml:53` `resourceCorrections`, H).

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| code | — (no instance identity; nearest: SABB entry row) | `resource.xml:33` `number` (H) | ERPNext has **no stock-instance key** — migration must mint units from SABB/SLE state |
| product | `stock_ledger_entry.json` `item_code` (H) | `resource.xml:36-37` `product` (H) | |
| batch | SABB entry `batch_no` (`serial_and_batch_entry.json`, H) | `resource.xml:47` `batch` → advancedGenealogy (H); legacy string `_batch` (line 46) | Same word, different owner — see ADR-002 |
| serial_no | SABB entry `serial_no` (H) | **Absent** for stock (dossier row 4, H) | MES-side migration leaves null |
| location.warehouse | SLE `warehouse` (H) | `resource.xml:34-35` `location` (H) | |
| location.storage_location / pallet / load_unit | **Absent** (dossier row 19) | `resource.xml:56,64,65` `storageLocation`, `palletNumber`, `typeOfLoadUnit` (H) | ERPNext-side migration leaves null |
| quantity | Bin/SLE `qty_after_transaction` (aggregate) | `resource.xml:38-42` `quantity` (H) | Aggregate→instance requires allocation rules (OQ-02) |
| quantity_alt / conversion | Item `uoms` table (`item.json:442`, H) — conversion is master data | `resource.xml:58-63` `quantityInAdditionalUnit`, `conversion` (H) — conversion is **per instance** | Semantic mismatch: instance-level conversion factors must be preserved |
| expiry_date | On **Batch** (`batch.json:95` `expiry_date`, H) | On **resource** (`resource.xml:51` `expirationDate`, H) | The core expiry-ownership conflict; resolved: physical dates on StockUnit, Batch carries derived/declared expiry (ADR-002) |
| valuation_rate | SLE `valuation_rate`/`stock_queue` (H) | `resource.xml:43` `price` (H) | Basis differs — ADR-007 |
| reserved/available qty | Stock Reservation Entry (feature-flagged; `stock_reservation_entry.py:678`, H) | `resource.xml:72-81` `reservedQuantity`, `availableQuantity` (H) | Adopt MES always-on semantics |
| quality_status | Batch `disabled` + QI gating (M) | `resource.xml:88-89` `qualityRating`, `blockedForQualityControl` (H) | Unified projection |
| waste flag | — (scrap via Stock Entry purposes) | `resource.xml:68` `waste` (H) | |

## Consequences

- Pallet/storage-location identity survives consolidation; ERPNext-origin stock enters with null physical detail and can be enriched by stocktaking.
- Every MES resource mutation and every ERPNext SLE can be replayed into StockMovement — both histories are migratable.
- Aggregate queries (Bin equivalents) become materialised views; no dual-master risk.
- Costing must decide the movement-valuation basis before cut-over (ADR-007, OQ-05).

## Open questions

OQ-01 (per-unit vs per-batch expiry policy), OQ-02 (allocation rules when exploding ERPNext aggregates into instances), OQ-03 (data volumes; dossier Appendix B #6).
