# ADR-010 — Canonical Location hierarchy

**Status:** Proposed (v1) · **Decision drivers:** dossier rows 19/23 (warehouse structure & picking), Part 7 Implication 1 (pallet/storage-location identity cannot round-trip through ERPNext).

## Context

- ERPNext: `Warehouse` is a **tree** (nested-set `lft`/`rgt`, `parent_warehouse` — `warehouse.json`, H) with company binding, account link (perpetual inventory), warehouse type, in-transit and rejected-warehouse designations (H). No storage-location/pallet model below the warehouse node (dossier row 19, H); putaway rules exist.
- MES: `location` (warehouse) carries behaviour parameters — picking `algorithm` (FEFO/FIFO/LIFO/LEFO, `WarehouseMethodOfDisposalService.java:23-36`, H) and `draftMakesReservation` (`LocationFieldsMFR.java:34`, H) — plus a physical layer: `storageLocation` (place/high-storage flags, max pallets — `storageLocation.xml:32-54`, H) and `palletNumber`/`typeOfLoadUnit` on stock (`resource.xml:64-65`, H).

## Decision

Canonical Location = one hierarchy with typed levels: **site → warehouse → zone (optional) → storage_location → (pallet as movable load unit, not a fixed node)**. Warehouse-level nodes carry behaviour (picking algorithm, reservation policy, quality designation, GL account binding as ERP-boundary attribute); storage locations carry physical constraints; pallets are load units referencing a current storage location via StockUnits.

### Canonical fields

| Entity | Fields |
|---|---|
| Location (node) | code, name, type (site/warehouse/zone/storage_location), parent, company/site binding, is_group |
| Warehouse-level attributes | picking_algorithm (FEFO/FIFO/LIFO/LEFO), draft_makes_reservation, quality_role (none/quarantine/rejected), in_transit flag, gl_account (€ ERP-boundary) |
| StorageLocation attributes | max_pallets, high_storage, place_storage_location, allowed products |
| LoadUnit (pallet) | pallet_number, type_of_load_unit; position derived from its StockUnits |

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| tree | `warehouse.json` parent_warehouse/lft/rgt/is_group (H) | flat `location` + child storageLocations (H) | ERPNext tree adopted as the container shape; MES locations import as warehouse nodes |
| picking_algorithm | global pick preference (`stock_settings.json:369`, H) | per-warehouse `algorithm` (H) | Adopt MES per-warehouse |
| draft_makes_reservation | — | `LocationFieldsMFR.java:34` (H) | Adopt MES |
| quality_role | `is_rejected_warehouse` (`warehouse.json`, H) | — (blocking is on stock, not place) | Keep both mechanisms; quarantine can be status- or place-based per site policy (OQ-19) |
| storage_location | **Absent** | `storageLocation.xml:32-54` (H) | Adopt MES |
| pallet / load unit | **Absent** | `palletNumber`, `typeOfLoadUnit` (basic plugin) (H) | Adopt MES |
| gl_account | `warehouse.json` `account` (H) | — | ERP-boundary attribute |
| in-transit | `default_in_transit_warehouse` (H) | transfer semantics in documents | Kept as node flag |
| putaway | `putaway_rule` doctype (H) | max_pallets/product bindings on storageLocation (H) | Merge into storage-location constraints |

## Consequences

- Pallet/storage-location identity is preserved end-to-end (fixes the round-trip loss of dossier Implication 1).
- Behaviour parameters move from global settings (ERPNext) to warehouse nodes (MES style) — one policy surface.
- ERPNext-origin warehouses migrate 1:1 to nodes; their stock enters without storage-location detail until physically registered.

## Open questions

OQ-19 (status-based vs place-based quarantine per site), OQ-20 (real warehouse topology depth — are zones needed?).
