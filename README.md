# Money Tracker v1.2

Android app source project for private, on-device spending tracking.

## Included
- Reads inbox SMS with user permission.
- Parses Beyon Money, Al Salam Bank, STC Pay, and BenefitPay examples.
- Ignores/masks OTP values; only the BenefitPay transfer amount is retained.
- Automatically classifies merchants into spending categories.
- Source selection: one, two, three, or all four sources.
- Spending trend line chart and category pie chart.
- Daily refresh alarm plus manual **Update SMS** button.
- CSV and Excel-compatible `.xls` export through Android's file picker.
- Weekly-style recommendation section and offline Money AI Q&A.
- Data stored locally using Android SharedPreferences.

## Build
1. Install Android Studio and Android SDK 35.
2. Open this folder in Android Studio.
3. Allow Gradle sync to finish.
4. Select **Build > Build APK(s)**.
5. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Important Android limitation
Google Play heavily restricts SMS permissions. For personal sideloading, install the APK directly and grant SMS permission. Publishing publicly may require qualifying as a permitted SMS app under Google Play policy.

## Currency handling
v1.2 does not convert SAR to BHD. Totals therefore represent recorded numeric amounts across selected currencies. A future release should add an exchange-rate table or user-defined conversion rate.

## Build APK online without Android Studio

This project includes `.github/workflows/build-apk.yml`.
Upload the project to a GitHub repository, open the **Actions** tab, choose
**Build Money Tracker APK**, select **Run workflow**, and download the APK artifact
from the completed workflow run.
