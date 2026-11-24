# XNotify Android 13 Compatibility Matrix & Hook Specification

**Target Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Hardware Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  

---

## 1. Process & Hook Inventory

| Process / Package | Target Class | Target Method / Hook | Android 13 Baseline Behavior | Compatibility Adapter / Mechanism | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `com.android.systemui` | `com.miui.systemui.notification.NotificationSettingsManager` | `canFloat(Context, String, String)` | HyperOS only allows whitelisted apps to float | Intercepts `canFloat` for `com.milink.service` on channel `ancs_channel`; respects user preference overrides | **COMPATIBLE** |
| `com.android.systemui` | `android.view.LayoutInflater` | `inflate(int, ViewGroup, boolean)` | Inflates AOSP `remote_input` layout for `MessagingStyle` notifications | Replaces layout ID with `miui_remote_input` when inflating SystemUI remote input | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.notification.policy.RemoteInputViewInjectorImp` | `showMiuiStyle(ExpandableNotificationRow)` | Returns false for non-MIUI notifications | Intercepted to return true; applies native HyperOS rounded styling | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.policy.RemoteInputView` | `getActionsContainerLayout()` | Looks for SystemUI-specific layout ID; null on AOSP templates | Intercepts and falls back to framework `actions_container_layout` ID | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.policy.RemoteInputView` | `onFinishInflate()`, `setBackgroundTintColor(int, boolean)` | Styles AOSP slab with accent tint | Re-shapes box with 100dp pill radius, neutral borders, and paper plane icon | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.notification.collection.coordinator.RemoteInputCoordinator` | `attach(...)` | Coordinates notification collection and direct replies | Captures coordinator instance; extracts `mRebuilder` and `mNotifUpdater` | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.policy.RemoteInputViewControllerImpl$onSendRemoteInputListener$1` | `run()` | Direct reply submission | Monitors direct reply; if app does not update within 1500ms, forces update via `rebuildWithRemoteInputInserted` | **COMPATIBLE** |
| `com.android.systemui` | `com.android.internal.widget.NotificationExpandButton` | `updateColors()` | Tints count pill with app accent color | Replaces highlight colors with default neutral pill colors | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.notification.row.NotificationContentView` | `shouldShowBubbleButton()` | Shows bubble trigger button on conversation alerts | Overridden to return `false` | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.notification.row.wrapper.NotificationTemplateViewWrapper` | `onContentUpdated(ExpandableNotificationRow)` | Renders second bubble button in wrapper injector | Hides `bubbleButton` visibility (`View.GONE`) | **COMPATIBLE** |
| `com.android.systemui` | `com.android.systemui.statusbar.notification.row.wrapper.NotificationViewWrapper` | `onContentUpdated(ExpandableNotificationRow)` | Standard button container layout | Styles buttons into Xiaomi 20dp chips with responsive step-down and `TAG_GAP` margin | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.listener.handle.NotificationHandler` | `isDeviceSupported(StatusBarNotification, Object)` | Restricts notification forwarding to 7 hardcoded Chinese apps | Evaluates `forwardable(sbn)`; allows all user-subscribed applications | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.listener.handle.NotificationBuilder` | `buildNotificationMessage(StatusBarNotification, ...)` | Transmits raw notification title | Prepends app label (`"WhatsApp: Alice"`) for unlisted apps; enforces idempotency | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.discover.LyraDiscover` | `isCastServiceSupport(String)` | Requires screen casting support (`com.xiaomi.mirror`) | Overridden to return `true`; allows notification sync without mirror module | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.continuity.networking.NetworkingManager` | `getStringProperty(String, int)` | Checks `PropBuildRegion` for exact `"cn"` string | Intercepted to return `"cn"` during discovery so cross-variant builds pair | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.discover.NotificationTransDeviceManager` | `startDiscovery(Context)` | Gated by account region and local sync bits | Bypasses local sync data check; enables device discovery reliably | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.trans.NotifTransSvcMessage` | `handleOnServerSubscribe(...)` | Receives subscription queries from tablet | Triggers fresh app catalog and icon synchronization to querying device | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.trans.client.receive.NotificationProcessor` | `getNotificationShowType(...)`, `isAppSubscribe(...)` | Rejects unlisted apps on receiving tablet | Re-maps unknown show type to standard type 1; checks subscription and local deduplication | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.handler.NotificationPresenter` | `handleNotification(...)` | Reconstructs received notifications | Detects `XNOTIFY_APP_CATALOG` hidden marker; reassembles catalog parts | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.handler.NotificationController` | `showNotification(...)` | Formats displayed notification | Injects source device name and localized app icon | **COMPATIBLE** |
| `com.milink.service` | `com.xiaomi.dist.notification.setting.SubscriptionAppFragment` | `initPreference()` | Shows 7 Chinese apps in settings | Injects all phone apps from catalog with search bar, refresh button, and 'Turn All Off' dialog | **COMPATIBLE** |

---

## 2. Android 13 API & Platform Analysis

### 2.1 Android 13 Notification Permissions (`POST_NOTIFICATIONS`)
- **Android 13 Mechanism:** Introduces `android.permission.POST_NOTIFICATIONS` runtime permission.
- **XNotify Architecture:**
  - `com.milink.service` is located in `/system/priv-app/com.milink.service`, granted system-level permissions by ROM design.
  - XApps module operates via LSPosed inside `com.milink.service` and `com.android.systemui`, inheriting platform privileges.
  - No unauthorized background notification posting or permission bypassing occurs.

### 2.2 Notification Pipeline & RemoteInput
- **Android 13 Architecture:** Android 13 utilizes the rewritten SystemUI Notification Pipeline (`RemoteInputCoordinator`).
- **XNotify Adaptation:**
  - Direct reply insertion leverages `rebuildWithRemoteInputInserted` and `onInternalNotificationUpdate` on `RemoteInputCoordinator`.
  - Android 15 introduced `FLAG_LIFETIME_EXTENDED_BY_DIRECT_REPLY` as an AOSP standard, but HyperOS 1.0 (Android 13) lacks this mechanism natively. XNotify’s `hookSentReply` provides full backward compatibility, keeping direct replies visible even when third-party apps like Telegram do not immediately repost the notification.

### 2.3 Broadcast Receiver Export Rules
- **Android 13 Requirement:** Context receivers registered with `registerReceiver` must specify either `RECEIVER_EXPORTED` or `RECEIVER_NOT_EXPORTED`.
- **XNotify Adaptation:** `XNotifyModule.watchPackages` explicitly registers package change broadcasts with `Context.RECEIVER_EXPORTED`, complying fully with Android 13 runtime validation.

---

## 3. Security, Privacy & Safety Compliance

1. **Explicit Device Pairing:**
   - Notifications and application catalogs are only transmitted to devices paired via Xiaomi Account and trusted under MiLink protocol (`deviceSwitch == 1`).
2. **Ephemeral Icon Server Authentication:**
   - `IconServer` binds strictly to site-local Wi-Fi interfaces (`wlan*`).
   - Sockets require a 128-bit cryptographically secure token (`SecureRandom`).
   - Lifetime is capped at 10 minutes with 10-second idle socket timeouts.
3. **No External Cloud Forwarding:**
   - Forwarding occurs exclusively over the direct local nearby link.
   - Cloud relay paths for unlisted apps are rejected to prevent cloud sync rejections or credential leaks.
4. **Data Minimization:**
   - System chrome, telephony status, clipboard/sync internals, and ongoing background services are permanently filtered out.
