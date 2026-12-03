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
- Build fix: removed android-actions/setup-android (fails on "Failed to find package tools"); the runner already has the SDK.
- Logo fix: real PNG launcher icons (all densities + round + adaptive foreground), roundIcon in manifest, quoted in-app SVG logo, logo.svg included.
## v1.7 (2026-12-02)
- Removed every native pop-up ("The page at file:// says"): in-app dialogs and toasts replace prompt/alert/confirm.
- Categories: edit/rename/delete custom categories, extra keywords for built-ins, assign payments by hand (Categories > Assign, or tap a payment), apply to merchant or single payment, change log.
- Auto-detection: 15 built-in categories with a much bigger GCC merchant dictionary (incl. Arabic), name cleaning, learning from your assignments, recurring-payment hint, optional AI (Gemini/Anthropic) for merchant names only.
- Fixed debug signing key (app/debug.keystore) so every future build updates the installed app in place (first install of v1.7 still needs the older build uninstalled).
- INTERNET permission added (only used when you add an AI key).
## Next
Auto-run AI on new Other merchants after sync, BenefitPay OTP merge option, real .xlsx export, release signing.
## v1.8 (2026-12-02) — SMS diagnostics
- Reported: v1.7 showed no SMS. Likely cause: sideloaded APKs get SMS permission blocked ("restricted settings") on Android 13+, and the app failed silently.
- Added: red banner when SMS permission is off, "Fix SMS access" guide (opens app settings / asks again), Settings diagnostics (permission state, inbox count, bank-like, understood, OTP skipped, not understood), "Messages I couldn't read" list, auto-rescan on resume.
- If still empty after granting: open Settings > Reading your messages and send the numbers + 'Messages I couldn't read' text (mask card/account numbers).
## v1.9 (2026-12-02) — SMS reader rebuilt from the old app's formats
- Found in the old APK: Al Salam debits can carry "at MERCHANT on date" (now read, so categories work), BenefitPay payment/transfer OTPs counted as spending (setting, default ON, merged with the matching bank debit within 60 min), STC fees added, STC incoming transfers = income, more currencies (SR, OMR, EUR, GBP, INR), generic fallback for unknown wording from the four senders.
- Parser tests: tests/parser.js. Unverified: real BenefitPay purchase wording, Al Salam card/ATM wording (use "Messages I couldn't read" to collect).
## v2.0 (2026-12-02) — formats from the user's real messages
- Added: Al Salam VISA PREPAID purchases ("Thank you for using your VISA PREPAID card 4040 for BHD 4.000 at X on 02-Dec at 16:16"), prepaid top-up credit (income, "Al Salam card top-up"), STC/Beyon Fawri/Fawri+ transfers (received = income), STC purchases in BHD, Beyon merchants with state/country suffix cleaned (", CA, USA", ", ARE"), source detection by phone numbers when sender is missing, word-boundary OTP check (HOTPOT no longer dropped), auto-repair merchants -> Transport & Fuel.
- Tests: tests/parser-samples.js (all 4 senders, real samples). Still unknown: BenefitPay purchase wording, outgoing Fawri wording, Al Salam ATM wording, refunds.
- Idea: "Don't count this" per payment for own-account transfers (top-ups / Fawri between own accounts inflate Income).
## v2.1 (2026-12-02) — methodology copied from the working old APK (AiMoneyTracker__2_.apk, com.aimoney.tracker)
- Old app: reads the WHOLE inbox ("date > ?", date ASC, no keyword filter), recognises source by sender lists (ALSALAM/ALSALAMBANK/AlSalamBank/ASB, BENEFIT/BENEFITPAY, BEYON/BEYONMONEY, STCPAY/STCPay-BH) + custom sender IDs + body text, then generic parse: first amount (CUR before/after number), direction = earliest spend vs income keyword, merchant = "at X" else "to/from X", strips ", CC" suffix, BD->BHD SR->SAR; OTP handled only for BenefitPay transfers.
- v2.1 now: native read sends every alphanumeric-sender SMS (+ any SMS with a currency word), same sender lists, Settings sender-ID boxes now used, same generic parser after our specific patterns, "unknown sender" tool (tap the bank to add it), diagnostics.
- Tests: tests/generic-parser.js.
- Build: workflow now outputs AI_Expenses_Manager_v<versionName>.apk inside artifact AI_Expenses_Manager_v<versionName>; android.yml variant for repos where the project sits in a sub-folder.
