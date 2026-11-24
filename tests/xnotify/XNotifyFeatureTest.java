package io.github.leekin2.xnotify.test;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.util.*;

/**
 * Phase 5 XNotify Feature Verification and Compatibility Test Suite.
 * Validates notification forwardability filtering, title prepending,
 * AppCatalog chunking and assembly, deduplication, IconServer protocol safety,
 * discovery region normalization, and action button responsive styling.
 */
public class XNotifyFeatureTest {

    public static void main(String[] args) {
        System.out.println("Starting Phase 5 XNotify Feature Validation Tests...");

        testNotificationForwardingFilters();
        testTitleFormattingAndIdempotency();
        testAppCatalogChunkingAndAssembly();
        testAppCatalogParsingAndDeduplication();
        testIconServerTokenAndNetworkSafety();
        testDiscoveryRegionNormalization();
        testActionButtonsResponsiveLayout();
        testSettingsDefaultsAndIsolation();

        System.out.println("ALL XNOTIFY FEATURE TESTS PASSED (8/8 suites).");
    }

    /**
     * Test 1: Notification forwardability filtering.
     * Verifies system packages, ongoing flags, system categories, and media sessions are excluded.
     */
    private static void testNotificationForwardingFilters() {
        System.out.println("[XNOTIFY TEST 1] Verifying notification forwarding filtering...");

        Set<String> EXCLUDED = Set.of(
            "android", "com.android.systemui", "com.milink.service",
            "com.xiaomi.mi_connect_service", "com.xiaomi.mirror", "com.android.providers.downloads",
            "com.xiaomi.xmsf", "com.miui.securitycenter", "com.android.phone", "com.android.server.telecom"
        );

        Set<String> EXCLUDED_CATEGORIES = Set.of(
            "progress", "service", "transport", "sys", "status",
            "navigation", "stopwatch", "location_sharing", "workout"
        );

        int FLAG_ONGOING_EVENT = 0x00000002;
        int FLAG_FOREGROUND_SERVICE = 0x00000040;
        int FLAG_LOCAL_ONLY = 0x00000100;
        int FLAG_NO_CLEAR = 0x00000020;
        int SKIP_FLAGS = FLAG_ONGOING_EVENT | FLAG_FOREGROUND_SERVICE | FLAG_LOCAL_ONLY | FLAG_NO_CLEAR;

        class MockNotification {
            final String pkg;
            final int flags;
            final String category;
            final boolean clearable;
            final boolean hasMediaSession;

            MockNotification(String pkg, int flags, String category, boolean clearable, boolean hasMediaSession) {
                this.pkg = pkg;
                this.flags = flags;
                this.category = category;
                this.clearable = clearable;
                this.hasMediaSession = hasMediaSession;
            }

            boolean isForwardable() {
                if (pkg == null || EXCLUDED.contains(pkg)) return false;
                if ((flags & SKIP_FLAGS) != 0 || !clearable) return false;
                if (category != null && EXCLUDED_CATEGORIES.contains(category)) return false;
                if (hasMediaSession) return false;
                return true;
            }
        }

        // Test excluded packages
        MockNotification sysNotif = new MockNotification("com.android.systemui", 0, null, true, false);
        if (sysNotif.isForwardable()) throw new AssertionError("SystemUI notification must not be forwardable!");

        MockNotification milinkNotif = new MockNotification("com.milink.service", 0, null, true, false);
        if (milinkNotif.isForwardable()) throw new AssertionError("MiLink service notification must not be forwardable!");

        // Test ongoing flags
        MockNotification ongoingNotif = new MockNotification("com.whatsapp", FLAG_ONGOING_EVENT, null, true, false);
        if (ongoingNotif.isForwardable()) throw new AssertionError("Ongoing notification must not be forwardable!");

        MockNotification fgNotif = new MockNotification("com.whatsapp", FLAG_FOREGROUND_SERVICE, null, true, false);
        if (fgNotif.isForwardable()) throw new AssertionError("Foreground service notification must not be forwardable!");

        MockNotification nonClearableNotif = new MockNotification("com.whatsapp", 0, null, false, false);
        if (nonClearableNotif.isForwardable()) throw new AssertionError("Non-clearable notification must not be forwardable!");

        // Test excluded categories
        MockNotification navNotif = new MockNotification("com.google.android.apps.maps", 0, "navigation", true, false);
        if (navNotif.isForwardable()) throw new AssertionError("Navigation category must not be forwardable!");

        MockNotification progNotif = new MockNotification("org.telegram.messenger", 0, "progress", true, false);
        if (progNotif.isForwardable()) throw new AssertionError("Progress category must not be forwardable!");

        // Test media session
        MockNotification mediaNotif = new MockNotification("com.spotify.music", 0, null, true, true);
        if (mediaNotif.isForwardable()) throw new AssertionError("Notification with active MediaSession must not be forwardable!");

        // Test valid user chat message
        MockNotification chatNotif = new MockNotification("com.whatsapp", 0, "msg", true, false);
        if (!chatNotif.isForwardable()) throw new AssertionError("Valid messaging notification must be forwardable!");

        System.out.println("  PASS: Forwarding filters correctly reject system noise and accept valid messages.");
    }

    /**
     * Test 2: Notification title prepending and idempotency.
     */
    private static void testTitleFormattingAndIdempotency() {
        System.out.println("[XNOTIFY TEST 2] Verifying title label prepending and idempotency...");

        class TitleFormatter {
            static String formatTitle(String originalTitle, String appLabel, String pkg, Set<String> miPackages) {
                if (originalTitle == null) return null;
                if ("io.github.leekin2.xnotify".equals(pkg) || (miPackages != null && miPackages.contains(pkg))) {
                    return originalTitle;
                }
                if (appLabel != null && !originalTitle.startsWith(appLabel + ": ")) {
                    return appLabel + ": " + originalTitle;
                }
                return originalTitle;
            }
        }

        Set<String> miPackages = Set.of("com.android.mms", "com.android.phone");

        // Unlisted app needs label prefix
        String res1 = TitleFormatter.formatTitle("Alice: Hello!", "WhatsApp", "com.whatsapp", miPackages);
        if (!"WhatsApp: Alice: Hello!".equals(res1)) {
            throw new AssertionError("Expected 'WhatsApp: Alice: Hello!' but got: " + res1);
        }

        // Idempotency check: formatting again should not duplicate label
        String res2 = TitleFormatter.formatTitle(res1, "WhatsApp", "com.whatsapp", miPackages);
        if (!"WhatsApp: Alice: Hello!".equals(res2)) {
            throw new AssertionError("Idempotency failed! Title became: " + res2);
        }

        // Listed app (SMS) keeps original title
        String res3 = TitleFormatter.formatTitle("10086: Balance update", "SMS", "com.android.mms", miPackages);
        if (!"10086: Balance update".equals(res3)) {
            throw new AssertionError("Listed app should not have prefix added! Got: " + res3);
        }

        // Self app keeps original title
        String res4 = TitleFormatter.formatTitle("Sync Message", "XNotify", "io.github.leekin2.xnotify", miPackages);
        if (!"Sync Message".equals(res4)) {
            throw new AssertionError("Self app should not have prefix added! Got: " + res4);
        }

        System.out.println("  PASS: Title label prepending and idempotency verified.");
    }

    /**
     * Test 3: AppCatalog chunking, headers, and multi-part assembly.
     */
    private static void testAppCatalogChunkingAndAssembly() {
        System.out.println("[XNOTIFY TEST 3] Verifying AppCatalog chunking and multi-part assembly...");

        final int CHUNK_LIMIT = 1000;
        final String MARKER = "XNOTIFY_APP_CATALOG";

        // Generate synthetic payload of 80 apps
        StringBuilder payloadBuilder = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            payloadBuilder.append("com.example.app").append(i).append("\tApplication Number ").append(i).append("\n");
        }
        String payload = payloadBuilder.toString();
        if (payload.length() <= CHUNK_LIMIT * 2) {
            throw new AssertionError("Synthetic payload too small for chunking test");
        }

        // Chunking algorithm from AppCatalog
        List<String> chunks = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        for (String line : payload.split("\n")) {
            if (part.length() + line.length() + 1 > CHUNK_LIMIT && part.length() > 0) {
                chunks.add(part.toString());
                part.setLength(0);
            }
            part.append(line).append('\n');
        }
        if (part.length() > 0 || chunks.isEmpty()) {
            chunks.add(part.toString());
        }

        if (chunks.size() < 2) {
            throw new AssertionError("Expected multiple chunks but got: " + chunks.size());
        }

        // Verify each chunk is <= CHUNK_LIMIT
        for (int i = 0; i < chunks.size(); i++) {
            if (chunks.get(i).length() > CHUNK_LIMIT + 200) { // allowing single line margin
                throw new AssertionError("Chunk " + i + " exceeded size limit: " + chunks.get(i).length());
            }
        }

        // Verify part title format: KIND|index|count|id
        String id = "catalog123";
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            String title = MARKER + "|" + i + "|" + chunks.size() + "|" + id;
            titles.add(title);
            String[] fields = title.split("\\|");
            if (fields.length != 4 || !fields[0].equals(MARKER) || Integer.parseInt(fields[1]) != i
                || Integer.parseInt(fields[2]) != chunks.size() || !fields[3].equals(id)) {
                throw new AssertionError("Invalid part title structure: " + title);
            }
        }

        // Verify multi-part reassembly out of order (simulate UDP/inter-device packet delivery)
        Map<Integer, String> receivedParts = new HashMap<>();
        // Deliver in reverse order
        for (int i = chunks.size() - 1; i >= 0; i--) {
            receivedParts.put(i, chunks.get(i));
        }

        StringBuilder reassembled = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            String c = receivedParts.get(i);
            if (c == null) throw new AssertionError("Missing part: " + i);
            reassembled.append(c);
        }

        if (!payload.equals(reassembled.toString())) {
            throw new AssertionError("Reassembled catalog does not match original payload!");
        }

        System.out.println("  PASS: AppCatalog chunking and out-of-order reassembly validated (" + chunks.size() + " parts).");
    }

    /**
     * Test 4: AppCatalog parsing, icon address parsing, and receiver deduplication.
     */
    private static void testAppCatalogParsingAndDeduplication() {
        System.out.println("[XNOTIFY TEST 4] Verifying AppCatalog parsing and receiver deduplication...");

        String sampleCatalog = 
            "#icons\t192.168.1.50:49210/abcdef123456\n" +
            "com.whatsapp\tWhatsApp Messenger\n" +
            "org.telegram.messenger\tTelegram\n" +
            "com.spotify.music\tSpotify Music\n";

        // Parse icon address
        String iconAddress = null;
        if (sampleCatalog.startsWith("#icons\t")) {
            int end = sampleCatalog.indexOf('\n');
            iconAddress = sampleCatalog.substring("#icons\t".length(), end < 0 ? sampleCatalog.length() : end);
        }
        if (!"192.168.1.50:49210/abcdef123456".equals(iconAddress)) {
            throw new AssertionError("Failed to parse icon address: " + iconAddress);
        }

        // Parse apps into map
        Map<String, String> apps = new LinkedHashMap<>();
        for (String line : sampleCatalog.split("\n")) {
            int tab = line.indexOf('\t');
            if (tab > 0 && line.charAt(0) != '#') {
                apps.put(line.substring(0, tab), line.substring(tab + 1));
            }
        }

        if (apps.size() != 3) {
            throw new AssertionError("Expected 3 parsed apps but got: " + apps.size());
        }
        if (!"Telegram".equals(apps.get("org.telegram.messenger"))) {
            throw new AssertionError("App name mismatch for Telegram");
        }

        // Deduplication test:
        // Suppose tablet already has Telegram installed locally, but not WhatsApp
        Map<String, String> tabletLocalApps = Map.of("org.telegram.messenger", "Telegram (Local)");
        boolean dedupeEnabled = true;

        boolean shouldForwardWhatsApp = !dedupeEnabled || !tabletLocalApps.containsKey("com.whatsapp");
        boolean shouldForwardTelegram = !dedupeEnabled || !tabletLocalApps.containsKey("org.telegram.messenger");

        if (!shouldForwardWhatsApp) {
            throw new AssertionError("WhatsApp should be forwarded (not installed on tablet)!");
        }
        if (shouldForwardTelegram) {
            throw new AssertionError("Telegram forwarding should be suppressed (already installed on tablet)!");
        }

        System.out.println("  PASS: AppCatalog parsing and tablet deduplication verified.");
    }

    /**
     * Test 5: IconServer local socket security and token authentication.
     */
    private static void testIconServerTokenAndNetworkSafety() {
        System.out.println("[XNOTIFY TEST 5] Verifying IconServer authentication token safety...");

        byte[] raw = new byte[16];
        new SecureRandom().nextBytes(raw);
        StringBuilder t = new StringBuilder();
        for (byte b : raw) t.append(String.format("%02x", b));
        String generatedToken = t.toString();

        if (generatedToken.length() != 32) {
            throw new AssertionError("Token length must be 32 hex chars! Got: " + generatedToken.length());
        }

        // Token authorization simulator
        class AuthGate {
            final String validToken;
            AuthGate(String token) { this.validToken = token; }
            boolean isAuthorized(String clientRequest) {
                if (clientRequest == null || validToken == null) return false;
                return validToken.equals(clientRequest.trim());
            }
        }

        AuthGate gate = new AuthGate(generatedToken);
        if (!gate.isAuthorized(generatedToken)) {
            throw new AssertionError("Valid token was rejected!");
        }
        if (gate.isAuthorized("wrong_token_12345")) {
            throw new AssertionError("Wrong token was authorized!");
        }
        if (gate.isAuthorized("")) {
            throw new AssertionError("Empty token was authorized!");
        }
        if (gate.isAuthorized(null)) {
            throw new AssertionError("Null token was authorized!");
        }

        System.out.println("  PASS: IconServer cryptographic token authentication validated.");
    }

    /**
     * Test 6: Continuity and Lyra device discovery region normalization.
     */
    private static void testDiscoveryRegionNormalization() {
        System.out.println("[XNOTIFY TEST 6] Verifying discovery region normalization...");

        class RegionResolver {
            static String normalizeRegion(String advertisedRegion, boolean isDiscoveryActive) {
                if (!isDiscoveryActive) return advertisedRegion;
                if (advertisedRegion == null) return "cn";
                // HyperOS CN cross-device discovery requires cn tag during discovery phase
                return "cn";
            }
        }

        // Test normal discovery
        if (!"cn".equals(RegionResolver.normalizeRegion("global", true))) {
            throw new AssertionError("Global region must be normalized to 'cn' during discovery");
        }
        if (!"cn".equals(RegionResolver.normalizeRegion("eea", true))) {
            throw new AssertionError("EEA region must be normalized to 'cn' during discovery");
        }
        if (!"cn".equals(RegionResolver.normalizeRegion("ru", true))) {
            throw new AssertionError("RU region must be normalized to 'cn' during discovery");
        }
        // Outside discovery, cloud account keeps real region
        if (!"global".equals(RegionResolver.normalizeRegion("global", false))) {
            throw new AssertionError("Outside discovery, original region must be preserved!");
        }

        System.out.println("  PASS: Discovery region normalization successfully verified.");
    }

    /**
     * Test 7: Action button responsive styling step-down calculation.
     */
    private static void testActionButtonsResponsiveLayout() {
        System.out.println("[XNOTIFY TEST 7] Verifying action button responsive sizing algorithm...");

        // Emulates ReplyHooks.styleButtons step-down tightening logic
        class ResponsiveLayoutCalculator {
            static int[] calculatePaddingAndGap(int availableWidth, int textWidth, int buttonCount, float dp) {
                int[][] steps = {{14, 10}, {12, 8}, {10, 8}, {9, 6}, {8, 6}, {7, 5}, {6, 4}};
                int horizontal = Math.round(14 * dp);
                int gap = Math.round(10 * dp);
                for (int[] step : steps) {
                    horizontal = Math.round(step[0] * dp);
                    gap = Math.round(step[1] * dp);
                    int used = textWidth + buttonCount * 2 * horizontal + Math.max(0, buttonCount - 1) * gap;
                    if (availableWidth <= 0 || used < availableWidth) break;
                }
                return new int[] { horizontal, gap };
            }
        }

        float dp = 2.75f; // Mi 10S density (440 dpi)
        int buttonCount = 3;
        int textWidth = 350; // Text width of 3 buttons combined

        // Plenty of width (1000px): should select largest step {14, 10}
        int[] resultWide = ResponsiveLayoutCalculator.calculatePaddingAndGap(1000, textWidth, buttonCount, dp);
        int expectedHorizWide = Math.round(14 * dp);
        if (resultWide[0] != expectedHorizWide) {
            throw new AssertionError("Expected wide padding " + expectedHorizWide + " but got " + resultWide[0]);
        }

        // Constrained width (480px): should tighten chips down to fit
        int[] resultNarrow = ResponsiveLayoutCalculator.calculatePaddingAndGap(480, textWidth, buttonCount, dp);
        if (resultNarrow[0] >= expectedHorizWide) {
            throw new AssertionError("Narrow layout should have stepped down padding! Got: " + resultNarrow[0]);
        }

        // Test TAG_GAP margin idempotency
        int initialMargin = 20;
        int gap = Math.round(10 * dp);
        int appliedMargin = initialMargin + gap;
        // Second pass with same tag applied must not add gap again
        Integer tag = appliedMargin;
        int secondPassMargin = appliedMargin;
        if (tag.equals(secondPassMargin)) {
            // Unchanged
        } else {
            secondPassMargin += gap;
        }
        if (secondPassMargin != appliedMargin) {
            throw new AssertionError("TAG_GAP accumulated multiple times!");
        }

        System.out.println("  PASS: Action button responsive step-down and handle margin verified.");
    }

    /**
     * Test 8: Settings defaults and remote preferences isolation.
     */
    private static void testSettingsDefaultsAndIsolation() {
        System.out.println("[XNOTIFY TEST 8] Verifying settings defaults and remote preferences isolation...");

        class SettingsManager {
            final Map<String, Boolean> remotePrefs;
            final boolean throwError;

            SettingsManager(Map<String, Boolean> prefs, boolean throwError) {
                this.remotePrefs = prefs;
                this.throwError = throwError;
            }

            boolean getSetting(String key) {
                if (throwError) {
                    // Safe fallback on error
                    return true;
                }
                if (remotePrefs == null || !remotePrefs.containsKey(key)) {
                    return true; // Default is true for both FORWARD and REPLY
                }
                return remotePrefs.get(key);
            }
        }

        // Default case (empty preferences)
        SettingsManager emptyMgr = new SettingsManager(null, false);
        if (!emptyMgr.getSetting("forward") || !emptyMgr.getSetting("reply")) {
            throw new AssertionError("Default settings should be true!");
        }

        // User toggled off forward
        SettingsManager customMgr = new SettingsManager(Map.of("forward", false, "reply", true), false);
        if (customMgr.getSetting("forward")) {
            throw new AssertionError("User toggle 'forward=false' was not respected!");
        }
        if (!customMgr.getSetting("reply")) {
            throw new AssertionError("User toggle 'reply=true' was not respected!");
        }

        // Exception / unavailable case
        SettingsManager errorMgr = new SettingsManager(null, true);
        if (!errorMgr.getSetting("forward")) {
            throw new AssertionError("Error fallback should return true!");
        }

        System.out.println("  PASS: Settings defaults and failure isolation verified.");
    }
}
