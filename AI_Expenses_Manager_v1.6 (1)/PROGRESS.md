# AI Expenses Manager v1.6 progress checkpoint — 2026-12-01
(v1.6 also adds in-app logo, splash and version label.)
Package com.fils.app (separate from v5/v6). Source of truth for UI: app/src/main/assets/index.html (WebView), native bridge in Bridge.java.
## Done this round
1. Home budget math audited + fixed: elapsed/days-left counting, ring colours, pace chart ideal line, equal-length previous-cycle comparison, zero budget, refunds netted. 30+ regression checks (node/jsdom) pass.
2. Exclusions: budget %, safe-today, forecast, ring and pace chart use budgeted spend only; excluded shown as BD x and 🚫 in Where it went.
3. Sunday weekly review: last week vs week before vs same week last month. Native daily alarm (Sched/Rcv) runs headless sync and notifies on Sundays. Needs on-device test.
4. Categories manager (Activity > Categories): add category with emoji + keywords, AI keyword/learned-token matching, change log.
5. Sort "Other": AI suggestions per merchant, accept all, manual dropdown, per-payment manual for merchant-less bank debits.
## Next (resume here)
- Build APK on GitHub Actions, test on phone: SMS permission, notification permission, Sunday alarm, WebView dialogs.
- Real BenefitPay purchase SMS sample needed.
- Chat/weekly AI with API key, real .xlsx export, chart image export, optional app lock.
## SMS auto-check (added after reading the v5 APK, 2026-12-01)
v5 (com.aimoney.tracker 1.3) = Kotlin/Compose + Room DB. SMS: READ_SMS + RECEIVE_SMS, manifest SmsReceiver on SMS_RECEIVED (goAsync + coroutine), WorkManager SyncWorker (input "full" flag, returns "added" count), notifications, boot reschedule.
AI Expenses Manager v1.6 now mirrors it: SmsReceiver (live), Rcv daily alarm (sync), boot reschedule, headless WebView parser, "new transactions" count, single-purchase alerts above the threshold. Stable message IDs (hash of SMS text) avoid double counting live vs inbox copy.
Still to verify ON DEVICE: receiver fires with screen off, battery restrictions, Android 14/15 background WebView limits. Not in v1.6 yet: BenefitPay OTP merged with bank debit (v5 setting), foreground service for large imports.
- Logo fix: real PNG launcher icons (all densities + round + adaptive foreground), roundIcon in manifest, quoted in-app SVG logo, logo.svg included.
