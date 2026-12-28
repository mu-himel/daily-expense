# Repository Agent Instructions

Before starting any task in this repository, read `P_LEVEL_TASKS.md` at the repo root. Treat it as the current prioritized task snapshot unless the user explicitly overrides it.

## Rules

1. `P_LEVEL_TASKS.md` is the starting context, not the final source of truth. Recheck the actual code and tests before making changes; files may have drifted since the snapshot.
2. Do not review or modify `src/main/java/app/muhimel/daily_accounts_api/filter/IndexForwardFilter.java` unless the user explicitly asks for it.
3. Continue from the highest-priority item marked `REMAINING` or `KNOWN ISSUE`. Do not redo items marked `DONE` unless verification shows they regressed.
4. After finishing work, update `P_LEVEL_TASKS.md` with the new status, evidence, and verification results.
5. Do not commit, push, or merge unless the user explicitly asks.
6. Prefer targeted compile/test commands first. Full `mvn test` currently has known unrelated `ProductRepositoryTest` failures caused by seeded product data.
7. Keep changes minimal and consistent with the existing project structure and style.
8. Don't write summary end of execution

## Deferred follow-ups

- `MonthlyExpense.runningCost` drift outside the item-cost update path: bulk daily-expense creation (`DailyExpenseService.createNewDailyExpense`), `DailyExpenseService.deleteExpense`, and item-cost deletion still do not adjust `runningCost`; `DailyExpense.totalCost` is also not recalculated on item-cost update. If asked to make `runningCost` consistent, revisit these paths (and consider recomputing `runningCost` from item costs atomically).
## Suggested first command

```bash
# Windows / PowerShell
Get-Content P_LEVEL_TASKS.md
```
