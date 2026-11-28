Stage P2F2 — Customer Blacklist. caveman; thinking scoped to state machine only.
Branch: git fetch origin && git checkout -b stage-P2F2-blacklist origin/main
STEP 0 READ: git show 5300b80:docs/inspo/src/presentation/blacklist/BlackListScreenKt.java ; .../blacklist/viewmodel/BlackListViewModel.java ; .../domain/engine/validation/CustomerBlacklistValidator.java. Print list-item anatomy + validator decision order (<=10 lines).
STEP 1 DOMAIN+DATA: domain/blacklist model + repo interface; data entity + DAO + impl + Hilt binding.
STEP 2 ENGINE HOOK: register BlacklistCheck in the pre-dial validator chain: blacklisted => status SKIPPED, reason "blacklisted", no dial. Registration only; engine core frozen.
STEP 3 UI: ui/blacklist/BlacklistScreen.kt — back + "Blacklist", GlassSearchBar, one GlassCard list (CircularHead, name, phone, reason, maroon Remove pill), empty state, "+ Add" GlassBottomSheet (non-blacklisted customers + reason field). Wire the Settings CUSTOMERS BOOK "Blacklist" row and Manage→Customers long-press "Block".
GATES: findstr BlacklistCheck registration hit; CI-as-compiler green (local gradle banned); VQA screencaps list/add/remove vs STEP 0 anatomy, PASS table; zero hex literals in touched files; tells.md checklist all ABSENT.
FINISH: commit "Stage P2F2: customer blacklist", push, PR, DO NOT MERGE. REPORT: anatomy lines, gates raw, VQA table, hash, PR url.
NEVER: merge, touch engine core/routes/LensTabBar/entry/Dial/previews, run local gradle, create worktrees.
