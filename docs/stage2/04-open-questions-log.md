# Stage 2 — Open-Questions Log

Everything below requires **operational or business confirmation** that cannot be obtained from source code (there is no usage/telemetry overlay in the evidence base). Each item lists the artefact that depends on it. Dossier Appendix B items are cross-referenced where they persist.

## A. Retire-candidate confirmations (from `01-target-capability-model.md` §3.9 / disposition map)

| ID | Question | Depends on it |
|---|---|---|
| RC-01 | Are ERPNext CRM / Telephony / Communication / Portal / EDI / Integrations / Projects / Support modules in operational use? | Retire-candidate rows; migration scope |
| RC-02 | Is the ERPNext Maintenance module (sold-item visits/schedules) used, or is all maintenance in MES CMMS? | ERPNext-maintenance retirement |
| RC-03 | Is the MES supply-negotiation chain (RFQ/Offer/Negotiation) used, or does procurement run in ERPNext buying? | MES negotiations retirement; procurement golden source |
| RC-04 | Are MES wage groups / staff wages feeding a payroll system? | Wages retirement; HR boundary |
| RC-05 | Are MES email notifications, column-extension, time-gaps-preview plugins enabled in production? (cf. MES §7 OQ4 — enabled plugin subset) | Retire list |
| RC-06 | Is ERPNext `downtime_entry` used anywhere, or do stoppages live in MES? | Downtime retirement |
| RC-07 | Is the MES external-WMS sync (`document.xml:52-53` wms/stateInWMS; `wms_db_*.sql` variants) active? (dossier MES §7 OQ2) | ADR-005; integration scope |

## B. Canonical-model decisions pending business confirmation (from ADRs)

| ID | Question | ADR |
|---|---|---|
| OQ-01 | Expiry policy: may units within one batch legitimately carry different expiry dates (MES reality), or must batches be split on differing expiry (ERPNext assumption)? (dossier Implication 2) | ADR-001, ADR-002 |
| OQ-02 | Allocation rules for exploding ERPNext aggregate stock (Bin/SLE/SABB) into StockUnits at migration — accept unknown pallet/storage detail as null, or require a physical stocktake at cut-over? | ADR-001, ADR-005 |
| OQ-03 | Actual data volumes (resources, SLEs, orders/year) — sizing the instance+ledger model. (dossier Appendix B #6) | ADR-001 |
| OQ-04 | Default-quarantine on batch creation and QC-driven release: acceptable operationally, or do certain product groups ship on supplier CoA without inspection? | ADR-002, ADR-006 |
| OQ-05 | **Cost basis & GL ownership** — actual valuation vs standard/norm basis for inventory in the GL, and whether GL lives in the target app or group ERP (the one-app-vs-two pivot). (dossier Implication 5) | ADR-007; disposition map "undecided" homes |
| OQ-06 | Batch-number collision and numbering authority between the two systems today. (dossier Appendix B #1) | ADR-002 |
| OQ-07 | Are MES technology trees actually nested (multi-level TOC) in production data, or flat in practice? | ADR-003 |
| OQ-08 | Source of potency/assay values for formula adjustment — supplier CoA entry, internal lab, external LIMS? | ADR-003, ADR-006 |
| OQ-09 | Who approves recipes today (technology vs quality dept), and is a two-step review (CHECKED) required in the target lifecycle? | ADR-003 |
| OQ-10 | Is hand-entered `doneQuantity` at order completion an operational necessity (offline shop floor?) or can produced qty always derive from trackings? | ADR-004 |
| OQ-11 | Are MES order states INTERRUPTED / ABANDONED used in practice? | ADR-004 |
| OQ-12 | (= RC-07) External WMS sync usage | ADR-005 |
| OQ-13 | Is acceptance-time quality gating on warehouse documents acceptable operationally (it is stricter than current MES behaviour)? | ADR-005, ADR-006 |
| OQ-14 | Which customer-specific / regulatory CoA formats are required? | ADR-006 |
| OQ-15 | Is there an external LIMS or lab instrumentation to integrate for readings? | ADR-006 |
| OQ-16 | Are MES cost calculations used for pricing/quoting today (offer link exists: `costCalculation.xml:52`)? | ADR-007 |
| OQ-17 | Party deduplication rules; authoritative source per attribute when the same real-world party exists in ERPNext (as Supplier and/or Customer) and MES (company). | ADR-008 |
| OQ-18 | Unit-code reconciliation: full list of live units in both systems and their UNECE mappings. | ADR-009 |
| OQ-19 | Quarantine practice per site: status-based (block stock in place) or place-based (move to quarantine warehouse)? | ADR-010 |
| OQ-20 | Real warehouse topology depth — are zones/aisles needed between warehouse and storage location? | ADR-010 |

## C. Carried forward from Stage 1 (still open, still relevant)

| ID | Question | Source |
|---|---|---|
| S1-01 | Which system is authoritative for product master & batch numbering in production use? | Dossier Appendix B #1 |
| S1-02 | Are MES `arch_` tables in active use; what retention obligations apply? | Appendix B #2 |
| S1-03 | Are ERPNext stock reservations and the QI submit gate switched on in the live configuration? | Appendix B #3 |
| S1-04 | What integrations already link the two systems? | Appendix B #4 |
| S1-05 | Regulatory drivers (GMP/REACH) mandating genealogy/EBR beyond evidenced capability? — directly sizes white-space items #39–41 | Appendix B #5 |
| S1-06 | Enabled plugin subset in the MES production deployment (incl. customer-specific `ziepiwowarski` key). | MES §7 OQ4 |

## D. One-app-vs-two decision inputs

The decision needs: OQ-05 (GL/cost), RC-03 (procurement home), S1-04 (existing integration), plus business appetite for operating a group ERP. Every €-marked capability in `01-target-capability-model.md` §3.8 and every "undecided" home in the disposition map resolves with this decision.
