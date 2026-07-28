# ERP/MES Application Rationalisation Dossier — Chem_erpnext & Chem_mes

## Part 0 — Executive Summary

This dossier reverse-engineers two applications operated by a chemical manufacturer, from source code only, to support application rationalisation:

- **Chem_erpnext** (`SachetCognition/Chem_erpnext` @ `develop`, commit `73224d3650f5b6df7c9380dfd294ad85b8469000`): ERPNext, a Python/Frappe metadata-driven ERP covering accounting, stock, buying, selling, manufacturing, assets, quality management, subcontracting and more (21 modules, `erpnext/modules.txt`).
- **Chem_mes** (`SachetCognition/Chem_mes` @ `master`, commit `4f1ece36ee9584355c637669f3f6a2dd73f752a5`): a qcadoo-based Java MES/WMS suite of 55 plugins covering production orders, technology trees, warehouse resources & documents, batch genealogy, deliveries, production counting/costing, scheduling and maintenance (CMMS).

**Headline findings**

1. **Complementary cores, overlapping middle.** ERPNext's centre of gravity is transactional ERP (double-entry GL, invoicing, procurement, sales); the MES's is shop-floor execution and warehouse resource management. They overlap heavily in inventory, manufacturing orders, BOM/technology definitions, batch traceability, procurement inbound, and costing — this overlap is where rationalisation value and risk both live.
2. **Semantic mismatches are material.** Both model "batch", "BOM/technology", "warehouse document", and "order", but with different semantics (e.g. MES `Resource` is a stock instance carrying batch/pallet/expiry/price; ERPNext splits this across `Bin`, `Stock Ledger Entry`, `Batch` and `Serial and Batch Bundle`). Field-level mapping, not name-level mapping, is required.
3. **Golden sources split cleanly by layer.** ERPNext is the stronger source for finance, procurement/sales commercials, product master and quality *management*; the MES is stronger for execution-level state control, warehouse resource granularity (pallets, storage locations, FEFO reservations), genealogy-based traceability, shift-level production counting and CMMS.
4. **White space exists in both**: neither system evidences a parametric in-process SPC/LIMS-grade quality engine, formula/recipe management with potency adjustment, hazardous-goods/SDS compliance, or finite-capacity optimisation beyond Gantt scheduling.
5. **Technical trajectories diverge**: ERPNext shows ~4,000–5,700 commits/year (2019–2026) on a modern Python stack; the MES shows a declining 686 (2021) → 149 (2026) commits/year on Java 8/Spring/AngularJS with a snapshot dependency on the qcadoo framework.

This document captures constraints and implications for a future consolidation. It deliberately does **not** design a target architecture or consolidation plan.

## Part 1 — Method & Evidence Approach

- **Evidence rules.** Every material claim cites a file path (plus symbol name where useful) with a confidence label **High / Medium / Low**. Capabilities with no code evidence are rated **Absent** — never assumed from product category. Ratings: **Rich** (deep model + enforcement logic + supporting UI/reports), **Adequate** (complete model and logic for mainstream use), **Basic** (real model but little depth/enforcement), **Absent** (no code evidence; search described).
- **Process.** Each repository was surveyed structurally (build manifests, module/plugin structure, entity definitions — Frappe DocType JSON vs qcadoo model XML — service layers, views, localisation), then business-critical paths were deep-read: state enums and their transition guards, gating validators, reservation/valuation logic, costing, and role models. Each application is documented on its own terms in Parts 2–3 before any comparison.
- **State machines.** Where a state set is directly evidenced (a status enum or select-field options) but transition arrows are partly inferred from listeners/validators, states are labelled High confidence and arrows Medium.
- **Limitations.** Line-number citations are valid only at the stated commits. Runtime behaviour, deployment configuration, data volumes and any customer-specific customisations outside these repositories are out of scope. The MES analysis excludes the `qcadoo` framework internals (resolved from `nexus.qcadoo.org` as `1.5-SNAPSHOT` dependencies, not vendored in the repo).

## Part 2 — Application Dossier: ERPNext (Chem_erpnext)


### 1. Overview & Method

#### 1.1 Subject of analysis

| Attribute | Value |
|---|---|
| Repository | `SachetCognition/Chem_erpnext` |
| Branch analysed | `develop` |
| HEAD commit analysed | `73224d3650f5b6df7c9380dfd294ad85b8469000` |
| Application name | ERPNext ("ERP made simple") — `erpnext/hooks.py:1-4` |
| Declared version stream | `develop_version = "17.x.x-develop"` — `erpnext/hooks.py:24` |
| Publisher / licence | Frappe Technologies Pvt. Ltd., GNU GPL v3 — `erpnext/hooks.py:3-8` |

This dossier documents the application **on its own terms**, using its own vocabulary (DocTypes, Stock Ledger Entries, GL Entries, StatusUpdater, Serial and Batch Bundles, etc.). It makes **no comparison to any other product**.

#### 1.2 Method

Evidence was gathered exclusively by static inspection of the working tree at the commit above:

1. Repository-wide structure survey (`erpnext/modules.txt`, module directories, DocType JSON schemas — 671 `*.json` files under `*/doctype/*` were enumerated).
2. Deep reading of the shared controller layer (`erpnext/controllers/`), especially the document lifecycle engine `status_updater.py`, and of the DocType-specific Python controllers for the entities most relevant to a chemical manufacturer (Work Order, Stock Entry, Quality Inspection, Batch, Serial and Batch Bundle, Sales/Purchase documents, General Ledger).
3. Extraction of status enumerations from DocType JSON field definitions (`"options"` of `status` Select fields) and of transition/gating conditions from the Python `status_map` and `get_status()` implementations.
4. Git history signals (`git log`) for maintenance-activity assessment.

**Citation convention.** Claims cite `path:line-range` (with symbol names where useful) plus a confidence label:
- **High** — the cited code directly states the claim (e.g. an enum literal, a `frappe.throw`).
- **Medium** — the claim is a sound inference from the cited code (e.g. a transition arrow inferred from status predicates).
- **Low** — indirect or partial evidence.

**Limitations.**
- Line-number citations are valid **only at commit `73224d3650f5b6df7c9380dfd294ad85b8469000`**; any other commit may shift them.
- The application depends on the Frappe framework, which is *not* part of this repository. Framework-provided behaviour (document `docstatus` submit/cancel machinery, `Version` change tracking, role/permission enforcement engine, REST API) is described only to the extent this repository configures or invokes it, and is labelled accordingly.
- No runtime execution, database inspection, or UI testing was performed for this dossier; all statements are static-analysis findings.
- State-machine diagrams: state *sets* are directly evidenced (status enums / `status_map`) and labelled **High**; the *arrows* are inferred from the predicates and normal document flow and are labelled **Medium** unless stated otherwise.

### 2. Business Layer

#### 2.1 Purpose

ERPNext is a metadata-driven Enterprise Resource Planning application covering the full order-to-cash, procure-to-pay, plan-to-produce and record-to-report cycles. Its functional footprint is declared by its module list: Accounts, CRM, Buying, Projects, Selling, Setup, Manufacturing, Stock, Support, Utilities, Assets, Portal, Maintenance, Regional, ERPNext Integrations, Quality Management, Communication, Telephony, Bulk Transaction, Subcontracting, EDI (`erpnext/modules.txt:1-21`, High).

For a chemical manufacturer, the load-bearing modules are:

| Module | Business purpose | Evidence |
|---|---|---|
| Stock | Inventory, warehouses, batches/serials, valuation, quality inspection, reservation | `erpnext/stock/` directory; `erpnext/stock/stock_ledger.py` (High) |
| Manufacturing | BOMs, Work Orders, Job Cards, Production Plans, Workstations | `erpnext/manufacturing/` (High) |
| Buying / Selling | Purchase and sales order-management lifecycles | `erpnext/buying/`, `erpnext/selling/` (High) |
| Accounts | Double-entry GL, invoicing, payments, period closing, budgets, dimensions | `erpnext/accounts/general_ledger.py:34-74` (High) |
| Subcontracting | Outward and inward subcontracting orders/receipts | `erpnext/subcontracting/`, `erpnext/controllers/subcontracting_controller.py:27-52` (High) |
| Quality Management | Quality procedures/goals/reviews (distinct from stock-side Quality Inspection) | `erpnext/quality_management/` (Medium) |

#### 2.2 Personas / roles (shipped role model)

Roles are shipped in two ways:

1. **Created programmatically at install** — `after_install` creates the `Analytics` role and the two shop-floor roles `Shop Floor Manager` and `Shop Floor User` (described in-code as driving "the Shop Floor page's two experiences (manager board vs operator view)") — `erpnext/setup/install.py:20-24` and `erpnext/setup/install.py:56-61` (High).
2. **Referenced by DocType permission rules** — every DocType JSON carries a `permissions` array binding roles to CRUD/submit/cancel/amend rights. A repo-wide extraction of `"role":` values in DocType JSONs yields the shipped persona set (High):

| Persona group | Roles (as shipped) |
|---|---|
| Selling | Sales User, Sales Manager, Sales Master Manager |
| Buying | Purchase User, Purchase Manager, Purchase Master Manager |
| Inventory | Stock User, Stock Manager, Item Manager |
| Manufacturing | Manufacturing User, Manufacturing Manager, Operator, Shop Floor User, Shop Floor Manager |
| Finance | Accounts User, Accounts Manager, Auditor |
| Quality | Quality Manager |
| Projects / Support / Maintenance | Projects User/Manager, Support Team, Maintenance User/Manager |
| Logistics | Delivery User, Delivery Manager, Fulfillment User, Fleet Manager |
| HR / generic | HR User, HR Manager, Employee, Employee Self Service, Desk User, All, System Manager, Website Manager, Administrator |
| External portal | Customer, Supplier |

Example binding: Sales Order grants rights to Sales User, Sales Manager, Maintenance User, Accounts User, Stock User (`erpnext/selling/doctype/sales_order/sales_order.json:1800-1855`, High).

3. **Role Profiles** — install also creates default *Role Profiles* (bundles of roles) including "Inventory" and "Manufacturing" profiles (`erpnext/setup/install.py:290-311` `create_default_role_profiles`, and the `DEFAULT_ROLE_PROFILES` map at `erpnext/setup/install.py:393-403`, High).

Roles are also used as **business overrides**, not just access control: a configurable role may bypass over-delivery/over-receipt limits and a (different) role may bypass over-billing limits (`erpnext/controllers/status_updater.py:449-466` `check_overflow_with_allowance` reading `Stock Settings.role_allowed_to_over_deliver_receive` and `Accounts Settings.role_allowed_to_over_bill`, High).

#### 2.3 Business object model

Everything is a **DocType** — a JSON-defined schema plus a Python controller class. Transactional DocTypes are *submittable* (`"is_submittable": 1`, e.g. BOM at `erpnext/manufacturing/doctype/bom/bom.json:762`, High): they pass through the framework `docstatus` lifecycle 0 = Draft → 1 = Submitted → 2 = Cancelled, on top of which ERPNext layers business `status` fields.

Key object clusters and relationships (all High confidence, from DocType schemas and controllers):

```mermaid
erDiagram
    ITEM ||--o{ BATCH : "has_batch_no"
    ITEM ||--o{ SERIAL_NO : "has_serial_no"
    ITEM ||--o{ UOM_CONVERSION_DETAIL : "uoms child table"
    ITEM ||--o{ BOM : "production recipe"
    BOM ||--o{ BOM_ITEM : "components"
    BOM ||--o{ BOM_OPERATION : "routing"
    SALES_ORDER ||--o{ WORK_ORDER : "make-to-order"
    PRODUCTION_PLAN ||--o{ WORK_ORDER : "plans"
    WORK_ORDER ||--o{ JOB_CARD : "per operation"
    WORK_ORDER ||--o{ STOCK_ENTRY : "transfer / manufacture"
    STOCK_ENTRY ||--o{ STOCK_LEDGER_ENTRY : "posts"
    STOCK_ENTRY }o--o| SERIAL_AND_BATCH_BUNDLE : "row-level bundle"
    SERIAL_AND_BATCH_BUNDLE ||--o{ SERIAL_AND_BATCH_ENTRY : "serial/batch rows"
    SALES_ORDER ||--o{ DELIVERY_NOTE : "fulfil"
    DELIVERY_NOTE ||--o{ SALES_INVOICE : "bill"
    PURCHASE_ORDER ||--o{ PURCHASE_RECEIPT : "receive"
    PURCHASE_RECEIPT ||--o{ PURCHASE_INVOICE : "bill"
    SALES_INVOICE ||--o{ GL_ENTRY : "posts"
    PAYMENT_ENTRY ||--o{ GL_ENTRY : "posts"
    PURCHASE_RECEIPT }o--o| QUALITY_INSPECTION : "row gating"
    STOCK_ENTRY }o--o| QUALITY_INSPECTION : "row gating"
```

Central ledger objects:

- **Stock Ledger Entry (SLE)** — the immutable movement record; posted by every stock-affecting document via `make_sl_entries` (`erpnext/stock/stock_ledger.py:104`, and controller entry point `erpnext/controllers/stock_controller.py:274`, High).
- **GL Entry** — the double-entry accounting record; created via `make_gl_entries(gl_map, ...)` which validates accounting periods and disabled accounts, runs budget validation, creates Payment Ledger Entries for receivable/payable rows, and merges/saves entries (`erpnext/accounts/general_ledger.py:34-74`, High).
- **Bin** — per item-warehouse aggregate quantities, updated e.g. with planned qty from Work Orders (`erpnext/manufacturing/doctype/work_order/services/status.py:327-347` `update_planned_qty` → `update_bin_qty`, High).
- **Serial and Batch Bundle (SABB)** — the row-level carrier of serial numbers / batch numbers and their quantities for any stock voucher (`erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py:56` class `SerialandBatchBundle`, High).

#### 2.4 Business consequences of the design

- **Percent-driven order fulfilment.** Order statuses are *derived*, not user-set: `per_delivered`, `per_billed`, `per_received`, `per_ordered` roll up from downstream documents and drive statuses like "To Deliver and Bill" (`erpnext/controllers/status_updater.py:43-92` status_map for Sales Order / Purchase Order, High). Consequence: fulfilment state is always reconstructible from documents; manual status manipulation is limited to explicit overrides (Close, Hold, Stop).
- **Everything audited through documents.** Because stock and accounting effects only arise from submitted documents, and cancellation posts reversing entries (`make_reverse_gl_entries` branch in `erpnext/accounts/general_ledger.py:73-74`, High), the business history is append-oriented.
- **Tolerance-with-role-escape-hatch.** Over-delivery/over-billing is blocked beyond configurable allowances, unless the user holds a designated bypass role (`erpnext/controllers/status_updater.py:419-466`, High). Consequence: process discipline by default, supervisor override by exception.
- **Metadata-driven extensibility** (custom fields, hooks, overridable class per DocType) means a chemical manufacturer can add e.g. hazard classifications without schema migrations (see §4.4).

### 3. Functional Layer

#### 3.1 The lifecycle engine: StatusUpdater

`erpnext/controllers/status_updater.py` is the shared state engine:

- A declarative `status_map` defines, per DocType, an ordered list of `[status, predicate]` pairs; predicates are either `eval:` expressions over the document (`per_delivered`, `docstatus`, …) or controller method names (`erpnext/controllers/status_updater.py:21-179`, High).
- `set_status()` recomputes the status on save/submit/related-document events, writes it, and adds a timeline comment for most transitions (`erpnext/controllers/status_updater.py:198-217`, High). `get_status()` evaluates the map in reverse order — the *last* matching rule wins (`erpnext/controllers/status_updater.py:243-264`, High).
- `update_prevdoc_status()` = `update_qty()` + `validate_qty()`: it rolls quantities/amounts up into predecessor documents and enforces over-limits (`erpnext/controllers/status_updater.py:194-196, 533-548`, High).
- Over-flow gating: if the overflow percentage beyond the item/global allowance exceeds 0.01%, `limits_crossed_error` raises `OverAllowanceError` — unless the user holds the configured bypass role, in which case only a warning is shown (`erpnext/controllers/status_updater.py:419-531`, High).
- Row-sign validation: non-return documents must have positive quantities; returns must have negative quantities; negative rates are blocked unless enabled in Selling/Buying Settings (`erpnext/controllers/status_updater.py:288-314`, High).
- Discarding a draft sets status "Cancelled" (`on_discard`, `erpnext/controllers/status_updater.py:190-192`, High).

#### 3.2 Controller inheritance (shared business rules)

`TransactionBase → AccountsController → StockController → SubcontractingController → BuyingController` and `StockController → SellingController` (`erpnext/controllers/accounts_controller.py:77`, `erpnext/controllers/stock_controller.py:40`, `erpnext/controllers/buying_controller.py:33`, `erpnext/controllers/selling_controller.py:19`, High). Tax/total computation is centralised in `class calculate_taxes_and_totals` (`erpnext/controllers/taxes_and_totals.py:30-46`, High).

#### 3.3 State machines

Notation: state sets High (from enums/`status_map`), arrows Medium (inferred from predicates) unless noted.

##### 3.3.1 Sales Order

Status enum: Draft, On Hold, To Pay, To Deliver and Bill, To Bill, To Deliver, Completed, Cancelled, Closed (`erpnext/selling/doctype/sales_order/sales_order.json:1234`, High). Predicates: `erpnext/controllers/status_updater.py:43-68` (High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> ToPay : submit + advance payment Requested
    Draft --> ToDeliverAndBill : submit (per_delivered<100, per_billed<100)
    ToPay --> ToDeliverAndBill : advance settled
    ToDeliverAndBill --> ToBill : fully delivered (or skip_delivery_note), per_billed<100
    ToDeliverAndBill --> ToDeliver : fully billed, per_delivered<100
    ToBill --> Completed : per_billed>=100
    ToDeliver --> Completed : per_delivered>=100
    ToDeliverAndBill --> Completed : delivered & billed
    ToDeliverAndBill --> OnHold : user holds
    OnHold --> ToDeliverAndBill : resume
    ToDeliverAndBill --> Closed : user closes
    Closed --> ToDeliverAndBill : reopen
    Draft --> Cancelled : cancel
    ToDeliverAndBill --> Cancelled : cancel
    state "To Pay" as ToPay
    state "To Deliver and Bill" as ToDeliverAndBill
    state "To Bill" as ToBill
    state "To Deliver" as ToDeliver
    state "On Hold" as OnHold
```

##### 3.3.2 Purchase Order

Status enum: Draft, On Hold, To Receive and Bill, To Bill, To Receive, Completed, Cancelled, Closed, Delivered (`erpnext/buying/doctype/purchase_order/purchase_order.json:898`, High). Predicates: `erpnext/controllers/status_updater.py:69-92` (High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> ToPay : submit + advance payment Initiated
    Draft --> ToReceiveAndBill : submit
    ToPay --> ToReceiveAndBill : advance settled
    ToReceiveAndBill --> ToBill : per_received>=100, per_billed<100
    ToReceiveAndBill --> ToReceive : per_billed==100, per_received<100
    ToBill --> Completed : per_billed==100
    ToReceive --> Completed : per_received>=100
    ToReceiveAndBill --> OnHold : user holds
    OnHold --> ToReceiveAndBill : resume
    ToReceiveAndBill --> Closed : user closes
    Closed --> ToReceiveAndBill : reopen
    ToReceiveAndBill --> Delivered : marked Delivered
    Draft --> Cancelled : cancel
    ToReceiveAndBill --> Cancelled : cancel
    state "To Pay" as ToPay
    state "To Receive and Bill" as ToReceiveAndBill
    state "To Bill" as ToBill
    state "To Receive" as ToReceive
    state "On Hold" as OnHold
```

##### 3.3.3 Material Request

Enum: Draft, Submitted, Stopped, Cancelled, Pending, Partially Ordered, Partially Received, Ordered, Issued, Transferred, Received (`erpnext/stock/doctype/material_request/material_request.json:187`, High); predicates differentiate by `material_request_type` (Purchase / Manufacture / Subcontracting / Material Transfer / Material Issue / Customer Provided) (`erpnext/controllers/status_updater.py:116-149`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Pending : submit (per_ordered==0)
    Pending --> PartiallyOrdered : 0<per_ordered<100 (Purchase/Manufacture/Subcontracting)
    PartiallyOrdered --> Ordered : per_ordered==100
    Pending --> PartiallyReceived : partial receipt/transfer
    PartiallyReceived --> Received : per_received==100 (Purchase) / per_ordered==100 (Customer Provided)
    Pending --> Transferred : per_ordered==100 (Material Transfer)
    Pending --> Issued : per_ordered==100 (Material Issue)
    Pending --> Stopped : user stops
    Stopped --> Pending : user restarts
    Draft --> Cancelled : cancel
    Pending --> Cancelled : cancel
    state "Partially Ordered" as PartiallyOrdered
    state "Partially Received" as PartiallyReceived
```

##### 3.3.4 Delivery Note and Purchase Receipt

Delivery Note enum: Draft, To Bill, Partially Billed, Completed, Return, Return Issued, Cancelled, Closed (`erpnext/stock/doctype/delivery_note/delivery_note.json:1073`, High; predicates `erpnext/controllers/status_updater.py:93-102`). Purchase Receipt enum adds "Partly Billed" and a zero-grand-total auto-Completed rule (`erpnext/stock/doctype/purchase_receipt/purchase_receipt.json:890`; predicates `erpnext/controllers/status_updater.py:103-115`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> ToBill : submit (per_billed==0)
    ToBill --> PartiallyBilled : 0<per_billed<100
    PartiallyBilled --> Completed : per_billed==100
    ToBill --> Completed : per_billed==100
    ToBill --> Return : is_return submission
    ToBill --> ReturnIssued : per_returned==100
    ToBill --> Closed : user closes
    Closed --> ToBill : reopen
    Draft --> Cancelled : cancel
    ToBill --> Cancelled : cancel
    state "To Bill" as ToBill
    state "Partially Billed" as PartiallyBilled
    state "Return Issued" as ReturnIssued
```

##### 3.3.5 Work Order

Enum: Draft, Submitted, Not Started, In Process, Stock Reserved, Stock Partially Reserved, Completed, Stopped, Closed, Cancelled (`erpnext/manufacturing/doctype/work_order/work_order.json:124`, High). Transition logic lives in `StatusService.get_status` (`erpnext/manufacturing/doctype/work_order/services/status.py:107-144`, High):

- Draft while `docstatus == 0`; Cancelled when `docstatus == 2`.
- Submitted → "Not Started" until material is transferred; becomes "In Process" once `material_transferred_for_manufacturing > 0`, or `skip_transfer` is set, or pick-list/material-request-sourced transfers exist (`_submitted_status` + `_has_transferred_material`, lines 129-173, High).
- "Completed" when `produced_qty + process_loss_qty >= qty` (lines 140-144, High).
- Any non-Pending operation forces "In Process" (line 121-122, High).
- With `reserve_stock`, "Not Started" refines to "Stock Reserved" / "Stock Partially Reserved" (`_reservation_status`, lines 124-126 and 182-191, High).
- Stop/Unstop is an explicit whitelisted action guarded by write permission (`erpnext/manufacturing/doctype/work_order/work_order.py:1122-1131` `stop_unstop`, High); "Closed" is sticky — `update_status` refuses to move off Closed (`services/status.py:96-101`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> NotStarted : submit
    NotStarted --> StockPartiallyReserved : partial reservation
    NotStarted --> StockReserved : full reservation
    StockReserved --> InProcess : material transferred
    StockPartiallyReserved --> InProcess : material transferred
    NotStarted --> InProcess : transfer / skip_transfer / operation started
    InProcess --> Completed : produced+process_loss >= qty
    NotStarted --> Stopped : stop_unstop
    InProcess --> Stopped : stop_unstop
    Stopped --> InProcess : unstop
    InProcess --> Closed : close (sticky)
    NotStarted --> Closed : close (sticky)
    Draft --> Cancelled : cancel
    NotStarted --> Cancelled : cancel
    state "Not Started" as NotStarted
    state "In Process" as InProcess
    state "Stock Reserved" as StockReserved
    state "Stock Partially Reserved" as StockPartiallyReserved
```

Gating rules around the Work Order (all High):
- **Over-production vs Sales Order**: total WO qty against an SO may not exceed SO qty plus `overproduction_percentage_for_sales_order` allowance; violation raises `OverProductionError` (`services/status.py:29-47`).
- **Over-production vs Work Order**: transferred/manufactured qty may not exceed planned qty plus `overproduction_percentage_for_work_order` allowance; violation raises `StockOverProductionError` (`services/status.py:208-226`).
- Disassembly cannot exceed produced quantity (`services/status.py:255-265`).
- Produced/transferred quantities are recomputed from submitted Stock Entries, not hand-entered (`services/status.py:193-233, 267-291`).

##### 3.3.6 Job Card

Enum: Open, Work In Progress, Partially Transferred, Material Transferred, On Hold, Submitted, To Manufacture, Cancelled, Completed (`erpnext/manufacturing/doctype/job_card/job_card.json:274`, states High; transitions below Medium, inferred from typical time-log/material flows in `erpnext/manufacturing/doctype/job_card/job_card.py`).

```mermaid
stateDiagram-v2
    [*] --> Open
    Open --> WorkInProgress : time log started
    Open --> PartiallyTransferred : partial material transfer
    PartiallyTransferred --> MaterialTransferred : all material transferred
    WorkInProgress --> OnHold : pause
    OnHold --> WorkInProgress : resume
    WorkInProgress --> Completed : qty completed + submit
    Completed --> [*]
    Open --> Cancelled : cancel
    state "Work In Progress" as WorkInProgress
    state "Partially Transferred" as PartiallyTransferred
    state "Material Transferred" as MaterialTransferred
    state "On Hold" as OnHold
```

##### 3.3.7 Stock Entry

Stock Entry has **no user-facing business status field in `status_map`** (the StatusUpdater docstring notes some DocTypes lack one — `erpnext/controllers/status_updater.py:238-241`, High); its lifecycle is the framework docstatus plus a **purpose** dimension. Purposes: Material Issue, Material Receipt, Material Transfer, Material Transfer for Manufacture, Material Consumption for Manufacture, Manufacture, Repack, Send to Subcontractor, Disassemble, Receive from Customer, Return Raw Material to Customer, Subcontracting Delivery, Subcontracting Return (`erpnext/stock/doctype/stock_entry/stock_entry.json:149`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Submitted : submit (posts SLEs and GL entries)
    Submitted --> Cancelled : cancel (posts reversing entries)
    Draft --> [*] : discard
    note right of Submitted
        Purpose determines effect:
        Manufacture consumes inputs and
        produces FG; Repack re-batches;
        Disassemble reverses a Manufacture
    end note
```

States High (docstatus semantics); the posting side-effects are High (`erpnext/controllers/stock_controller.py:178, 274, 281`).

##### 3.3.8 Quality Inspection

Enum: (blank/Draft), Accepted, Rejected, Cancelled (`erpnext/stock/doctype/quality_inspection/quality_inspection.json:235-238`, High). Outcome is computed per reading: value-based acceptance, numeric min/max ranges, or a Python `acceptance_formula` over readings (`erpnext/stock/doctype/quality_inspection/quality_inspection.py:265-311` `inspect_and_set_status`, `set_status_based_on_acceptance_values`, `set_status_based_on_acceptance_formula`; formula semantics documented at `erpnext/stock/doctype/quality_inspection_reading/quality_inspection_reading.json:154`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Accepted : all readings within acceptance criteria
    Draft --> Rejected : any reading fails criteria
    Accepted --> Cancelled : cancel
    Rejected --> Cancelled : cancel
```

States High; arrows Medium.

##### 3.3.9 Batch and Serial No

Serial No status enum: Active, Inactive, Consumed, Delivered, Expired (`erpnext/stock/doctype/serial_no/serial_no.json:262`, High). Batch has no status enum; its lifecycle is expressed through `expiry_date` and `disabled` (`erpnext/stock/doctype/batch/batch.py:194-213` `set_expiry_date`; `erpnext/stock/doctype/batch/batch.json:41` `disabled`, High).

```mermaid
stateDiagram-v2
    [*] --> Active
    Active --> Delivered : outward to customer
    Active --> Consumed : consumed in manufacture
    Active --> Expired : past expiry / warranty logic
    Active --> Inactive : deactivated
    Delivered --> Active : return inward
```

States High; arrows Medium (inferred from SLE-driven updates in `erpnext/stock/serial_batch_bundle.py`).

##### 3.3.10 Sales Invoice / Purchase Invoice / Payment Entry

Sales Invoice enum: Draft, Return, Credit Note Issued, Submitted, Paid, Partly Paid, Unpaid, Unpaid and Discounted, Partly Paid and Discounted, Overdue and Discounted, Overdue, Cancelled, Internal Transfer (`erpnext/accounts/doctype/sales_invoice/sales_invoice.json:1656`, High; status is computed via a dedicated `StatusService` — `erpnext/accounts/doctype/sales_invoice/sales_invoice.py:1174-1175`, High). Purchase Invoice mirrors it with Debit Note Issued (`erpnext/accounts/doctype/purchase_invoice/purchase_invoice.json:1289`, High).

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Unpaid : submit (outstanding > 0)
    Unpaid --> PartlyPaid : partial allocation
    PartlyPaid --> Paid : outstanding == 0
    Unpaid --> Paid : full payment
    Unpaid --> Overdue : due date passed
    Overdue --> Paid : payment
    Unpaid --> CreditNoteIssued : return raised
    Draft --> Cancelled : cancel
    Unpaid --> Cancelled : cancel
    state "Partly Paid" as PartlyPaid
    state "Credit Note Issued" as CreditNoteIssued
```

States High; arrows Medium. Payment Entry is a simple three-state document: Draft / Submitted / Cancelled, set directly from docstatus (`erpnext/accounts/doctype/payment_entry/payment_entry.py:923-931` `set_status`; enum at `erpnext/accounts/doctype/payment_entry/payment_entry.json:572`, High).

##### 3.3.11 Stock Reservation Entry

Enum: Draft, Partially Reserved, Reserved, Partially Delivered, Partially Used, Delivered, Cancelled, Closed (`erpnext/stock/doctype/stock_reservation_entry/stock_reservation_entry.json:175`, High). Work Orders can reserve stock and surface it in their own status (§3.3.5).

##### 3.3.12 Pick List, Quotation, Lead/Opportunity

- Pick List: Draft, Open, Completed, Partially Transferred, Partly Delivered, Cancelled (`erpnext/controllers/status_updater.py:167-178`, High).
- Quotation: Draft, Open, Lost, Partially Ordered, Ordered, Cancelled (`erpnext/controllers/status_updater.py:35-42`, High).
- Lead/Opportunity progressions (Lost/Quotation/Converted/Closed) at `erpnext/controllers/status_updater.py:21-34` (High).

#### 3.4 Focus capabilities for a chemical manufacturer

##### 3.4.1 Batch/lot & serial traceability (Serial and Batch Bundle)

- Every serialised/batched stock movement carries a **Serial and Batch Bundle** with child `Serial and Batch Entry` rows (`erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py:56`, High).
- Negative-batch protection: on save/cancel, batch-wise available quantity is recomputed and negative balances are rejected (`validate_batch_inventory` lines 1555-1586 and `validate_batch_quantity` lines 1592-1608 of `serial_and_batch_bundle.py`, High).
- Cancelling a bundle detaches serial/batch reference documents (`remove_source_document_no`, lines 1610-1645, High).
- Auto-picking of batches excludes expired batches (`(expiry_date >= today) OR expiry_date IS NULL` filter at `serial_and_batch_bundle.py:3256`, High) and supports **FEFO ordering** — batches sorted by expiry date (`serial_and_batch_bundle.py:3033` and `orderby(Max(expiry_date))` at line 3289, High). Pick-preference is configurable as FIFO / LIFO / Expiry in Stock Settings (`erpnext/stock/doctype/stock_settings/stock_settings.json:369`, High).
- Bundle contents are exposed to print formats via a Jinja method (`erpnext/hooks.py:106-110` `get_serial_or_batch_nos`, High).

##### 3.4.2 Expiry handling

- Batch expiry auto-derivation: `expiry_date = manufacturing_date + Item.shelf_life_in_days` when the item `has_expiry_date`; an expiry-flagged item without a derivable date is rejected (`erpnext/stock/doctype/batch/batch.py:194-213`, High).
- Serial No carries warranty expiry maintenance driven from SLE posting dates (`erpnext/stock/serial_batch_bundle.py:504-508`, High).
- Expired batches are excluded from automatic batch selection (§3.4.1) — High.

##### 3.4.3 Quality Inspection gating

A dedicated `QualityInspectionService` gates stock transactions (`erpnext/stock/services/quality_inspection_service.py`, all High):

- Document-level flags map: Purchase Receipt / Purchase Invoice / Subcontracting Receipt gate on `Item.inspection_required_before_purchase`; Sales Invoice / Delivery Note on `Item.inspection_required_before_delivery` (lines 21-27).
- Stock Entry rows are gated by purpose: inward purposes (Material Receipt, Repack, Receive from Customer, Subcontracting Return) inspect the target-warehouse row; an explicit allow-list of outgoing purposes inspects the source-warehouse row; for Manufacture only the finished-good row is inspected (lines 30-64 `stock_entry_row_requires_inspection`).
- Enforcement escalates by docstatus: missing QI is a warning on save but **blocks submission** (`QualityInspectionRequiredError`); a draft QI blocks (`QualityInspectionNotSubmittedError` import at lines 13-17 with `validate_qi_submission`), and a **Rejected QI blocks submission** (`QualityInspectionRejectedError`) (lines 70-120).
- A Stock Settings switch `allow_to_make_quality_inspection_after_purchase_or_delivery` relaxes the gate for purchase/delivery documents (lines 96-104).
- Acceptance logic supports value lists, numeric min/max per reading, and free Python formulas over readings (§3.3.8).

##### 3.4.4 BOM / Work Order / Job Card

- BOM is submittable and versioned through `is_active` / `is_default` flags (`erpnext/manufacturing/doctype/bom/bom.json:166, 177, 762`, High); costs can be recomputed via `BOM.update_cost` (`erpnext/manufacturing/doctype/bom/bom.py:996`, High) and currency consistency is validated (`bom.py:989`, High).
- Work Order quantities (transferred, produced, process loss, disassembled) are rolled up from submitted Stock Entries per purpose (`services/status.py:18-22, 193-305`, High); process loss is summed from Manufacture entries (`set_process_loss_qty`, lines 293-305, High).
- Work Orders feed back into Sales Orders (`update_work_order_qty_in_so`, lines 406-434), Production Plans (`update_production_plan_status` / `update_ordered_qty`, lines 307-404) and Material Requests (`update_completed_qty_in_material_request`, lines 461-465) — all High.
- Job Cards carry per-operation status including material-transfer sub-states (§3.3.6).
- Disassembly is a first-class flow: Stock Entry purpose "Disassemble" with available-qty guard (`erpnext/manufacturing/doctype/work_order/work_order.py:1090-1107` `get_disassembly_available_qty`, High).

##### 3.4.5 Stock valuation & costing

- Valuation methods per item: FIFO, Moving Average, LIFO, Standard Cost (`erpnext/stock/doctype/item/item.json:390`; global default in `erpnext/stock/doctype/stock_settings/stock_settings.json:138`, High).
- The stock ledger implements FIFO/LIFO queues via `FIFOValuation` / `LIFOValuation` (`erpnext/stock/stock_ledger.py:47, 1726-1729`, High) with Moving Average branches (`stock_ledger.py:1114-1119`, High); serial/batch-specific valuation interacts with FIFO queues for non-batchwise-valued batches (`stock_ledger.py:2658-2660`, High).
- Retrospective corrections are handled by a dedicated **Repost Item Valuation** DocType (`erpnext/stock/doctype/repost_item_valuation/`, High) with its own Stock Reposting Settings; period-end stock snapshots via Stock Closing Balance / Stock Closing Entry DocTypes (directory listing, High).
- Perpetual inventory: `StockController.make_gl_entries`/`get_gl_entries` post accounting entries for stock vouchers and reverse them on cancel (`erpnext/controllers/stock_controller.py:178-281`, High).
- Customer-provided items are forced to zero valuation (`stock_controller.py:341-345` `validate_customer_provided_item`, High).

##### 3.4.6 UOM conversions

- Items carry a `uoms` child table (UOM Conversion Detail) (`erpnext/stock/doctype/item/item.json:442`, High).
- `get_conversion_factor(item_code, uom)` resolves conversion factors, falling back from variant to template item and returning 1.0 for the stock UOM (`erpnext/stock/get_item_details.py:1503-1512`, High).
- Buying documents normalise rates to the stock UOM (`erpnext/controllers/stock_controller.py:347-351` `set_rate_of_stock_uom`, High).

##### 3.4.7 Subcontracting

- A whole `Subcontracting` module exists (`erpnext/modules.txt`, High). `SubcontractingController` extends `StockController` and parameterises both **outward** subcontracting (Subcontracting Order/Receipt) and **inward** subcontracting ("Subcontracting Inward Order" branch with `scio_detail` raw-material linkage) (`erpnext/controllers/subcontracting_controller.py:27-52`, High).
- Stock Entry purposes cover the material flows: Send to Subcontractor, Subcontracting Delivery, Subcontracting Return, Return Raw Material to Customer, Receive from Customer (`erpnext/stock/doctype/stock_entry/stock_entry.json:149`, High).
- Production Plan sub-assembly items may be `type_of_manufacturing = "Subcontract"` and are validated separately in the over-limit engine (`erpnext/controllers/status_updater.py:337-365`, High).

##### 3.4.8 Accounting core

- Single GL choke point `make_gl_entries` (§2.3): budget validation (`BudgetValidation`), accounting-period validation, disabled-account validation, Payment Ledger Entry creation for receivable/payable, and reverse-posting on cancel (`erpnext/accounts/general_ledger.py:34-74`, High).
- **Accounting Dimensions** with automatic offsetting entries per dimension (`general_ledger.py:77-110` `make_acc_dimensions_offsetting_entry`, High); the dimension-carrying doctypes are declared in hooks (`erpnext/hooks.py:573`, High).
- **Period closing** is enforced for a declared doctype list (Sales Invoice, Purchase Invoice, Journal Entry, Bank Clearance, Stock Entry, Dunning, …) (`erpnext/hooks.py:339-366`, High).
- Multi-currency payment allocation converts allocated amounts across exchange rates (`erpnext/accounts/doctype/payment_entry/payment_entry.py:913-921`, High).
- Invoice repost-on-change guard: `needs_repost` triggers validated accounting repost (`erpnext/accounts/doctype/sales_invoice/sales_invoice.py:1170-1172`, High).

##### 3.4.9 Replenishment

Automatic reorder of items runs as `reorder_item` (`erpnext/stock/reorder_item.py:14-24`, High) — scheduled material-request generation from reorder levels (mechanism High; scheduling wiring in hooks `scheduler_events`, `erpnext/hooks.py:468-495`, Medium for exact cadence).

#### 3.5 Capabilities not evidenced

The following were **not found** in this repository and are therefore *not evidenced* (searching for the concepts returned no dedicated implementations): regulatory chemical-compliance artifacts (e.g. SDS/GHS document management), hazardous-material transport classification, laboratory instrument integration, and recipe-scaling beyond BOM quantity math. Any such requirements would rely on the extensibility model (§4.4) rather than shipped features. (High confidence in the *absence of evidence*, not in absence of possibility.)

### 4. Technical Layer

#### 4.1 Language, framework, runtime

| Aspect | Evidence | Confidence |
|---|---|---|
| Python `>=3.14` required | `pyproject.toml:8` `requires-python = ">=3.14"` | High |
| Frappe framework app (metadata-driven, hooks-based) | `erpnext/hooks.py` throughout; app builds with `flit_core` (`pyproject.toml:36-38`) | High |
| Version stream `17.x.x-develop` | `erpnext/hooks.py:24` | High |
| JS/CSS bundles built through framework asset pipeline | `erpnext/hooks.py:27-30` (`erpnext.bundle.js` etc.) | High |
| Python deps: Unidecode, barcodenumber, rapidfuzz, holidays, googlemaps, plaid-python, python-youtube, mt-940, pdfplumber | `pyproject.toml:11-31` | High |
| Database | MariaDB/PostgreSQL via framework ORM (`frappe.qb`, `frappe.db` used ubiquitously, e.g. `status_updater.py:570-593`) | Medium (engines provided by framework, not this repo) |

#### 4.2 Architecture

- **Module → DocType → Controller** layering: 25 business modules (`erpnext/modules.txt:1-21`), each containing `doctype/<name>/{<name>.json, <name>.py, <name>.js, test_<name>.py}` bundles (repo layout, High).
- **Shared controller hierarchy** for cross-cutting transaction behaviour (§3.2, High).
- **Service extraction pattern**: newer code splits controller logic into service classes — e.g. Work Order `StatusService` ("Extracted from work_order.py … work_order.py keeps thin delegating stubs", `services/status.py:4-9`, High) and `QualityInspectionService` ("Extracted from StockController", `quality_inspection_service.py:4-8`, High).
- **Event wiring via hooks**: global `doc_events` apply SLA logic, transaction-deletion guards and company restrictions to every DocType (`erpnext/hooks.py:368-374`, High); scheduler events for periodic jobs (`erpnext/hooks.py:468-495`, High).
- **Raw-SQL + query-builder mix**: rollups use string-formatted SQL with escaped parameters (`status_updater.py:570-593`) alongside `frappe.qb` query-builder code (`services/status.py:49-61`) — High.

#### 4.3 Persistence model

- Each DocType JSON defines its table; submittable documents are immutable-after-submit at the framework level, with ERPNext posting **ledger records** (SLE, GL Entry, Payment Ledger Entry) as the accounting/inventory source of truth (§2.3, High).
- Cancellation is reversal, not deletion (`make_reverse_gl_entries` path, `general_ledger.py:73-74`; `make_gl_entries_on_cancel`, `stock_controller.py:281`, High).
- Aggregates (Bin planned qty, SO `work_order_qty`, Production Plan produced qty) are denormalised via `db_set`/`set_value` rollups (`services/status.py:327-459`, High).

#### 4.4 Extensibility model

- **Hooks**: `hooks.py` exposes doctype JS injection (`doctype_js`), class extension (`extend_doctype_class` — Address is overridden with `ERPNextAddress`), whitelisted-method overrides, website generators, jinja methods, calendars, treeviews (`erpnext/hooks.py:38-120`, High).
- **Regional overrides**: a `regional` module carries country-specific logic (`erpnext/regional/`, module list, High).
- **Custom fields / server scripts / fixtures** are framework capabilities configured by this app (e.g. install-time fixtures in `erpnext/setup/setup_wizard/operations/install_fixtures.py`, High for fixtures; Medium for the general mechanism since it lives in the framework).
- **Auto-cancel exemptions & accounting-dimension registration** are hook-declared extension points (`erpnext/hooks.py:453, 573`, High).

#### 4.5 Test coverage signals

- **515 `test_*.py` files** ship in the app (repo count at HEAD, High), colocated with their DocTypes (e.g. `erpnext/setup/doctype/authorization_control/test_authorization_control.py`).
- The build config includes a Frappe testing section with function-type validation (`pyproject.toml:40-42` `[tool.frappe.testing.function_type_validation]`, High).
- Controllers keep dedicated test packages (`erpnext/controllers/tests/`, High).

#### 4.6 Maintenance activity (git signals)

- HEAD commit dated 2026-07-27 (+0530) (`git log -1 --format=%ci`, High).
- **4,162 commits in the 6 months preceding HEAD** (`git log --since="6 months ago" --oneline | wc -l`, High) — a very actively maintained codebase.
- Recent commits are conventional-commit fixes referencing upstream PR numbers (e.g. `fix(stock): keep manufactured item rate at zero when inputs are free (#57334)`, `git log --oneline -5`, High), indicating the repo tracks the upstream ERPNext develop stream.

### 5. Non-Functional Snapshot

#### 5.1 Security / role model

- Role-based permissions are declared per DocType (`permissions` arrays; e.g. `sales_order.json:1800-1855`), enforced by the framework (High for declarations, Medium for enforcement).
- Whitelisted RPC endpoints check permissions explicitly where they mutate documents (e.g. `stop_unstop` checks `frappe.has_permission("Work Order", "write")` — `work_order.py:1126-1127`, High).
- Business-rule bypass is itself role-gated (over-delivery / over-billing roles, §2.2, High).
- Portal roles (Customer/Supplier) get scoped website permissions (`erpnext/hooks.py:333-336`, High); session creation can auto-provision a customer/supplier (`erpnext/hooks.py:78` `on_session_creation`, High).
- App access is gated by `check_app_permission` (`erpnext/hooks.py:13-21`, High).

#### 5.2 Auditability

- **309 DocType schemas enable `track_changes`** (repo-wide count, High), including Sales Invoice (`sales_invoice.json:2417`) and Stock Entry (`stock_entry.json:849`) — the framework then records field-level Version documents (Medium: Version storage is framework-side).
- Status transitions add timeline comments (`status_updater.py:211-213`, High).
- Ledgers are reversal-based, never destructive (§4.3, High); a governed **Transaction Deletion Record** flow exists for bulk deletion with a running-job guard applied to every doctype (`erpnext/hooks.py:372`, High).
- Period closing prevents back-posting for the declared doctype list (`erpnext/hooks.py:339-366` with `validate_accounting_period` at `general_ledger.py:53`, High).

#### 5.3 Scalability signals

- Background reposting of valuation (Repost Item Valuation + Stock Reposting Settings) decouples heavy recalculation from user transactions (`erpnext/stock/doctype/repost_item_valuation/`, High).
- Bulk Transaction module for mass document processing (`erpnext/modules.txt`, High as existence).
- Rollup queries are set-based SQL rather than per-row ORM loops (`status_updater.py:386-417` single query for pending-qty validation, High).
- Scheduler-driven jobs (hourly/daily) for reorder and similar batch work (`erpnext/hooks.py:468-495`, High).

#### 5.4 Technical health / age

- Codebase shows active refactoring toward service extraction with explanatory docstrings (§4.2), typed auto-generated annotation blocks in controllers (`serial_and_batch_bundle.py:57-62`, High), and modern Python requirements (>=3.14).
- Legacy residue is acknowledged in-code (e.g. `deprecation_dumpster.py` at app root; `oldfieldname` keys in DocType JSONs; a `use_legacy_budget_controller` accounting toggle at `general_ledger.py:45`) — High.
- A known-debt comment survives in the status engine ("TODO: revise accidential complexity where update has a double meaning", `status_updater.py:207`, High).

### 6. Evidence Index

| # | File path | Lines | Symbol / artifact | What it proves | Confidence |
|---|---|---|---|---|---|
| 1 | erpnext/hooks.py | 1-8 | app metadata | App name, publisher, GPLv3 licence | High |
| 2 | erpnext/hooks.py | 25 | develop_version | Version stream 17.x.x-develop | High |
| 3 | erpnext/hooks.py | 13-21 | add_to_apps_screen / check_app_permission | App-level access gate | High |
| 4 | erpnext/hooks.py | 38-60 | doctype_js / extend_doctype_class | JS injection & class-extension extensibility | High |
| 5 | erpnext/hooks.py | 78 | on_session_creation | Portal auto-provisioning of customer/supplier | High |
| 6 | erpnext/hooks.py | 81-92 | treeviews | Hierarchical masters (Account, Warehouse, …) | High |
| 7 | erpnext/hooks.py | 106-110 | jinja methods | SABB serial/batch print exposure | High |
| 8 | erpnext/hooks.py | 333-336 | has_website_permission | Portal permission scoping | High |
| 9 | erpnext/hooks.py | 339-366 | period_closing_doctypes | Period-closing enforcement list | High |
| 10 | erpnext/hooks.py | 368-374 | doc_events "*" | Global validate hooks (SLA, deletion guard, company restriction) | High |
| 11 | erpnext/hooks.py | 453 | auto_cancel_exempted_doctypes | Cancellation policy extension point | High |
| 12 | erpnext/hooks.py | 468-495 | scheduler_events | Hourly/daily scheduled jobs | High |
| 13 | erpnext/hooks.py | 573 | accounting_dimension_doctypes | Dimension-carrying doctypes | High |
| 14 | pyproject.toml | 8 | requires-python | Python >=3.14 | High |
| 15 | pyproject.toml | 11-31 | dependencies | Third-party Python deps | High |
| 16 | pyproject.toml | 36-42 | build-system / frappe.testing | flit build; framework test validation config | High |
| 17 | erpnext/modules.txt | 1-21 | module list | 25 business modules incl. Subcontracting, Quality Management | High |
| 18 | erpnext/setup/install.py | 20-24 | after_install | Analytics + shop-floor role creation | High |
| 19 | erpnext/setup/install.py | 56-61 | create_shop_floor_roles | Shop Floor Manager/User roles with desk access | High |
| 20 | erpnext/setup/install.py | 290-311 | create_default_role_profiles | Default Role Profiles | High |
| 21 | erpnext/setup/install.py | 393-403 | DEFAULT_ROLE_PROFILES | Inventory / Manufacturing role bundles | High |
| 22 | erpnext/selling/doctype/sales_order/sales_order.json | 1800-1855 | permissions | Role bindings on Sales Order | High |
| 23 | erpnext/selling/doctype/sales_order/sales_order.json | 1234 | status options | Sales Order state set | High |
| 24 | erpnext/buying/doctype/purchase_order/purchase_order.json | 898 | status options | Purchase Order state set | High |
| 25 | erpnext/stock/doctype/delivery_note/delivery_note.json | 1073 | status options | Delivery Note state set | High |
| 26 | erpnext/stock/doctype/purchase_receipt/purchase_receipt.json | 890 | status options | Purchase Receipt state set | High |
| 27 | erpnext/stock/doctype/material_request/material_request.json | 187 | status options | Material Request state set | High |
| 28 | erpnext/controllers/status_updater.py | 21-179 | status_map | Declarative status predicates for 10 doctypes | High |
| 29 | erpnext/controllers/status_updater.py | 190-217 | on_discard / set_status | Status recomputation + timeline comment | High |
| 30 | erpnext/controllers/status_updater.py | 238-264 | get_status | Reverse-order rule evaluation; doctypes without status field | High |
| 31 | erpnext/controllers/status_updater.py | 266-314 | validate_qty | Sign rules for returns; negative-rate gate | High |
| 32 | erpnext/controllers/status_updater.py | 337-365 | pp_subcontract_items | Subcontracted sub-assembly validation split | High |
| 33 | erpnext/controllers/status_updater.py | 386-417 | fetch_items_with_pending_qty | Set-based over-limit query | High |
| 34 | erpnext/controllers/status_updater.py | 419-466 | check_overflow_with_allowance | Allowance % + role bypass for over-delivery/billing | High |
| 35 | erpnext/controllers/status_updater.py | 468-514 | limits_crossed_error | OverAllowanceError; internal-party exemption | High |
| 36 | erpnext/controllers/status_updater.py | 533-548 | update_qty | Rollup into predecessor docs | High |
| 37 | erpnext/controllers/status_updater.py | 570-593 | _update_children | Raw-SQL rollup implementation | High |
| 38 | erpnext/controllers/accounts_controller.py | 77 | AccountsController | Base transactional controller | High |
| 39 | erpnext/controllers/stock_controller.py | 40 | StockController | Stock controller extends AccountsController | High |
| 40 | erpnext/controllers/stock_controller.py | 178-281 | make_gl_entries / make_sl_entries / make_gl_entries_on_cancel | Perpetual-inventory posting & reversal | High |
| 41 | erpnext/controllers/stock_controller.py | 331-334 | validate_inspection | Delegation to QualityInspectionService | High |
| 42 | erpnext/controllers/stock_controller.py | 341-351 | validate_customer_provided_item / set_rate_of_stock_uom | Zero valuation for customer items; stock-UOM rate | High |
| 43 | erpnext/controllers/selling_controller.py | 19 | SellingController | Selling controller inheritance | High |
| 44 | erpnext/controllers/buying_controller.py | 33 | BuyingController | Buying extends SubcontractingController | High |
| 45 | erpnext/controllers/subcontracting_controller.py | 27-52 | SubcontractingController.__init__ | Outward + inward subcontracting parameterisation | High |
| 46 | erpnext/controllers/taxes_and_totals.py | 30-46 | calculate_taxes_and_totals | Centralised tax/total engine | High |
| 47 | erpnext/manufacturing/doctype/work_order/work_order.json | 124 | status options | Work Order state set incl. reservation states | High |
| 48 | erpnext/manufacturing/doctype/work_order/work_order.py | 1034-1071 | delegating stubs | StatusService composition pattern | High |
| 49 | erpnext/manufacturing/doctype/work_order/work_order.py | 1090-1107 | get_disassembly_available_qty | Disassembly quantity guard | High |
| 50 | erpnext/manufacturing/doctype/work_order/work_order.py | 1122-1131 | stop_unstop | Permission-gated Stop/Unstop; Closed is blocked | High |
| 51 | erpnext/manufacturing/doctype/work_order/services/status.py | 4-9 | module docstring | Service-extraction refactor pattern | High |
| 52 | erpnext/manufacturing/doctype/work_order/services/status.py | 29-47 | validate_work_order_against_so | SO over-production allowance gate | High |
| 53 | erpnext/manufacturing/doctype/work_order/services/status.py | 88-127 | update_status / get_status | WO status derivation incl. Closed stickiness | High |
| 54 | erpnext/manufacturing/doctype/work_order/services/status.py | 129-191 | _submitted_status … _reservation_status | Not Started/In Process/Completed/reservation rules | High |
| 55 | erpnext/manufacturing/doctype/work_order/services/status.py | 193-243 | update_work_order_qty / _qty_allowance | Qty rollup from Stock Entries; overproduction allowance | High |
| 56 | erpnext/manufacturing/doctype/work_order/services/status.py | 255-305 | update_disassembled_qty / set_process_loss_qty | Disassembly cap; process loss rollup | High |
| 57 | erpnext/manufacturing/doctype/work_order/services/status.py | 307-465 | plan/SO/MR rollups | Cross-document quantity propagation | High |
| 58 | erpnext/manufacturing/doctype/job_card/job_card.json | 274 | status options | Job Card state set | High |
| 59 | erpnext/manufacturing/doctype/bom/bom.json | 166-182, 762 | is_active / is_default / is_submittable | BOM lifecycle flags & submittability | High |
| 60 | erpnext/manufacturing/doctype/bom/bom.py | 989-996 | validate_bom_currency / update_cost | BOM costing behaviours | High |
| 61 | erpnext/stock/doctype/stock_entry/stock_entry.json | 149 | purpose options | 13 Stock Entry purposes incl. subcontracting flows | High |
| 62 | erpnext/stock/doctype/stock_entry/stock_entry.json | 849 | track_changes | Stock Entry change tracking | High |
| 63 | erpnext/stock/doctype/quality_inspection/quality_inspection.json | 235-238 | status options | QI state set (Accepted/Rejected/Cancelled) | High |
| 64 | erpnext/stock/doctype/quality_inspection/quality_inspection.py | 265-311 | inspect_and_set_status etc. | Value/numeric/formula acceptance logic | High |
| 65 | erpnext/stock/doctype/quality_inspection_reading/quality_inspection_reading.json | 13-19, 154 | numeric / acceptance_formula | Reading types and formula semantics | High |
| 66 | erpnext/stock/services/quality_inspection_service.py | 21-27 | INSPECTION_FIELDNAME_MAP | Document-level QI flags per doctype | High |
| 67 | erpnext/stock/services/quality_inspection_service.py | 30-64 | QI_INCOMING/OUTGOING_PURPOSES | Purpose-based Stock Entry QI gating | High |
| 68 | erpnext/stock/services/quality_inspection_service.py | 70-120 | validate_inspection / validate_qi_presence | Warn-on-save, block-on-submit escalation | High |
| 69 | erpnext/stock/doctype/batch/batch.py | 194-213 | set_expiry_date | Shelf-life-derived batch expiry; mandatory when flagged | High |
| 70 | erpnext/stock/doctype/batch/batch.json | 41 | disabled field | Batch deactivation flag | High |
| 71 | erpnext/stock/doctype/serial_no/serial_no.json | 262 | status options | Serial No state set incl. Expired | High |
| 72 | erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py | 56-62 | SerialandBatchBundle | SABB document class + typed annotations | High |
| 73 | erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py | 1555-1608 | validate_batch_inventory / validate_batch_quantity | Negative-batch protection on save/cancel | High |
| 74 | erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py | 1610-1645 | remove_source_document_no | Reference detachment on cancel | High |
| 75 | erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py | 3033, 3256, 3289 | get_auto_batch_nos internals | Expired-batch exclusion + FEFO ordering | High |
| 76 | erpnext/stock/serial_batch_bundle.py | 504-508 | warranty_expiry_date | Serial warranty expiry maintenance | High |
| 77 | erpnext/stock/stock_ledger.py | 47, 1114-1119, 1726-1729 | FIFO/LIFO/Moving Average | Valuation engine implementations | High |
| 78 | erpnext/stock/stock_ledger.py | 104 | make_sl_entries | SLE posting entry point | High |
| 79 | erpnext/stock/stock_ledger.py | 2658-2660 | non_batchwise_valuation_batches | Batch/FIFO valuation interaction | High |
| 80 | erpnext/stock/doctype/item/item.json | 390, 442 | valuation_method / uoms | Per-item valuation options; UOM conversion table | High |
| 81 | erpnext/stock/doctype/stock_settings/stock_settings.json | 138, 369 | defaults | Global valuation default; FIFO/LIFO/Expiry pick preference | High |
| 82 | erpnext/stock/get_item_details.py | 1503-1512 | get_conversion_factor | UOM conversion resolution incl. variant fallback | High |
| 83 | erpnext/stock/doctype/stock_reservation_entry/stock_reservation_entry.json | 175 | status options | Stock Reservation state set | High |
| 84 | erpnext/stock/reorder_item.py | 14-24 | reorder_item | Automatic reorder mechanism | High |
| 85 | erpnext/accounts/general_ledger.py | 34-74 | make_gl_entries | GL choke point: budget, period, disabled-account checks; PLE; reversal | High |
| 86 | erpnext/accounts/general_ledger.py | 77-110 | make_acc_dimensions_offsetting_entry | Dimension offsetting entries | High |
| 87 | erpnext/accounts/general_ledger.py | 377-379 | make_entry | GL Entry document creation | High |
| 88 | erpnext/accounts/doctype/sales_invoice/sales_invoice.json | 1656, 2417 | status options / track_changes | SI state set; SI change tracking | High |
| 89 | erpnext/accounts/doctype/sales_invoice/sales_invoice.py | 1170-1175 | needs_repost / set_status | Repost guard; StatusService delegation | High |
| 90 | erpnext/accounts/doctype/purchase_invoice/purchase_invoice.json | 1289 | status options | PI state set | High |
| 91 | erpnext/accounts/doctype/payment_entry/payment_entry.py | 913-931 | allocation conversion / set_status | Multi-currency allocation; 3-state lifecycle | High |
| 92 | erpnext/accounts/doctype/payment_entry/payment_entry.json | 572 | status options | Payment Entry state set | High |
| 93 | git metadata at HEAD | — | 73224d3650…; log counts | HEAD SHA; 4,162 commits in prior 6 months; HEAD dated 2026-07-27 | High |
| 94 | repo-wide counts | — | 671 doctype JSONs; 515 test files; 309 track_changes schemas | Scale, test and audit signals | High |

### 7. Assumptions & Open Questions

#### Assumptions

1. **Framework behaviour is standard.** docstatus submit/cancel immutability, Version storage for `track_changes`, and permission enforcement are provided by the Frappe framework (not in this repo) and were assumed to behave as configured here (Medium).
2. **Transition arrows** in §3.3 assume documents advance through downstream-document creation in the usual order; the code derives statuses from percentages and does not forbid states being skipped (e.g. Draft → Completed for a zero-value Purchase Receipt) (Medium).
3. Upstream-tracking: commit messages reference `frappe/erpnext` PR numbers, so this repo is assumed to be a tracked fork/mirror of upstream ERPNext develop rather than an independently diverged codebase (Medium).
4. The database engines (MariaDB/PostgreSQL) and background workers (Redis queues) are assumed from framework convention; this repo contains no engine configuration (Low).

#### Open questions

1. **Deployment configuration** — no site config, worker sizing, or infrastructure definitions exist in this repo; actual scalability posture depends on the hosting bench, which is out of scope here.
2. **Which roles/allowances are actually configured** at the deploying organisation (over-delivery role, over-billing role, QI relaxation switch, valuation defaults) cannot be determined from code — they are runtime settings (`Stock Settings`, `Accounts Settings`, `Manufacturing Settings`).
3. **Chemical-industry-specific compliance** (SDS management, GHS labelling, ADR transport data) is not evidenced (§3.5); whether it is handled by custom fields/apps in the live system is unknown.
4. **Local divergence from upstream** — a diff against upstream `frappe/erpnext` was not performed; whether this fork carries customer-specific patches (beyond the commits sampled) is an open question.
5. The Job Card transition diagram (§3.3.6) is inferred from the status enum and controller flows; exact trigger conditions per transition were not exhaustively traced.

## Part 3 — Application Dossier: qcadoo MES/WMS (Chem_mes)


### 1. Overview & Method

| Item | Value |
|---|---|
| Repository | `SachetCognition/Chem_mes` |
| Branch analysed | `master` |
| HEAD commit analysed | `4f1ece36ee9584355c637669f3f6a2dd73f752a5` ("Merge branch 'dev'") |
| Application name (self-declared) | **qcadoo MES** — "an Internet application for production management targeted at small and medium companies. It combines the functions of large ERP systems, adapting it to the specific character of Small and Medium Companies." (`README.md`, lines 3–5) |
| Product version | Maven version `1.5-SNAPSHOT`, user-facing build version `3.1.16` (`pom.xml`, lines 15 and 44) |
| Licence | GNU Affero General Public License (`pom.xml`, lines 32–36; `LICENSE.txt`) |

#### 1.1 How evidence was gathered

- Static reading of the repository at the commit above: Maven POMs, plugin descriptors (`qcadoo-plugin.xml`), XML model/view definitions, Java sources (state enums, `*StateChangeDescriber` classes, services, validators, hooks), PL/pgSQL schema dumps under `mes-application/src/main/resources/schema/`, localisation `.properties` files, and `git log` statistics.
- **No runtime testing** was performed for this dossier; all claims are grounded in source artefacts.
- Every material claim carries a file-path citation and a confidence label (**High** / **Medium** / **Low**). Capabilities with no code evidence are explicitly stated as *not evidenced*.
- For state machines, the per-entity `StateEnum` implementations (with `canChangeTo(...)` methods) and the `*StateChangeDescriber` classes in each plugin are treated as the authoritative source. Where an enum implements `canChangeTo`, both states **and** transitions are directly evidenced (High). Where an enum has no transition logic (e.g. `DocumentState`, `MasterOrderState`), states are High and transition arrows are inferred from surrounding service code and labelled Medium.

#### 1.2 Limitations

- **Line-number citations are valid only at commit `4f1ece36ee9584355c637669f3f6a2dd73f752a5`.** Any later commit may shift line numbers.
- The qcadoo *framework* itself (`com.qcadoo:qcadoo-plugin`, `qcadoo-model`, `qcadoo-view`, `qcadoo-security`, version `1.5-SNAPSHOT`, resolved from an external Nexus) is **not** part of this repository; framework-level behaviour (ORM, view engine, security filter chain) is only evidenced here through its usage and dependency declarations (`pom.xml`, lines 52–101).
- The repository is the **Community version**; the README states that Gantt planning, warehouse material flow, maintenance planning, REST integration API and SCADA/ERP connectors are features of the **Commercial** version (`README.md`, lines 17–29) — yet this repo does contain gantt, material-flow and maintenance plugins, so the README feature split should be treated with caution (Medium).
- Some plugins (e.g. `mes-plugins-column-extension`, `mes-plugins-time-gaps-preview`) were surveyed only at descriptor level; deep behaviour of every one of the 55 plugins is out of scope.

---

### 2. Business Layer

#### 2.1 Purpose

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

#### 2.2 Personas / roles (shipped security model)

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

#### 2.3 Business object model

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

#### 2.4 Business consequences of the design

- **Lifecycle-first governance.** Every core business object is a state machine with per-transition role gating and a persisted `*StateChange` audit entity (e.g. `documentStateChange.xml`, `technologyStateChange.xml`, `maintenanceEventStateChange.xml`, `stocktakingStateChange.xml` model files exist in the respective plugins). Business consequence: strong process discipline and auditability, at the cost of many manual approval steps (High).
- **Stock is batch-native.** A `Resource` is an individual, batch-linked, expiration-dated lot at a storage location — not an aggregate quantity. Consequence: full lot traceability and FEFO capability out of the box, which fits shelf-life-controlled chemical inventory (High).
- **Demand and execution are decoupled.** `MasterOrder`/`SalesPlan` (demand) generate `Order`s (execution), which in turn drive warehouse issues, production tracking and balancing. Consequence: the same production engine serves make-to-order and plan-driven modes (High for the entities; Medium for the interpretive framing).
- **Deep parameterisation.** Warehouse behaviour (picking algorithm, `draftMakesReservation`), order workflows and document flows are governed by location- and global-parameters rather than code changes (`LocationFieldsMFR.java`, line 34; `documentPositionParameters.xml`) (High).

---

### 3. Functional Layer

#### 3.1 Capability map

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

#### 3.2 State machines (core lifecycles)

All state sets below are read directly from the `StateEnum` classes; unless noted, transitions are also directly evidenced by `canChangeTo(...)` bodies (High/High). The `mes-plugins-states` framework (`AbstractStateChangeDescriber`, `StateEnum`) provides the machinery; each `*StateChangeDescriber` binds an entity to its `*StateChange` audit model.

##### 3.2.1 Order (production order) — `OrderState.java`, lines 33–81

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

##### 3.2.2 Technology — `TechnologyState.java`, lines 33–69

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

##### 3.2.3 Warehouse Document — `DocumentState.java`, line 33 (states High; arrows Medium — no `canChangeTo`, transition inferred from `ResourceManagementServiceImpl.createResources` being invoked on acceptance)

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> ACCEPTED : accept (creates/consumes Resources)
    ACCEPTED --> [*]
```

Document types: `01receipt`, `02internalInbound`, `03internalOutbound`, `04release`, `05transfer` (`DocumentType.java`, lines 33–34) (High).

##### 3.2.4 Delivery — `DeliveryState.java`, lines 31–79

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

##### 3.2.5 Maintenance Event (reactive) — `MaintenanceEventState.java`, lines 33–89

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

##### 3.2.6 Planned Event (proactive maintenance) — `PlannedEventState.java`, lines 33–96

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

##### 3.2.7 Master Order — `MasterOrderState.java`, line 32 (states High; arrows Medium — enum defines no `canChangeTo`; ordering inferred from the numeric state prefixes `01new` … `04declined`)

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

##### 3.2.8 Production Tracking — `ProductionTrackingState.java`, lines 31–65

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

##### 3.2.9 Genealogy Batch and Tracking Record — `BatchState.java` lines 31–44; `TrackingRecordState.java` lines 31–65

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

##### 3.2.10 Supply negotiation chain — `RequestForQuotationState.java` / `OfferState.java` (both lines 31–51) and `NegotiationState.java` (lines 31–58)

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

##### 3.2.11 Other evidenced lifecycles (states and transitions High)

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

#### 3.3 Key business rules and gating logic (selection)

1. **Order state prerequisites** — see §3.2.1 (`OrderStateValidationService`, lines 44–61) (High).
2. **Warehouse picking algorithm per warehouse.** Each location carries an `algorithm` field; document acceptance selects resources by FEFO (`min(expirationdate)`), FIFO (`min(time)`), LEFO (`max(expirationdate)`) or LIFO (`max(time)`) (`WarehouseMethodOfDisposalService.java`, lines 23–36; `ResourceManagementServiceImpl.java`, lines 1015–1024 and 1207–1216) (High).
3. **Draft-makes-reservation.** If a warehouse has `draftMakesReservation = true`, saving a draft outbound document position creates a `Reservation` locking stock (`ReservationsService.java`, lines 66–68). The flag cannot be flipped while draft documents exist for the location (`LocationValidators.java`, lines 56–61) (High).
4. **Document acceptance creates/consumes resources.** `ResourceManagementServiceImpl.createResources(document)` dispatches by document type — receipts/internal inbound create `Resource` rows; releases/outbound consume them per the algorithm (`ResourceManagementServiceImpl.java`, lines 119–135 and onward) (High).
5. **Batch blocking gates usage.** A Batch can be toggled TRACKED ↔ BLOCKED (`BatchState.java`, lines 31–44); blocked batches are the mechanism for quarantining suspect lots (states High; downstream enforcement not fully audited — Medium).
6. **Two-tier maintenance flow.** Reactive `MaintenanceEvent` (failure/issue/proposal) can be promoted to PLANNED, feeding the proactive `PlannedEvent` cycle with plan/realization/acceptance stages and role-gated actions (`ROLE_EVENTS_PLAN`, `ROLE_EVENTS_ACCEPT`, …) (High).
7. **Deliveries approval ladder with per-transition roles** (`ROLE_DELIVERIES_STATES_ACCEPT/APPROVE/DECLINE/OTHER`) (High).
8. **Archiving is an explicit, chunked batch process**: `archive(_rows)` executes `archive_data`, `remove_archived_data`, `mark_as_archived` (`mes_db_en.sql`, lines 292–300); `archive_connected_tables_all` walks `arch_masterorders_masterorder`, `arch_orders_order`, `arch_productioncounting_productiontracking`, etc. (lines 333–512) (High).

---

### 4. Technical Layer

#### 4.1 Languages, frameworks, versions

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

#### 4.2 Architecture — plugin model

- The application is a **composition of 55 plugin modules** under `mes-plugins/` plus the `mes-application` assembly (module list in `mes-plugins/pom.xml`; directory census at HEAD) (High).
- Each plugin has a **`qcadoo-plugin.xml` descriptor** declaring its models, views, menu items, localisation bundles and security roles (e.g. `mes-plugins-basic/src/main/resources/qcadoo-plugin.xml`, lines 75–101) (High).
- **Entities are defined declaratively in XML** (`<model>` files with `<fields>`, `<hooks>`, validators); Java constant classes (`*Fields`) mirror field names, and services access entities generically via `DataDefinitionService`/`Entity` (e.g. `reservation.xml` lines 30–42 with `ReservationHooks` onSave/onCopy) (High).
- **Cross-plugin extension**: models reference other plugins' models with `plugin=` attributes; plugins can be optional and code checks `PluginUtils.isEnabled("...")` at runtime (`OrderStateValidationService.java`, line 59) (High).
- The **states framework** (`mes-plugins-states`) supplies `StateEnum`, `AbstractStateChangeDescriber`, state-change phases and message holders; each domain plugin contributes a describer binding entity + `*StateChange` model (e.g. `OrderStateChangeDescriber.java`, `TechnologyStateChangeDescriber.java`, `DeliveryStateChangeDescriber.java` — 20+ describers repo-wide) (High).

#### 4.3 Persistence

- PostgreSQL with **full schema dumps per language/edition**: `mes_db_en.sql`, `mes_db_pl.sql`, `mes_db_cn.sql`, `mes_db_fr.sql`, plus `wms_db_*` and `aps_db_*` variants (`mes-application/src/main/resources/schema/`); the EN dump is ~70k lines (High).
- Heavy use of **PL/pgSQL functions** for setup and maintenance: `add_group`, `add_group_role`, `add_role`, `add_sequences`, `add_view_item` (`mes_db_en.sql`, lines 45–269) (High).
- **`arch_` archiving subsystem**: `add_archived_column()` adds an `archived boolean` to every `arch_*` table (lines 23–35); `archive(_rows)` orchestrates `archive_data` → `remove_archived_data` → `mark_as_archived` (lines 292–300); `archive_connected_tables_all()` iterates master orders, orders, order state changes, production trackings, anomalies, repair orders, etc. (lines 333–512). A dedicated `ROLE_ARCHIVING` exists (High).
- Numerous read-model **`*Dto` XML models** (e.g. `documentDto.xml`, `resourceStockDto.xml`, `palletStorageStateDto.xml`) backed by database views for grid performance (High for existence; Medium for the view-backing generalisation).

#### 4.4 Extensibility model

- New capability = new plugin module: descriptor + XML models + XML views + Java hooks/listeners/services + localisation bundles. The 6 `tech-subcontr*` plugins and `column-extension` plugin illustrate layered feature composition over base plugins (High).
- Field-level extension of other plugins' models and menu contributions are done in descriptors; optional-dependency behaviour via `PluginUtils.isEnabled` (High).

#### 4.5 Test coverage signals

- **210 `*Test.java` files** among ~3,160 non-generated Java sources (~6–7% file ratio) at HEAD (repo census) (High for counts; interpretation Medium).
- Tests are concentrated in older core plugins (states framework has its own `MockStateChangeDescriber`, `TestState` fixtures); no integration/end-to-end test harness is present in the repo (High).
- `mvn test` is the blueprint-documented test path; CI configuration is **not present** in the repository (no `.github/workflows`, no `Jenkinsfile` at HEAD), though the last commit author is `jenkins`, implying external CI (Medium).

#### 4.6 Maintenance activity (git signals)

Commits per year (from `git log`, full history): 2010: 2,069 · 2011: 3,162 · 2012: 2,407 · 2013: 1,225 · 2014: 771 · 2015: 1,000 · 2016: 1,340 · 2017: 1,242 · 2018: 415 · 2019: 452 · 2020: 664 · 2021: 686 · 2022: 646 · 2023: 579 · 2024: 416 · 2025: 340 · 2026 (to date): 149 (High).

- Last commit at HEAD: `2026-07-13`, author `jenkins`, "Merge branch 'dev'"; preceding commits bump the schema to 3.1.16 (High).
- Interpretation: a mature (16-year) codebase in steady maintenance mode (~300–650 commits/year over the last five full years), still actively released (Medium).

---

### 5. Non-Functional Snapshot

| Dimension | Findings | Confidence |
|---|---|---|
| **Security / role model** | Spring-Security-based; 3-tier hierarchy (SUPERADMIN > ADMIN > USER, `security.properties` lines 25–26) plus 151 declared functional roles, many at individual state-transition granularity (§2.2). Group/role provisioning via PL/pgSQL helpers. | High |
| **Auditability** | Every state-managed entity persists a `*StateChange` record (dedicated XML models such as `documentStateChange.xml`, `orderstatechange` tables appear in the archive walker, `mes_db_en.sql` line 444). Resource corrections keep before/after attribute value snapshots (`resourceAttributeValueBeforeCorrection.xml` / `...AfterCorrection.xml`). | High |
| **Scalability signals** | Single-database, single-WAR Tomcat deployment; DTO/view read models for grids; explicit chunked archiving (`archive(_rows)`) to keep operational tables lean — a design that anticipates data growth rather than horizontal scaling. No clustering/queueing infrastructure evidenced. | High (evidence) / Medium (interpretation) |
| **Technical health / age** | Java 8 + snapshot dependency on qcadoo 1.5-SNAPSHOT from a vendor Nexus; AspectJ compile-time weaving; XML-defined models/views. Codebase dates from 2010; active but conservative maintenance. Dependency on an external snapshot repository is a supply-chain/reproducibility risk. | High (facts) / Medium (risk framing) |
| **Localisation** | Localisation bundles per plugin (`*_en.properties`, `_pl`, `_cn`, `_fr` variants; per-language DB dumps), Polish-first product with full EN vocabulary. | High |
| **Deployment** | Tomcat archive assembled by `mes-application` (`-Ptomcat` profile); DB creds in flat `db.properties` per environment (`conf/dev`, `conf/prod`, `conf/tomcat`, …). | High |

---

### 6. Evidence Index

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

### 7. Assumptions & Open Questions

#### Assumptions

1. **The `dev`→`master` merge flow with `jenkins` authorship implies an external CI/release pipeline**; no pipeline definition exists in-repo (Medium).
2. **Framework behaviour** (ORM mapping of XML models to PostgreSQL tables, view rendering, Spring Security filter wiring) is assumed to follow the qcadoo framework contracts implied by dependency usage; the framework source is outside this repo (Medium).
3. Master Order and warehouse Document transition arrows were inferred from numeric state prefixes and service call sites, as noted in §3.2.3/§3.2.7 (Medium).
4. The `goodfood` / `integrationbartender` / `repairs` tables referenced by the archive walker (`mes_db_en.sql` lines 384–506) suggest sibling plugins that are **not present in this repo's plugin set** — the schema is broader than the shipped community plugin list (Medium).

#### Open questions

1. **Which qcadoo framework revision does `1.5-SNAPSHOT` actually resolve to?** Snapshot resolution from `nexus.qcadoo.org` makes builds non-reproducible over time.
2. **Is the WMS state-synchronisation with external warehouse systems (per `wms_db_*.sql` schema variants) used in this deployment?** No integration endpoint code was found in the plugin set.
3. **How are the 151 roles actually grouped for this customer?** The shipped SQL provides provisioning functions but the concrete group→role assignments live in deployment data, not the repo.
4. **What subset of the 55 plugins is enabled in production?** `PluginUtils.isEnabled` checks (including a customer-specific `"ziepiwowarski"` plugin key in `OrderStateValidationService.java`, line 59) show behaviour varies with plugin activation.
5. **Chemical-industry compliance features** (hazard classification, SDS, regulatory reporting) are not evidenced anywhere in the codebase — are they handled outside this system?
6. **Archiving cadence**: `archive(_rows)` exists but no in-repo scheduler invokes it; is it run by an external cron/job?

## Part 4 — Common Capability Model

Neutral taxonomy for a chemical manufacturer's ERP/MES estate. Ratings per the scale in Part 1; each cell cites evidence and confidence (H/M/L).

| # | Capability | Chem_erpnext | Chem_mes |
|---|------------|--------------|----------|
| 1 | Product/material master | **Rich** — `erpnext/stock/doctype/item` with variants, attributes, barcodes, defaults, supplier/customer codes (H) | **Adequate** — `basic/model/product.xml`, product families, attributes via `basic/model/attribute.xml`, `productAttributeValue.xml` (H) |
| 2 | Units of measure & conversions | **Rich** — `setup/doctype/uom`, `uom_conversion_factor`, `stock/doctype/uom_category` (H) | **Adequate** — additional unit + `conversion` on resources/positions, `materialFlowResources/model/resource.xml:58-66` (H) |
| 3 | Batch/lot master & expiry | **Rich** — `stock/doctype/batch/batch.py:194` `set_expiry_date` from item shelf life (H) | **Adequate** — `advancedGenealogy/model/batch.xml`; expiry lives on the stock `resource` (`resource.xml:51 expirationDate`) not the batch (H) |
| 4 | Serial-number tracking (stock) | **Rich** — `stock/doctype/serial_no`, unified `serial_and_batch_bundle.py:56` (H) | **Absent** for stock — repo-wide search for `serialNumber` in model XML finds it only on equipment (`cmmsMachineParts/model/tool.xml`, workstation views), never on resources/positions (H) |
| 5 | Forward/backward batch genealogy | **Basic** — traceable via SABB ledger joins; no dedicated genealogy object (M) | **Rich** — dedicated `mes-plugins-advanced-genealogy` (`trackingRecord.xml`, `usedBatchSimple.xml`, `genealogyReport.xml`) with batch states TRACKED/BLOCKED (`BatchState.java`) (H) |
| 6 | Batch quality blocking | **Adequate** — batch/serial rejection via inspection status gating (`stock_controller.py:627`) (M) | **Adequate** — `resource.xml:88-89` `qualityRating`, `blockedForQualityControl`; batch BLOCKED state (H) |
| 7 | BOM / recipe definition | **Rich** — `manufacturing/doctype/bom` (+`bom_operation`, `bom_creator`, `routing`), versioned via `bom_update_log` (H) | **Rich** — `mes-plugins-technologies` operation trees (TOC), technology states DRAFT/CHECKED/ACCEPTED/OUTDATED (`TechnologyState.java:33-66`), `mes-plugins-technologies-generator` (H) |
| 8 | Co-/by-products & waste | **Adequate** — BOM scrap/`bom_explosion_item`, process loss (M) | **Adequate** — waste flag on resources (`resource.xml:68`), by-product handling in technology tree (M) |
| 9 | Production order lifecycle | **Rich** — Work Order statuses Draft…Cancelled (`work_order.json:124`), `StatusUpdater` engine (`controllers/status_updater.py:182`) (H) | **Rich** — guarded enum transitions PENDING→ACCEPTED→IN_PROGRESS→COMPLETED / DECLINED / INTERRUPTED / ABANDONED (`OrderState.java:33-75`) with `OrderStateValidationService` (H) |
| 10 | Operation-level execution (job/task) | **Rich** — `job_card` with time logs, scheduled time, sub-operations (H) | **Rich** — operational tasks (`OperationalTaskStateStringValues.java`), production trackings per TOC (H) |
| 11 | Shift-based production recording | **Basic** — job card time logs; no shift model in manufacturing (M) | **Rich** — `mes-plugins-production-per-shift`, `mes-plugins-assignment-to-shift` (H) |
| 12 | Production counting & reconciliation | **Basic** — stock entries against work order; no dedicated balance report object (M) | **Rich** — `mes-plugins-production-counting` production balance of materials & labour (H) |
| 13 | Master production scheduling / MRP | **Rich** — `production_plan`, `master_production_schedule`, `sales_forecast`, `material_request` generation (H) | **Adequate** — `mes-plugins-master-orders`, `mes-plugins-material-requirements`, `material-requirement-coverage-for-order` (H) |
| 14 | Finite scheduling / Gantt | **Basic** — job-card scheduled times, workstation capacity; no Gantt engine (M) | **Rich** — `mes-plugins-production-scheduling`, `gantt-for-operation`, `gantt-for-shifts`, `line-changeover-norms` (H) |
| 15 | Downtime/stoppage capture | **Basic** — `manufacturing/doctype/downtime_entry` (H) | **Rich** — dedicated `mes-plugins-stoppage` plugin tied to orders/shifts (H) |
| 16 | Subcontracting (outsourced ops) | **Rich** — dedicated `erpnext/subcontracting` module (orders, receipts, supplied items, subcontracting BOM) (H) | **Adequate** — `mes-plugins-tech-subcontracting` + 5 satellite plugins for deliveries/negotiations/tasks/counting (H) |
| 17 | Quality inspection (incoming/in-process/final) | **Rich** — `stock/doctype/quality_inspection` (+parameters, templates, readings), submit-gating `check_item_quality_inspection` (`stock_controller.py:627`) (H) | **Basic** — `basic/model/qualityCard.xml` (state 01new/02accepted/03rejected, sampling dictionary, m2m products; linked from `technology.xml:75`); no parametric inspection/readings engine found (H) |
| 18 | Quality management system (QMS: NC/CAPA/procedures) | **Rich** — `quality_management` module: `non_conformance`, `quality_action`, `quality_procedure`, `quality_review`, `quality_goal` (H) | **Absent** — searched all 55 plugins for nonconformance/CAPA/audit entities; none found (H) |
| 19 | Warehouse structure (locations/pallets) | **Adequate** — warehouse tree + `putaway_rule`; no pallet/load-unit model (H) | **Rich** — `storageLocation`, `palletNumber`, `typeOfLoadUnit` on resources (`resource.xml:56-65`) (H) |
| 20 | Stock instance granularity | **Adequate** — aggregate `Bin` + immutable `Stock Ledger Entry`; batch detail via SABB (H) | **Rich** — `resource` = one physical stock instance with batch, expiry, pallet, price, conversions (`resource.xml:27-93`) (H) |
| 21 | Warehouse documents (receipt/release/transfer) | **Rich** — Stock Entry, Purchase Receipt, Delivery Note with docstatus 0/1/2 submit-cancel ledger model (H) | **Rich** — `materialFlowResources` documents, two-state DRAFT/ACCEPTED (`DocumentState.java:31-33`) with PL/pgSQL acceptance (H) |
| 22 | Stock reservations | **Adequate** — `stock/doctype/stock_reservation_entry` gated by `enable_stock_reservation` setting (`stock_reservation_entry.py:678`) (H) | **Rich** — `reservation` model per resource/position; "draft makes reservation" parameter (`resource.xml:70-77`) (H) |
| 23 | Picking strategies (FEFO/FIFO) | **Adequate** — pick list with serial/batch selection, valuation FIFO/moving-average (M) | **Rich** — FIFO/LIFO/FEFO/LEFO warehouse algorithms (`WarehouseAlgorithm.java:27`) driving automated resource selection (H) |
| 24 | Min/max & replenishment | **Rich** — `item_reorder`, reorder-driven material requests (H) | **Adequate** — `mes-plugins-warehouse-minimal-state`, `deliveries-min-state` (H) |
| 25 | Inbound deliveries / supplier logistics | **Adequate** — Purchase Receipt + landed cost vouchers (H) | **Rich** — `mes-plugins-deliveries` with lifecycle DRAFT/PREPARED/DURING_CORRECTION/APPROVED/DECLINED (`DeliveryState.java:31-49`) (H) |
| 26 | Procurement commercials (RFQ/PO/supplier) | **Rich** — full `buying` module: RFQ, supplier quotation, PO, supplier scorecard (H) | **Adequate** — `mes-plugins-supply-negotiations` (RFQ/offers), company/supplier master (H) |
| 27 | Sales & order-to-cash | **Rich** — `selling` module: quotation→sales order→delivery→invoice, pricing rules (H) | **Basic** — `mes-plugins-master-orders` groups production for sales demand; no pricing/quotation/invoicing (H) |
| 28 | Financial accounting (GL/AR/AP) | **Rich** — `accounts` module, double-entry `GL Entry`, payment ledger (H) | **Absent** — searched plugins for ledger/journal/invoice entities; only cost records exist (H) |
| 29 | Product & order costing | **Rich** — valuation (FIFO/MA), landed costs, `workstation_cost`, `item_standard_cost` (H) | **Rich** — `cost-calculation` + `cost-norms-for-{materials,operation,product}` plugins, labour cost in production balance (H) |
| 30 | Fixed assets | **Rich** — `assets` module with depreciation schedules (H) | **Absent** — no asset/depreciation entities found; machines are workstations only (H) |
| 31 | Maintenance / CMMS | **Basic** — `maintenance` module (visits/schedules for sold items), `downtime_entry` (M) | **Rich** — `mes-plugins-cmms-machine-parts`: MaintenanceEvent states NEW/IN_PROGRESS/EDITED/CLOSED/REVOKED/PLANNED/ACCEPTED (`MaintenanceEventState.java:33-82`), planned events, machine parts (H) |
| 32 | Labour/staff & wage data | **Basic** — operator on job card; HR/payroll lives outside this repo (M) | **Adequate** — `basic` staff/staffSkill models, `mes-plugins-wage-groups`, labour cost capture (H) |
| 33 | Reporting & analytics | **Rich** — hundreds of report definitions per module + report framework (H) | **Adequate** — Jasper-style PDF/XLS reports per plugin (work plans, genealogy, balances) (M) |
| 34 | Extensibility & customisation | **Rich** — Frappe hooks (`erpnext/hooks.py`), custom fields, server scripts, DocType metadata (H) | **Adequate** — qcadoo plugin system (55 plugins, `qcadoo-plugin.xml` descriptors), model extension XML (H) |
| 35 | External integration/API | **Rich** — REST for every DocType via Frappe + `erpnext_integrations`, EDI module (H) | **Basic** — selected Spring `@RestController`s (e.g. `TechnologyApiController.java`), WMS-state sync fields (M) |
| 36 | Access control / roles | **Rich** — role-based DocType permissions; standard roles installed in `setup/install.py:396-402` (H) | **Adequate** — `ROLE_*` authorisation per menu/view (`defaultAuthorizationRole`, e.g. orders `qcadoo-plugin.xml:544-551`) (H) |
| 37 | Audit trail / document history | **Rich** — Frappe versioning + immutable submitted documents (docstatus) (M) | **Adequate** — `*StateChange` audit entities per lifecycle (`batchStateChange.xml`, `qualityCardStateChange.xml`, `DocumentStateChangeService`) (H) |
| 38 | Archiving / data lifecycle | **Basic** — no dedicated archive subsystem; closes via status (M) | **Rich** — PL/pgSQL archiving of completed orders to `arch_` tables (`mes-application` schema) (M) |

## Part 5 — Cross-Application Comparison

### 5.1 Capability overlap matrix

| Area | Overlap? | Notes |
|---|---|---|
| Product master, UOM | **Full overlap** | Both maintain independent product masters — dual-master risk. |
| Batch & traceability | **Overlap, different depth** | ERPNext: batch+SABB in ledger; MES: genealogy graph + blockable batches. |
| BOM vs Technology | **Overlap, different shape** | ERPNext BOM is a costed bill w/ routing; MES Technology is a stateful operation tree (TOC) that gates order acceptance. |
| Manufacturing orders | **Full overlap** | Work Order vs Order — both stateful; MES adds shift/counting depth, ERPNext adds plan/MRP depth. |
| Warehouse | **Overlap, different granularity** | ERPNext aggregate bins vs MES per-resource instances with pallets/locations. |
| Inbound procurement | **Overlap** | ERPNext PO/Receipt (commercial) vs MES Deliveries/Negotiations (logistical). |
| Quality | **Partial** | ERPNext inspection + QMS; MES quality cards + resource blocking only. |
| Costing | **Overlap** | Valuation-driven (ERPNext) vs norm-driven (MES). |
| Finance, sales, assets | **ERPNext only** | No MES counterpart. |
| Shift execution, Gantt scheduling, CMMS, archiving | **MES only** | No ERPNext counterpart of comparable depth. |

### 5.2 Data-model comparison (consolidation-critical concepts)

| Concept | Chem_erpnext | Chem_mes | Semantic mismatch risk |
|---|---|---|---|
| Stock quantum | `Bin` (aggregate per item-warehouse) + append-only `Stock Ledger Entry`; batch/serial detail in `Serial and Batch Bundle` (`serial_and_batch_bundle.py:56`) | `resource` — one row per physical stock instance with batch, expiry, pallet, storage location, price, reservations (`resource.xml:27-93`) | **High.** Aggregate-ledger vs instance model; migrating MES resources means synthesising SLEs/SABBs (or losing pallet identity). |
| "Batch" | `Batch` master w/ expiry derived from item shelf life (`batch.py:194`) | `advancedGenealogy` batch with lifecycle TRACKED/BLOCKED; expiry stored per-resource, not per-batch (`resource.xml:51`) | **High.** Same word, different owner of expiry and blockability; one MES batch can have resources with different expiry dates. |
| Recipe | `BOM` — versioned quantity bill + routing; separate `Routing`/`Operation` masters | `technology` — operation tree where materials attach to nodes (TOC); has its own approval lifecycle (`TechnologyState.java`) | **High.** Tree-with-attached-materials vs flat-bill-plus-routing; TOC node identity has no ERPNext equivalent. |
| Production order | `Work Order` — status field driven by `StatusUpdater` (`status_updater.py:182`), stock reservation statuses (`work_order.json:124`) | `order` — enum-guarded transitions with validation service (`OrderState.java:33-75`); requires ACCEPTED technology | **Medium.** Comparable lifecycles but different gating (WO gates on stock; MES order gates on technology state). |
| Warehouse document | Stock Entry / Purchase Receipt / Delivery Note; three-valued docstatus (draft/submitted/cancelled), cancellation reverses ledger | `document` (receipt/release/transfer/internal) DRAFT→ACCEPTED only (`DocumentState.java`); corrections via dedicated correction entities rather than cancel | **High.** No "cancel" in MES documents; reversal semantics differ fundamentally. |
| Quality record | `Quality Inspection` with parametric readings, gates submit of receipts/deliveries (`stock_controller.py:627`) | `qualityCard` (new/accepted/rejected + sampling dictionary, `qualityCard.xml:40-45`) attached to technologies; blocking done on resources | **Medium.** ERPNext inspects transactions; MES qualifies definitions and blocks stock. |
| Cost | Actual valuation (FIFO/moving average) flowing to GL | Norms (`cost-norms-for-*`) + calculated order cost; no GL | **High.** Actual-cost ledger vs standard-cost norms; reconciliation basis differs. |
| Party (supplier) | `Supplier` with commercial terms, scorecards | `basic` `company` model shared for own company & counterparties | **Medium.** |

### 5.3 User-journey comparison

| Journey | Chem_erpnext | Chem_mes |
|---|---|---|
| "Make a product" | Production Plan → Material Request → Work Order (Draft→Submitted→In Process) → Job Cards → Stock Entries → valuation & GL postings | Master Order → Order (PENDING→ACCEPTED→IN_PROGRESS) → operational tasks per shift → production trackings → warehouse documents → production balance |
| "Receive material" | Purchase Order → Purchase Receipt (inspection gate) → Bin/SLE update → landed cost → AP invoice | Delivery (DRAFT→…→APPROVED) → receipt document (DRAFT→ACCEPTED) → resources created with batch/pallet/expiry |
| "Trace a bad batch" | Query SABB/SLE ledger for batch movements; reject via inspection | Genealogy tracking record (used batches tree), block batch (TRACKED→BLOCKED) and/or `blockedForQualityControl` resources |
| "Cost a product" | BOM cost rollup from valuation rates + workstation costs | Cost calculation from material/operation/product norms + labour from production counting |

### 5.4 Business-rule divergence

| Rule | Chem_erpnext | Chem_mes |
|---|---|---|
| Can execution start without an approved recipe? | Work Order requires an active BOM (no approval state machine on BOM) | Order requires technology in ACCEPTED state (technology lifecycle enforced) |
| Document reversal | Cancel (docstatus 2) creates reversing ledger entries | Accepted documents immutable; corrections via `resourceCorrection`/correction docs |
| Quality gate location | Transaction submit-time gate (`check_item_quality_inspection`) | Stock-level blocking flags + batch state; no transaction gate found |
| Reservation trigger | Explicit reservation entries (feature-flagged) | Parameter-driven: draft documents may reserve (`Draft Makes Reservation`) |
| Expiry enforcement | Batch expiry blocks consumption at ledger validation | Expiry is data on resource; FEFO picking orders by it (enforcement is strategy-level) |

## Part 6 — Fit-Gap & Golden-Source Recommendations

**Scoring criteria & weights** (defaults per method): functional depth 40%, data-model fitness for a chemical manufacturer 30%, technical health 20%, extensibility 10%. Scores are qualitative syntheses of Part 4 ratings and Part 2–3 evidence.

| Capability area | Golden source | Rationale |
|---|---|---|
| Financial accounting, AR/AP, assets | **Chem_erpnext** | Only candidate (MES Absent, rows 28/30). |
| Sales & procurement commercials | **Chem_erpnext** | Full quote-to-cash / RFQ-to-PO flows vs MES demand containers only (rows 26–27). |
| Product master & UOM | **Chem_erpnext** | Richer variants/attributes/UOM structures (rows 1–2); MES attributes map onto Item attributes. |
| Quality management (QMS + parametric inspection) | **Chem_erpnext** | Parametric inspections with submit gating + NC/CAPA module vs quality cards (rows 17–18). |
| BOM/recipe & routing definition | **Split — flag** | ERPNext for costed bills; MES technology trees carry approval gating and TOC-level material mapping ERPNext cannot express directly (row 7, §5.2). |
| Shop-floor execution (shifts, counting, stoppages, tasks) | **Chem_mes** | Shift model, production counting/balance, stoppages (rows 10–12, 15). |
| Finite scheduling & changeovers | **Chem_mes** | Gantt scheduling + changeover norms (row 14). |
| Warehouse/WMS (locations, pallets, FEFO, reservations) | **Chem_mes** | Resource-instance model with pallets/storage locations/FEFO (rows 19–23). |
| Batch traceability/genealogy | **Chem_mes** | Dedicated genealogy graph and blockable batches (row 5, `BatchState.java:31-45`); ERPNext ledger joins are reconstructive, not modelled. |
| Maintenance/CMMS | **Chem_mes** | Full event/planned-event lifecycles + machine parts (row 31). |
| Costing | **Split — flag** | Actuals & GL integration (ERPNext) vs shop-floor norms & balances (MES); consolidation must pick a cost basis first. |

**White space (absent in BOTH — build or buy):**
- Parametric in-process SPC / LIMS-grade lab management (searched ERPNext `quality_management` & `stock` doctypes; MES plugins for control charts/labs — none).
- Formula/potency-based recipe adjustment (searched BOM and technology models for concentration/potency fields — none).
- Hazardous materials / SDS / regulatory compliance (searched both repos for SDS/GHS/hazard entities — none).
- Weighbridge/dispensing integration and electronic batch records (EBR) with e-signatures (no signature-bound execution records in either).
- Finite-capacity *optimisation* (both schedule; neither optimises).

## Part 7 — Consolidation Implications (constraints, not a plan)

1. **Stock-model impedance is the hardest constraint.** Any consolidation must decide early whether the system of record for stock is aggregate-ledger (ERPNext) or instance-based (MES resources); pallet & storage-location identity cannot round-trip through ERPNext's Bin/SLE model without extension (§5.2).
2. **Expiry ownership must be unified.** MES allows per-resource expiry within a batch; ERPNext assumes batch-level expiry. Migrating requires a policy decision (split batches vs lose granularity).
3. **Recipe approval gating is a compliance-relevant behaviour** that exists only in the MES (technology ACCEPTED gate). Whatever survives must preserve an approval state machine on recipes.
4. **Reversal semantics differ**: cancel-and-reverse (ERPNext) vs immutable-plus-correction (MES). Historical data migration and user retraining both hinge on this.
5. **Costing basis conflict** (actual valuation vs norms) must be resolved before any financial cut-over; parallel-running both bases will produce irreconcilable balances.
6. **Dual product masters exist today**; consolidation requires a mapping/ownership decision including MES additional-unit conversions per resource.
7. **The MES's declining commit activity and snapshot (`1.5-SNAPSHOT`) framework dependency** are supplier-risk constraints on any option that keeps the MES long-term.
8. **Role models are structurally different** (DocType-permission matrix vs per-view `ROLE_*` grants); a consolidated role catalogue must be designed from job functions, not lifted from either system.
9. **Genealogy and shift-counting data are MES-only historical assets**; retiring the MES without a migration path for genealogy trees breaks batch-recall traceability.
10. **Quality operates at different layers** (transaction gating vs stock blocking); a consolidated quality design must cover both layers or a recall/GRN scenario will regress.

## Appendix A — Assumptions Log

| # | Assumption |
|---|---|
| A1 | Branches analysed (`develop` for ERPNext, `master` for MES) are the production-relevant refs; no customer-specific forks considered. |
| A2 | qcadoo framework behaviour (states framework, security) inferred from its use sites in this repo; framework source not vendored here. |
| A3 | ERPNext HR/payroll handled outside this repo (separate `hrms` app not present); rated only on what this repo ships. |
| A4 | Weights for golden-source scoring are the playbook defaults; no user-specific weighting supplied. |
| A5 | "Chemical manufacturer" context taken from repo naming and user statement; no site-specific configuration data was available. |

## Appendix B — Open Questions

1. Which system is currently authoritative for the product master and batch numbering in production use?
2. Are MES `arch_` archive tables in active use, and what retention obligations apply?
3. Is the ERPNext instance running stock reservations and the quality-inspection submit gate in configuration?
4. What integrations (if any) already link the two systems (the MES has WMS-sync fields and limited REST controllers)?
5. Are there regulatory drivers (GMP/REACH) that mandate genealogy/EBR capabilities beyond what either system evidences?
6. What are actual data volumes (resources, SLEs, orders/year) — they materially affect the stock-model constraint (Implication 1)?

## Appendix C — Evidence Index (comparison parts)

Citations used in Parts 0–1 and 4–7. (Parts 2 and 3 carry their own evidence indexes.) All paths are relative to the repo roots at the stated commits.

| # | Repo | Path (line range) | Symbol | What it proves | Conf. |
|---|---|---|---|---|---|
| E1 | Chem_erpnext | `erpnext/modules.txt:1-21` | — | 21 shipped modules incl. Accounts, Assets, Quality Management, Subcontracting, EDI | High |
| E2 | Chem_erpnext | `erpnext/manufacturing/doctype/work_order/work_order.json:124` | `status` options | Work Order status set Draft…Cancelled incl. stock-reservation statuses | High |
| E3 | Chem_erpnext | `erpnext/controllers/status_updater.py:182` | `class StatusUpdater` | Central document lifecycle/status engine | High |
| E4 | Chem_erpnext | `erpnext/controllers/stock_controller.py:627` | `check_item_quality_inspection` | Quality inspection gates submit of stock documents | High |
| E5 | Chem_erpnext | `erpnext/stock/doctype/batch/batch.py:194-212` | `set_expiry_date` | Batch expiry derived from item shelf life | High |
| E6 | Chem_erpnext | `erpnext/stock/doctype/serial_and_batch_bundle/serial_and_batch_bundle.py:56` | `class SerialandBatchBundle` | Unified serial/batch carrier for stock vouchers | High |
| E7 | Chem_erpnext | `erpnext/setup/install.py:396-402` | `DEFAULT_ROLE_PROFILES` | Standard roles (Stock Manager, Manufacturing Manager…) shipped at install | High |
| E8 | Chem_erpnext | `erpnext/stock/doctype/stock_reservation_entry/stock_reservation_entry.py:678` | `validate_stock_reservation_settings` | Stock reservation is a feature-flagged subsystem | High |
| E9 | Chem_erpnext | `erpnext/subcontracting/doctype/` (directory) | — | Dedicated subcontracting orders/receipts/BOM DocTypes | High |
| E10 | Chem_erpnext | `erpnext/quality_management/doctype/` (directory) | — | QMS objects: non_conformance, quality_action, quality_procedure, quality_review, quality_goal | High |
| E11 | Chem_erpnext | `erpnext/manufacturing/doctype/` (directory) | — | production_plan, master_production_schedule, sales_forecast, job_card, plant_floor, downtime_entry, workstation_cost | High |
| E12 | Chem_erpnext | `erpnext/stock/doctype/` (directory) | — | putaway_rule, pick_list, item_reorder, item_standard_cost, quality_inspection*, uom_category, landed_cost_voucher | High |
| E13 | Chem_erpnext | git log (2019–2026) | — | ~3,500–5,700 commits/year sustained activity | High |
| E14 | Chem_mes | `mes-plugins/` (55 plugin directories) | — | Plugin footprint incl. stoppage, production-per-shift, wage-groups, warehouse-minimal-state | High |
| E15 | Chem_mes | `mes-plugins-orders/.../states/constants/OrderState.java:33-75` | `OrderState.canChangeTo` | Guarded order transitions PENDING→…→COMPLETED/DECLINED/INTERRUPTED/ABANDONED | High |
| E16 | Chem_mes | `mes-plugins-technologies/.../states/constants/TechnologyState.java:33-66` | `TechnologyState.canChangeTo` | Technology lifecycle DRAFT/CHECKED/ACCEPTED/DECLINED/OUTDATED | High |
| E17 | Chem_mes | `mes-plugins-material-flow-resources/.../constants/DocumentState.java:31-33` | `enum DocumentState` | Warehouse documents have only DRAFT and ACCEPTED states (no cancel) | High |
| E18 | Chem_mes | `mes-plugins-deliveries/.../states/constants/DeliveryState.java:31-49` | `DeliveryState.canChangeTo` | Delivery lifecycle DRAFT/PREPARED/DURING_CORRECTION/APPROVED/DECLINED | High |
| E19 | Chem_mes | `mes-plugins-cmms-machine-parts/.../states/constants/MaintenanceEventState.java:33-82` | `enum MaintenanceEventState` | Maintenance event states NEW/IN_PROGRESS/EDITED/CLOSED/REVOKED/PLANNED/ACCEPTED | High |
| E20 | Chem_mes | `mes-plugins-advanced-genealogy/.../states/constants/BatchState.java:31-45` | `enum BatchState` | Batches toggle TRACKED↔BLOCKED | High |
| E21 | Chem_mes | `mes-plugins-material-flow-resources/src/main/resources/materialFlowResources/model/resource.xml:27-93` | `model resource` | Stock instance carries batch, expirationDate, storageLocation, palletNumber, reservations, conversions, qualityRating, blockedForQualityControl, waste | High |
| E22 | Chem_mes | `mes-plugins-material-flow-resources/.../constants/WarehouseAlgorithm.java:27` | `enum WarehouseAlgorithm` | FIFO/LIFO/FEFO/LEFO picking algorithms | High |
| E23 | Chem_mes | `mes-plugins-basic/src/main/resources/basic/model/qualityCard.xml:27-45` | `model qualityCard` | Quality card with state enum (new/accepted/rejected), sampling dictionary, m2m products | High |
| E24 | Chem_mes | `mes-plugins-technologies/src/main/resources/technologies/model/technology.xml:75` | `qualityCard` belongsTo | Technologies link to quality cards | High |
| E25 | Chem_mes | `mes-plugins-orders/src/main/resources/qcadoo-plugin.xml:544-551` | `defaultAuthorizationRole` | Per-menu/view ROLE_* authorisation model | High |
| E26 | Chem_mes | `mes-plugins-advanced-genealogy/src/main/resources/advancedGenealogy/model/` (directory) | — | trackingRecord, usedBatchSimple, genealogyReport, batchStateChange entities | High |
| E27 | Chem_mes | `mes-plugins-basic/src/main/resources/basic/model/` (directory) | — | product, company, staff, staffSkill, palletNumber, attribute, productAttributeValue models | High |
| E28 | Chem_mes | `mes-plugins-technologies/src/main/java/com/qcadoo/mes/technologies/controller/TechnologyApiController.java` | — | Limited REST surface (selected Spring controllers) | High |
| E29 | Chem_mes | git log (2019–2026) | — | Declining activity: 686 (2021) → 149 (2026) commits/year | High |
| E30 | Chem_mes | `pom.xml` | qcadoo `1.5-SNAPSHOT` deps | Snapshot dependency on external qcadoo framework (nexus.qcadoo.org) | High |
| E31 | Chem_mes | search: `grep -ri 'nonconformance\|CAPA' mes-plugins` (no hits); `ls mes-plugins | grep -i qual` (empty) | — | Basis for QMS **Absent** rating | High |
| E32 | Chem_mes | search: `grep -ril depreciation mes-plugins` (no hits); no ledger/journal models found (`grep -ril 'generalLedger\|journalEntry'` hits are UI invoice-number references only) | — | Basis for financial accounting / fixed assets **Absent** ratings | High |
