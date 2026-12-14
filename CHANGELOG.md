# ByaheFare Changelog

All notable updates and APK releases for **ByaheFare** are documented here so every GitHub version is easy to identify.

---

## v1.10.0 — Official Calamba–Iba 71-Place Dataset & Terminal-Free From/To Pickers
- **Removed Old Example Data**: Cleared placeholder routes and stops (`Dau`, `Tarlac City`, `Pasay Terminal`, etc.) and replaced them with the official **71 registered places** from `0 KM` (`Calamba / Turbina / Sta. Rosa`) to `275 KM` (`Iba`).
- **Calamba & Iba Terminals**: Added **Calamba Terminal (`00 KM`)** and **Iba Terminal (`275 KM`)** along with bidirectional `Calamba Terminal – Iba Terminal` (`CAL-IBA`) and `Iba Terminal – Calamba Terminal` (`IBA-CAL`) routes.
- **Terminals Excluded from Calculator From/To**: Terminals define route direction (`Lowest → Highest` or `Highest → Lowest KM`) and route bounds when creating routes, and are automatically excluded from `From` and `To` picks and onboard breakdown in the Ticket Calculator.
- **Searchable Route Stop Picker & Auto-Fill**: Added a searchable place selector and one-tap `"Auto-Add All Places Between Terminals"` button when building or editing routes.

## v1.9.0 — Trip Route Title, Onboard Passenger Dropdown, Searchable Pickers & Bold Fare UI
- **Trip-Linked Route Title**: Removed the duplicate Route dropdown from the Fare Calculator and replaced it with a clear Route Title banner inside Current Trip Group.
- **Onboard Passenger Head Count by Place**: Added a per-place passenger count dropdown inside Current Trip Group (ordered matching the route: Lowest → Highest or Highest → Lowest KM), automatically subtracting dropped-off passengers at their `"To"` stop so only present onboard passengers are counted.
- **Searchable From & To Stop Pickers**: Added a pure-white search bar inside both From and To stop pickers for fast stop lookup by name or KM.
- **Express KM Highlight & Bolder KM/Fare**: Fixed Poppins bold font synthesis and made FROM/TO registered KM badges, EXPRESS KM indicators, and total Fare display noticeably bolder.
- **Seamless In-Place APK Updates**: Aligned monotonic build version numbering (`10900+`) and keystore verification across AI Studio and GitHub builds so updates install directly over previous builds without uninstalling.

## v1.8.0 — Terminals, Directional Route Ordering & Route-First Trips
- **Terminals Management**: Added a dedicated **Terminals** section with Registered KM (and optional Express KM) for bus terminals used as Route origins and destinations.
- **Automatic Route Stop Ordering**: Routes pick a **Starting Terminal** and **Ending Terminal**, automatically ordering all intermediate places from **Lowest → Highest KM** when starting at the lower KM terminal, or **Highest → Lowest KM** when starting at the higher KM terminal.
- **Route-First Trip Creation**: Creating a Trip now selects a Route (`Starting Terminal → Ending Terminal`) first and loads that route automatically in the Fare Calculator.

## v1.7.0 — Versioned Releases, Changelog & Install Verification
- **Unique Versioned APKs**: Every GitHub build now increments `versionCode` and `versionName` and publishes its own tagged GitHub Release (`ByaheFare-v1.7.<run>.apk`) instead of overwriting `latest-apk`, preventing browser cache/partial-download corruption (`package appears to be invalid`).
- **APK Integrity Verification in CI**: Added `unzip -t`, `zipalign -c`, and `apksigner verify` checks before publishing any APK release.
- **In-App GitHub Release Changelog**: Settings → App Updates now displays version history and release notes from GitHub alongside direct APK download links and upgrade troubleshooting tips.

## v1.6.0 — Express Registered KM & Top-Right Ticket Notification
- **Express Registered KM**: Added an optional Express Registered KM field in Add/Edit Place and an **Express ON/OFF** toggle in the Fare Calculator.
- **Top-Right Sliding Notification**: Replaced the Issue Ticket pop-up dialog with a non-blocking pure-white sliding notification at the top-right corner (`Ticket is recorded`).

## v1.5.0 — Unified Poppins Typography
- Bundled local **Poppins** font (`poppins.ttf`) across all display, heading, body, and numeric styles.

## v1.4.0 — Minimum KM & Minimum Fare Rules
- Configured default **Minimum Fare of ₱60.00 up to 21 KM**, with **₱2.78/KM** Regular and **₱2.22/KM** Discounted rates above 21 KM.

## v1.3.0 — Trip Grouping & Trip History
- Added Trip management (`+ New Trip`, active Trip selector) in the Calculator and converted Ticket History into **Trip History** showing each trip's **Total Gross** and all grouped tickets.

## v1.2.0 — Large Fare Calculator & Bright High-Contrast UI
- Simplified Calculator to highlight **From**, **To**, Registered KM, and **Fare** in large text.
- Removed Municipality/Province fields from Add Place and enforced bright pure-white popups and dropdowns for maximum visibility.

## v1.1.0 — GitHub Update Checker, 00 KM & Rounding Rules
- Added Settings → Fetch Latest Update from GitHub button.
- Allowed `00` KM origin place registration, peso-per-KM discount pricing, and `.50–.99` round up / `.01–.49` round down fare rounding.

## v1.0.0 — Initial Offline Release
- Launched offline-first Route Fare Calculator, Places & Routes management, Route Groups, Local JSON Backup & Restore, and Bus Ticketing (`byahefare_offline.db`).
