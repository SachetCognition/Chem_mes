# Stage 2 — Capability Disposition Map (single page)

For each target sub-capability: **golden-source confirmation** against the Stage 1 dossier (Part 6), **disposition** (adopt / adapt / retire-candidate / build-buy), and **target home** (target app / group ERP / undecided). "Confirm/Overturn" states whether Stage 2 review of the evidence upholds the dossier's golden-source call.

Dispositions: **Adopt** = take the named source's model & behaviour as-is (re-platformed); **Adapt** = take the named source as the base but change semantics per the ADRs; **Retire-candidate** = do not carry forward, pending operational/business confirmation (open-questions log); **Build-buy** = absent in both sources.

| Sub-capability | Golden source (dossier) | Stage 2 call | Disposition | Target home |
|---|---|---|---|---|
| Product/material master | ERPNext | **Confirmed** (row 1: variants/attributes/UOM richer) | Adopt ERPNext | Target app (shared master) |
| UOM & conversions | ERPNext | **Confirmed, with adaptation** — MES per-product dual-unit (`product.xml:68-69`) must be preserved (ADR-009) | Adapt ERPNext | Target app (shared master) |
| Party (customer/supplier) | ERPNext | **Confirmed** (ADR-008); MES `company` maps in | Adopt ERPNext | Undecided (ERP if two-app) |
| Batch/lot master | ERPNext (row 3 rating) | **Overturned → beyond both**: ERPNext owns expiry, MES owns blockability/genealogy; neither is sufficient (ADR-002) | Build-buy (canonical Batch), adapt both | Target app |
| Serial tracking (stock) | ERPNext | **Confirmed** (MES Absent, row 4) | Adopt ERPNext | Target app |
| Genealogy (forward/backward) | Chem_mes | **Confirmed** (row 5; dedicated tracking records) | Adopt MES | Target app |
| Batch quality blocking / quarantine | — (split evidence) | **New call: unify on canonical Batch state** enforced at both layers (Part 7 §10) | Adapt both | Target app |
| Recipe/BOM definition | Split — flag | **Confirmed split → resolved by canonical Recipe** (ADR-003): MES tree shape + ERPNext costed bill both map in | Adapt both | Target app |
| Recipe approval lifecycle | Chem_mes | **Confirmed** (TechnologyState; ERPNext BOM has none) | Adopt MES | Target app |
| ISA-88 recipe mgmt (master/control, scaling) | White space | **Confirmed absent in both** | **Build-buy** | Target app |
| Production order lifecycle | — (overlap) | **New call: canonical ProductionOrder** merging WO stock-gating + MES technology-gating (ADR-004) | Adapt both | Target app |
| Operation-level execution | Chem_mes (shop-floor) | **Confirmed** (rows 10–12) | Adopt MES | Target app |
| Shift recording / production counting / stoppages | Chem_mes | **Confirmed** | Adopt MES | Target app |
| MPS / MRP / demand planning | ERPNext | **Confirmed** (row 13) | Adopt ERPNext | Undecided (€) |
| Finite scheduling / Gantt / changeovers | Chem_mes | **Confirmed** (row 14) | Adopt MES | Target app |
| Warehouse structure (storage locations, pallets) | Chem_mes | **Confirmed** (row 19) | Adopt MES | Target app |
| Stock instance granularity | Chem_mes | **Confirmed, with adaptation**: instance model + append-only ledger from ERPNext (ADR-001) | Adapt both | Target app |
| Warehouse documents | — (overlap) | **New call: canonical WarehouseDocument** (ADR-005); reversal semantics decided there | Adapt both | Target app |
| Reservations & picking (FEFO…) | Chem_mes | **Confirmed** (rows 22–23) | Adopt MES | Target app |
| Stocktaking / repacking | Chem_mes | **Confirmed** | Adopt MES | Target app |
| Inbound deliveries (logistics) | Chem_mes | **Confirmed** (row 25) | Adopt MES | Target app |
| Procurement commercials (RFQ/PO/scorecards) | ERPNext | **Confirmed** (row 26); MES negotiations → retire-candidate | Adopt ERPNext / Retire-candidate (MES chain) | Undecided (€) |
| Sales & order-to-cash | ERPNext | **Confirmed** (row 27) | Adopt ERPNext | Undecided (€) |
| Financial accounting (GL/AR/AP) | ERPNext | **Confirmed** (MES Absent) | Adopt ERPNext | **Group ERP** (€) |
| Fixed assets | ERPNext | **Confirmed** | Adopt ERPNext | **Group ERP** (€) |
| Costing / valuation | Split — flag | **Confirmed split**: cost-basis decision required (ADR-007) | Adapt both | Undecided (€) |
| Parametric quality inspection | ERPNext | **Confirmed** (row 17) | Adopt ERPNext | Target app |
| QMS (NC/CAPA/procedures) | ERPNext | **Confirmed** (MES Absent) | Adopt ERPNext | Undecided |
| Quality record (canonical) | — | **New call** (ADR-006): unify inspection + qualityCard + resource blocking | Adapt both | Target app |
| CoA generation | White space | **Confirmed absent in both** | **Build-buy** | Target app |
| Hazmat / SDS / regulatory data | White space | **Confirmed absent in both** | **Build-buy** | Target app |
| Maintenance / CMMS | Chem_mes | **Confirmed** (row 31); ERPNext maintenance module → retire-candidate | Adopt MES / Retire-candidate (ERPNext module) | Target app |
| Labour/staff master | Chem_mes (row 32) | **Confirmed** for shop-floor staff/skills; wages → retire-candidate (payroll external) | Adapt MES / Retire-candidate (wages) | Target app / HR boundary |
| Archiving / data lifecycle | Chem_mes | **Confirmed** (row 38) as pattern source; implementation is target-platform concern | Adapt MES pattern | Target app |
| Reporting & analytics | ERPNext (row 33) | **Confirmed** as framework; reports re-pointed at canonical model | Adapt | Both homes |
| Access control / roles | — (Part 7 §8) | **Confirmed**: design new catalogue from job functions; keep MES per-transition granularity where compliance demands | Build (catalogue), adapt both | Both homes |
| Audit trail | — | **New call**: canonical events must support both version-tracking and state-change audit | Adapt both | Both homes |
| Integration / API | ERPNext (row 35) | **Confirmed** as the richer pattern | Adopt ERPNext pattern | Both homes |
| CRM / Telephony / Portal / EDI / Projects / Support (ERPNext) | — | Out of scope of manufacturing estate | **Retire-candidate** | — |
| MES email notifications / column-extension / time-gaps-preview | — | Platform/UI conveniences | **Retire-candidate** | — |
| ERPNext downtime_entry | — | Superseded by MES stoppages | **Retire-candidate** | — |
| MES WMS external-sync (`stateInWMS`) | — | Usage unknown (MES §7 OQ2) | **Retire-candidate** | — |

**Counts**: Adopt 16 · Adapt 12 · Build-buy 4 (incl. role catalogue) · Retire-candidate 8. All retire-candidates and every "undecided" home are tracked in `04-open-questions-log.md`.
