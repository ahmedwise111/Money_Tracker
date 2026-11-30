# AI Expenses Manager v6 — development checkpoint
Date: 2026-11-30

## Current deliverable
Classic Replica HTML preserved byte-for-byte in app/src/main/assets/index.html. Native Java WebView shell, Gradle configuration and GitHub Actions build workflow created. This is an offline demo preview, not the full SMS-enabled app. Original v5 source unavailable. Separate package com.aimoney.tracker.v6 protects installed v5; no migration implemented. Do not uninstall v5.

## Design decisions
Preserve five tabs Home, Activity, Insights, Coach, Settings and original dark charcoal, lavender and pink/orange palette. Use native WebView shell to retain HTML fidelity rather than rewriting UI. SPEC.md is historical requirements baseline; its Swiss redesign is superseded by Classic Replica. No network permission, no SMS permission in preview. Local browser storage only; not encrypted database. Debug signing for initial testing only.

## Completed
- Existing HTML bundled without edits.
- Android project and CI build definition created.
- JavaScript syntax checked (see validation below).

## Pending / resume order
1. Run GitHub Actions and install debug preview alongside v5. Verify five tabs, scrolling, dialogs, persistence, exports (WebView download support not yet integrated), foldable layout and insets.
2. Audit budget calculations with regression tests including exclusions, refunds, cycle dates, zero budget and currency conversions. Existing HTML is not a verified financial engine.
3. Implement native SMS permission, parsing, deduplication and review for four sources; never count OTP/declines. Preserve original currency; require actual BenefitPay confirmation examples.
4. Native durable database, backup/import and migration; do not overwrite historical v5 data.
5. Category icons, descriptions, change log, manual/bulk assignment, merchant learning and Others review; validate existing demo interactions and implement missing features.
6. Daily sync, configurable Sunday weekly and monthly notifications, equal-length comparison periods, no duplicate notifications.
7. AI Coach grounded recommendations, savings goals, optional AI consent, real Excel/CSV export.
8. Full device tests, signing and release APK. Save source and updated checkpoint each release.

## Build instructions
Create a NEW private GitHub repository, extract this ZIP and upload its contents at repository root (including hidden .github folder). Actions > Build Android preview > Run workflow. When successful, download artifact AI-Expenses-Manager-v6-preview and extract app-debug.apk. Install on Android allowing installation from that source. Alternatively use Android Studio with JDK 17, SDK 35 and Gradle 8.9; sync project and build APK. No Gradle wrapper bundled. CI build has not been run in this environment: SDK/Gradle absent and network DNS unavailable. No APK generated or device tested.
Validation: node --check passed; Android build and runtime unverified.
