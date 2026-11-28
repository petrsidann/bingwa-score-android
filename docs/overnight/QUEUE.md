# Overnight Queue

**Mode:** Manual execution on wake (no autonomous runs)
**Generated:** 2026-11-29

## Priority Order

### 1. R2 — Manage Segments Content
- Fill Overview with hero/ladder/mesh/payout/my offers/repeat buyers (minus recent-tx)
- Offers segment: category chips (All/Data/Minutes/Combo), offer rows with USSD code + price + GlassToggle
- Customers segment: GlassSearchBar, customer rows with CircularHead + lifetime Ksh
- Renewals segment: stats card, renewal list with GlassToggle + delete
- Replies segment: engagebot toggle, template cards with trigger keyword + preview
- **Inspo:** cite Hybrid `OffersScreenKt.java`, `MyCustomersScreenKt.java`, `AutoRenewScreenKt.java`, `AutoReplyScreenKt.java`

### 2. P2F2 — Customer Blacklist
- Full BlacklistScreen with list + add sheet + remove action
- Wire to Settings → Blacklist row
- Engine hook: BlacklistCheck in pre-dial validation
- **Inspo:** cite Hybrid `BlackListScreenKt.java` + `CustomerBlacklistValidator.java`

### 3. P2F3 — Reschedule/Pause
- Reschedule sheet with date picker + time picker
- Domain: RescheduleInfo model, RescheduleMode enum
- **Inspo:** cite Hybrid `RescheduleTransactionViewModel.java`

### 4. P2F4 — Deep Links
- `bingwa://` protocol handling
- Deep link to transaction detail, customer detail, offer detail
- Intent filters in AndroidManifest.xml

## Execution Protocol
1. Owner wakes → reviews this queue
2. Owner says "go R2" (or P2F2, etc.)
3. Agent executes with full gates (inspo citations, tells.md, critique.md, VQA)
4. Agent pushes PR, reports hash + CI conclusion
5. Owner merges on green + 30-second smoke test
6. Repeat for next stage

## Safety
- Agents fix/judge only
- Owner merges only after green CI + visual smoke
- No autonomous overnight execution (paper-first, written GO required)
