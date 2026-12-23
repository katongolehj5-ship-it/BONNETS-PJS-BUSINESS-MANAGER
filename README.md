# BONNETS & PJs BUSINESS MANAGER

A native Android starter app using a navy-blue theme and a local SQLite database.

## Current first-build features
- Add products with variant, opening quantity, buying cost and selling price.
- Record purchases/restocking, including additional buying costs.
- Record sales and prevent selling more than recorded available stock.
- Record operating expenses.
- Dashboard totals for sales, cost of goods sold, gross profit, expenses, net profit and stock value.
- Works offline; data is stored in the app's private local database.

## Build
Open this project in Android Studio, or push it to GitHub and run the included `Build Android APK` workflow. The workflow uses JDK 17 and Gradle 8.9. Download the APK from the successful workflow run's Artifacts section.

## Important next steps
This is the first functional build, not the finished product. Backup/restore, transaction history/editing, date-filtered reports, and a more complete polished navigation interface still need to be implemented and tested. Do not uninstall the app or clear its storage before exporting/adding backup, as local records would be lost.
