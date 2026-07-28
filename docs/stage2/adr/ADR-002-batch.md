# ADR-002 — Canonical Batch (lot) — designed beyond both sources

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Batch" (High mismatch), Part 7 Implications 2 & 9; traceability is the chemicals-critical capability and **both sources are only partial**.

## Context

- ERPNext `Batch` is a master keyed per item with expiry derived from item shelf life (`erpnext/stock/doctype/batch/batch.py:194-213` `set_expiry_date`, H) and a `disabled` flag (`batch.json`, H); genealogy is only reconstructible by joining SABB/SLE ledger rows (dossier row 5, M).
- MES `batch` (advancedGenealogy) has a lifecycle TRACKED↔BLOCKED (`BatchState.java:31-44`, H), supplier link, attachments and a dedicated genealogy graph (`trackingRecord.xml`, `usedBatchSimple.xml`, H) — but **no expiry of its own** (expiry sits on `resource.xml:51`, H) and no quality-spec linkage.
- Neither source: (a) links a batch to the recipe version and quality results that released it, (b) supports a multi-stage disposition (quarantine → released → restricted → rejected → recalled), (c) records genealogy and ledger traceability in one place. These are required for chemicals recall/CoA scenarios.

## Decision

Define Batch as the **traceability anchor**: identity + disposition + genealogy + quality linkage. Physical facts (where, how much, unit-level expiry) live on StockUnits (ADR-001); documents reference batches only through StockUnits.

### Batch — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / batch_number | surrogate / unique | Number pattern per product (MES `product.xml:91` `batchNumberPattern`, H; ERPNext `item.json:478` `batch_number_series`, H) |
| product | ref Product | Required (both sources agree) |
| supplier | ref Party | For purchased lots (both sources have it) |
| supplier_batch_no | string | **New** — external lot number, absent in both sources; required for supplier recall |
| manufacturing_date | date | ERPNext `batch.json:86` (H); MES: on resource (`productionDate`) |
| declared_expiry_date | date | Batch-level expiry: derived from shelf life (ERPNext rule) or declared at receipt; unit-level dates on StockUnit may be earlier (OQ-01) |
| disposition | enum: quarantined / released / restricted / rejected / recalled / expired | **New multi-stage state**, superset of MES TRACKED/BLOCKED and ERPNext disabled |
| origin | enum: purchased / manufactured / repacked / split | **New** — provenance type |
| produced_by_order | ref ProductionOrder | For manufactured lots; links to the **control recipe** (ADR-003) — new capability |
| released_by | ref QualityRecord (ADR-006) | Disposition changes to `released` must cite a quality record — new gating |
| parent_batch | ref Batch | Split/repack lineage (ERPNext `batch.json:78` `parent_batch`, H) |
| genealogy | GenealogyLink rows (consumed_batch, produced_batch, order, qty) | From MES tracking records; also derivable from StockMovements for ERPNext-origin history |
| attachments | files | SDS/CoA/supplier certs (MES `batchAttachment`, `batch.xml:57`, H) |
| external_refs | map | `{erpnext_batch: …, mes_batch: …, mes__batch_string: …}` |

### Disposition lifecycle

```mermaid
stateDiagram-v2
    [*] --> Quarantined : created (receipt / production)
    Quarantined --> Released : QualityRecord accepted
    Quarantined --> Rejected : QualityRecord rejected
    Released --> Restricted : deviation / partial hold
    Restricted --> Released : cleared
    Released --> Recalled : recall event
    Restricted --> Recalled : recall event
    Released --> Expired : declared_expiry passed
    Rejected --> [*]
    Recalled --> [*]
```

Default-quarantine on creation is a deliberate strengthening over both sources (MES batches start TRACKED = usable; ERPNext batches are usable unless disabled) — OQ-04.

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| batch_number | `batch.json:48` `batch_id` (H) | `batch.xml:32` `number` (H) | MES numbers unique **per repo model only by validator**; ERPNext batch is globally named — collision handling at migration (OQ-06) |
| product | `batch.json:59` `item` (H) | `batch.xml:35-36` `product` (H) | |
| supplier | `batch.json:107` `supplier` (H) | `batch.xml:37` `supplier` (company) (H) | Party unification per ADR-008 |
| manufacturing_date | `batch.json:86` (H) | — (resource `productionDate`, `resource.xml:50`) | MES value lifted from earliest resource |
| declared_expiry_date | `batch.json:95` `expiry_date`; derivation `batch.py:194-213` (H) | — (per-resource only, `resource.xml:51`, H) | **Same word, different owner** (dossier). Rule: batch date = min(unit dates) unless business declares otherwise (OQ-01) |
| disposition | `disabled` (`batch.json:41`, H) + QI outcomes | `batch.xml:38` state `01tracked/02blocked` (H) | Both map into the richer enum: blocked→restricted, disabled→rejected/expired (mapping table per lot at migration) |
| genealogy | reconstruct from SABB/SLE joins (M) | `trackingRecords` (`batch.xml:43-44`, H) | MES graph adopted; ERPNext history backfilled from ledger |
| produced_by_order | via Work Order → Stock Entry chain (M) | via trackingRecord → order (H) | New explicit link |
| released_by | — (QI exists but doesn't gate batch state) | — (blocking is manual) | **New** — closes the release-control gap |
| attachments | generic file attachments (framework, M) | `batchAttachment` (`batch.xml:57`, H) | |
| external no. | — | `batch.xml:55` `externalNumber` (H) | Goes to external_refs |

## Consequences

- Recall traceability works in one query direction each way (genealogy links + StockMovements), meeting the chemicals-critical requirement.
- Quality release becomes enforceable (disposition change requires QualityRecord) — new behaviour, must be confirmed against current operating practice (OQ-04).
- Migration must synthesise: supplier_batch_no (unknown historically), dispositions from two different flag systems, and genealogy backfill for ERPNext-origin lots.

## Open questions

OQ-01, OQ-04, OQ-06; also dossier Appendix B #1 (which system is authoritative for batch numbering today).
