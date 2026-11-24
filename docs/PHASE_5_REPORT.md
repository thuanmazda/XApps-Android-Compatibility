# Phase 5 Report — XNotify Android 13 Compatibility Port

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Module Part:** `xnotify` (`io.github.leekin2.xnotify`)  
**Status:** **SUCCESS / COMPLETE**  

---

## 1. Executive Summary

Phase 5 addresses the porting, adaptation, and verification of **XNotify** for Xiaomi HyperOS 1.0 China on Android 13 (API 33).

In stock Xiaomi HyperOS 1.0 China ROM, cross-device notification interconnectivity (`com.milink.service`) is artificially limited:
1. Only seven hard-coded Chinese system applications are permitted to forward notifications across devices.
2. The Chinese tablet ROM completely hides the notification receiving interface, blocking users from viewing or managing synced alerts.
3. Android-templated notifications (such as `MessagingStyle` apps like Telegram, WhatsApp, and Signal) default to stock AOSP rectangular controls rather than HyperOS's native rounded controls.
4. Telegram and certain third-party messaging apps do not repost notifications immediately following an inline direct reply, causing the reply spinner to freeze indefinitely in HyperOS SystemUI.

Through the Phase 5 engineering effort, XNotify has been audited, verified, and adapted to operate reliably on Android 13 HyperOS 1.0 without compromising system security, battery performance, or notification reliability.

---

## 2. Task-by-Task Implementation Details

### Task 1 — Notification Receiving & Forwarding Filters
- **Target Process:** `com.milink.service` (`com.milink.crossdeviceservice`)
- **Sender Interception:** `com.xiaomi.dist.notification.listener.handle.NotificationHandler.isDeviceSupported(StatusBarNotification, Object device)`
- **Forwardability Filtering (`forwardable`):**
  - **System Chrome & Loop Prevention:** Permanently excludes system packages (`android`, `com.android.systemui`, `com.milink.service`, `com.xiaomi.mi_connect_service`, `com.xiaomi.mirror`, `com.android.providers.downloads`, `com.xiaomi.xmsf`, `com.miui.securitycenter`, `com.android.phone`, `com.android.server.telecom`).
  - **Notification Flags Filter:** Rejects ongoing foreground notices (`FLAG_ONGOING_EVENT`, `FLAG_FOREGROUND_SERVICE`, `FLAG_LOCAL_ONLY`, `FLAG_NO_CLEAR`), and enforces `sbn.isClearable() == true`.
  - **System Category Filter:** Excludes spammy ongoing categories (`CATEGORY_PROGRESS`, `CATEGORY_SERVICE`, `CATEGORY_TRANSPORT`, `CATEGORY_SYSTEM`, `CATEGORY_STATUS`, `CATEGORY_NAVIGATION`, `CATEGORY_STOPWATCH`, `CATEGORY_LOCATION_SHARING`, `CATEGORY_WORKOUT`).
  - **Active Media Playback:** Automatically excludes notifications containing `Notification.EXTRA_MEDIA_SESSION` to prevent continuous media player metadata updates from flooding inter-device bandwidth.
- **Floating / Heads-Up Notifications (`hookHeadsUp`):**
  - Intercepts `com.miui.systemui.notification.NotificationSettingsManager.canFloat(Context, String, String)`.
  - Enables floating heads-up display for forwarded notifications on `ancs_channel`, while strictly preserving user overrides stored in `app_notification` shared preferences.
- **Title Prefixing (`hookTitleLabel`):**
  - For applications outside Xiaomi's default whitelist, automatically prepends the application label (`"WhatsApp: Alice"`).
  - Implements strict idempotency checks to prevent redundant prefix nesting on notification re-evaluations.

### Task 2 — Quick Reply & SystemUI Customization (`ReplyHooks`)
- **Target Process:** `com.android.systemui`
- **Layout Substitution:** Intercepts `LayoutInflater.inflate(int, ViewGroup, boolean)` to substitute AOSP `remote_input` layout with Xiaomi's native `miui_remote_input`.
- **Xiaomi Reply Style Injection:** Intercepts `RemoteInputViewInjectorImp.showMiuiStyle(ExpandableNotificationRow)` to ensure consistent HyperOS rounded styling across all third-party messaging applications.
- **Actions Container Fallback:** Safely hooks `RemoteInputView.getActionsContainerLayout()` to fall back to `actions_container_layout` when AOSP notification templates lack HyperOS-specific view identifiers.
- **Direct Reply Spinner Lifetime (`hookSentReply`):**
  - Captures `RemoteInputCoordinator` during notification pipeline attachment.
  - Monitors `RemoteInputViewControllerImpl$onSendRemoteInputListener$1.run()`. If an app does not repost within 1500ms, XNotify invokes `rebuildWithRemoteInputInserted` and `onInternalNotificationUpdate`, updating the notification with the sent text and terminating the spinner.
- **Button Styling & Margin Clearance:**
  - Converts notification action buttons to Xiaomi's 20dp rounded chip design with responsive padding step-down (from 14dp down to 6dp) under constrained widths.
  - Implements `TAG_GAP` margin enforcement to ensure action buttons and input fields never collide with the HyperOS floating handle bar.
- **Bubble Button Suppression:** Hooks `NotificationContentView.shouldShowBubbleButton` and `NotificationTemplateViewWrapperInjector.bubbleButton` to hide the redundant bubble trigger.
- **Module Conflict Protection:** Automatically yields execution if the legacy `io.github.leekin2.xreply` standalone module is detected.

### Task 3 — Device Communication & App Catalog Exchange
- **Catalog Construction (`AppCatalog`):**
  - Scans installed launcher activities via `PackageManager.queryIntentActivities(Intent.ACTION_MAIN + CATEGORY_LAUNCHER)`.
  - Serializes app packages and localized labels into tab-delimited streams (`package\tlabel\n`).
  - Implements chunking at line boundaries at at most 1,000 characters (`CHUNK = 1000`) to guarantee transmission over encrypted MiLink message transport without truncation.
- **Part Encoding & Reassembly:**
  - Encodes part titles as `MARKER|index|count|id`.
  - Reassembles received chunks in any sequence (including out-of-order delivery), verifies hash integrity, automatically purges expired fragments older than 24 hours, and writes the persistent catalog to disk.
- **Deduplication Engine:**
  - On the receiving device, compares incoming notifications against locally installed packages (`label(context, pkg) != null`). If the app is installed locally, forwarding is suppressed to eliminate double alerts.
- **Secure Icon Server (`IconServer`):**
  - Binds an ephemeral local socket on `wlan*` IPv4.
  - Generates a 128-bit cryptographically secure token (`SecureRandom`).
  - Serves Base64-encoded lossy WebP icons (96x96) on Wi-Fi for 10 minutes with strict token authentication.
- **Lyra Device Discovery Compatibility (`hookDiscovery`):**
  - Overrides `isCastServiceSupport` check to decouple notification sync from screen mirroring dependencies.
  - Normalizes `PropBuildRegion` property to `"cn"` during discovery so cross-region or regional variants of HyperOS can pair without account errors.

### Task 4 — HyperOS Background Compatibility & Autostart
- **Package Watcher Debouncing:**
  - Registers broadcast receiver for `ACTION_PACKAGE_ADDED`, `ACTION_PACKAGE_REMOVED`, and `ACTION_PACKAGE_REPLACED` using `Context.RECEIVER_EXPORTED` (fully compliant with Android 13 API 33).
  - Uses a 10-second debounce timer (`postDelayed(refresh, 10_000)`) to eliminate broadcast storms during bulk app store updates.
- **System Startup Throttling:**
  - Postpones initial catalog transmission by 20 seconds post-boot (`sendCatalogSoon`) to ensure zero contention with critical boot services.
- **LSPosed Scope Management (`ScopeApp`):**
  - Automatically requests `com.android.systemui` scope via `XposedServiceHelper` on initial install, persisting version checks to avoid repeated prompts.

---

## 3. Verification & Automated Test Results

A dedicated automated test suite was developed: `tests/xnotify/XNotifyFeatureTest.java`.  
Integrated into `tests/run_automated_tests.py` as **Test 10/10**.

### Test Suite Execution Summary:
- **Test 1 (Notification Forwarding Filters):** PASSED — Rejection of system packages, ongoing flags, system categories, and media sessions verified.
- **Test 2 (Title Formatting & Idempotency):** PASSED — App label prefixing and idempotency verified.
- **Test 3 (AppCatalog Chunking & Assembly):** PASSED — 1000-char boundary splitting and out-of-order reassembly validated.
- **Test 4 (AppCatalog Parsing & Deduplication):** PASSED — Parsing and local tablet deduplication verified.
- **Test 5 (IconServer Token Safety):** PASSED — 128-bit cryptographic token authentication validated.
- **Test 6 (Discovery Region Normalization):** PASSED — Cross-variant discovery region normalization validated.
- **Test 7 (Action Button Responsive Layout):** PASSED — Responsive width step-down and `TAG_GAP` margin idempotency verified.
- **Test 8 (Settings Defaults & Failure Isolation):** PASSED — Safe defaults and failure isolation verified.

**Automated Test Runner:** `tests/run_automated_tests.py` — **10/10 suites PASSED (100%)**.

---

## 4. Deliverables Summary
1. `docs/PHASE_5_REPORT.md` (this report)
2. `docs/XNOTIFY_COMPATIBILITY.md`
3. `docs/XNOTIFY_TEST_RESULTS.md`
4. Automated verification suite: `tests/xnotify/XNotifyFeatureTest.java` (integrated as Test 10 in `tests/run_automated_tests.py`)

---

## 5. Exit Criteria & Next Phase

With all exit criteria of Phase 5 satisfied:
- Autonomous progression to **Phase 6 — System Integration, Optimization & Release Packaging**.
