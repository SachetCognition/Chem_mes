# Stage 2 — Target Capability Model

Derived from the Stage 1 dossier (`docs/erp-mes-fit-gap-dossier.md`, Part 4 — 38-row neutral taxonomy) for the two source systems:

- **Chem_erpnext** — ERPNext, `develop` @ `73224d3650f5b6df7c9380dfd294ad85b8469000`
- **Chem_mes** — qcadoo MES/WMS, `master` @ `4f1ece36ee9584355c637669f3f6a2dd73f752a5`

Evidence rules follow the dossier (path + line + confidence H/M/L; no claims from product reputation). New code-level claims in this document were re-verified against the working clones at the stated commits.

## 1. Adjustments made to the Part 4 taxonomy

1. **White-space capabilities added as first-class targets** (rows 39–41): ISA-88 recipe management, certificate of analysis (CoA) generation, and hazmat/regulatory data handling. The dossier rated all three **Absent in both systems** (Part 6 "White space"; ERPNext §3.5; MES §3.1 "Not evidenced"). They are chemicals-critical and are therefore modelled as target capabilities from the start, not as afterthoughts.
2. **Retire-only candidates marked (®)**. There is **no operational/usage overlay** in the evidence base; capabilities that appear marginal from code evidence (Basic rating, existence-only evidence, or clearly out of a chemical manufacturer's manufacturing scope) are marked **retire-candidate — pending operational/business confirmation** and logged in `04-open-questions-log.md`.
3. **ERP-boundary capabilities marked (€)**: costing, procurement-adjacent inventory, and financial postings (plus sales commercials and fixed assets) may belong to the **group ERP** rather than the target application. These feed the one-app-vs-two decision, which remains **undecided** at this stage.

## 2. ISA-95 alignment

The dossier taxonomy is neutral; for the target model each capability is tagged with its ISA-95 level to make the target application boundary explicit:

- **L4** — business planning & logistics (ERP layer: finance, commercials, MRP-level planning)
- **L3** — manufacturing operations management (MES/WMS layer: execution, detailed scheduling, quality execution, warehouse operations, traceability, maintenance)
- **X** — cross-cutting (master data, UOM, roles, audit, integration)

```mermaid
flowchart TB
  subgraph L4["ISA-95 Level 4 — Business planning (candidate group-ERP home)"]
    FIN["Financial accounting / GL / AR / AP"]
    COM["Sales & procurement commercials"]
    MRP["Master scheduling / MRP"]
    CST["Costing & valuation"]
    AST["Fixed assets"]
  end
  subgraph L3["ISA-95 Level 3 — Manufacturing operations (target application core)"]
    REC["ISA-88 recipe management (new)"]
    EXE["Production execution & counting"]
    SCH["Finite scheduling / Gantt"]
    WMS["Warehouse resources, FEFO, reservations"]
    TRC["Batch genealogy & traceability"]
    QUA["Quality execution + CoA (new)"]
    HAZ["Hazmat / regulatory data (new)"]
    CMMS["Maintenance / CMMS"]
  end
  subgraph X["Cross-cutting"]
    MD["Product & party master data"]
    UOM["UOM & conversions"]
    SEC["Roles / audit / archiving"]
    API["Integration & API"]
  end
  L4 <-->|"orders, costs, postings"| L3
  X --> L4
  X --> L3
```

## 3. Target capability model

Legend — **Disposition markers**: ® = retire-candidate (pending operational/business confirmation); € = ERP-boundary (may belong to group ERP); ★ = white-space addition (build/buy). Source ratings (Rich/Adequate/Basic/Absent) are carried from dossier Part 4 rows 1–38 unless a new citation is given.

### 3.1 Cross-cutting master data (X)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 1 | Product/material master | Rich | Adequate | Single golden product master; MES attributes map to Item attributes (dossier Part 6) | |
| 2 | UOM & conversions | Rich | Adequate | One conversion registry; per-product dual-unit support must survive (`basic/model/product.xml:68-69` additionalUnit/conversion, H) | |
| 3 | Party (customer/supplier/company) | Rich | Adequate | Single party master; MES `company` doubles as own-company & counterparty (`basic/model/company.xml:74-75` isSupplier/isReceiver, H) | |
| 4 | Access control / roles | Rich | Adequate | New role catalogue designed from job functions (dossier Part 7 §8) | |
| 5 | Audit trail / document history | Rich | Adequate | Both audit models (versioning + state-change entities) must be representable | |
| 6 | Archiving / data lifecycle | Basic | Rich | Target must define retention; MES `arch_` subsystem is the richer source pattern | |
| 7 | Extensibility & customisation | Rich | Adequate | Target-platform concern; not a migration object | |
| 8 | External integration / API | Rich | Basic | Target must expose APIs at least at ERPNext level | |
| 9 | Reporting & analytics | Rich | Adequate | Re-point reports at canonical model | |

### 3.2 Product & process definition (L3 definition layer)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 10 | Recipe/BOM definition (materials + routing) | Rich (BOM) | Rich (Technology tree) | Superseded as a source of truth by #39 ISA-88 recipe management; both source shapes map into it (see ADR-003) | |
| 11 | Recipe approval lifecycle | Absent (BOM has no approval states) | Rich (`TechnologyState.java:33-69` DRAFT/CHECKED/ACCEPTED/OUTDATED, H) | Mandatory in target — compliance-relevant (dossier Part 7 §3) | |
| 12 | Co-/by-products & waste | Adequate | Adequate | First-class outputs in the canonical recipe | |
| 13 | Time & piecework norms (TPZ/TJ), changeovers | Basic | Medium (existence) | Adapt from MES; needed by finite scheduling | |
| 39★ | **ISA-88 recipe management** (master/control recipes, formula scaling, potency adjustment) | **Absent** (§3.5: "recipe-scaling beyond BOM quantity math" not found) | **Absent** (Part 6 white space) | Build/buy. Master recipe = approved, versioned, scalable formula + procedure; control recipe = order-scoped instance. MES `quantityFormula` on operation inputs (`technologies/model/operationProductInComponent.xml:48`, H) is the only formula hook found in either system — an anchor, not a solution | ★ |

### 3.3 Planning (L4/L3 boundary)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 14 | Demand capture (sales orders / master orders) | Rich | Basic (master orders only) | Demand lives with commercials; execution consumes it | € |
| 15 | Master scheduling / MRP | Rich | Adequate | ERP-boundary: MRP-level planning may sit in group ERP; detailed scheduling stays in target app | € |
| 16 | Min/max & replenishment | Rich | Adequate | Procurement-adjacent inventory — ERP boundary | € |
| 17 | Finite scheduling / Gantt / changeover | Basic | Rich | Target app (L3 detailed scheduling); adopt MES depth | |

### 3.4 Production execution (L3)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 18 | Production order lifecycle | Rich | Rich | Canonical ProductionOrder (ADR-004) merges both lifecycles; must gate on approved control recipe | |
| 19 | Operation-level execution (job/task) | Rich | Rich | Keep operation-level state and time capture | |
| 20 | Shift-based production recording | Basic | Rich | Adopt MES shift model | |
| 21 | Production counting & reconciliation | Basic | Rich | Adopt MES production balance | |
| 22 | Downtime/stoppage capture | Basic | Rich | Adopt MES stoppages | |
| 23 | Deviation-cause reporting | Absent | Medium (existence) | Adapt from MES; feeds quality | ® |
| 24 | Subcontracting | Rich | Adequate | Commercial side € (ERP boundary); material flows stay L3 | € |

### 3.5 Warehouse / WMS (L3)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 25 | Warehouse structure (locations, storage locations, pallets) | Adequate | Rich | Adopt MES granularity (storage locations, pallets, load units) — ADR-010 | |
| 26 | Stock instance granularity | Adequate (aggregate Bin + ledger) | Rich (per-instance `resource`) | Canonical StockUnit is instance-based **with** an append-only movement ledger (ADR-001) | |
| 27 | Warehouse documents (receipt/release/transfer) | Rich | Rich | Canonical WarehouseDocument (ADR-005) must reconcile cancel-and-reverse vs immutable-plus-correction | |
| 28 | Stock reservations | Adequate | Rich | Adopt MES reservation semantics incl. draft-makes-reservation | |
| 29 | Picking strategies (FEFO/FIFO/LIFO/LEFO) | Adequate | Rich | Adopt MES per-warehouse algorithms | |
| 30 | Stocktaking & repacking | Basic | Rich (`StocktakingState.java`, `RepackingState.java`) | Adopt MES | |
| 31 | Inbound deliveries (logistics) | Adequate | Rich | Adopt MES delivery lifecycle; commercial PO side is € | |

### 3.6 Traceability & quality (L3)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 32 | Batch/lot master & expiry | Rich | Adequate | Canonical Batch designed **beyond both sources** (ADR-002) — traceability is the chemicals-critical capability and both sources are only partial | |
| 33 | Serial-number tracking (stock) | Rich | Absent | Keep as optional dimension of StockUnit | |
| 34 | Forward/backward genealogy | Basic | Rich | Adopt MES genealogy graph; unify with ERPNext ledger reconstruction | |
| 35 | Batch quality blocking / quarantine | Adequate | Adequate | Single quarantine state on canonical Batch, enforced at both transaction- and stock-level (dossier Part 7 §10) | |
| 36 | Parametric quality inspection | Rich | Basic (qualityCard only) | Adopt ERPNext readings/acceptance engine into target quality execution | |
| 37 | QMS (NC/CAPA/procedures) | Rich | Absent | Adopt ERPNext QMS; home undecided (quality *management* could sit at L4) | |
| 40★ | **Certificate of analysis (CoA) generation** | **Absent** (no CoA artefact; QI print formats are generic) | **Absent** (no CoA entity in 55 plugins) | Build/buy. CoA = published document derived from canonical QualityRecords for a Batch against customer/regulatory specs (ADR-006) | ★ |
| 41★ | **Hazmat / regulatory data handling** (GHS/SDS/ADR transport, REACH) | **Absent** (§3.5, H) | **Absent** (MES §3.1, H) | Build/buy. Hazard classification on product master; SDS document control; transport data on shipping docs; label data feeds | ★ |

### 3.7 Maintenance (L3)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 42 | Maintenance / CMMS | Basic | Rich | Adopt MES two-tier event model | |
| 43 | Tools & machine parts | Absent | Rich | Adopt MES | |

### 3.8 ERP-boundary capabilities (L4 — feed the one-app-vs-two decision)

| # | Target capability | ERPNext | MES | Target intent | Markers |
|---|---|---|---|---|---|
| 44 | Financial accounting (GL/AR/AP) | Rich | Absent | **Group-ERP candidate.** Target app posts events; GL ownership undecided | € |
| 45 | Sales & order-to-cash commercials | Rich | Basic | Group-ERP candidate | € |
| 46 | Procurement commercials (RFQ/PO/supplier) | Rich | Adequate (negotiations) | Group-ERP candidate; MES supply-negotiation chain is a retire-candidate (overlaps ERPNext buying) | €® |
| 47 | Product & order costing / valuation | Rich (actuals) | Rich (norms) | **Cost-basis decision required first** (ADR-007); posting side is ERP-boundary | € |
| 48 | Fixed assets | Rich | Absent | Group-ERP candidate | € |
| 49 | Labour/staff & wage data | Basic | Adequate | Staff master stays X; wages/payroll is ERP/HR boundary | €® |

### 3.9 Retire-candidates (pending operational/business confirmation)

All entries below are **candidates only** — code evidence cannot show usage; each has an entry in `04-open-questions-log.md`.

| Capability / module | Present in | Why retire-candidate (code evidence) |
|---|---|---|
| CRM, Telephony, Communication, Portal, EDI, ERPNext Integrations modules | ERPNext (`erpnext/modules.txt`, H) | Outside chemical-manufacturing consolidation scope; no MES counterpart; usage unknown |
| ERPNext Maintenance module (visits/schedules for sold items) | ERPNext (Basic, row 31) | MES CMMS is golden source; ERPNext maintenance likely redundant |
| ERPNext Projects / Support modules | ERPNext | No manufacturing dependency evidenced |
| MES supply negotiations (RFQ/Offer/Negotiation) | MES (`mes-plugins-supply-negotiations`) | Full overlap with ERPNext buying, which is the dossier's golden source for procurement commercials |
| MES wage groups / staff wages | MES (`mes-plugins-wage-groups`) | Master data only; payroll executes elsewhere (dossier row 32) |
| MES email notifications | MES (`mes-plugins-email-notifications`, existence-only, M) | Platform-level concern in target |
| MES column-extension / time-gaps-preview | MES (descriptor-level evidence only) | UI conveniences, not capabilities |
| MES deviation-causes-reporting, stoppage satellite features | MES (existence-only, M) | Keep stoppage core; peripheral reporting plugins pending confirmation |
| ERPNext downtime_entry | ERPNext (Basic, row 15) | Superseded by MES stoppages |
| MES WMS external-sync fields (`document.xml:52-53` wms/stateInWMS, H) | MES | External-WMS sync usage unknown (dossier MES §7 OQ2) |

## 4. Consequences for the one-app-vs-two decision

The €-marked rows (14–16, 24, 44–49) form a coherent L4 cluster which today lives entirely in ERPNext. Two viable shapes, both compatible with this model:

1. **Two-app**: target L3 application (rows in §3.2–3.7) + group ERP retaining the € cluster. Interface = canonical events (order release, consumption, receipt, quality result, cost actuals).
2. **One-app**: a single platform hosting both; the € marking then defines an internal module boundary rather than a system boundary.

Decision is **deliberately left open**; the disposition map (`02-capability-disposition-map.md`) records per-capability target homes with "undecided" where the split matters.
