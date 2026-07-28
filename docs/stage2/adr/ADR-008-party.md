# ADR-008 — Canonical Party

**Status:** Proposed (v1) · **Decision drivers:** dossier §5.2 row "Party (supplier)" (Medium mismatch).

## Context

- ERPNext separates `Supplier`, `Customer`, `Company` (own legal entities) as distinct doctypes with commercial terms, scorecards, portal roles (dossier rows 26–27, H).
- MES has a single `company` model used for the own company **and** all counterparties, with role flags `isSupplier` / `isReceiver` (`basic/model/company.xml:74-75`, H), tax/address data (lines 38-56, H), and an ABC classification (line 85, H). Batches, deliveries, documents and orders all point at `company`.

## Decision

Canonical **Party** = single registry with **role assignments** (supplier / customer / own-entity / carrier / manufacturer), unifying the MES single-table shape with ERPNext's role-specific commercial payloads attached per role.

### Party — canonical fields

| Field | Type | Semantics |
|---|---|---|
| id / code / name | | MES `number` unique (`company.xml:32`, H); ERPNext names |
| roles | set: supplier / customer / own_entity / other | Replaces both source shapes |
| tax_ids | list (country, id) | MES `tax`+`taxCountryCode` (`company.xml:38-39`, H); ERPNext tax fields |
| addresses / contacts | child rows | ERPNext Address/Contact linked docs; MES inline street/house/city fields map into one address row |
| supplier_payload (per role) | terms, currency, scorecard, price lists | ERPNext Supplier doctype fields |
| customer_payload (per role) | terms, credit, price lists | ERPNext Customer doctype fields |
| classification | ABC etc. | MES `company.xml:85` `abcAnalysis` (H) |
| external_refs | map | `{erpnext_supplier: …, erpnext_customer: …, mes_company: …}` |

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| code | supplier/customer name/naming series | `company.xml:32` `number` (H) | Duplicate detection at migration: same real-world party may exist ≤3 times (ERPNext supplier + customer + MES company) — OQ-17 |
| roles | implicit in doctype | `isSupplier`/`isReceiver` flags (H) | |
| own company | `Company` doctype (accounting dimensions) | same `company` table (parameter-designated) | Own-entity role carries GL/company payload — ERP-boundary |
| batch.supplier | `batch.json:107` → Supplier (H) | `batch.xml:37` → company (H) | Both re-point to Party |
| scorecards / portal | supplier scorecard, portal roles (H) | Absent | ERPNext payload adopted; portal is retire-candidate scope |
| contactPerson | Contact doctype | `company.xml:58` inline (H) | Normalised to contacts |

## Consequences

- One party registry ends the triple-master problem; every source FK (batch supplier, delivery supplier, document company, order company) re-points cleanly.
- Role payloads keep the € boundary clean: commercial payloads can live with group ERP while the registry itself is shared master data.

## Open questions

OQ-17 (party deduplication rules & authoritative source per attribute).
