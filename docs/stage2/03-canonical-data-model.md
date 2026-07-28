# Stage 2 — Canonical Data Model (overview)

Ten consolidation-critical concepts from dossier §5.2 (stock quantum, batch/lot, recipe/BOM-technology, production order, warehouse document, quality record, cost, party — plus UOM and location). Each canonical entity is specified in an ADR under `adr/`, with field-level mappings from both source systems and the semantic mismatches the dossier flagged.

Source citations are valid at: Chem_erpnext `develop` @ `73224d3650f5b6df7c9380dfd294ad85b8469000`; Chem_mes `master` @ `4f1ece36ee9584355c637669f3f6a2dd73f752a5`.

## ADR index

| ADR | Canonical entity | Source concepts unified | Dossier mismatch risk |
|---|---|---|---|
| [ADR-001](adr/ADR-001-stock-unit.md) | **StockUnit** (+ StockMovement ledger) | ERPNext Bin/SLE/SABB · MES `resource` | High |
| [ADR-002](adr/ADR-002-batch.md) | **Batch** (designed beyond both sources) | ERPNext `Batch` · MES genealogy `batch` | High |
| [ADR-003](adr/ADR-003-recipe.md) | **Recipe** (ISA-88 master/control) | ERPNext `BOM`+`Routing` · MES `technology`+TOC | High |
| [ADR-004](adr/ADR-004-production-order.md) | **ProductionOrder** | ERPNext `Work Order` · MES `order` | Medium |
| [ADR-005](adr/ADR-005-warehouse-document.md) | **WarehouseDocument** | ERPNext Stock Entry/PR/DN · MES `document` | High |
| [ADR-006](adr/ADR-006-quality-record.md) | **QualityRecord** (+ CoA) | ERPNext `Quality Inspection` · MES `qualityCard`/blocking | Medium |
| [ADR-007](adr/ADR-007-cost.md) | **Cost** | ERPNext valuation/GL · MES cost norms/calculation | High |
| [ADR-008](adr/ADR-008-party.md) | **Party** | ERPNext `Supplier`/`Customer`/`Company` · MES `company` | Medium |
| [ADR-009](adr/ADR-009-uom.md) | **UnitOfMeasure** (+ conversions) | ERPNext `UOM`/conversion detail · MES `units` dictionary | Medium (new) |
| [ADR-010](adr/ADR-010-location.md) | **Location** hierarchy | ERPNext `Warehouse` tree · MES location/storageLocation/pallet | High (new) |

## Canonical entity relationships

```mermaid
erDiagram
    PARTY ||--o{ BATCH : "supplier of"
    PRODUCT ||--o{ BATCH : "lot of"
    PRODUCT ||--o{ RECIPE : "made by"
    RECIPE ||--o{ RECIPE_INPUT : "formula"
    RECIPE ||--o{ RECIPE_OPERATION : "procedure"
    RECIPE ||--o{ PRODUCTION_ORDER : "control recipe of"
    PRODUCTION_ORDER ||--o{ WAREHOUSE_DOCUMENT : "consumes / produces via"
    WAREHOUSE_DOCUMENT ||--o{ DOCUMENT_LINE : "lines"
    DOCUMENT_LINE }o--|| STOCK_UNIT : "moves"
    DOCUMENT_LINE ||--o{ STOCK_MOVEMENT : "posts"
    STOCK_UNIT }o--|| BATCH : "belongs to"
    STOCK_UNIT }o--|| LOCATION : "held at"
    STOCK_UNIT ||--o{ RESERVATION : "locked by"
    BATCH ||--o{ GENEALOGY_LINK : "consumed-into / produced-from"
    BATCH ||--o{ QUALITY_RECORD : "judged by"
    QUALITY_RECORD ||--o{ COA : "published as"
    PRODUCTION_ORDER ||--o{ COST_RECORD : "actuals"
    RECIPE ||--o{ COST_RECORD : "standards"
    PRODUCT ||--o{ UOM_CONVERSION : "unit rules"
    LOCATION ||--o{ LOCATION : "contains"
```

## Design principles (apply to all ADRs)

1. **Instance + ledger, not instance vs ledger.** The stock model keeps MES-style physical instances (pallet/storage-location identity) *and* an ERPNext-style append-only movement ledger, resolving dossier Implication 1.
2. **Batch owns identity and quality state; StockUnit owns physical state (incl. expiry).** Resolves the expiry-ownership conflict (dossier Implication 2) without losing MES per-resource expiry granularity.
3. **Immutable-plus-correction is the reversal model** for warehouse documents (MES semantics), with reversal *documents* generated to keep the ledger reconstructible (ERPNext property). See ADR-005.
4. **Approval state machines survive** wherever a source has one (recipes, documents, quality) — compliance-relevant (dossier Implication 3).
5. Every entity carries: `id` (surrogate), `code` (human/business key), `external_refs` (map of source-system keys for migration & coexistence), `audit` (created/changed/state-change history).

## Open items

All semantic decisions that require operational/business confirmation are logged in [`04-open-questions-log.md`](04-open-questions-log.md) and referenced from the ADRs as OQ-nn.
