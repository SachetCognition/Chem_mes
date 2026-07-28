# Application Dossier — qcadoo MES / WMS Suite (`SachetCognition/Chem_mes`)

## 1. Overview & Method

| Item | Value |
|---|---|
| Repository | `SachetCognition/Chem_mes` |
| Branch analysed | `master` |
| HEAD commit analysed | `4f1ece36ee9584355c637669f3f6a2dd73f752a5` ("Merge branch 'dev'") |
| Application name (self-declared) | **qcadoo MES** — "an Internet application for production management targeted at small and medium companies. It combines the functions of large ERP systems, adapting it to the specific character of Small and Medium Companies." (`README.md`, lines 3–5) |
| Product version | Maven version `1.5-SNAPSHOT`, user-facing build version `3.1.16` (`pom.xml`, lines 15 and 44) |
| Licence | GNU Affero General Public License (`pom.xml`, lines 32–36; `LICENSE.txt`) |

### 1.1 How evidence was gathered

- Static reading of the repository at the commit above: Maven POMs, plugin descriptors (`qcadoo-plugin.xml`), XML model/view definitions, Java sources (state enums, `*StateChangeDescriber` classes, services, validators, hooks), PL/pgSQL schema dumps under `mes-application/src/main/resources/schema/`, localisation `.properties` files, and `git log` statistics.
- **No runtime testing** was performed for this dossier; all claims are grounded in source artefacts.
- Every material claim carries a file-path citation and a confidence label (**High** / **Medium** / **Low**). Capabilities with no code evidence are explicitly stated as *not evidenced*.
- For state machines, the per-entity `StateEnum` implementations (with `canChangeTo(...)` methods) and the `*StateChangeDescriber` classes in each plugin are treated as the authoritative source. Where an enum implements `canChangeTo`, both states **and** transitions are directly evidenced (High). Where an enum has no transition logic (e.g. `DocumentState`, `MasterOrderState`), states are High and transition arrows are inferred from surrounding service code and labelled Medium.

### 1.2 Limitations

- **Line-number citations are valid only at commit `4f1ece36ee9584355c637669f3f6a2dd73f752a5`.** Any later commit may shift line numbers.
- The qcadoo *framework* itself (`com.qcadoo:qcadoo-plugin`, `qcadoo-model`, `qcadoo-view`, `qcadoo-security`, version `1.5-SNAPSHOT`, resolved from an external Nexus) is **not** part of this repository; framework-level behaviour (ORM, view engine, security filter chain) is only evidenced here through its usage and dependency declarations (`pom.xml`, lines 52–101).
- The repository is the **Community version**; the README states that Gantt planning, warehouse material flow, maintenance planning, REST integration API and SCADA/ERP connectors are features of the **Commercial** version (`README.md`, lines 17–29) — yet this repo does contain gantt, material-flow and maintenance plugins, so the README feature split should be treated with caution (Medium).
- Some plugins (e.g. `mes-plugins-column-extension`, `mes-plugins-time-gaps-preview`) were surveyed only at descriptor level; deep behaviour of every one of the 55 plugins is out of scope.

---

## 2. Business Layer

### 2.1 Purpose

The suite is a **Manufacturing Execution System (MES) with an integrated Warehouse Management System (WMS)** built on the qcadoo plugin framework. Its own vocabulary (from model names and localisation files) centres on:

- **Products, Companies, Staff, Shifts, Workstations, Divisions, Production Lines** — master data (`mes-plugins-basic`) (High).
- **Technologies** — hierarchical trees of operations (Technology Operation Components) that define how a product is made (`mes-plugins-technologies`) (High).
- **Orders** (production orders), **Operational Tasks**, **Schedules** — planning and execution (`mes-plugins-orders`, `mes-plugins-production-scheduling`) (High).
- **Master Orders** and **Sales Plans** — customer-facing demand containers (`mes-plugins-master-orders`) (High).
- **Documents, Resources, Reservations, Storage Locations, Pallets, Stocktakings, Repackings** — warehouse stock and movements (`mes-plugins-material-flow`, `mes-plugins-material-flow-resources`) (High).
- **Batches and Tracking Records** — genealogy/traceability (`mes-plugins-advanced-genealogy`) (High).
- **Production Trackings, Production Balances, Anomalies** — production reporting and reconciliation (`mes-plugins-production-counting`, `mes-plugins-basic-production-counting`) (High).
- **Deliveries, Requests for Quotation, Offers, Negotiations** — inbound supply (`mes-plugins-deliveries`, `mes-plugins-supply-negotiations`) (High).
- **Maintenance Events, Planned Events, Tools, Machine Parts, Source Costs** — maintenance/CMMS (`mes-plugins-cmms-machine-parts`) (High).
- **Cost Norms and Cost Calculations** — product/operation costing (`mes-plugins-cost-norms-*`, `mes-plugins-cost-calculation`) (High).

For a chemical manufacturer the decisive characteristics evidenced in code are: batch-level resource identity with expiration dates, FEFO/FIFO/LIFO/LEFO picking, reservation locking, batch genealogy, and formal two-phase (draft→accepted) warehouse documents (see §3).

### 2.2 Personas / roles (shipped security model)

The security model is qcadoo's Spring-Security-based role system. The application ships:

- A **role hierarchy**: `ROLE_SUPERADMIN > ROLE_ADMIN`, `ROLE_ADMIN > ROLE_USER` (`mes-application/src/main/resources/security.properties`, lines 25–26) (High).
- **151 fine-grained functional role declarations** across plugin descriptors (`<security:role identifier="ROLE_..."/>` in `qcadoo-plugin.xml` files; count via repo-wide search) (High).
- SQL helper functions to build user **groups** and attach roles: `add_group(...)`, `add_group_role(...)`, `add_role(...)` (`mes-application/src/main/resources/schema/mes_db_en.sql`, lines 45, 67, 170) (High).

Representative persona-shaped role clusters (all declared in plugin `qcadoo-plugin.xml` descriptors; High):

| Persona (interpretive) | Shipped roles (examples) | Source |
|---|---|---|
| Warehouse operator / manager | `ROLE_MATERIAL_FLOW`, `ROLE_DOCUMENTS_STATES_ACCEPT`, `ROLE_DOCUMENT_POSITIONS`, `ROLE_DOCUMENTS_CORRECTIONS_MIN_STATES`, `ROLE_WAREHOUSE_STATES` | `mes-plugins-material-flow*/src/main/resources/qcadoo-plugin.xml` |
| Buyer / supply planner | `ROLE_DELIVERIES`, `ROLE_DELIVERIES_EDIT`, `ROLE_DELIVERIES_PRICE`, `ROLE_DELIVERIES_STATES_ACCEPT/APPROVE/DECLINE`, `ROLE_NEGOTIATIONS`, `ROLE_OFFERS`, `ROLE_REQUIREMENTS` | `mes-plugins-deliveries`, `mes-plugins-supply-negotiations` descriptors |
| Maintenance technician / planner | `ROLE_MAINTENANCE`, `ROLE_EVENTS`, `ROLE_EVENTS_ADD_FAILURE/ISSUE/PROPOSAL`, `ROLE_EVENTS_START/STOP/CLOSE/REVOKE/PLAN/ACCEPT`, `ROLE_CMMS_SCHEDULER_FULL_EDIT/PART_EDIT/PREVIEW`, `ROLE_MACHINE_PARTS`, `ROLE_FAULT_TYPES` | `mes-plugins-cmms-machine-parts/src/main/resources/qcadoo-plugin.xml` |
| Technologist | `ROLE_TECHNOLOGIES`, `ROLE_TECHNOLOGIES_ADVANCED` | `mes-plugins-basic/src/main/resources/qcadoo-plugin.xml`, lines 99–100 |
| Production planner / shop-floor | `ROLE_OPERATIONAL_TASKS`, `ROLE_OPERATIONAL_TASKS_GANTT_VIEW/EDIT/RECALCULATE`, `ROLE_ORDERS_GANTT_VIEW/EDIT`, `ROLE_ORDERS_TRACKING`, `ROLE_ASSIGNMENT_TO_SHIFT`, `ROLE_DASHBOARD_KANBAN*` | orders / scheduling / dashboard plugin descriptors |
| Quality / traceability | `ROLE_ADVANCED_GENEALOGY`, `ROLE_BATCHES`, `ROLE_GENEALOGY` | `mes-plugins-advanced-genealogy` descriptor |
| Cost accountant | `ROLE_CALCULATIONS`, `ROLE_PRODUCT_COSTS` | cost plugins / basic descriptor |
| HR / payroll adjacent | `ROLE_STAFF_WAGES`, `ROLE_CREW` | `mes-plugins-basic`, `mes-plugins-wage-groups` descriptors |
| System administrator | `ROLE_SUPERADMIN`, `ROLE_ADMIN`, `ROLE_PARAMETERS`, `ROLE_ARCHIVING`, `ROLE_LOGS`, `ROLE_EMAIL_PARAMETERS` | `security.properties`; plugin descriptors |

The granularity is notable: state-transition-level roles exist (e.g. separate roles for **accepting**, **approving** and **declining** a Delivery; separate roles for starting, stopping, planning, revoking and closing Maintenance Events) — the shipped design assumes segregation of duties at the level of individual lifecycle actions (High).

### 2.3 Business object model

Key entities and relationships across plugins (all from XML model definitions; High unless noted):

```mermaid
flowchart LR
  subgraph basic["mes-plugins-basic"]
    Product
    Company
    Staff
    Workstation
    Shift
    ProductionLine["ProductionLine (mes-plugins-production-lines)"]
  end

  subgraph technologies["mes-plugins-technologies"]
    Technology
    TOC["TechnologyOperationComponent (tree node)"]
    Operation
    OPIC["OperationProductInComponent"]
    OPOC["OperationProductOutComponent"]
  end

  subgraph orders["mes-plugins-orders"]
    Order["Order (production order)"]
    OperationalTask
    Schedule
    OrderPack
  end

  subgraph masterorders["mes-plugins-master-orders"]
    MasterOrder
    SalesPlan
  end

  subgraph mfr["mes-plugins-material-flow-resources"]
    Document["Document (receipt/release/transfer)"]
    Position
    Resource
    Reservation
    StorageLocation
    Stocktaking
    Repacking
  end

  subgraph genealogy["mes-plugins-advanced-genealogy"]
    Batch
    TrackingRecord
  end

  subgraph counting["mes-plugins-production-counting"]
    ProductionTracking
  end

  subgraph deliveries["mes-plugins-deliveries / supply-negotiations"]
    Delivery
    RFQ["RequestForQuotation"]
    Offer
    Negotiation
  end

  subgraph cmms["mes-plugins-cmms-machine-parts"]
    MaintenanceEvent
    PlannedEvent
    Tool
  end

  Technology -->|"tree of"| TOC
  TOC -->|"belongsTo parent (self)"| TOC
  TOC --> Operation
  TOC --> OPIC
  TOC --> OPOC
  Order -->|"belongsTo technology"| Technology
  Order --> ProductionLine
  Order -->|"product"| Product
  MasterOrder -->|"generates"| Order
  SalesPlan --> MasterOrder
  Schedule --> OperationalTask
  OperationalTask --> Order
  OrderPack --> Order
  Document -->|"hasMany"| Position
  Position -->|"belongsTo"| Resource
  Resource -->|"belongsTo product"| Product
  Resource -->|"belongsTo batch"| Batch
  Resource -->|"belongsTo storageLocation"| StorageLocation
  Resource -->|"hasMany reservations"| Reservation
  Reservation -->|"belongsTo position"| Position
  Batch --> Product
  TrackingRecord --> Batch
  ProductionTracking --> Order
  Delivery -->|"orderedProducts / deliveredProducts"| Product
  Negotiation --> RFQ
  RFQ --> Offer
  Offer --> Delivery
  MaintenanceEvent --> Workstation
  PlannedEvent --> Workstation
  MaintenanceEvent --> Tool
```

Selected relationship evidence:

- `Resource` belongs to `location`, `product`, `batch` (plugin `advancedGenealogy`), `storageLocation`, `palletNumber`; has many `positions`, `reservations` (cascade delete), `resourceAttributeValues`, `repackingPositions` (`mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/resource.xml`, lines 34–92) (High).
- `Reservation` requires `location`, `product`, `quantity`, and links to `position` and `resource` (`.../model/reservation.xml`, lines 31–36) (High).
- `TechnologyOperationComponent` is a self-referencing tree node: `belongsTo name="parent" model="technologyOperationComponent"` plus `priority scope="parent"` and hasMany child collections joined by `parent` (`mes-plugins-technologies/src/main/resources/technologies/model/technologyOperationComponent.xml`, lines 34–39) (High).
- Cross-plugin references are declared with an explicit `plugin=` attribute (e.g. `<belongsTo name="batch" model="batch" plugin="advancedGenealogy"/>`), demonstrating the model-level plugin composition mechanism (`resource.xml`, line 47) (High).

### 2.4 Business consequences of the design

- **Lifecycle-first governance.** Every core business object is a state machine with per-transition role gating and a persisted `*StateChange` audit entity (e.g. `documentStateChange.xml`, `technologyStateChange.xml`, `maintenanceEventStateChange.xml`, `stocktakingStateChange.xml` model files exist in the respective plugins). Business consequence: strong process discipline and auditability, at the cost of many manual approval steps (High).
- **Stock is batch-native.** A `Resource` is an individual, batch-linked, expiration-dated lot at a storage location — not an aggregate quantity. Consequence: full lot traceability and FEFO capability out of the box, which fits shelf-life-controlled chemical inventory (High).
- **Demand and execution are decoupled.** `MasterOrder`/`SalesPlan` (demand) generate `Order`s (execution), which in turn drive warehouse issues, production tracking and balancing. Consequence: the same production engine serves make-to-order and plan-driven modes (High for the entities; Medium for the interpretive framing).
- **Deep parameterisation.** Warehouse behaviour (picking algorithm, `draftMakesReservation`), order workflows and document flows are governed by location- and global-parameters rather than code changes (`LocationFieldsMFR.java`, line 34; `documentPositionParameters.xml`) (High).

---

## 3. Functional Layer

### 3.1 Capability map

| # | Capability (app vocabulary) | Plugin(s) | Key code evidence | Confidence |
|---|---|---|---|---|
| 1 | Master data: products, product families, companies, staff, shifts, workstations, divisions, attributes | `mes-plugins-basic` | model XMLs under `mes-plugins-basic/src/main/resources/basic/model/`; roles `ROLE_PRODUCTS`, `ROLE_PRODUCT_FAMILIES` (`qcadoo-plugin.xml`, lines 79–80) | High |
| 2 | Technology (routing/BOM tree) definition with state lifecycle | `mes-plugins-technologies` | `technology.xml`, `technologyOperationComponent.xml`, `TechnologyState.java` | High |
| 3 | Production order management with 7-state lifecycle | `mes-plugins-orders` | `OrderState.java`, `OrderStateChangeDescriber.java`, `OrderStateValidationService.java` | High |
| 4 | Operational tasks and order packs | `mes-plugins-orders` | `OperationalTaskState.java`, `OrderPackState.java` | High |
| 5 | Master (sales) orders and sales plans | `mes-plugins-master-orders` | `MasterOrderState.java`, `SalesPlanState.java` | High |
| 6 | Warehouse documents (Receipt, Internal inbound/outbound, Release, Transfer) with draft/accepted flow | `mes-plugins-material-flow-resources` | `DocumentType.java` (lines 33–34), `DocumentState.java` (line 33), `ResourceManagementServiceImpl.createResources` (line 119) | High |
| 7 | Resource (lot) management: batch, expiration date, pallet, storage location, conversions | `mes-plugins-material-flow-resources` | `resource.xml` lines 46–65; `ResourceFields.java` lines 48–56 | High |
| 8 | Automatic picking by FEFO / FIFO / LIFO / LEFO per warehouse | `mes-plugins-material-flow-resources` | `WarehouseMethodOfDisposalService.java` lines 26–32; `ResourceManagementServiceImpl.java` lines 1015–1024 | High |
| 9 | Stock reservations, incl. "draft makes reservation" mode | `mes-plugins-material-flow-resources` | `ReservationsService.java` line 68; `LocationValidators.java` lines 56–61 | High |
| 10 | Stocktaking and repacking with approval lifecycles | `mes-plugins-material-flow-resources` | `StocktakingState.java`, `RepackingState.java` | High |
| 11 | Batch genealogy: batches, tracking records, blocking | `mes-plugins-advanced-genealogy` | `BatchState.java`, `TrackingRecordState.java`, `batch.xml`, `trackingRecord.xml` | High |
| 12 | Production tracking (reporting) with accept/correct cycle | `mes-plugins-production-counting` | `ProductionTrackingState.java` | High |
| 13 | Production balancing / basic production counting | `mes-plugins-production-counting`, `mes-plugins-basic-production-counting` | plugin modules present; model/view resources under each plugin | High (existence) / Medium (depth) |
| 14 | Deliveries (inbound) with 7-state approval flow | `mes-plugins-deliveries` | `DeliveryState.java` lines 29–79 | High |
| 15 | Supply negotiations: RFQ → Offer → Negotiation | `mes-plugins-supply-negotiations` | `RequestForQuotationState.java`, `OfferState.java`, `NegotiationState.java` | High |
| 16 | Minimum-stock-driven delivery proposals | `mes-plugins-deliveries-min-state`, `mes-plugins-warehouse-minimal-state` | plugin modules present | Medium (existence-level evidence only) |
| 17 | Maintenance: failures/issues/proposals (reactive) and planned events (proactive), tools, machine parts | `mes-plugins-cmms-machine-parts` | `MaintenanceEventState.java`, `PlannedEventState.java`, `MaintenanceEventType.java` line 29 | High |
| 18 | Costing: cost norms for products/operations/materials, cost calculation, labour cost | `mes-plugins-cost-*`, `mes-plugins-cost-calculation`, `mes-plugins-avg-labor-cost-calc-for-order` | `costCalculation.xml`, `standardLaborCost.xml`, `componentCost.xml` model files | High (existence) / Medium (formula depth not audited) |
| 19 | Scheduling: order realisation time, production-line schedules, Gantt views | `mes-plugins-production-scheduling`, `mes-plugins-gantt-for-operation`, `mes-plugins-gantt-for-shifts` | `OrderRealizationTimeServiceImpl.java`, `ProductionSchedulingService.java`, `ScheduleState.java`; Gantt roles `ROLE_ORDERS_GANTT_VIEW/EDIT` | High |
| 20 | Shift assignment with correction cycle | `mes-plugins-assignment-to-shift` | `AssignmentToShiftState.java` | High |
| 21 | Time & piecework norms (TPZ/TJ), line changeovers | `mes-plugins-time-norms-for-operations`, `mes-plugins-line-changeover-norms*` | plugin modules present | Medium |
| 22 | Work plans (printable shop paperwork), material requirements | `mes-plugins-work-plans`, `mes-plugins-material-requirements`, `mes-plugins-material-requirement-coverage-for-order` | plugin modules present | Medium |
| 23 | Warehouse issue of materials to production | `mes-plugins-product-flow-thru-division` | `WarehouseIssueState.java` | High |
| 24 | Subcontracting (technologies, deliveries, order supplies, production counting) | `mes-plugins-tech-subcontr*`, `mes-plugins-tech-subcontracting` | 6 plugin modules present | Medium |
| 25 | Email notifications | `mes-plugins-email-notifications` | plugin module; role `ROLE_EMAIL_PARAMETERS` | Medium |
| 26 | Order-completion archiving to `arch_` tables | `mes-application` schema | `mes_db_en.sql` lines 292–300 (`archive(_rows)`), lines 23–35 (`add_archived_column`) | High |
| 27 | Deviation cause reporting, stoppages | `mes-plugins-deviation-causes-reporting`, `mes-plugins-stoppage` | plugin modules present | Medium |

**Not evidenced** in this repository (stated per evidence rules): finance/general ledger, invoicing, HR payroll execution (only wage *groups*/staff *wages* master data exist), outbound sales logistics/shipping to customers, CRM, quality-inspection plans (beyond batch blocking and stocktaking), REST/ERP integration API (README assigns REST API to the commercial version, `README.md` line 27), and any regulatory (e.g. GHS/REACH) chemical-compliance features.

### 3.2 State machines (core lifecycles)

All state sets below are read directly from the `StateEnum` classes; unless noted, transitions are also directly evidenced by `canChangeTo(...)` bodies (High/High). The `mes-plugins-states` framework (`AbstractStateChangeDescriber`, `StateEnum`) provides the machinery; each `*StateChangeDescriber` binds an entity to its `*StateChange` audit model.

#### 3.2.1 Order (production order) — `OrderState.java`, lines 33–81

Localised labels (EN): Pending, Accepted, In Progress, Completed, Declined, Interrupted, Abandoned (`orders_en.properties`, lines 58–64).

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> ACCEPTED
    PENDING --> IN_PROGRESS
    PENDING --> DECLINED
    ACCEPTED --> IN_PROGRESS
    ACCEPTED --> DECLINED
    IN_PROGRESS --> COMPLETED
    IN_PROGRESS --> INTERRUPTED
    IN_PROGRESS --> ABANDONED
    INTERRUPTED --> IN_PROGRESS
    INTERRUPTED --> ABANDONED
    COMPLETED --> [*]
    DECLINED --> [*]
    ABANDONED --> [*]
```

Gating logic: accepting requires `dateTo`, `dateFrom`, `productionLine`, `technology`; starting requires dates + technology; completing requires dates + `doneQuantity` and (unless a specific plugin is enabled) `doneQuantity > 0` (`OrderStateValidationService.java`, lines 44–61) (High).

#### 3.2.2 Technology — `TechnologyState.java`, lines 33–69

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> ACCEPTED
    DRAFT --> DECLINED
    DRAFT --> CHECKED
    CHECKED --> ACCEPTED
    CHECKED --> DRAFT
    CHECKED --> DECLINED
    ACCEPTED --> OUTDATED
    DECLINED --> [*]
    OUTDATED --> [*]
```

#### 3.2.3 Warehouse Document — `DocumentState.java`, line 33 (states High; arrows Medium — no `canChangeTo`, transition inferred from `ResourceManagementServiceImpl.createResources` being invoked on acceptance)

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> ACCEPTED : accept (creates/consumes Resources)
    ACCEPTED --> [*]
```

Document types: `01receipt`, `02internalInbound`, `03internalOutbound`, `04release`, `05transfer` (`DocumentType.java`, lines 33–34) (High).

#### 3.2.4 Delivery — `DeliveryState.java`, lines 31–79

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PREPARED
    DRAFT --> APPROVED
    DRAFT --> DECLINED
    PREPARED --> DURING_CORRECTION
    PREPARED --> APPROVED
    PREPARED --> DECLINED
    DURING_CORRECTION --> APPROVED
    DURING_CORRECTION --> DECLINED
    APPROVED --> RECEIVED
    APPROVED --> DECLINED
    APPROVED --> DURING_CORRECTION
    APPROVED --> ACCEPTED
    ACCEPTED --> RECEIVED
    RECEIVED --> [*]
    DECLINED --> [*]
```

Localised labels (EN): Draft, Prepared order, Correct order, Declined, Approved, Received, Accepted (`deliveries_en.properties`, lines 35–41) (High).

#### 3.2.5 Maintenance Event (reactive) — `MaintenanceEventState.java`, lines 33–89

Event types: `01failure`, `02issue`, `03proposal` (`MaintenanceEventType.java`, line 29).

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> IN_PROGRESS
    NEW --> PLANNED
    NEW --> REVOKED
    IN_PROGRESS --> EDITED
    IN_PROGRESS --> PLANNED
    IN_PROGRESS --> REVOKED
    EDITED --> ACCEPTED
    EDITED --> IN_PROGRESS
    EDITED --> CLOSED
    ACCEPTED --> CLOSED
    CLOSED --> [*]
    REVOKED --> [*]
    PLANNED --> [*]
```

#### 3.2.6 Planned Event (proactive maintenance) — `PlannedEventState.java`, lines 33–96

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> IN_PLAN
    NEW --> PLANNED
    NEW --> CANCELED
    IN_PLAN --> PLANNED
    IN_PLAN --> CANCELED
    PLANNED --> IN_PLAN
    PLANNED --> IN_REALIZATION
    PLANNED --> CANCELED
    IN_REALIZATION --> IN_EDITING
    IN_REALIZATION --> CANCELED
    IN_EDITING --> REALIZED
    IN_EDITING --> ACCEPTED
    IN_EDITING --> IN_REALIZATION
    ACCEPTED --> REALIZED
    REALIZED --> [*]
    CANCELED --> [*]
```

#### 3.2.7 Master Order — `MasterOrderState.java`, line 32 (states High; arrows Medium — enum defines no `canChangeTo`; ordering inferred from the numeric state prefixes `01new` … `04declined`)

```mermaid
stateDiagram-v2
    [*] --> NEW
    NEW --> IN_EXECUTION
    NEW --> DECLINED
    IN_EXECUTION --> COMPLETED
    IN_EXECUTION --> DECLINED
    COMPLETED --> [*]
    DECLINED --> [*]
```

#### 3.2.8 Production Tracking — `ProductionTrackingState.java`, lines 31–65

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> PENDING
    DRAFT --> ACCEPTED
    DRAFT --> DECLINED
    PENDING --> ACCEPTED
    PENDING --> DRAFT
    ACCEPTED --> CORRECTED
    CORRECTED --> ACCEPTED
    DECLINED --> [*]
```

#### 3.2.9 Genealogy Batch and Tracking Record — `BatchState.java` lines 31–44; `TrackingRecordState.java` lines 31–65

```mermaid
stateDiagram-v2
    state Batch {
        [*] --> TRACKED
        TRACKED --> BLOCKED
        BLOCKED --> TRACKED
    }
    state TrackingRecord {
        [*] --> DRAFT
        DRAFT --> ACCEPTED
        DRAFT --> DECLINED
        ACCEPTED --> CORRECTED
        ACCEPTED --> DECLINED
        CORRECTED --> ACCEPTED
        CORRECTED --> DECLINED
        DECLINED --> [*]
    }
```

#### 3.2.10 Supply negotiation chain — `RequestForQuotationState.java` / `OfferState.java` (both lines 31–51) and `NegotiationState.java` (lines 31–58)

```mermaid
stateDiagram-v2
    state RequestForQuotation_and_Offer {
        [*] --> DRAFT
        DRAFT --> ACCEPTED
        DRAFT --> DECLINED
        ACCEPTED --> DECLINED
        DECLINED --> [*]
    }
    state Negotiation {
        [*] --> DRAFT2 : DRAFT
        DRAFT2 --> GENERATED_REQUESTS
        DRAFT2 --> DECLINED2 : DECLINED
        GENERATED_REQUESTS --> COMPLETED
        GENERATED_REQUESTS --> DECLINED2
        COMPLETED --> [*]
        DECLINED2 --> [*]
    }
```

#### 3.2.11 Other evidenced lifecycles (states and transitions High)

| Entity | States (transitions) | Source |
|---|---|---|
| Operational Task | PENDING → STARTED/REJECTED; STARTED → FINISHED/REJECTED | `OperationalTaskState.java` |
| Schedule | DRAFT → APPROVED/REJECTED; APPROVED → REJECTED | `ScheduleState.java` |
| Order Pack | PENDING → DURING_PRODUCTION → FINISHED_PRODUCTION | `OrderPackState.java` |
| Sales Plan | DRAFT → REJECTED/COMPLETED | `SalesPlanState.java` |
| Warehouse Issue | DRAFT → IN_PROGRESS/DISCARD; IN_PROGRESS → COMPLETED (or stays IN_PROGRESS) | `WarehouseIssueState.java`, lines 31–56 |
| Stocktaking | DRAFT → IN_PROGRESS/REJECTED; IN_PROGRESS → FINALIZED/REJECTED; FINALIZED → FINISHED/REJECTED | `StocktakingState.java` |
| Repacking | DRAFT → ACCEPTED/REJECTED | `RepackingState.java` |
| Assignment To Shift | DRAFT → ACCEPTED → DURING_CORRECTION → CORRECTED → DURING_CORRECTION… | `AssignmentToShiftState.java` |
| Workstation | STOPPED ↔ LAUNCHED | `technologies/.../WorkstationState.java`, lines 7–21 |

### 3.3 Key business rules and gating logic (selection)

1. **Order state prerequisites** — see §3.2.1 (`OrderStateValidationService`, lines 44–61) (High).
2. **Warehouse picking algorithm per warehouse.** Each location carries an `algorithm` field; document acceptance selects resources by FEFO (`min(expirationdate)`), FIFO (`min(time)`), LEFO (`max(expirationdate)`) or LIFO (`max(time)`) (`WarehouseMethodOfDisposalService.java`, lines 23–36; `ResourceManagementServiceImpl.java`, lines 1015–1024 and 1207–1216) (High).
3. **Draft-makes-reservation.** If a warehouse has `draftMakesReservation = true`, saving a draft outbound document position creates a `Reservation` locking stock (`ReservationsService.java`, lines 66–68). The flag cannot be flipped while draft documents exist for the location (`LocationValidators.java`, lines 56–61) (High).
4. **Document acceptance creates/consumes resources.** `ResourceManagementServiceImpl.createResources(document)` dispatches by document type — receipts/internal inbound create `Resource` rows; releases/outbound consume them per the algorithm (`ResourceManagementServiceImpl.java`, lines 119–135 and onward) (High).
5. **Batch blocking gates usage.** A Batch can be toggled TRACKED ↔ BLOCKED (`BatchState.java`, lines 31–44); blocked batches are the mechanism for quarantining suspect lots (states High; downstream enforcement not fully audited — Medium).
6. **Two-tier maintenance flow.** Reactive `MaintenanceEvent` (failure/issue/proposal) can be promoted to PLANNED, feeding the proactive `PlannedEvent` cycle with plan/realization/acceptance stages and role-gated actions (`ROLE_EVENTS_PLAN`, `ROLE_EVENTS_ACCEPT`, …) (High).
7. **Deliveries approval ladder with per-transition roles** (`ROLE_DELIVERIES_STATES_ACCEPT/APPROVE/DECLINE/OTHER`) (High).
8. **Archiving is an explicit, chunked batch process**: `archive(_rows)` executes `archive_data`, `remove_archived_data`, `mark_as_archived` (`mes_db_en.sql`, lines 292–300); `archive_connected_tables_all` walks `arch_masterorders_masterorder`, `arch_orders_order`, `arch_productioncounting_productiontracking`, etc. (lines 333–512) (High).

---

## 4. Technical Layer

### 4.1 Languages, frameworks, versions

| Aspect | Evidence | Confidence |
|---|---|---|
| Java **1.8** | `pom.xml` lines 127–129 (`<source>1.8</source><target>1.8</target><complianceLevel>1.8</complianceLevel>` in aspectj-maven-plugin config) | High |
| qcadoo framework **1.5-SNAPSHOT** (plugin, model, view, security, localization, report modules) | `pom.xml` lines 15, 45, 52–101 | High |
| User-facing build **3.1.16** | `pom.xml` line 44 (`qcadoo.buildVersionForUser`) | High |
| Spring Framework + Spring Security (AspectJ-woven) | `pom.xml` lines 130–140 (`spring-aspects`, `spring-security-aspects` aspect libraries); exact Spring version is inherited from the external `qcadoo-super-pom` and is **not evidenced in this repo** | High (usage) / Low (version) |
| PostgreSQL persistence | `mes-application/conf/tomcat/db.properties` lines 1–2 (`org.postgresql.Driver`, `jdbc:postgresql:mes`) | High |
| Apache Tomcat packaging | `mes-application/pom.xml` `tomcat` profile; root `pom.xml` line 48 (`<profile.name>tomcat</profile.name>`) | High |
| Frontend: qcadoo XML views + JS (AngularJS/jqGrid assets in plugin `view`/`public` resources) | e.g. view XMLs under each plugin's `src/main/resources/*/view/` | High (XML views) / Medium (JS framework specifics) |
| Licence AGPL-3 | `pom.xml` lines 32–36 | High |

### 4.2 Architecture — plugin model

- The application is a **composition of 55 plugin modules** under `mes-plugins/` plus the `mes-application` assembly (module list in `mes-plugins/pom.xml`; directory census at HEAD) (High).
- Each plugin has a **`qcadoo-plugin.xml` descriptor** declaring its models, views, menu items, localisation bundles and security roles (e.g. `mes-plugins-basic/src/main/resources/qcadoo-plugin.xml`, lines 75–101) (High).
- **Entities are defined declaratively in XML** (`<model>` files with `<fields>`, `<hooks>`, validators); Java constant classes (`*Fields`) mirror field names, and services access entities generically via `DataDefinitionService`/`Entity` (e.g. `reservation.xml` lines 30–42 with `ReservationHooks` onSave/onCopy) (High).
- **Cross-plugin extension**: models reference other plugins' models with `plugin=` attributes; plugins can be optional and code checks `PluginUtils.isEnabled("...")` at runtime (`OrderStateValidationService.java`, line 59) (High).
- The **states framework** (`mes-plugins-states`) supplies `StateEnum`, `AbstractStateChangeDescriber`, state-change phases and message holders; each domain plugin contributes a describer binding entity + `*StateChange` model (e.g. `OrderStateChangeDescriber.java`, `TechnologyStateChangeDescriber.java`, `DeliveryStateChangeDescriber.java` — 20+ describers repo-wide) (High).

### 4.3 Persistence

- PostgreSQL with **full schema dumps per language/edition**: `mes_db_en.sql`, `mes_db_pl.sql`, `mes_db_cn.sql`, `mes_db_fr.sql`, plus `wms_db_*` and `aps_db_*` variants (`mes-application/src/main/resources/schema/`); the EN dump is ~70k lines (High).
- Heavy use of **PL/pgSQL functions** for setup and maintenance: `add_group`, `add_group_role`, `add_role`, `add_sequences`, `add_view_item` (`mes_db_en.sql`, lines 45–269) (High).
- **`arch_` archiving subsystem**: `add_archived_column()` adds an `archived boolean` to every `arch_*` table (lines 23–35); `archive(_rows)` orchestrates `archive_data` → `remove_archived_data` → `mark_as_archived` (lines 292–300); `archive_connected_tables_all()` iterates master orders, orders, order state changes, production trackings, anomalies, repair orders, etc. (lines 333–512). A dedicated `ROLE_ARCHIVING` exists (High).
- Numerous read-model **`*Dto` XML models** (e.g. `documentDto.xml`, `resourceStockDto.xml`, `palletStorageStateDto.xml`) backed by database views for grid performance (High for existence; Medium for the view-backing generalisation).

### 4.4 Extensibility model

- New capability = new plugin module: descriptor + XML models + XML views + Java hooks/listeners/services + localisation bundles. The 6 `tech-subcontr*` plugins and `column-extension` plugin illustrate layered feature composition over base plugins (High).
- Field-level extension of other plugins' models and menu contributions are done in descriptors; optional-dependency behaviour via `PluginUtils.isEnabled` (High).

### 4.5 Test coverage signals

- **210 `*Test.java` files** among ~3,160 non-generated Java sources (~6–7% file ratio) at HEAD (repo census) (High for counts; interpretation Medium).
- Tests are concentrated in older core plugins (states framework has its own `MockStateChangeDescriber`, `TestState` fixtures); no integration/end-to-end test harness is present in the repo (High).
- `mvn test` is the blueprint-documented test path; CI configuration is **not present** in the repository (no `.github/workflows`, no `Jenkinsfile` at HEAD), though the last commit author is `jenkins`, implying external CI (Medium).

### 4.6 Maintenance activity (git signals)

Commits per year (from `git log`, full history): 2010: 2,069 · 2011: 3,162 · 2012: 2,407 · 2013: 1,225 · 2014: 771 · 2015: 1,000 · 2016: 1,340 · 2017: 1,242 · 2018: 415 · 2019: 452 · 2020: 664 · 2021: 686 · 2022: 646 · 2023: 579 · 2024: 416 · 2025: 340 · 2026 (to date): 149 (High).

- Last commit at HEAD: `2026-07-13`, author `jenkins`, "Merge branch 'dev'"; preceding commits bump the schema to 3.1.16 (High).
- Interpretation: a mature (16-year) codebase in steady maintenance mode (~300–650 commits/year over the last five full years), still actively released (Medium).

---

## 5. Non-Functional Snapshot

| Dimension | Findings | Confidence |
|---|---|---|
| **Security / role model** | Spring-Security-based; 3-tier hierarchy (SUPERADMIN > ADMIN > USER, `security.properties` lines 25–26) plus 151 declared functional roles, many at individual state-transition granularity (§2.2). Group/role provisioning via PL/pgSQL helpers. | High |
| **Auditability** | Every state-managed entity persists a `*StateChange` record (dedicated XML models such as `documentStateChange.xml`, `orderstatechange` tables appear in the archive walker, `mes_db_en.sql` line 444). Resource corrections keep before/after attribute value snapshots (`resourceAttributeValueBeforeCorrection.xml` / `...AfterCorrection.xml`). | High |
| **Scalability signals** | Single-database, single-WAR Tomcat deployment; DTO/view read models for grids; explicit chunked archiving (`archive(_rows)`) to keep operational tables lean — a design that anticipates data growth rather than horizontal scaling. No clustering/queueing infrastructure evidenced. | High (evidence) / Medium (interpretation) |
| **Technical health / age** | Java 8 + snapshot dependency on qcadoo 1.5-SNAPSHOT from a vendor Nexus; AspectJ compile-time weaving; XML-defined models/views. Codebase dates from 2010; active but conservative maintenance. Dependency on an external snapshot repository is a supply-chain/reproducibility risk. | High (facts) / Medium (risk framing) |
| **Localisation** | Localisation bundles per plugin (`*_en.properties`, `_pl`, `_cn`, `_fr` variants; per-language DB dumps), Polish-first product with full EN vocabulary. | High |
| **Deployment** | Tomcat archive assembled by `mes-application` (`-Ptomcat` profile); DB creds in flat `db.properties` per environment (`conf/dev`, `conf/prod`, `conf/tomcat`, …). | High |

---

## 6. Evidence Index

| # | File path | Lines | Symbol | What it proves | Confidence |
|---|---|---|---|---|---|
| 1 | `README.md` | 3–5 | — | Self-declared product identity and target market | High |
| 2 | `README.md` | 17–29 | — | Community vs Commercial feature split (REST API, SaaS commercial-only) | High |
| 3 | `pom.xml` | 15 | `<version>` | Maven version 1.5-SNAPSHOT | High |
| 4 | `pom.xml` | 32–36 | `<licenses>` | AGPL licence | High |
| 5 | `pom.xml` | 44 | `qcadoo.buildVersionForUser` | User-facing build 3.1.16 | High |
| 6 | `pom.xml` | 52–101 | `<dependencies>` | qcadoo framework module dependencies (plugin, localization, security, view, report, user/menu management) | High |
| 7 | `pom.xml` | 127–140 | aspectj-maven-plugin config | Java 1.8 source/target; Spring + Spring Security aspect weaving | High |
| 8 | `mes-application/conf/tomcat/db.properties` | 1–2 | `dbDriverClass`, `dbJdbcUrl` | PostgreSQL persistence (`jdbc:postgresql:mes`) | High |
| 9 | `mes-application/src/main/resources/security.properties` | 25–26 | `rolesHierarchy` | SUPERADMIN > ADMIN > USER hierarchy | High |
| 10 | `mes-plugins/mes-plugins-basic/src/main/resources/qcadoo-plugin.xml` | 75–101 | `<security:role>` | Role declarations in plugin descriptor (products, company, technologies, maintenance, parameters…) | High |
| 11 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/constants/OrderState.java` | 31–81 | `OrderState` | Order states and allowed transitions | High |
| 12 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/OrderStateValidationService.java` | 44–61 | `validationOnAccepted/InProgress/Completed` | Field prerequisites per order transition; `doneQuantity > 0` rule; `PluginUtils.isEnabled` optional-plugin check | High |
| 13 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/constants/OrderStateChangeDescriber.java` | whole file | `OrderStateChangeDescriber` | Order bound to states framework + `orderStateChange` audit model | High |
| 14 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/constants/OperationalTaskState.java` | 6–39 | `OperationalTaskState` | Operational task lifecycle | High |
| 15 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/constants/ScheduleState.java` | 6–28 | `ScheduleState` | Schedule lifecycle | High |
| 16 | `mes-plugins/mes-plugins-orders/src/main/java/com/qcadoo/mes/orders/states/constants/OrderPackState.java` | 6–30 | `OrderPackState` | Order pack lifecycle | High |
| 17 | `mes-plugins/mes-plugins-technologies/src/main/java/com/qcadoo/mes/technologies/states/constants/TechnologyState.java` | 31–69 | `TechnologyState` | Technology states and transitions (incl. CHECKED) | High |
| 18 | `mes-plugins/mes-plugins-technologies/src/main/resources/technologies/model/technologyOperationComponent.xml` | 34–59 | `technologyOperationComponent` | Self-referencing operation tree (TOC), in/out product components, per-parent priority | High |
| 19 | `mes-plugins/mes-plugins-technologies/src/main/java/com/qcadoo/mes/technologies/states/constants/WorkstationState.java` | 7–21 | `WorkstationState` | Workstation STOPPED ↔ LAUNCHED lifecycle | High |
| 20 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/constants/DocumentState.java` | 31–33 | `DocumentState` | Document DRAFT/ACCEPTED states | High |
| 21 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/constants/DocumentType.java` | 31–34 | `DocumentType` | Five warehouse document types | High |
| 22 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/service/ResourceManagementServiceImpl.java` | 72, 119–135 | `createResources`, `createResourcesForReceiptDocuments` | Acceptance of documents materialises stock resources | High |
| 23 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/service/ResourceManagementServiceImpl.java` | 1015–1024, 1207–1216 | `WarehouseAlgorithm` branching | FIFO/LIFO/FEFO/LEFO resource selection | High |
| 24 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/WarehouseMethodOfDisposalService.java` | 23–36 | algorithm→SQL mapping | FEFO=min(expirationdate), FIFO=min(time), LEFO/LIFO = max variants; algorithm read from `locationFrom` | High |
| 25 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/constants/LocationFieldsMFR.java` | 34 | `DRAFT_MAKES_RESERVATION` | Per-warehouse reservation-on-draft parameter | High |
| 26 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/service/ReservationsService.java` | 66–68 | `reservationsEnabledForDocumentPositions` | Reservations created for draft outbound documents when warehouse flag set | High |
| 27 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/validators/LocationValidators.java` | 56–61 | `validatesWith` | Flag change blocked while draft documents exist | High |
| 28 | `mes-plugins/mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/resource.xml` | 34–92 | `resource` | Resource = product + batch + storageLocation + pallet + reservations + attribute values; `expirationDate` (line 51), `availableQuantity`/`reservedQuantity` (72–77) | High |
| 29 | `mes-plugins/mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/reservation.xml` | 30–42 | `reservation` | Reservation fields and hooks | High |
| 30 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/states/constants/StocktakingState.java` | 7–44 | `StocktakingState` | Stocktaking 5-state lifecycle | High |
| 31 | `mes-plugins/mes-plugins-material-flow-resources/src/main/java/com/qcadoo/mes/materialFlowResources/states/constants/RepackingState.java` | 6–28 | `RepackingState` | Repacking lifecycle | High |
| 32 | `mes-plugins/mes-plugins-advanced-genealogy/src/main/java/com/qcadoo/mes/advancedGenealogy/states/constants/BatchState.java` | 29–44 | `BatchState` | Batch TRACKED ↔ BLOCKED | High |
| 33 | `mes-plugins/mes-plugins-advanced-genealogy/src/main/java/com/qcadoo/mes/advancedGenealogy/states/constants/TrackingRecordState.java` | 29–65 | `TrackingRecordState` | Tracking record lifecycle | High |
| 34 | `mes-plugins/mes-plugins-production-counting/src/main/java/com/qcadoo/mes/productionCounting/states/constants/ProductionTrackingState.java` | 29–65 | `ProductionTrackingState` | Production tracking lifecycle (draft/pending/accepted/corrected/declined) | High |
| 35 | `mes-plugins/mes-plugins-deliveries/src/main/java/com/qcadoo/mes/deliveries/states/constants/DeliveryState.java` | 29–79 | `DeliveryState` | Delivery 7-state lifecycle | High |
| 36 | `mes-plugins/mes-plugins-deliveries/src/main/resources/deliveries/locales/deliveries_en.properties` | 35–41 | state labels | Shipped EN vocabulary for delivery states | High |
| 37 | `mes-plugins/mes-plugins-orders/src/main/resources/orders/locales/orders_en.properties` | 56–64 | state labels | Shipped EN vocabulary for order states | High |
| 38 | `mes-plugins/mes-plugins-supply-negotiations/src/main/java/com/qcadoo/mes/supplyNegotiations/states/constants/OfferState.java` | 29–51 | `OfferState` | Offer lifecycle | High |
| 39 | `mes-plugins/mes-plugins-supply-negotiations/src/main/java/com/qcadoo/mes/supplyNegotiations/states/constants/RequestForQuotationState.java` | 29–51 | `RequestForQuotationState` | RFQ lifecycle | High |
| 40 | `mes-plugins/mes-plugins-supply-negotiations/src/main/java/com/qcadoo/mes/supplyNegotiations/states/constants/NegotiationState.java` | 29–58 | `NegotiationState` | Negotiation lifecycle | High |
| 41 | `mes-plugins/mes-plugins-cmms-machine-parts/src/main/java/com/qcadoo/mes/cmmsMachineParts/states/constants/MaintenanceEventState.java` | 31–89 | `MaintenanceEventState` | Reactive maintenance lifecycle | High |
| 42 | `mes-plugins/mes-plugins-cmms-machine-parts/src/main/java/com/qcadoo/mes/cmmsMachineParts/states/constants/PlannedEventState.java` | 31–96 | `PlannedEventState` | Proactive maintenance lifecycle | High |
| 43 | `mes-plugins/mes-plugins-cmms-machine-parts/src/main/java/com/qcadoo/mes/cmmsMachineParts/constants/MaintenanceEventType.java` | 28–29 | `MaintenanceEventType` | Failure / Issue / Proposal event types | High |
| 44 | `mes-plugins/mes-plugins-master-orders/src/main/java/com/qcadoo/mes/masterOrders/constants/MasterOrderState.java` | 30–32 | `MasterOrderState` | Master order states (no transition code → arrows inferred) | High (states) / Medium (arrows) |
| 45 | `mes-plugins/mes-plugins-master-orders/src/main/java/com/qcadoo/mes/masterOrders/states/constants/SalesPlanState.java` | 6–28 | `SalesPlanState` | Sales plan lifecycle | High |
| 46 | `mes-plugins/mes-plugins-product-flow-thru-division/src/main/java/com/qcadoo/mes/productFlowThruDivision/warehouseIssue/states/constants/WarehouseIssueState.java` | 29–56 | `WarehouseIssueState` | Warehouse issue lifecycle | High |
| 47 | `mes-plugins/mes-plugins-assignment-to-shift/src/main/java/com/qcadoo/mes/assignmentToShift/states/constants/AssignmentToShiftState.java` | 29–74 | `AssignmentToShiftState` | Shift assignment correction cycle; `isEditingAllowed()` per state | High |
| 48 | `mes-application/src/main/resources/schema/mes_db_en.sql` | 23–35 | `add_archived_column()` | `archived` flag added to all `arch_*` tables | High |
| 49 | `mes-application/src/main/resources/schema/mes_db_en.sql` | 292–300 | `archive(_rows)` | Chunked archive orchestration (archive_data → remove_archived_data → mark_as_archived) | High |
| 50 | `mes-application/src/main/resources/schema/mes_db_en.sql` | 333–512 | `archive_connected_tables_all()` | Archive walker across master orders, orders, state changes, production trackings, anomalies, repair orders | High |
| 51 | `mes-application/src/main/resources/schema/mes_db_en.sql` | 45–269 | `add_group`, `add_group_role`, `add_role`, `add_sequences`, `add_view_item` | PL/pgSQL provisioning helpers for security groups/roles and view items | High |
| 52 | `mes-plugins/mes-plugins-states/src/main/java/com/qcadoo/mes/states/AbstractStateChangeDescriber.java` | whole file | `AbstractStateChangeDescriber` | Shared state-change framework base | High |
| 53 | `mes-plugins/mes-plugins-production-scheduling/src/main/java/com/qcadoo/mes/productionScheduling/OrderRealizationTimeServiceImpl.java` | whole file | `OrderRealizationTimeServiceImpl` | Order realisation time computation service (scheduling) | High (existence) |
| 54 | `mes-plugins/mes-plugins-cost-calculation/src/main/resources/costCalculation/model/costCalculation.xml` | whole file | `costCalculation` | Cost calculation entity (with `calculationResult`, `componentCost`, `standardLaborCost` siblings) | High (existence) |
| 55 | `mes-plugins/mes-plugins-cmms-machine-parts/src/main/resources/cmmsMachineParts/model/` | directory | 29 model XMLs | Maintenance domain breadth: events, planned events, tools, machine parts, source costs, staff work time | High |
| 56 | `mes-plugins/pom.xml` | module list | 55 `<module>` entries | Plugin census | High |

Counts cited in the text (151 role declarations; 210 test files; ~3,160 Java files; commit-per-year table) were produced by repository-wide searches/`git log` at the stated commit and are reproducible with `grep -r "security:role identifier" --include=qcadoo-plugin.xml mes-plugins | wc -l`, `find mes-plugins -path "*src/test*" -name "*Test.java" | wc -l`, and `git log --pretty="%ad" --date=format:%Y | sort | uniq -c` (High).

---

## 7. Assumptions & Open Questions

### Assumptions

1. **The `dev`→`master` merge flow with `jenkins` authorship implies an external CI/release pipeline**; no pipeline definition exists in-repo (Medium).
2. **Framework behaviour** (ORM mapping of XML models to PostgreSQL tables, view rendering, Spring Security filter wiring) is assumed to follow the qcadoo framework contracts implied by dependency usage; the framework source is outside this repo (Medium).
3. Master Order and warehouse Document transition arrows were inferred from numeric state prefixes and service call sites, as noted in §3.2.3/§3.2.7 (Medium).
4. The `goodfood` / `integrationbartender` / `repairs` tables referenced by the archive walker (`mes_db_en.sql` lines 384–506) suggest sibling plugins that are **not present in this repo's plugin set** — the schema is broader than the shipped community plugin list (Medium).

### Open questions

1. **Which qcadoo framework revision does `1.5-SNAPSHOT` actually resolve to?** Snapshot resolution from `nexus.qcadoo.org` makes builds non-reproducible over time.
2. **Is the WMS state-synchronisation with external warehouse systems (per `wms_db_*.sql` schema variants) used in this deployment?** No integration endpoint code was found in the plugin set.
3. **How are the 151 roles actually grouped for this customer?** The shipped SQL provides provisioning functions but the concrete group→role assignments live in deployment data, not the repo.
4. **What subset of the 55 plugins is enabled in production?** `PluginUtils.isEnabled` checks (including a customer-specific `"ziepiwowarski"` plugin key in `OrderStateValidationService.java`, line 59) show behaviour varies with plugin activation.
5. **Chemical-industry compliance features** (hazard classification, SDS, regulatory reporting) are not evidenced anywhere in the codebase — are they handled outside this system?
6. **Archiving cadence**: `archive(_rows)` exists but no in-repo scheduler invokes it; is it run by an external cron/job?
