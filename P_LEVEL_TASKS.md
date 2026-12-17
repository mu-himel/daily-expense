# P-Level Task Status

_Last rechecked: 2026-12-11_

Scope: all uncommitted/untracked changes in `daily-accounts-api`, **excluding** `src/main/java/app/muhimel/daily_accounts_api/filter/IndexForwardFilter.java` as requested.

Legend:

- `DONE` — implemented and verified.
- `REMAINING` — still open.
- `KNOWN ISSUE` — known failure/decision, not part of the original P0 fixes.
- `EXCLUDED` — intentionally out of scope.

## Status table

| Priority | Task | Status | Evidence / next action |
|---|---|---|---|
| P0 | Global exception handler with `ApiError` body | DONE | `exception/GlobalExceptionHandler.java:18-69`, `exception/ApiError.java:5-11`. |
| P0 | Missing monthly expense → 404 | DONE | `DailyExpenseService.java:40-42`, `DailyExpenseController.java:37-38`. |
| P0 | Validation / bad request → 400 | DONE | `GlobalExceptionHandler.java:32-42`; controller tests assert 400. |
| P0 | Duplicate / conflict → 409 | DONE | `GlobalExceptionHandler.java:29-32`; `MonthlyExpenseService.java:45`, `ProductService.java:26,41`. |
| P0 | Lazy loading / N+1 fix | DONE | `DailyExpenseRepository.java:15` uses `@EntityGraph`; repository test confirms 1 joined SQL query. |
| P0 | Item/product projection mapping | DONE | Current contract is `itemCostList[].item`; `ItemCostResponse.java:10`, nested `ProductResponse.java:3-7` now exposes `Long getId()` so nested `item.id` appears in JSON. Repository test asserts nested product ids; controller test asserts `itemCostList[0].item.id`. |
| P0 | Item-cost creation in daily expense | DONE | `DailyExpenseService.java:34-88`: bulk product lookup, validation, back-reference, `totalPrice`, `totalCost`. |
| P0 | Projection/test accessor mismatch | DONE | Previously blocked clean test-compile; now `getItem()` matches DTO and test. `mvn clean test-compile` passed. |
| P0 | Request deserialization of `itemCostList` | DONE | `@NoArgsConstructor` added to `ItemCostRequest.java:11` and `DailyExpenseRequest.java:13`; scratch WebMvc POST returned 201 with one captured item. |
| P1 | Extend exception mapping for conversion / integrity errors | DONE | `GlobalExceptionHandler.java:29-45` maps `HttpMessageConversionException` → 400 and `DataIntegrityViolationException` → 409. Conflict handler parameter relaxed to `Exception` so the mapped DB exception can be injected. `exception/GlobalExceptionHandlerTest.java` verifies both statuses. |
| P1 | Declarative nested validation | DONE | `DailyExpenseRequest.java:19` uses `List<@Valid ItemCostRequest>` (was unannotated at old line 18); `ItemCostRequest.java:16-23` has `@NotNull`/`@Positive`/`@PositiveOrZero`. `request/DailyExpenseRequestTest.java` covers nested null/negative values. Service-side checks kept as a fallback. |
| P1 | Permanent `DailyExpenseControllerTest` | DONE | Added `controller/DailyExpenseControllerTest.java` (WebMvc slice). Covers POST 201 + service delegation/captured request, POST 400 for missing `currentDate`, GET 404 when monthly expense missing, and GET 200 JSON shape including nested `itemCostList[].item`. Verified: `.\mvnw.cmd -Dtest=DailyExpenseControllerTest test` (4 passed, 2026-11-29). |
| P1 | DELETE `/api/v1/expense/{id}` | DONE | `DailyExpenseController.java:29-33` `deleteExpense(@PathVariable Long id)` returns 204 no content and calls `DailyExpenseService.deleteExpense(id)`; service delegates to `dailyExpenseRepository.deleteById(id)` under `@Transactional`. Covered by controller test (204 + empty body + delegation) and service test (repo `deleteById`). Verified: `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,DailyExpenseServiceTest" test` (9 passed, 2026-12-01). |
| P1 | Product search by name prefix | DONE | `ProductRepository.java:18` uses derived `findAllByNameStartingWithIgnoreCase` → SQL `upper(name) like upper(?%)`, so partial input matches names starting with it (case-insensitive). `ProductService.java:56` updated. Repository tests cover prefix match, case-insensitivity, paging, and empty result; service test mocks updated. Verified: `.\mvnw.cmd "-Dtest=ProductServiceTest,ProductControllerTest" test` (22 passed) and `.\mvnw.cmd -Dtest=ProductRepositoryTest test` (8 passed, 2026-12-04). |
| P1 | `ItemCostRequest` id + update endpoint | DONE | `ItemCostRequest.java:13-30` adds `Long id` with `Create`/`Update` validation groups; id is optional in the default/create group and `@NotNull(groups = Update.class)`. `ItemCostController.java:27-31` adds `PUT /api/v1/item-costs` validated with `ItemCostRequest.Update`; `ItemCostService.java:55-90` loads the item cost (`404` if missing), resolves product/daily expense, updates fields and recalculates `totalPrice`. Covered by `ItemCostServiceTest` (update success, missing item cost/product, daily-expense reassignment) and `ItemCostControllerTest` (200 delegation, 400 missing id). Verified: `.\mvnw.cmd "-Dtest=ItemCostControllerTest,ItemCostServiceTest" test` (11 passed, 2026-12-08). |
| P1 | `MonthlyExpenseRequest` id + PATCH update endpoint | DONE | `MonthlyExpenseRequest.java:15-33` adds `Long id` with `Create`/`Update` groups: `@Null(groups = Create.class)` and `@NotNull(groups = Update.class)`; explicit 3-arg and 4-arg constructors keep existing callers working. `MonthlyExpenseController.java:27-40` POST validates with `Create` (non-null id rejected) and adds `PATCH /api/v1/monthly-expenses` validated with `Update` returning `204 No Content`; `MonthlyExpenseService.java:51-73` adds dedicated `updateMonthlyExpense` (404 if missing, 400 id/budget missing, 409 on month/year duplicate owned by another id, updates fields + saves) and `createMonthlyExpense` now rejects a non-null id. Covered by `MonthlyExpenseControllerTest` (PATCH 204 delegation, PATCH 400 missing id, POST 400 with id) and `MonthlyExpenseServiceTest` (create id guard, update id guard, not-found, conflict, field update). Verified: `.\mvnw.cmd clean "-Dtest=MonthlyExpenseControllerTest,MonthlyExpenseServiceTest" test` (23 passed, 2026-12-11). |
| P1 | `expenseType` on item costs | DONE | `ItemCost.java` maps `@Column(name = "expense_type") String expenseType`; `ItemCostRequest.java` requires `@NotBlank` + `@Pattern("REGULAR|FIXED|OTC")`; both `ItemCostService` and `DailyExpenseService` copy it onto the entity; `ItemCostResponse` exposes it. `V3__add_item_cost_expense_type.sql` adds the column + check constraint. Tests cover 201 with type, 400 for unknown type, service mapping, and JSON output. Verified: `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,DailyExpenseServiceTest,DailyExpenseRequestTest,ItemCostControllerTest,ItemCostServiceTest" test` (20 passed, 2026-12-01). |
| P1 | DB-level uniqueness for duplicates | DONE | `Product.java:13` and `MonthlyExpense.java:15-17` declare unique constraints; `V2__add_unique_constraints.sql` adds `uk_product_name` and `uk_monthly_expense_month_year`; 409 translation reused from `GlobalExceptionHandler.java:29-32` and covered by `GlobalExceptionHandlerTest.test_DuplicateKeyMapsToConflict`. Repository tests updated to avoid seeded names and assert DB rejection. |
| P1 | Reject duplicate item per daily expense | DONE | `ItemCostRepository` adds `existsByDailyExpenseIdAndItemId` / `existsByDailyExpenseIdAndItemIdAndIdNot`. `ItemCostService.addNewItemCost` and `updateItemCost` throw `ConflictException("This item is already added for the date. Update the qty and expense amount instead")` → 409. `DailyExpenseService.mapItemCosts` rejects the same `itemId` appearing twice in one create request. `ItemCost` declares `uk_item_cost_daily_expense_item` and `V4__add_item_cost_uniqueness.sql` adds the DB constraint as a concurrency backstop. Verified: `.\mvnw.cmd "-Dtest=ItemCostServiceTest,ItemCostControllerTest,DailyExpenseServiceTest,DailyExpenseControllerTest,DailyExpenseRequestTest,GlobalExceptionHandlerTest" test` (33 passed) and `.\mvnw.cmd -Dtest=ItemCostRepositoryTest test` (3 passed, 2026-12-11). |
| P1 | `ItemCostService` `totalPrice` calculation | DONE | Rechecked actual code: `ItemCost.java:31-37` 4-arg constructor now sets `totalPrice`, and `ItemCostService.java:39` uses that constructor. `new BigDecimal(double)` precision concern remains tracked separately as P2. |
| P1 | Item-cost ordering in expense detail | DONE | `DailyExpense.java:24-26` adds `@OrderBy("id ASC")` on `itemCostList`, so the fetched collection keeps insertion order (identity ids ascend). Joined query now orders by `expense_date, item_cost.id`; repository test asserts exact stored id order. |
| P2 | Deterministic daily-expense ordering | REMAINING | `DailyExpenseRepository.java:15` has no `ORDER BY`; add `OrderByCurrentDateAscAndIdAsc` or explicit `Sort`. |
| P2 | Safer BigDecimal construction | REMAINING | `ItemCost.java:28` and `DailyExpense.java:55-57` use `new BigDecimal(double)`; prefer `BigDecimal.valueOf(...)`. |
| P2 | Duplicate-date and `runningCost` semantics | REMAINING | `DailyExpenseService.java:34-49` allows multiple expenses/date and never updates `MonthlyExpense.runningCost`; detail DTO omits it. |
| P2 | Remove service getter leak | REMAINING | `DailyExpenseController.java:36` calls `dailyExpenseService.getMonthlyExpenseService()`; expose a service-level detail method instead. |
| P2 | Clean untracked generated artifacts | REMAINING | `src/main/resources/static/**` and root `unique_items_with_originals.json` appear generated/ad hoc. Keep `src/test/resources/static/about/index.html` if still needed by filter test. |
| P2 | Full suite green | KNOWN ISSUE | Historical `ProductRepositoryTest` seeded-data failures are resolved: `test_FindAllWithPagingReturnsAllProducts` now asserts relative to seed data (`>= 3`), and `ProductRepositoryTest` passes (8 tests, 2026-12-04). Full `mvn test` not rerun in this session. |
| P3 | Lombok equality warning | REMAINING | `MonthlyExpenseDetail.java:12-13` extends `MonthlyExpenseResponse` without `@EqualsAndHashCode(callSuper = true)`. |
| P3 | Unused imports / staging cleanup | REMAINING | Examples: `ItemCostResponse.java:3`, `DailyExpenseController.java:4,15`, `MonthlyExpenseController.java:3,5,7`, `ItemCostRequest.java:3`, `DailyExpenseRequest.java:3`; several files are `AM` (staged add + unstaged edit). |
| P4/P5 | None identified | DONE | No additional P4/P5 items from the current review. |
| Scope | `IndexForwardFilter.java` | EXCLUDED | Explicitly excluded from review per user instruction. |

## Verification record

| Check | Result |
|---|---|
| `mvn clean test-compile` | Passed. |
| `.\mvnw.cmd clean test-compile` | Passed after validation change (2026-11-26). |
| `.\mvnw.cmd clean test-compile` | Passed again after exception-mapping change (2026-11-26). |
| `.\mvnw.cmd -Dtest=DailyExpenseRequestTest,DailyExpenseServiceTest test` | 9 tests passed (6 validation + 3 service). |
| Scratch WebMvc `POST /api/v1/expense` with negative nested `qty` | 400 with `itemCostList[0].qty` in `message`; service not invoked. Scratch test removed afterwards. |
| `.\mvnw.cmd "-Dtest=GlobalExceptionHandlerTest,ProductControllerTest,MonthlyExpenseControllerTest" test` | 24 tests passed; includes direct `DataIntegrityViolationException` → 409 and `HttpMessageConversionException` → 400 checks. |
| `.\mvnw.cmd clean test-compile` | Passed after DB uniqueness changes (2026-11-26). |
| `.\mvnw.cmd clean test-compile` | Passed during ItemCost totalPrice recheck (2026-11-26); tests intentionally not run for this check. |
| `.\mvnw.cmd "-Dtest=ProductRepositoryTest,MonthlyExpenseRepositoryTest,GlobalExceptionHandlerTest,ProductServiceTest,MonthlyExpenseServiceTest" test` | 18 non-container tests passed; `DuplicateKeyException` → 409 verified. `ProductRepositoryTest` and `MonthlyExpenseRepositoryTest` could not start because Docker/Testcontainers is unavailable in this session; duplicate-constraint assertions are written but not executed here. |
| `mvn -Dtest=DailyExpenseRepositoryTest test` | Passed; 1 SQL query confirmed. |
| Scratch WebMvc `POST /api/v1/expense` with one `itemCostList` entry | 201; request captured with one item. Scratch test removed afterwards. |
| `.\mvnw.cmd -Dtest=DailyExpenseControllerTest test` | Passed (4 tests, 2026-11-29); covers 201/400/404 and GET JSON shape. |
| `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,DailyExpenseServiceTest" test` | Passed (9 tests, 2026-12-01); adds DELETE 204 delegation and service `deleteById` check. |
| `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,DailyExpenseServiceTest,DailyExpenseRequestTest,ItemCostControllerTest,ItemCostServiceTest" test` | Passed (20 tests, 2026-12-01); covers `expenseType` validation, entity mapping and JSON output. |
| `mvn test` | 74 tests run; 5 failures + 1 error, all in `ProductRepositoryTest` (seeded-data issue). |
| `.\mvnw.cmd "-Dtest=ProductServiceTest,ProductControllerTest" test` | 22 tests passed after switching product search to prefix match (2026-12-04). |
| `.\mvnw.cmd -Dtest=ProductRepositoryTest test` | 8 tests passed against Testcontainers Postgres (2026-12-04); confirms prefix/case-insensitive SQL and seed-tolerant paging assertion. |
| `.\mvnw.cmd "-Dtest=ItemCostControllerTest,ItemCostServiceTest" test` | 11 tests passed (2026-12-08); covers `PUT /api/v1/item-costs` delegation, update-group id validation, field update and `totalPrice` recalculation. |
| `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,DailyExpenseServiceTest,DailyExpenseRequestTest,ItemCostTest" test` | 16 tests passed (2026-12-08) after adding `id` to `ItemCostRequest`; no regression in daily-expense flows. |
| `.\mvnw.cmd -Dtest=DailyExpenseControllerTest test` | 5 tests passed (2026-12-08); GET JSON now asserts nested `itemCostList[0].item.id`. |
| `.\mvnw.cmd -Dtest=DailyExpenseRepositoryTest test` | Passed (1 test, 2026-12-08) against Testcontainers Postgres; derived projection selects `product.id` in the same single query and nested `item.getId()` returns it. |
| `.\mvnw.cmd -Dtest=DailyExpenseRepositoryTest test` | Passed again (1 test, 2026-12-08) after `@OrderBy("id ASC")`; generated SQL orders by `expense_date, item_cost.id` and the test asserts item costs match the stored insertion order. |
| `.\mvnw.cmd "-Dtest=DailyExpenseControllerTest,ItemCostControllerTest,ItemCostServiceTest,DailyExpenseServiceTest,DailyExpenseRequestTest,ItemCostTest" test` | 27 tests passed (2026-12-08) after the ordering change. |
| `.\mvnw.cmd clean "-Dtest=MonthlyExpenseControllerTest,MonthlyExpenseServiceTest" test` | 23 tests passed (2026-12-11); covers PATCH 204 update delegation/validation, create id-null guard, update id-required guard, not-found/conflict handling, and field updates. Also fixed drift in `MonthlyExpenseControllerTest` (`MonthlyExpenseResponse` 5-arg constructor) and corrected `test_GetAllMonthlyExpensesByYear` to assert the repository's descending order. |

| `.\mvnw.cmd clean "-Dtest=MonthlyExpenseControllerTest,MonthlyExpenseServiceTest,ItemCostControllerTest,ItemCostServiceTest,DailyExpenseControllerTest,DailyExpenseServiceTest,DailyExpenseRequestTest,GlobalExceptionHandlerTest,IndexForwardFilterTest" test` | 61 tests passed (2026-12-11) after purpose-wise commits; covers controllers, services, request validation, exception mappings, and the static index filter. |

| `.\mvnw.cmd -Dtest=ItemCostRepositoryTest test` | 3 tests passed (2026-12-11) against Testcontainers Postgres; Flyway applied V1-V4, both derived `existsBy...` queries executed, and a duplicate `(daily_expense_id, item_id)` insert was rejected by `uk_item_cost_daily_expense_item`. |

| `.\mvnw.cmd "-Dtest=ItemCostServiceTest,ItemCostControllerTest,DailyExpenseServiceTest,DailyExpenseControllerTest,DailyExpenseRequestTest,GlobalExceptionHandlerTest" test` | 33 tests passed (2026-12-11); covers duplicate item 409 at service and controller level and duplicate `itemId` rejection in the bulk daily-expense create request. |

## Notes

- Java sources were changed during the targeted fixes; P_LEVEL_TASKS.md is updated alongside them.
- Current JSON field for a product inside an item cost is `item`, not `product`.
- Work is committed locally in purpose-wise commits on 2026-12-11; nothing has been pushed or merged.
- Generated artifacts (`src/main/resources/static/**`, `unique_items_with_originals.json`) remain untracked and were intentionally not committed.
