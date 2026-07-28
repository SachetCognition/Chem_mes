# ADR-007 — Canonical Cost model

**Status:** Proposed (v1) — **cost-basis decision deliberately parked** (€ ERP-boundary) · **Decision drivers:** dossier §5.2 row "Cost" (High mismatch — "Actual-cost ledger vs standard-cost norms"), Part 6 "Split — flag", Part 7 Implication 5.

## Context

- ERPNext: **actual valuation** per item (FIFO / Moving Average / LIFO / Standard, `item.json:387` `valuation_method`, H) implemented in the stock ledger (`stock_ledger.py:47,1114-1119,1726-1729`, H), flowing to GL via perpetual inventory (`stock_controller.py:178-281`, H); landed costs; BOM cost rollups from valuation rates (`bom.py:996`, H).
- MES: **norm-based costing** — cost norms for materials/operations/products (`mes-plugins-cost-norms-*`), `costCalculation` with margins/overheads/labour and machine hourly costs (`costCalculation/model/costCalculation.xml:40-101`, H), labour actuals from production counting. **No GL** (dossier row 28, H).
- These are different cost *bases*; running both produces irreconcilable balances (dossier Implication 5).

## Decision

Split the canonical model into three layers so the basis decision doesn't block the data model:

1. **StandardCost** (norm layer — MES shape): per product/recipe-version: material norms, operation norms (machine/labour hourly, TPZ/TJ inclusion), overhead/margin parameters. Owned by the target app alongside MasterRecipe.
2. **ActualCost** (event layer — ERPNext shape): valuation deltas carried on StockMovements (ADR-001 `value_delta`), labour/machine actuals from production trackings (`productionTracking.xml:49-50` machineTime/laborTime, H).
3. **CostPosting** (ERP-boundary): events emitted to the general ledger; whether the target app or group ERP computes valuation and posts GL is the **one-app-vs-two decision** — undecided (OQ-05).

Variance (actual vs standard per production order) is a derived report over layers 1+2 — replacing the MES production balance and ERPNext manufacture-rate logic with one reconciliation.

### Canonical fields (summary)

| Entity | Fields |
|---|---|
| StandardCost | product, recipe_version, material_lines (product, qty norm, price source: nominal/last-purchase/average — MES `materialCostsUsed`, `costCalculation.xml:48-51`, H), operation_lines (step, machine_rate, labour_rate, setup incl. flags `includeTPZ`, H), overheads (material/production margin, additional overhead, technical cost overhead, profit — `costCalculation.xml:76-101`, H), currency, valid_from, state (draft/approved) |
| ActualCost | source_ref (StockMovement / ProductionTracking), cost_type (material/labour/machine/overhead), amount, currency, order_ref, posting_status |
| CostPosting | event (receipt, issue, production, variance, revaluation), gl_dimensions, target (group ERP vs internal), status |

## Field-level source mapping

| Canonical | Chem_erpnext | Chem_mes | Notes / mismatch |
|---|---|---|---|
| StandardCost.material_lines | `item_standard_cost` doctype; BOM rates (H) | `cost-norms-for-materials` models (H) | MES price-source enum kept |
| StandardCost.operation_lines | `workstation_cost` (dossier E11, H) | `standardLaborCost`, `averageMachineHourlyCost` (`costCalculation.xml:60-72`, H) | |
| ActualCost.material | SLE `stock_value_difference` (H) | resource `price` at document acceptance (H) | MES prices are input-side only; no consumption valuation engine — actual material cost basis comes from movements (ADR-001) |
| ActualCost.labour/machine | job card time logs (H) | `productionTracking.xml:49-50` machineTime/laborTime (H) | Adopt MES capture depth |
| Variance | — (rate adjustments inside valuation) | production balance (`mes-plugins-production-counting`, H existence) | New unified report |
| GL posting | `make_gl_entries` choke point (`general_ledger.py:34-74`, H) | Absent | ERP-boundary event |

## Consequences

- The target app can operate (execution, traceability, standards, variance) regardless of where GL lives; only CostPosting binds to the € decision.
- Migration does not need to reconcile the two historical cost bases — historical MES norms load as StandardCost versions; historical ERPNext valuations remain in ledger history.
- A single cut-over decision remains mandatory before financial go-live: which basis feeds inventory valuation in the GL (OQ-05).

## Open questions

OQ-05 (cost basis & GL ownership — the one-app-vs-two pivot), OQ-16 (are MES cost calculations actually used for pricing/quoting today?).
