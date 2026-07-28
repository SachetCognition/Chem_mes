# Production Systems Landscape — Reverse Engineering & Fit-Gap Dossier

**Scope:** Qcadoo MES (`SachetCognition/Chem_mes`, ref: master), ERPNext on Frappe (`SachetCognition/Chem_erpnext`, ref: develop), Apache OFBiz (`SachetCognition/VM_ofbiz-framework`, ref: trunk)

**Purpose:** Reverse-engineering and fit-gap analysis only. This dossier does **not** design a target architecture or propose a consolidation plan.

---

## 1. Executive Summary

Three open-source manufacturing systems are held in the estate. Each was documented on its own terms from source code, then compared against a neutral, ISA-95-derived capability model.

**Qcadoo MES** is a dedicated Manufacturing Execution System: a Java/Spring web application composed of ~30 plugins over PostgreSQL. Its strengths are shop-floor depth — a combined BOM+routing "technology" tree with its own lifecycle, a seven-state production order machine with hard gating (material availability, batch evidence, expiry), and a native *Advanced Genealogy* module giving forward and backward batch traceability with batch-blocking rules. Its quality capability is basic (quality cards, attribute ratings, QC-blocking of warehouse resources) with no parametric inspection engine, and its technical platform is aged (Spring 3.x-era APIs, version 1.4/1.5-SNAPSHOT branding).

**ERPNext** is a full ERP on the metadata-driven Frappe framework (Python/MariaDB). Manufacturing is one module among finance, stock, buying and selling. It has the strongest quality engine of the three (numeric min/max readings, formula-based acceptance, in-process inspection gating on the custom shop-floor page), configurable backflushing, capacity-checked scheduling, process-loss modelling, and an out-of-the-box forward/backward batch traceability report. It is the healthiest codebase technically: actively maintained, extensively tested, type-annotated.

**Apache OFBiz** is a generic ERP framework (Java/Groovy, entity-engine ORM). Manufacturing is implemented as a thin layer over the generic WorkEffort model: production runs, ProductAssoc-based BOMs, MRP, and lot creation on production. Batch/lot support is minimal (a bare `Lot` entity, no genealogy reporting found), quality management is effectively absent (only receiving-time accept/reject), and hazmat handling is a single Y/N product feature. Its value is architectural breadth (multi-facility, multi-party, double-entry accounting), not manufacturing depth.

**Headline fit-gap findings** (detail in Part 4):

- **Batch/lot traceability:** rich in Qcadoo, strong in ERPNext, minimal in OFBiz.
- **Quality operations:** rich in ERPNext, basic in Qcadoo, absent/stub in OFBiz.
- **White space common to all three (chemicals context):** ISA-88 batch recipes (phases, process parameters), Certificates of Analysis, and regulatory/hazmat management are **Absent** everywhere — any consolidated solution must build or buy these.
- **Semantic mismatch risk:** the three systems use overlapping vocabulary for different constructs ("technology" vs "BOM+Routing" vs "ProductionRun/WorkEffort"); field-level mapping is non-trivial for every consolidation-critical concept.
- **Technical health:** ERPNext highest; Qcadoo functional but on an aged framework; OFBiz maintained but manufacturing-thin.

**Business consequence:** no single system covers the estate's manufacturing needs end-to-end. ERPNext is the strongest general-purpose base and quality/costing golden source; Qcadoo is the golden source for genealogy semantics and shop-floor gating behaviour; OFBiz contributes little that the other two do not already cover better, except its generic data-model patterns. Chemicals-specific capabilities are new build regardless of choice.

---

## 2. Method and Evidence Approach

### 2.1 Evidence rules

1. **Source-first.** Every material claim is grounded in the indexed repositories with file-path citations (and class/function/DocType/service names where useful). Load-bearing claims were verified against actual source files at the stated refs, not secondary documentation.
2. **Absence is recorded as Absent.** Where no code evidence exists for a capability, it is rated **Absent** — capabilities are not assumed from product category or marketing descriptions.
3. **Confidence labels.** Every inference is labelled **High** (direct code evidence), **Medium** (strong indirect evidence or partial code reading), or **Low** (plausible but unverified).
4. **Own-terms-first.** Each application is documented using its own vocabulary (Part 1) before any comparison (Parts 2–4).

### 2.2 Process

1. Repository indexing and structural survey (build files, plugin/module manifests, entity/DocType definitions).
2. Targeted deep-reads of the manufacturing-relevant code paths: order/production-run lifecycles, BOM/recipe structures, batch/lot handling, quality logic, costing, and security models.
3. Verification pass: every citation in the Evidence Index (Appendix C) was re-read at the stated path and line range in the working clones at the stated refs.
4. Capability mapping into a neutral ISA-95-based taxonomy (Part 2), then comparison and scoring (Parts 3–4).

### 2.3 Limitations

- Line numbers are valid at the stated refs (`master` for Chem_mes, `develop` for Chem_erpnext, `trunk` for VM_ofbiz-framework) and will drift as the branches move.
- Runtime behaviour was inferred from code, not from operating the systems against production data.
- Localisation property files were used as evidence of shipped UI vocabulary and state labels; they are treated as functional evidence only when backed by model/service code.

---

## 3. Part 1 — Application Dossiers

## 3.1 Qcadoo MES (`SachetCognition/Chem_mes`)

### 3.1.1 Business layer

Qcadoo MES is a shop-floor execution and warehouse system for small/mid-size manufacturers. The business object model centres on **production orders** executed against a **technology** (a combined BOM + routing), with **production tracking** records capturing labour, quantities and batches, and a resource-level WMS (**material flow resources**) managing stock as discrete, batch-carrying resources on storage locations and pallets.

Personas are explicit in the shipped role model: TECHNOLOGIST, QUALITY_CONTROL, WAREHOUSE, SALES, PLANNING plus shop-floor terminal roles (`mes-plugins/mes-plugins-basic/src/main/resources/basic/locales/basic_en.properties`, lines 194–199 and 228–248). Views can be gated per-role, e.g. `defaultAuthorizationRole` on the production-tracking import view (`mes-plugins/mes-plugins-production-counting/src/main/resources/productionCounting/view/trackingsImport.xml`, lines 27–30). **Confidence: High.**

Business consequence: the product assumes a division of labour between planners, technologists, QC and warehouse staff — its gating rules (below) encode a controlled hand-off between these roles.

### 3.1.2 Functional layer

**Product/recipe definition — the "technology".** A technology is a tree of `technologyOperationComponent` nodes (operations) each carrying input/output product lines — i.e. BOM and routing are one artefact. The tree and its lifecycle are declared in `mes-plugins/mes-plugins-technologies/src/main/resources/technologies/model/technology.xml`: `operationComponents` tree at lines 54–55 and the state enum `01draft, 02accepted, 03declined, 04outdated, 05checked` at lines 57–58. A technology links to a **quality card** (line 75). Operation nodes carry workstation assignments and divisibility flags (`technologyOperationComponent.xml`, lines 27–56); BOM lines (`operationProductInComponent.xml`, lines 31–49) carry quantity, quantity formula and unit. **Confidence: High.**

```mermaid
stateDiagram-v2
    [*] --> draft
    draft --> accepted
    draft --> declined
    accepted --> outdated
    accepted --> checked
    declined --> [*]
    outdated --> [*]
```

*Technology lifecycle (Qcadoo state values `01draft`–`05checked`; transition arrows inferred from state semantics — Confidence: Medium).*

**Production orders — seven-state machine with hard gates.** Order states are Pending, Accepted, In Progress, Completed, Declined, Interrupted, Abandoned (`mes-plugins/mes-plugins-orders/src/main/resources/orders/locales/orders_en.properties`, lines 58–64). Transition validation is centralised in `OrderStateValidationService.java` (lines 44–62). Gating examples, all **Confidence: High**:

- Completion is blocked until final production trackings exist: `ProductionCountingOrderStatesListenerService.java`, lines 59–73.
- Production tracking enforces batch evidence and expiry-date rules: `ProductionTrackingListenerService.java`, lines 125–132.
- Material availability is checked on acceptance/start via the product-flow-thru-division plugin: `mes-plugins/mes-plugins-product-flow-thru-division/.../states/OrderStatesListenerServicePFTD.java`, lines 580–602.
- The order-list ribbon exposes the accept action to planners: `mes-plugins/mes-plugins-orders/src/main/resources/orders/view/ordersList.xml`, lines 156–168.

```mermaid
stateDiagram-v2
    [*] --> pending
    pending --> accepted
    pending --> declined
    accepted --> inProgress
    inProgress --> completed
    inProgress --> interrupted
    interrupted --> inProgress
    inProgress --> abandoned
    accepted --> abandoned
    completed --> [*]
    declined --> [*]
    abandoned --> [*]
```

*Production order state machine (state set: High confidence; individual arrows inferred from listener services and labels: Medium).*

**Production tracking.** Tracking records capture produced/used quantities, labour and batches per operation; shipped labels enumerate the captured fields (`productionCounting_en.properties`, lines 392–411 and 421–428). Registering production for the ordered product creates or resolves a genealogy batch (`ProductionTrackingHooks.java`, line 140, calling `AdvancedGenealogyService.createOrGetBatch`). **Confidence: High.**

**Batch genealogy — a first-class module.** The *Advanced Genealogy* plugin declares its purpose directly: "Trace from which batches did you produce a specified product batch and vice versa" (`mes-plugins/mes-plugins-advanced-genealogy/src/main/resources/qcadoo-plugin.xml`, lines 48–55). `AdvancedGenealogyService.java` (lines 58–101) exposes `createOrGetBatch`/`createBatch`, used from production tracking and from deliveries (supplier batches: `DeliveredProductHooks.java` line 214, `OrderedProductHooks.java` line 89). Genealogy trees are browsable in both directions — tree types `01producedFrom` and `02usedToProduce` — and batches can be **blocked**, with blocking rules per document type (`advancedGenealogy_en.properties`, lines 88–94). **Confidence: High.**

**Warehouse (resource-level WMS).** Stock is held as `resource` entities carrying batch, production/expiration dates, storage location, pallet, waste flag, reservations, and — notably for quality — a `qualityRating` dictionary value and a `blockedForQualityControl` boolean (`mes-plugins/mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/resource.xml`, lines 46–89, quality fields at lines 88–89). FEFO/FIFO picking and draft-reservation behaviour are plugin parameters. **Confidence: High.**

**Quality — basic, not a stub.** A `qualityCard` model with its own state-change model is registered in the basic plugin (`mes-plugins/mes-plugins-basic/src/main/resources/qcadoo-plugin.xml`, lines 371–372); quality-rating labels ship in `basic_en.properties` (lines 1578–1579); ratings flow into warehouse positions (`OrderStatesListenerServicePFTD.java`, line 293). However, **no per-sample numeric min/max reading engine was found** — there is no equivalent of a parametric inspection with acceptance criteria. Rated **Basic**. **Confidence: Medium** (absence claim based on model and service survey).

**Costing.** Product cost calculation walks the technology tree applying material and labour norms (`mes-plugins/mes-plugins-cost-calculation/.../print/ProductsCostCalculationServiceImpl.java`, lines 93–112); production balances reconcile planned vs actual via SQL in `ProductionBalanceRepository.java` (lines 1067–1078). TPZ/TJ (setup/unit-time) norms live on operations. **Confidence: High.**

### 3.1.3 Technical layer

- **Packaging:** Maven multi-module; each plugin is packaged as `qcadoo-plugin` (`mes-plugins/mes-plugins-basic/pom.xml`, lines 11–12; parent version `1.5-SNAPSHOT` lines 5–9). Plugins declare models, views, menus and dependencies in `qcadoo-plugin.xml` descriptors; entities are defined declaratively in per-plugin XML model files. **Confidence: High.**
- **Runtime:** Spring WAR; Quartz scheduling wired via `SchedulerFactoryBean` and the deprecated `CronTriggerBean` API (`mes-plugins/mes-plugins-basic/src/main/resources/root-context.xml`, lines 42–62). PostgreSQL persistence with PL/pgSQL archiving of completed orders to `arch_` tables. AngularJS/jqGrid front-end. **Confidence: High.**
- **Age signals:** `BasicConstants.java` header still brands "Version: 1.4" (lines 1–6); `CronTriggerBean` was removed in Spring 4, dating the runtime to the Spring 3.x era. **Confidence: High** for the signals; **Medium** for the overall "aged framework" health rating.

```mermaid
flowchart TB
    subgraph "Qcadoo MES (Spring WAR)"
        BASIC["mes-plugins-basic (master data, quality cards, roles)"]
        TECH["mes-plugins-technologies (technology trees)"]
        ORD["mes-plugins-orders (order state machine)"]
        PC["mes-plugins-production-counting (tracking, balances)"]
        AG["mes-plugins-advanced-genealogy (batches, trees, blocking)"]
        MFR["mes-plugins-material-flow-resources (WMS resources, documents)"]
        DEL["mes-plugins-deliveries (supplier batches)"]
        PFTD["mes-plugins-product-flow-thru-division (availability gates)"]
    end
    ORD --> TECH
    PC --> ORD
    PC --> AG
    DEL --> AG
    ORD --> PFTD
    PFTD --> MFR
    TECH --> BASIC
    MFR --> AG
    PG[("PostgreSQL + PL/pgSQL archiving")]
    BASIC --> PG
    MFR --> PG
```

*Qcadoo plugin dependency sketch (from plugin descriptors and service imports — Confidence: High for edges shown).*

### 3.1.4 Non-functional snapshot

| Dimension | Assessment | Evidence | Confidence |
|---|---|---|---|
| Maintainability | Moderate — declarative models help, but Spring 3.x-era stack raises upgrade cost | `root-context.xml` 42–62; `BasicConstants.java` 1–6 | Medium |
| Test coverage | Present but uneven across plugins | unit tests exist per plugin (survey) | Medium |
| Security model | Role/group based, view-level gating | `basic_en.properties` 194–248; `trackingsImport.xml` 27–30 | High |
| Scalability | Single WAR + PostgreSQL; archiving mitigates table growth | PL/pgSQL `arch_` mechanism | Medium |
| Integration | REST endpoints, Quartz jobs; no SCADA/OPC found | `root-context.xml` 42–62; repo-wide search | Medium |

## 3.2 ERPNext (`SachetCognition/Chem_erpnext`)

### 3.2.1 Business layer

ERPNext is a full ERP: manufacturing sits beside accounts, stock, buying, selling and assets, all sharing one document/workflow substrate (Frappe DocTypes). The manufacturing flow is Production Plan → Work Order → Job Cards → Stock Entries, with quality inspections attachable at incoming, outgoing and in-process points. Personas are expressed as Frappe roles on each DocType (e.g. "Manufacturing User" on Workstation — `erpnext/manufacturing/doctype/workstation/workstation.json`, permissions block at lines 213–224). A custom **shop-floor page** in this fork adds an operator-facing execution UI with an in-process QC gate. **Confidence: High.**

Business consequence: manufacturing transactions post straight into perpetual-inventory stock ledgers and the general ledger — execution, inventory valuation and finance are one integrated fabric, which none of the other two systems matches end-to-end.

### 3.2.2 Functional layer

**BOM with embedded operations and process loss.** The BOM DocType carries items, embedded operations (pullable from a reusable Routing via `get_routing`, `erpnext/manufacturing/doctype/bom/bom.py` lines 488–518), and process-loss modelling (`process_loss_percentage`/`process_loss_qty`, computed in `set_process_loss_qty`, lines 958–965; validated in `validate_uom`, lines 972–978). **Confidence: High.**

**Work centres with finite capacity.** Workstation carries a parallel-job `production_capacity` (Int, default 1 — `workstation.json`, lines 91–99), a plant-floor link (line ~207) and an operating-cost table; workstation status and hours logic live in `workstation.py` (lines 53–67). Capacity overload raises a hard error (`CapacityError`), demonstrated by `test_workstation_capacity` (`erpnext/manufacturing/doctype/work_order/test_work_order.py`, lines 2492–2498). **Confidence: High.**

**Execution via Job Cards.** Job Cards record operator time logs and completed quantities (`erpnext/manufacturing/doctype/job_card/job_card.py`, lines 163–165, 577–600). Operation costing applies hour rates to operation time (`erpnext/manufacturing/doctype/work_order/services/operations.py`, `calculate_operating_cost` at lines 62–86). **Confidence: High.**

**Material consumption — configurable backflush.** Manufacturing Settings selects `backflush_raw_materials_based_on` = "BOM" or "Material Transferred for Manufacture" (`erpnext/manufacturing/doctype/manufacturing_settings/manufacturing_settings.json`, lines 94–106); the two strategies are implemented in `erpnext/stock/doctype/stock_entry/services/manufacturing.py` (lines 384–390 and 392–406). **Confidence: High.**

**Batch management.** Batch IDs are mandatory when the item has `has_batch_no` and auto-creation is disabled (`erpnext/stock/doctype/batch/batch.py`, lines 124–137; `make_batch` auto-creates when configured, lines 397–399). Serial and Batch Bundles (SABB) carry granular units through stock ledger entries. **Confidence: High.**

**Quality Inspection — a real engine.** Readings evaluate by numeric min/max, by formula-based acceptance criteria, or manually; a single rejected reading rejects the document (`erpnext/stock/doctype/quality_inspection/quality_inspection.py`, `inspect_and_set_status` lines 265–283, `set_status_based_on_acceptance_values` lines 284–293). The custom shop-floor page adds an in-process gate: `get_quality_inspection_checklist` builds the checklist from the Job Card's (or Operation's) template, and `submit_quality_inspection` creates and submits an In-Process Quality Inspection linked back to the Job Card (`erpnext/manufacturing/page/shop_floor/shop_floor.py`, lines 168–216 and 217–276; UI gate in `shop_floor.js`, lines 1027–1032). **Confidence: High.**

**Planning.** Production Plan explodes demand into Material Requests and Work Orders (`erpnext/manufacturing/doctype/production_plan/production_plan.py`, lines 402–404). **Confidence: High.**

**Traceability.** The *Serial No and Batch Traceability* report walks batch links both backward and forward (`erpnext/stock/report/serial_no_and_batch_traceability/serial_no_and_batch_traceability.py`, lines 47–73). It is a report over transactions, not a dedicated genealogy object model. **Confidence: High.**

**Item master.** Items carry valuation method (FIFO/Moving Average/LIFO — `erpnext/stock/doctype/item/item.py`, line 75), batch/serial flags (lines 149–150), UoM conversion validation and company restriction (lines 452–467). **Confidence: High.**

**Document lifecycle.** Status management is generic via `StatusUpdater` (`erpnext/controllers/status_updater.py`, lines 182–187): statuses like Draft/Submitted/Cancelled plus derived states ("To Bill", "Completed") are computed from linked-document percentages, not from an explicit manufacturing state machine. **Confidence: High.**

```mermaid
flowchart LR
    PP["Production Plan"] --> MR["Material Request"]
    PP --> WO["Work Order"]
    BOM["BOM (items + operations + process loss)"] --> WO
    RT["Routing"] --> BOM
    WO --> JC["Job Card (time logs)"]
    JC --> QI["Quality Inspection (in-process)"]
    WO --> SE["Stock Entry (transfer / manufacture, backflush)"]
    SE --> SLE["Stock Ledger Entry"]
    SE --> BATCH["Batch / Serial and Batch Bundle"]
    SLE --> GL["GL Entry (perpetual inventory)"]
```

*ERPNext manufacturing document flow (Confidence: High).*

### 3.2.3 Technical layer

- **Framework:** Frappe — metadata-driven DocTypes (JSON schema + Python controller), hook-based extension (`erpnext/hooks.py`, lines 1–10 app metadata, 68–73 doc events/overrides). MariaDB/PostgreSQL, Redis, background workers. **Confidence: High.**
- **Extensibility:** custom apps extend via hooks and custom fields without forking core; this fork's shop-floor page demonstrates in-repo extension. **Confidence: High.**
- **Health:** actively maintained upstream (recent commits on `develop`), extensive test suites (e.g. `test_work_order.py` >2,500 lines), Python type annotations in DocType controllers. **Confidence: High.**

### 3.2.4 Non-functional snapshot

| Dimension | Assessment | Evidence | Confidence |
|---|---|---|---|
| Maintainability | High — metadata-driven, actively maintained | hooks.py; recent commit history | High |
| Test coverage | Extensive per-DocType test modules | `test_work_order.py` (capacity test lines 2492–2498) | High |
| Security model | Role-permission matrix per DocType | `workstation.json` 213–224 | High |
| Scalability | Multi-worker (Redis queues); site-per-tenant | Frappe architecture | Medium |
| Integration | REST API auto-generated per DocType; webhooks; no SCADA/OPC found | Frappe framework; repo-wide search | Medium |

## 3.3 Apache OFBiz (`SachetCognition/VM_ofbiz-framework`)

### 3.3.1 Business layer

OFBiz is a generic ERP framework whose manufacturing component "enables organisations to manage production runs, define schemas and tasks and configure Bills of Material… suitable for both discrete and process-oriented manufacturing" (`applications/manufacturing/README.md`, lines 1–13 — note the "process-oriented" claim is marketing text; the code evidence below shows discrete-order mechanics only). Manufacturing rides on the generic **WorkEffort** model; parties, facilities and accounting are shared framework services. Multi-site operation is native via the facility/party model (e.g. `applications/order/src/main/groovy/org/apache/ofbiz/order/entry/ShipSettings.groovy`, lines 95–104). **Confidence: High.**

### 3.3.2 Functional layer

**Production runs = WorkEfforts.** A production run is a WorkEffort of type `PROD_ORDER_HEADER` with child `PROD_ORDER_TASK`s (`applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/jobshopmgt/ProductionRun.java`, lines 1–40; `jobshopmgt/ShowProductionRun.groovy`, lines 29–34). **Confidence: High.**

**State machine.** `PRUN_CREATED → PRUN_SCHEDULED → PRUN_DOC_PRINTED → PRUN_RUNNING → PRUN_COMPLETED → PRUN_CLOSED`, plus `PRUN_CANCELLED` from pre-running states (`ProductionRunServices.java`: cancellation logic lines 97–139, transitions lines 628–753, quick-close lines 874–887). **Confidence: High.**

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> SCHEDULED
    SCHEDULED --> DOC_PRINTED
    CREATED --> DOC_PRINTED
    DOC_PRINTED --> RUNNING
    RUNNING --> COMPLETED
    COMPLETED --> CLOSED
    CREATED --> CANCELLED
    SCHEDULED --> CANCELLED
    DOC_PRINTED --> CANCELLED
    CLOSED --> [*]
    CANCELLED --> [*]
```

*OFBiz ProductionRun status flow (status IDs `PRUN_*` — Confidence: High).*

**BOM.** Bills of material are `ProductAssoc` records of type `MANUF_COMPONENT`, exploded by `BOMTree`/`BOMNode` (`applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/bom/BOMNode.java`, lines 127–146). Multi-level production runs can be generated from the BOM (`ProductionRunServices.java`, `createProductionRunsForProductBom`, lines 3076–3094). Routing = WorkEffort "routing" templates linked to tasks. **Confidence: High.**

**Output and lots.** Producing declares output as `InventoryItem`s; a lot is auto-created when `lotId` is supplied or `autoCreateLot` is set (`ProductionRunServices.java`, lines 1737–1812 — lot resolution/creation at 1793–1811 — and 1952–1972, 2100–2116). The `Lot` entity itself is bare (id, dates, quantity), and `InventoryItem` carries `lotId`, dates and status (`applications/datamodel/entitydef/product-entitymodel.xml`, lines 1962–1968 and 2419–2427). **No batch genealogy tree or trace report was found.** **Confidence: High** (Medium for the absence claim).

**Costing.** Actual production costs accumulate as `CostComponent` records per task (`ProductionRunServices.java`, lines 1220–1235). **Confidence: High.**

**MRP.** A real MRP engine initialises demand/supply events and proposes orders (`applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/mrp/MrpServices.java`, `initMrpEvents` line 62, `executeMrp` line 618; `mrp/ProposedOrder.java`, lines 1–30). **Confidence: High.**

**Quality.** The only QC touchpoint found is receiving-time accept/reject quantities on inbound inventory (`applications/product/template/inventory/ReceiveInventory.ftl`, lines 473–497). No inspection plans, readings, or in-process gates exist. Rated **Absent/Stub**. **Confidence: High.**

**Hazmat.** A single `HAZMAT` `ProductFeatureType` Y/N flag (seeded in `ProductSeedData.xml`; demo usage in `applications/datamodel/data/demo/OrderDemoData.xml`, lines 1696–1698). No UN numbers, SDS links, or compliance logic. **Confidence: High.**

**Security.** Authorisation is request-level in webapp controllers (`auth="true"` per request-map — `applications/product/webapp/facility/WEB-INF/controller.xml`, lines 45–48) plus entity-level permission services; coarser than DocType/role matrices. **Confidence: High.**

```mermaid
flowchart TB
    subgraph "OFBiz framework"
        EE["Entity Engine (XML entity defs)"]
        SE["Service Engine + SECAs"]
        WW["Screen/Form Widgets"]
    end
    subgraph "Manufacturing component"
        PR["ProductionRun (WorkEffort PROD_ORDER_HEADER/TASK)"]
        BOM["BOM (ProductAssoc MANUF_COMPONENT + BOMTree)"]
        MRP["MRP (MrpServices, ProposedOrder)"]
        CC["CostComponent accumulation"]
    end
    INV["InventoryItem + Lot"]
    FAC["Facility / Party (multi-site)"]
    PR --> BOM
    MRP --> PR
    PR --> INV
    PR --> CC
    INV --> FAC
    PR --> SE
    BOM --> EE
    INV --> EE
```

*OFBiz manufacturing over the generic framework (Confidence: High).*

### 3.3.3 Technical layer

- **Stack:** Java 17 build, Gradle, Groovy services/screens, FreeMarker templates, metadata-driven Entity Engine ORM over pluggable databases (embedded Derby for demo). Components declare themselves via `ofbiz-component.xml`. **Confidence: High.**
- **Health:** trunk is actively maintained (recent dependency upgrades), with checkstyle/codenarc and unit/integration test tasks in the Gradle build; but the manufacturing component itself is thin and generic relative to the framework's breadth. **Confidence: High** for maintenance signals; **Medium** for "manufacturing-thin" as an overall rating.

### 3.3.4 Non-functional snapshot

| Dimension | Assessment | Evidence | Confidence |
|---|---|---|---|
| Maintainability | Good framework hygiene; manufacturing code dense Java service maps | build.gradle checks; `ProductionRunServices.java` style | Medium |
| Test coverage | Unit + integration harness exists; manufacturing coverage modest | Gradle `test`/`testIntegration` tasks | Medium |
| Security model | Request-level auth + permission services | `controller.xml` 45–48 | High |
| Scalability | Multi-tenant delegator, multi-facility | framework architecture | Medium |
| Integration | Service engine (sync/async, SECA), entity import/export; no SCADA/OPC found | framework; repo-wide search | Medium |

---

## 4. Part 2 — Common Capability Model

A neutral taxonomy derived from ISA-95 functional areas (Level 3/4 boundary), used as the single reference for Parts 3–4. Every Part 1 feature maps to exactly one sub-capability; features that do not fit are flagged at the end.

| # | Capability area | Sub-capability | Qcadoo evidence | ERPNext evidence | OFBiz evidence |
|---|---|---|---|---|---|
| 1 | Product/Recipe Definition | Bill of materials (multi-level) | technology tree (`technology.xml` 54–55) | BOM DocType (`bom.py`) | ProductAssoc `MANUF_COMPONENT` (`BOMNode.java` 127–146) |
| 2 | Product/Recipe Definition | Routing / operations sequence | TOC tree (`technologyOperationComponent.xml` 27–56) | BOM operations + Routing (`bom.py` 488–518) | WorkEffort routing tasks (`ProductionRun.java`) |
| 3 | Product/Recipe Definition | Recipe lifecycle / versioning | technology states (`technology.xml` 57–58) | BOM is_active/is_default + amendment | Absent (no BOM lifecycle states found) |
| 4 | Product/Recipe Definition | Process loss / yield modelling | waste flag on resources only | `process_loss_percentage/qty` (`bom.py` 958–978) | Absent |
| 5 | Product/Recipe Definition | ISA-88 batch recipe (phases, parameters) | Absent | Absent | Absent |
| 6 | Product/Recipe Definition | Alternative/co-/by-products | out components per TOC | BOM scrap/secondary items | Absent |
| 7 | Production Scheduling | MRP / demand explosion | Absent (planning via master orders, no MRP engine found) | Production Plan (`production_plan.py` 402–404) | MrpServices (`MrpServices.java` 62, 618) |
| 8 | Production Scheduling | Finite capacity check | Absent (norms only, no capacity error found) | `production_capacity` + CapacityError (`workstation.json` 91–99; `test_work_order.py` 2492–2498) | Absent (scheduling by dates, no finite check found) |
| 9 | Production Scheduling | Order release / gating | acceptance gates (`OrderStatesListenerServicePFTD.java` 580–602) | Work Order submit + material transfer | status transitions (`ProductionRunServices.java` 628–753) |
| 10 | Production Execution | Production order lifecycle | 7-state machine (`orders_en.properties` 58–64) | StatusUpdater-derived statuses (`status_updater.py` 182–187) | `PRUN_*` machine (`ProductionRunServices.java` 97–98) |
| 11 | Production Execution | Shop-floor execution UI | operator terminals (roles 228–248) | shop-floor page (`shop_floor.py`) | backoffice screens only |
| 12 | Production Execution | Labour/time recording | production tracking (`productionCounting_en.properties` 392–428) | Job Card time logs (`job_card.py` 577–600) | task time via WorkEffort (partial) |
| 13 | Production Execution | Completion gating on recorded output | `ProductionCountingOrderStatesListenerService.java` 59–73 | manufacture Stock Entry validation | declare-and-complete services |
| 14 | Material & Lot Management | Batch/lot master | genealogy batch (`AdvancedGenealogyService.java` 58–101) | Batch DocType (`batch.py`) | Lot entity (`product-entitymodel.xml` 1962–1968) |
| 15 | Material & Lot Management | Mandatory batch capture rules | tracking listener (`ProductionTrackingListenerService.java` 125–132) | `has_batch_no` mandatory (`batch.py` 124–137) | optional lotId only |
| 16 | Material & Lot Management | Forward/backward genealogy | trees `01producedFrom`/`02usedToProduce` (`advancedGenealogy_en.properties` 88–94) | traceability report (`serial_no_and_batch_traceability.py` 47–73) | Absent |
| 17 | Material & Lot Management | Batch blocking / quarantine | batch-block rules + `blockedForQualityControl` (`resource.xml` 88–89) | batch disabled flag (partial) | Absent |
| 18 | Material & Lot Management | Expiry / shelf-life enforcement | expiry gating (`ProductionTrackingListenerService.java` 125–132) | batch expiry on picking | `expireDate` field only (no enforcement found) |
| 19 | Material & Lot Management | Auto lot/batch creation on production | `createOrGetBatch` on tracking (`ProductionTrackingHooks.java` 140) | `make_batch` when configured (`batch.py` 397–399) | `autoCreateLot` (`ProductionRunServices.java` 1793–1811) |
| 20 | Quality Operations | Inspection plans / templates | quality card (`qcadoo-plugin.xml` 371–372) | Quality Inspection Template | Absent |
| 21 | Quality Operations | Parametric readings (min/max, formula) | Absent (no reading engine found) | `quality_inspection.py` 265–293 | Absent |
| 22 | Quality Operations | In-process QC gate | QC-blocked resources (indirect) | shop-floor gate (`shop_floor.py` 216–276; `shop_floor.js` 1027–1032) | Absent |
| 23 | Quality Operations | Incoming (receiving) QC | delivery batch evidence | QI on Purchase Receipt | accept/reject qty only (`ReceiveInventory.ftl` 473–497) |
| 24 | Quality Operations | Certificates of Analysis | Absent | Absent | Absent |
| 25 | Inventory/Warehouse | Stock ledger / on-hand | resource quantities | SLE + Bin | InventoryItem details |
| 26 | Inventory/Warehouse | Storage locations / pallets | storage location + pallet (`resource.xml`) | Warehouse tree (no pallet/LU model) | Facility locations + bins |
| 27 | Inventory/Warehouse | Reservations / allocation | reservations on resources (`resource.xml`) | Stock Reservation (partial) | WorkEffortGoodStandard assignment |
| 28 | Inventory/Warehouse | Picking strategies (FEFO/FIFO) | FEFO/FIFO parameters | FIFO valuation-driven picking (partial) | receipt-order issuance (partial) |
| 29 | Inventory/Warehouse | Consumption strategy (backflush vs manual) | manual via tracking documents | configurable (`manufacturing_settings.json` 94–106; `manufacturing.py` 384–406) | issuance services per task |
| 30 | Costing | Standard cost roll-up | `ProductsCostCalculationServiceImpl.java` 93–112 | BOM cost + operation cost (`operations.py` 62–86) | estimated task costs |
| 31 | Costing | Actual cost capture | production balance (`ProductionBalanceRepository.java` 1067–1078) | Stock Entry valuation + operation cost | CostComponent (`ProductionRunServices.java` 1220–1235) |
| 32 | Costing | Inventory valuation methods | price on resource (single method) | FIFO/MA/LIFO per item (`item.py` 75) | per-InventoryItem cost |
| 33 | Costing | GL integration of production | Absent (no GL found in MES) | perpetual inventory GL entries | Accounting Trans integration |
| 34 | Master Data | Item/product master | basic plugin product model | Item DocType (`item.py`) | Product entity |
| 35 | Master Data | UoM + conversions | additional unit + conversion | UoM conversion validation (`item.py` 452–467) | uomId + conversion entities |
| 36 | Master Data | Work centre / workstation master | workstations on TOC (`technologyOperationComponent.xml` 58–59) | Workstation + type + plant floor | FixedAsset/WorkEffort machines (partial) |
| 37 | Master Data | Multi-site / legal entity | divisions/companies (single-entity accounting scope — open question) | Company restriction on items (`item.py` 452–467) | Facility/Party multi-site (`ShipSettings.groovy` 95–104) |
| 38 | Master Data | Hazmat / regulatory product data | Absent | Absent | HAZMAT Y/N feature only (`OrderDemoData.xml` 1696–1698) |
| 39 | Integration/Reporting | Extension/plugin architecture | qcadoo-plugin packaging (`pom.xml` 11–12) | Frappe hooks (`hooks.py` 1–10, 68–73) | ofbiz-component + SECA |
| 40 | Integration/Reporting | REST/API surface | REST endpoints (partial) | auto REST per DocType | export/service invocation (partial) |
| 41 | Integration/Reporting | Batch trace reporting | genealogy tree views | traceability report (`serial_no_and_batch_traceability.py`) | Absent |
| 42 | Integration/Reporting | SCADA/OPC-UA connectivity | Absent | Absent | Absent |
| 43 | Integration/Reporting | Role-based access control | roles/groups + view gating | DocType permission matrix | request-level auth (`controller.xml` 45–48) |

**Features that do not fit the taxonomy** (flagged, not forced): Qcadoo CMMS/machine-parts maintenance module (asset maintenance is out of ISA-95 production-operations scope here); Qcadoo master-orders sales container (order management); OFBiz's full commerce/accounting suite (ERP scope beyond production); ERPNext assets/selling modules (same). These are excluded from Parts 3–4 scoring.

---

## 5. Part 3 — Cross-Application Comparison

### 5.1 Capability overlap matrix

Ratings: **Full** (production-grade, evidenced), **Partial** (present but incomplete), **Minimal** (token/bare), **Absent** (no code evidence). Each rating traces to the Part 2 evidence column.

| # | Sub-capability | Qcadoo MES | ERPNext | OFBiz |
|---|---|---|---|---|
| 1 | BOM (multi-level) | Full | Full | Full |
| 2 | Routing/operations | Full (combined with BOM) | Full | Full |
| 3 | Recipe lifecycle | Full (5-state) | Partial (active/default flags) | Absent |
| 4 | Process loss/yield | Minimal (waste flag) | Full | Absent |
| 5 | ISA-88 batch recipes | Absent | Absent | Absent |
| 6 | Co-/by-products | Full (out components) | Partial (scrap/secondary) | Absent |
| 7 | MRP/demand explosion | Absent | Full (Production Plan) | Full (MRP engine) |
| 8 | Finite capacity check | Absent | Full | Absent |
| 9 | Order release gating | Full (material/batch gates) | Partial | Partial (status only) |
| 10 | Order lifecycle | Full (7 states + validation) | Partial (derived statuses) | Full (6+1 states) |
| 11 | Shop-floor UI | Full (terminals) | Full (custom page) | Minimal |
| 12 | Labour/time recording | Full | Full | Partial |
| 13 | Completion gating | Full | Partial | Partial |
| 14 | Batch/lot master | Full | Full | Minimal |
| 15 | Mandatory batch rules | Full | Full | Absent |
| 16 | Forward/backward genealogy | Full (native trees) | Partial (report-derived) | Absent |
| 17 | Batch blocking/quarantine | Full | Partial | Absent |
| 18 | Expiry enforcement | Full | Partial | Minimal (field only) |
| 19 | Auto lot creation | Full | Full | Full |
| 20 | Inspection plans | Partial (quality cards) | Full (templates) | Absent |
| 21 | Parametric readings | Absent | Full | Absent |
| 22 | In-process QC gate | Partial (resource blocking) | Full | Absent |
| 23 | Incoming QC | Partial | Full | Minimal (accept/reject) |
| 24 | Certificates of Analysis | Absent | Absent | Absent |
| 25 | Stock ledger | Full (resource level) | Full (SLE/Bin) | Full |
| 26 | Locations/pallets | Full | Partial | Partial |
| 27 | Reservations | Full | Partial | Partial |
| 28 | FEFO/FIFO picking | Full | Partial | Partial |
| 29 | Backflush config | Absent (manual model) | Full | Partial |
| 30 | Standard cost roll-up | Full | Full | Partial |
| 31 | Actual cost capture | Full (balances) | Full | Full (CostComponent) |
| 32 | Valuation methods | Minimal (single) | Full (FIFO/MA/LIFO) | Partial |
| 33 | Production GL posting | Absent | Full | Full |
| 34 | Item master | Full | Full | Full |
| 35 | UoM conversions | Full | Full | Full |
| 36 | Work centre master | Partial | Full | Partial |
| 37 | Multi-site/entity | Partial | Full | Full |
| 38 | Hazmat/regulatory data | Absent | Absent | Minimal (Y/N flag) |
| 39 | Extension architecture | Full (plugins) | Full (hooks) | Full (components) |
| 40 | REST/API | Partial | Full | Partial |
| 41 | Batch trace reporting | Full | Full | Absent |
| 42 | SCADA/OPC-UA | Absent | Absent | Absent |
| 43 | RBAC | Full | Full | Partial |

### 5.2 Data model comparison — consolidation-critical concepts

| Concept | Qcadoo MES | ERPNext | OFBiz | Key semantic mismatch |
|---|---|---|---|---|
| Production order | `order` entity, 7-state enum, links technology + production line | Work Order DocType; status derived by StatusUpdater from linked docs | WorkEffort `PROD_ORDER_HEADER` + task children; status via StatusItem history | Explicit state machine (Qcadoo/OFBiz) vs computed status (ERPNext); OFBiz orders are generic WorkEfforts reused by projects/events |
| BOM / recipe | Not a separate object: input lines live on operation nodes of the *technology* | BOM DocType: item list + embedded operations + process loss; versioned by amendment | `ProductAssoc` rows typed `MANUF_COMPONENT`, dated; exploded by BOMTree | "Technology" fuses BOM+routing into one lifecycle-managed tree; ERPNext separates BOM and Routing; OFBiz BOM is edge data on the product graph |
| Routing / operations | `technologyOperationComponent` tree (parent/child, priority, TPZ/TJ norms) | `BOM Operation` child rows, optionally sourced from a Routing master | routing WorkEffort template copied into `PROD_ORDER_TASK`s | Tree (Qcadoo) vs ordered list (ERPNext) vs template-copy (OFBiz); operation identity is not portable |
| Work centre | `workstation` (basic plugin), many-to-many with TOCs | Workstation DocType: capacity int, plant floor, cost rates, holiday list | machines as FixedAsset/WorkEffort assignments | Only ERPNext models finite capacity as data |
| Batch / lot | `batch` (advancedGenealogy): product+supplier scoped, stateful, blockable, tree-linked | Batch DocType: item-scoped, expiry, auto-naming; SABB bundles per movement | `Lot` entity: id, creation date, quantity, expireDate only | Genealogy-object (Qcadoo) vs document-trail (ERPNext) vs bare identifier (OFBiz) |
| Quality inspection | `qualityCard` + state changes; `qualityRating` dictionary on resources | Quality Inspection DocType: readings, numeric/formula/manual acceptance | none (accept/reject quantities at receiving) | Card-per-technology (Qcadoo) vs reading-engine-per-transaction (ERPNext) |
| Material movement | `document` (receipt/release/transfer) over `resource` instances with reservations | Stock Entry → Stock Ledger Entries; Bin aggregates | InventoryItemDetail deltas on InventoryItem | Resource-instance model (Qcadoo) vs append-only ledger (ERPNext) vs item-detail deltas (OFBiz) |
| Item master | `product` (basic plugin), families, additional units | Item DocType: valuation method, batch/serial flags, company restriction | `Product` entity + features/categories | Valuation lives on item only in ERPNext; OFBiz pushes variance to features |

### 5.3 User journey comparison

| Journey | Qcadoo MES | ERPNext | OFBiz |
|---|---|---|---|
| **Plan & release** | Planner creates order against accepted technology; accept transition runs material-availability gate (`OrderStatesListenerServicePFTD.java` 580–602). Personas: PLANNING. Data: order qty, dates, line, technology. | Production Plan explodes to Material Requests + Work Orders (`production_plan.py` 402–404); submit checks capacity windows. Personas: Manufacturing Manager. Data: plan items, warehouses, schedule. | MRP proposes orders (`MrpServices.java`); run confirmed CREATED→SCHEDULED→DOC_PRINTED. Personas: back-office planner. Data: WorkEffort dates, quantities. |
| **Execute & record** | Operator terminal registers production tracking (labour, quantities) per operation; final tracking required to complete (`ProductionCountingOrderStatesListenerService.java` 59–73). | Operator starts/stops Job Card time logs (`job_card.py` 577–600); shop-floor page drives status. | Tasks moved RUNNING→COMPLETED via services; time entries on tasks. Divergence: no operator UI. |
| **Consume & output with batch/lot** | Tracking enforces batch evidence + expiry (`ProductionTrackingListenerService.java` 125–132); output batch auto-created (`ProductionTrackingHooks.java` 140); resources carry batch on every movement. | Backflush per settings (BOM vs transferred — `manufacturing.py` 384–406); batches mandatory when `has_batch_no` (`batch.py` 124–137); SABB records per SLE. | Issuance services consume components; output InventoryItem gets lot if provided/auto-created (`ProductionRunServices.java` 1793–1811). Divergence: lot capture optional. |
| **Quality inspection** | QC role blocks/rates warehouse resources (`resource.xml` 88–89); quality card attached to technology. No parametric readings. | In-process QI from Job Card checklist, auto-evaluated min/max/formula, gates shop-floor completion (`shop_floor.py` 216–276). | Receiving accept/reject only (`ReceiveInventory.ftl` 473–497). Divergence: three different QC philosophies — quarantine vs parametric gate vs none. |
| **Batch trace** | Genealogy trees browsed both directions; blocked batches propagate rules (`advancedGenealogy_en.properties` 88–94). | Traceability report reconstructs chain from transactions (`serial_no_and_batch_traceability.py` 47–73). | Absent — lot lookup only. |

### 5.4 Business rule divergence

| Rule | Qcadoo MES | ERPNext | OFBiz |
|---|---|---|---|
| Consumption strategy | Manual/tracking-driven; documents move resources | Configurable backflush: BOM or Material Transferred (`manufacturing_settings.json` 94–106) | Per-task issuance services; partial backflush semantics |
| Batch mandatory when… | Parameter-driven batch evidence per product/tracking (`ProductionTrackingListenerService.java` 125–132) | Item `has_batch_no` and auto-create off ⇒ hard MandatoryError (`batch.py` 124–137) | Never mandatory; `lotId` optional |
| Scrap/waste | `waste` boolean on resources; waste positions in trackings | Scrap items on BOM + process loss %/qty (`bom.py` 958–978) | Absent as a concept |
| Lot auto-creation | Always on tracking accept (`createOrGetBatch`) | Only when `create_new_batch` configured (`make_batch`) | `autoCreateLot`/`createLotIfNeeded` flags (`ProductionRunServices.java` 1748–1811) |
| State-transition gating | Hard gates: material availability, final trackings, batch/expiry | Soft: derived statuses; hard gates only on capacity and QC (shop floor) | Status-sequence enforcement only; no material/quality gates |

---

## 6. Part 4 — Fit-Gap Analysis and Golden-Source Recommendations

### 6.1 Scoring criteria and weights

| Criterion | Weight | Rationale |
|---|---|---|
| Functional completeness for chemicals/batch manufacturing | 35% | Batch integrity, traceability and quality are the estate's core risk surface |
| Data model suitability | 20% | Consolidation cost is dominated by semantic mapping effort |
| Extensibility | 15% | Chemicals white space (ISA-88, CoA, regulatory) must be built on top |
| Technical health | 20% | Maintenance and upgrade risk over a multi-year horizon |
| Persona UX (planner, operator, QC, warehouse) | 10% | Adoption risk on the shop floor |

### 6.2 Golden source per capability area

| Capability area | Golden source | Justification (traceable to Parts 1–3) | Confidence |
|---|---|---|---|
| Product/recipe definition | **ERPNext**, with Qcadoo semantics as reference | ERPNext BOM+Routing has process loss and versioning discipline; Qcadoo's lifecycle-managed technology tree is the better *governance* model (5-state approval) and should inform requirements | High |
| Recipe lifecycle governance | **Qcadoo** | Only system with an approval state machine on the recipe object (`technology.xml` 57–58) | High |
| Production scheduling / MRP | **ERPNext** | Production Plan + finite capacity errors; OFBiz MRP is real but disconnected from capacity; Qcadoo has none | High |
| Production execution & gating | **Qcadoo** | Hard release/completion gates (material availability, batch evidence, final trackings) are the strongest execution-integrity behaviour in the estate | High |
| Batch/lot management & genealogy | **Qcadoo** | Native genealogy object model with bidirectional trees and batch blocking; ERPNext's report-based trace is adequate but weaker as a system of record | High |
| Quality operations | **ERPNext** | Only parametric inspection engine (min/max, formula, manual) plus in-process gating; Qcadoo contributes quarantine semantics (`blockedForQualityControl`) | High |
| Inventory/warehouse | **Contested** — Qcadoo (resource/pallet/FEFO granularity) vs ERPNext (ledger + valuation + GL) | Qcadoo wins physical-warehouse fidelity; ERPNext wins financial integrity. Neither dominates | Medium |
| Costing & valuation | **ERPNext** | Multi-method valuation, perpetual-inventory GL posting; Qcadoo balances are strong operationally but have no GL | High |
| Master data | **ERPNext** | Richest item master (valuation, batch flags, UoM validation, company restriction) | High |
| Multi-site / org structure | **OFBiz** (pattern), **ERPNext** (practice) | OFBiz's Facility/Party model is the most general; ERPNext's company/warehouse model is sufficient and live | Medium |
| Integration/extension | **ERPNext** | Hook-based extension + auto REST per DocType; lowest cost to host new chemical capabilities | High |
| ISA-88 batch recipes | **White space** — new build | Absent in all three (repo-wide search) | High |
| Certificates of Analysis | **White space** — new build (nearest substrate: ERPNext QI readings) | Absent in all three | High |
| Regulatory/hazmat | **White space** — new build | Only artefact anywhere is OFBiz's HAZMAT Y/N feature flag | High |
| SCADA/OPC connectivity | **White space** — new build/buy | Absent in all three | High |

### 6.3 Summary

- **Clear winners:** ERPNext for quality, planning, costing, master data, extensibility; Qcadoo for genealogy, execution gating, recipe governance.
- **Contested:** warehouse/inventory (physical fidelity vs financial integrity); multi-site modelling.
- **Unavoidable new build:** ISA-88 recipes, CoA, regulatory/hazmat, SCADA/OPC — regardless of which system(s) survive.
- **OFBiz position:** no capability where OFBiz is the golden source outright; its MRP and Facility/Party patterns are reference material, not migration sources.

### 6.4 Implications for consolidation (constraints only — no plan)

1. **No single incumbent covers the estate.** Any consolidation must either extend one system with the other's golden capabilities or interface them — the overlap matrix shows no column without Absent cells in chemicals-critical rows. (High)
2. **Batch semantics cannot be mapped 1:1.** Qcadoo's batch is a stateful, blockable genealogy object; ERPNext's is a document-trail identifier; OFBiz's is a bare id. Consolidating traceability data requires an explicit semantic bridge, not field mapping. (High)
3. **Recipe consolidation is a modelling exercise, not a data migration.** "Technology" fuses BOM+routing with lifecycle; ERPNext separates them; OFBiz stores BOM as product-graph edges. Round-tripping between these loses information in every direction. (High)
4. **Execution-integrity rules live in code, not configuration, in Qcadoo.** Its material/batch/expiry gates are Java listener services; replicating them elsewhere is re-implementation, and dropping them is a compliance regression for batch manufacturing. (High)
5. **Quality convergence has exactly one viable substrate.** Only ERPNext has a parametric inspection engine; any consolidated QC process that needs readings/formulas either lands there or is new build. (High)
6. **Chemicals white space is universal.** ISA-88 phases/parameters, CoA and regulatory data must be budgeted as new capability whichever direction consolidation takes. (High)
7. **Technical-health asymmetry constrains sequencing.** Qcadoo's Spring 3.x-era platform makes it the riskiest long-term host for new investment; ERPNext's active upstream makes it the cheapest. (Medium)
8. **Financial integration is one-sided.** Only ERPNext (and OFBiz) post production to a GL; Qcadoo data reaching group finance today must flow through some external integration whose contract needs discovery. (Medium)
9. **Persona coverage differs.** Qcadoo and ERPNext both ship operator-facing UIs; OFBiz does not — any journey consolidation must not regress shop-floor terminals. (High)
10. **Multi-entity scope is an open question for Qcadoo.** Its company/division model has no evidenced multi-legal-entity accounting; consolidation assumptions about entity structure must be validated with the business first. (Low — see Appendix B)

---

## 7. Appendices

### Appendix A — Assumptions log

| # | Assumption | Basis | Confidence |
|---|---|---|---|
| A1 | Localisation property files reflect shipped functional vocabulary (states, labels) | Standard qcadoo/Frappe practice; backed by model enums where checked | High |
| A2 | Technology state *transitions* follow the semantics implied by state names; only the state *set* is directly evidenced | `technology.xml` 57–58 | Medium |
| A3 | Qcadoo has no parametric QC reading engine (absence) | Survey of basic + material-flow models and services; no readings model found | Medium |
| A4 | OFBiz has no batch genealogy reporting (absence) | Search of manufacturing + product components for trace/genealogy artefacts | Medium |
| A5 | ERPNext `develop` fork's shop-floor QC gate is custom to this estate (not upstream) | Page code present in repo; upstream provenance not verified | Medium |
| A6 | "Aged framework" rating for Qcadoo generalises from Spring-3.x-era APIs and 1.4/1.5 version branding | `root-context.xml` 42–62; `BasicConstants.java` 1–6; `pom.xml` | Medium |
| A7 | OFBiz README's "process-oriented manufacturing" claim is not backed by process-industry constructs in code | README vs code survey (no phases, recipes, or batch semantics) | Medium |
| A8 | Repos at stated refs represent the running estate configuration | Task statement; not independently verified against production | Low |

### Appendix B — Open questions

1. **SCADA/OPC integration** — not confirmed in any core codebase; is plant connectivity handled by external systems?
2. **OFBiz batch genealogy** — is any trace reporting done outside the repo (BI, custom plugins)?
3. **Qcadoo multi-legal-entity accounting scope** — does the estate run Qcadoo per legal entity, and where does its data meet group finance?
4. **ERPNext shop-floor customisation ownership** — who maintains the custom shop-floor page and QI gate relative to upstream Frappe/ERPNext releases?
5. **Master-data authority today** — which system currently authors items/UoM used by the others, if any?
6. **Regulatory obligations** — which jurisdictions' chemical regulations (REACH, GHS/CLP, OSHA HazCom) must a consolidated capability satisfy?

### Appendix C — Evidence index

| # | Repository | File path | Lines | Used for |
|---|---|---|---|---|
| E1 | Chem_mes | mes-plugins/mes-plugins-basic/pom.xml | 5–15 | qcadoo-plugin packaging, 1.5-SNAPSHOT |
| E2 | Chem_mes | mes-plugins/mes-plugins-technologies/src/main/resources/technologies/model/technology.xml | 54–66, 75 | technology tree, lifecycle, quality card link |
| E3 | Chem_mes | mes-plugins/mes-plugins-technologies/src/main/resources/technologies/model/technologyOperationComponent.xml | 27–59 | operation nodes, workstations |
| E4 | Chem_mes | mes-plugins/mes-plugins-technologies/src/main/resources/technologies/model/operationProductInComponent.xml | 31–49 | BOM line qty/formula/unit |
| E5 | Chem_mes | mes-plugins/mes-plugins-advanced-genealogy/src/main/resources/qcadoo-plugin.xml | 48–55 | genealogy plugin purpose |
| E6 | Chem_mes | mes-plugins/mes-plugins-advanced-genealogy/src/main/java/com/qcadoo/mes/advancedGenealogy/AdvancedGenealogyService.java | 45–101 | createOrGetBatch/createBatch |
| E7 | Chem_mes | mes-plugins/mes-plugins-advanced-genealogy/src/main/resources/advancedGenealogy/locales/advancedGenealogy_en.properties | 88–94 | tree types, batch-block rules |
| E8 | Chem_mes | mes-plugins/mes-plugins-orders/src/main/resources/orders/locales/orders_en.properties | 58–64 | 7 order states |
| E9 | Chem_mes | mes-plugins/mes-plugins-orders/.../states/OrderStateValidationService.java | 44–62 | transition validation |
| E10 | Chem_mes | mes-plugins/mes-plugins-production-counting/.../ProductionCountingOrderStatesListenerService.java | 59–73 | completion gating |
| E11 | Chem_mes | mes-plugins/mes-plugins-production-counting/.../ProductionTrackingListenerService.java | 125–132 | batch/expiry enforcement |
| E12 | Chem_mes | mes-plugins/mes-plugins-production-counting/src/main/java/com/qcadoo/mes/productionCounting/hooks/ProductionTrackingHooks.java | 140 | batch auto-creation on tracking |
| E13 | Chem_mes | mes-plugins/mes-plugins-product-flow-thru-division/.../states/OrderStatesListenerServicePFTD.java | 293, 580–602 | quality rating flow; material availability gate |
| E14 | Chem_mes | mes-plugins/mes-plugins-cost-calculation/.../print/ProductsCostCalculationServiceImpl.java | 93–112 | cost roll-up |
| E15 | Chem_mes | mes-plugins/mes-plugins-production-counting/.../ProductionBalanceRepository.java | 1067–1078 | production balance SQL |
| E16 | Chem_mes | mes-plugins/mes-plugins-basic/src/main/resources/qcadoo-plugin.xml | 371–372 | qualityCard model registration |
| E17 | Chem_mes | mes-plugins/mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/resource.xml | 46–89 | resource fields incl. qualityRating, blockedForQualityControl |
| E18 | Chem_mes | mes-plugins/mes-plugins-basic/src/main/resources/basic/locales/basic_en.properties | 194–248, 1578–1579 | roles/groups; quality rating labels |
| E19 | Chem_mes | mes-plugins/mes-plugins-production-counting/src/main/resources/productionCounting/view/trackingsImport.xml | 27–30 | view-level defaultAuthorizationRole |
| E20 | Chem_mes | mes-plugins/mes-plugins-orders/src/main/resources/orders/view/ordersList.xml | 156–168 | ribbon accept action |
| E21 | Chem_mes | mes-plugins/mes-plugins-production-counting/src/main/resources/productionCounting/locales/productionCounting_en.properties | 392–411, 421–428 | tracking labels |
| E22 | Chem_mes | mes-plugins/mes-plugins-basic/src/main/resources/root-context.xml | 42–62 | Spring/Quartz wiring (CronTriggerBean) |
| E23 | Chem_mes | mes-plugins/mes-plugins-basic/src/main/java/com/qcadoo/mes/basic/constants/BasicConstants.java | 1–6 | version 1.4 branding |
| E24 | Chem_mes | mes-plugins/mes-plugins-deliveries/src/main/java/com/qcadoo/mes/deliveries/hooks/DeliveredProductHooks.java | 214 | supplier batch creation |
| E25 | Chem_erpnext | erpnext/hooks.py | 1–10, 68–73 | Frappe hooks/extension |
| E26 | Chem_erpnext | erpnext/manufacturing/doctype/bom/bom.py | 488–518, 958–978 | routing pull; process loss |
| E27 | Chem_erpnext | erpnext/manufacturing/doctype/job_card/job_card.py | 163–165, 577–600 | job card time logs |
| E28 | Chem_erpnext | erpnext/manufacturing/doctype/workstation/workstation.json | 91–99, 207, 213–224 | production_capacity, plant floor, permissions |
| E29 | Chem_erpnext | erpnext/manufacturing/doctype/workstation/workstation.py | 53–67 | workstation logic |
| E30 | Chem_erpnext | erpnext/manufacturing/doctype/manufacturing_settings/manufacturing_settings.json | 94–106 | backflush setting |
| E31 | Chem_erpnext | erpnext/stock/doctype/stock_entry/services/manufacturing.py | 384–406 | backflush strategies |
| E32 | Chem_erpnext | erpnext/stock/doctype/batch/batch.py | 124–137, 397–399 | batch mandatory; auto-create |
| E33 | Chem_erpnext | erpnext/manufacturing/doctype/work_order/test_work_order.py | 2492–2498 | capacity error test |
| E34 | Chem_erpnext | erpnext/stock/doctype/quality_inspection/quality_inspection.py | 265–293 | inspection engine |
| E35 | Chem_erpnext | erpnext/manufacturing/page/shop_floor/shop_floor.py | 168–216, 217–276 | in-process QI checklist/gate |
| E36 | Chem_erpnext | erpnext/manufacturing/page/shop_floor/shop_floor.js | 1027–1032 | UI QC gate |
| E37 | Chem_erpnext | erpnext/stock/doctype/item/item.py | 75, 149–150, 452–467 | valuation, batch flags, UoM/company validation |
| E38 | Chem_erpnext | erpnext/manufacturing/doctype/work_order/services/operations.py | 62–86 | operation costing |
| E39 | Chem_erpnext | erpnext/manufacturing/doctype/production_plan/production_plan.py | 402–404 | plan explosion |
| E40 | Chem_erpnext | erpnext/stock/report/serial_no_and_batch_traceability/serial_no_and_batch_traceability.py | 47–73 | traceability report |
| E41 | Chem_erpnext | erpnext/controllers/status_updater.py | 182–187 | status framework |
| E42 | VM_ofbiz-framework | applications/manufacturing/README.md | 1–13 | component claims |
| E43 | VM_ofbiz-framework | applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/jobshopmgt/ProductionRun.java | 1–40 | WorkEffort-based run |
| E44 | VM_ofbiz-framework | applications/manufacturing/src/main/groovy/org/apache/ofbiz/manufacturing/jobshopmgt/ShowProductionRun.groovy | 29–34 | PROD_ORDER_HEADER/TASK |
| E45 | VM_ofbiz-framework | applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/bom/BOMNode.java | 127–146 | BOM explosion |
| E46 | VM_ofbiz-framework | applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/jobshopmgt/ProductionRunServices.java | 97–139, 628–753, 874–887, 1220–1235, 1737–1812, 1952–1972, 2100–2116, 3076–3094 | state machine, costs, lot creation, BOM runs |
| E47 | VM_ofbiz-framework | applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/mrp/MrpServices.java | 62, 618 | MRP services |
| E48 | VM_ofbiz-framework | applications/manufacturing/src/main/java/org/apache/ofbiz/manufacturing/mrp/ProposedOrder.java | 1–30 | proposed orders |
| E49 | VM_ofbiz-framework | applications/datamodel/entitydef/product-entitymodel.xml | 1962–1968, 2419–2427 | Lot / InventoryItem entities |
| E50 | VM_ofbiz-framework | applications/product/template/inventory/ReceiveInventory.ftl | 473–497 | receiving accept/reject |
| E51 | VM_ofbiz-framework | applications/datamodel/data/demo/OrderDemoData.xml | 1696–1698 | HAZMAT feature usage |
| E52 | VM_ofbiz-framework | applications/product/webapp/facility/WEB-INF/controller.xml | 45–48 | request-level auth |
| E53 | VM_ofbiz-framework | applications/order/src/main/groovy/org/apache/ofbiz/order/entry/ShipSettings.groovy | 95–104 | multi-site facility/party |
| E54 | all three | repo-wide searches (ISA-88, Certificate of Analysis, SCADA/OPC-UA) | — | absence evidence for white-space capabilities |

*Line references are valid at refs: Chem_mes `master`, Chem_erpnext `develop`, VM_ofbiz-framework `trunk` as of 2026-07-28.*
