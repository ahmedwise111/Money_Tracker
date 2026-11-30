# My AI Expenses Manager v6 — SpecKit
Status: requirements baseline; implementation not started. 2026-11-30.

## Constitution
Mobile first, private by default, offline capable, auditable calculations, no silent guessing. Preserve v5 features where safe. Use Swiss typography, grid alignment, strong hierarchy, restrained accent colors, dark/light themes, accessible contrast, responsive foldable layout, reduced-motion support. Deliver editable source and reproducible build with every APK.

## Architecture decision
Single self-contained HTML/CSS/JS prototype for portable review; production Android requires a native Kotlin/Jetpack Compose app or native WebView bridge for SMS, persistent storage, background work and notifications. Prefer Kotlin, Room, WorkManager, Android Storage Access Framework. No SMS access from standalone HTML. No API keys embedded in source. Optional AI provider sends only explicitly approved minimized aggregates; offline rules remain available.

## Functional requirements
### FR-01 Home
Show current budget cycle dates, gross confirmed expenses, refunds, net expenses, income, excluded amount, eligible spend, remaining budget, utilization, forecast, safe daily allowance, cumulative actual versus ideal pace, previous cycle comparison, category breakdown, health score with transparent inputs, no-spend days, round-up virtual savings, unclassified count/value, daily tip, savings goals, recurring payments, recent activity, manual add, update now, last scan status. Multi-select sources. Hide amounts option. Tap cards to drill into matching transactions.
### FR-02 Activity
Search merchant/category/amount, filter source(s), date, type, category, excluded status and review status. Group by local date; show signed amount, original currency, source, merchant, time, category and exclusion badge. Add/edit/delete with confirmation and undo where possible. Distinguish gross outflow from net daily total. Categories screen supports create, rename, icon, description, keywords, merge, archive and change history. Manual override wins over automatic rules. Bulk classify same normalized merchant with preview; optionally learn rule for future transactions. Reprocess Others without overwriting manual choices. Report coverage by count and value; target 95% correct classification, not forced classification.
### FR-03 Insights
Week/month/3M/6M/1Y/custom periods; multi-source selection. Expense and income line series, moving average, interactive category donut, source breakdown, weekday and time-of-day distribution, top merchants with count and value, drilldown. Explicit gross versus budget-eligible toggle. All chart totals reconcile to selected transaction set. Export CSV and XLSX with transaction rows, summaries and charts in XLSX; CSV cannot contain charts, offer separate PNG export.
### FR-04 Coach
Weekly tips, chat, challenge accept/dismiss/progress, late-night spending, small purchases, subscriptions, recurring payments, category spikes, transfer review, foreign currency costs only when known or labeled estimates. Weekly review generate now/history. Estimate savings conservatively using observed eligible spend and avoid overlapping recommendations; distinguish one-off from recurring savings. No unsupported claims about cancellation or fees. Offline rules, optional AI integration with consent.
### FR-05 Settings
SMS permission status, realtime capture toggle, history import 1/3/6/12 months/all, rescan, daily update configurable time (default 07:00), manual sync, budget amount and cycle day (default user-configurable), purchase thresholds, budget alerts 50/75/90/100%, category exclusions and transaction exclusions, sender aliases for four sources, currency rates and override effective dates, AI provider/offline mode, privacy mask, demo load/remove, backup/restore and delete confirmation. Weekly and monthly notification settings independent.
### FR-06 Savings goals
Name, icon, target, deadline, saved amount, contributions, progress, suggested monthly contribution and feasible date. Use explicitly allocated savings or verified surplus; never equate income with available cash. Round-up is virtual unless actual transfer confirmed.
### FR-07 SMS
Read only with permission. Support Beyon Money, Al Salam Bank, STC Pay, BenefitPay; recognize sender aliases and message patterns. Beyon negative card amount is purchase; Al Salam generic debit requires review if purpose unknown; STC SAR purchase retains original currency, BHD balance is not purchase amount. BenefitPay OTP is not proof of transfer; discard code and do not count as spending. Declines, ads and balance-only alerts excluded. Parse dates with SMS timestamp fallback; preserve timezone. Detect duplicate SMS and reconcile cross-source transfer confirmations only with strong matching evidence. Never silently merge distinct purchases. Support manual corrections and parser regression tests. Actual BenefitPay confirmation samples still required.

## Data model
Transaction: id, source, sender alias, SMS fingerprint, timestamp, original currency, original amount minor units, BHD fils, conversion rate/version, type (expense/income/refund/transfer/withdrawal/unknown), status (confirmed/pending/declined/review), merchant raw/normalized, category ID, manual override, excluded flag, linked transaction ID, notes. Category: stable ID, unique normalized name, icon, description, keywords, archived flag. MerchantRule: normalized merchant/pattern, source scope, category ID, priority, confidence, origin. CategoryLog: transaction/category/rule ID, old/new values, timestamp, origin. Budget: amount fils, cycle start day, excluded category IDs. Goal, Contribution, RecurringPayment, Challenge, Report, NotificationSettings, SyncState, RateHistory. Do not persist OTP or unnecessary raw SMS.

## Calculation contract
Use integer BHD fils; convert original currency with recorded rate and explicit rounding. Cycle starts on configured day clamped to month length, ends exclusively at next cycle start. Use local calendar dates. Confirmed expense minus linked eligible refunds = net spending; transfers/withdrawals separate until classified. Exclusion is transaction flag OR category exclusion, counted once. Pending/declined never included. Unknown confirmed debit visible separately; require review and disclose whether budget includes it (proposed conservative inclusion until classified). Budget eligible = net spending minus excluded net spending. Remaining = budget - eligible. Utilization = eligible/budget, undefined if zero. Ideal pace = budget * elapsed calendar days / cycle length. Forecast = eligible / elapsed days * cycle length; label estimate, avoid divide by zero. Safe daily allowance = max(0, remaining)/remaining days including today when applicable; zero if cycle ended. All budget cards, graph and coach share same eligible set. Global budget remains global under source filters unless source-specific budget explicitly configured; label filtered contribution. Compare equal elapsed periods. No percentages when baseline zero; show absolute difference. Negative net refunds displayed explicitly.

## Reports and notifications
Weekly: Sunday–Saturday completed weeks, default Sunday 09:00 local, compare prior week and corresponding ordinal Sunday-start week in previous month (proposed; if absent label unavailable). Show exact dates, absolute/percent differences, categories, recommendations and exclusions. Monthly: last completed budget cycle, prior cycle and prior-year comparable cycle if available; default first day 09:00, configurable day 1–31/last day/cycle end, clamp short months. Independent enable, weekday/day, time, optional sections, test notification, generate now, history, reschedule without duplicate delivery. WorkManager execution may be delayed by Android power management; no exact delivery guarantee. Request notification permission where required.

## UI specification
Five bottom tabs: Home, Activity, Insights, Coach, Settings. Mobile-first 360dp layout, scalable tablet/foldable two-column cards, minimum 48dp touch targets, screen reader labels, visible focus, text not color alone, currency 3 decimals for BHD. Swiss style: sans-serif, left-aligned typography, modular grid, clear whitespace, neutral dark/light surfaces, purposeful teal/violet accents, consistent icons. Retain playful budget feedback and animated charts with reduced motion option. No real screenshot balances in demo data.

## Acceptance tests
T01 screenshot reconciliation: 3921.000 - 2155.974 = 1765.026; budget 1400; utilization 126.0733%; overspend 365.026.
T02 transaction and category exclusion overlap counted once; graph endpoint equals eligible total.
T03 cycle day 24: Nov 24 inclusive to Dec 24 exclusive; test day 31 in February and leap year.
T04 zero budget, zero baseline, no transactions, refund and overspend cases.
T05 pending OTP, declined purchase, marketing and duplicate SMS do not inflate spending.
T06 SAR purchase not confused with BHD balance; original currency retained.
T07 custom category and learned merchant rule survive restart; manual override survives reclassification; undo logged.
T08 category totals, source totals, trend and exports reconcile under same filters; no duplicate Other categories.
T09 Sunday report excludes current incomplete week; exact comparison dates; duplicate worker runs produce one notification.
T10 savings estimates do not exceed addressable spending or double count overlapping challenges.
T11 permission denied, offline mode, reboot, timezone change, battery restrictions, backup/restore and export errors handled.
T12 migration: preserve old app until export/import validated; signing mismatch may require separate package; never uninstall v5 to test.

## Implementation tasks / resume checkpoint
- [x] Capture five v5 screen references and original Claude/Codex requirements.
- [x] Consolidate v6 functional requirements and acceptance criteria.
- [ ] Build single-file HTML interactive prototype with synthetic data.
- [ ] Implement and test native data model, budget engine and SMS parsers.
- [ ] Implement five screens, category learning, goals and exports.
- [ ] Implement scheduled sync/reports and optional AI.
- [ ] Validate on Android, build signed APK, deliver source and changelog.

Blockers: original v5 source and signing key not recovered; real BenefitPay confirmation format unknown; screenshot findings not verified against transaction database; no APK or HTML implementation produced in this checkpoint. Decisions requiring confirmation: corresponding-week definition, conservative handling of ambiguous debits, native production architecture versus HTML prototype, migration method. Next action: implement mobile-first single-file HTML prototype and then native integration.
