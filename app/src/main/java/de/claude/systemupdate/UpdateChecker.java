package de.claude.systemupdate;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.telephony.TelephonyManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fragt bei Galaxy Store und den F-Droid-Paketquellen nach, ob für installierte Apps
 * neuere Versionen vorliegen. Läuft im Hintergrund (nicht auf dem UI-Thread aufrufen).
 */
final class UpdateChecker {

    static final String GALAXY = "com.sec.android.app.samsungapps";

    /** Ergebnis für einen Store. */
    static final class Result {
        boolean ok;                                   // Prüfung hat funktioniert
        String level;                                 // nur Google: "ok", "warn", "bad"
        String message;                               // nur Google: fertiger Ampeltext
        final List<String> apps = Collections.synchronizedList(new ArrayList<>());
        /** Paketname → Name der App, für jede App mit Update (für die Ausblendliste). */
        final Map<String, String> pkgs = Collections.synchronizedMap(new HashMap<>());
        int checked;                                  // so viele Apps wurden abgefragt
        int answered;                                 // so viele Antworten kamen zurück
    }

    private UpdateChecker() {
    }

    /** Liefert je Store-Paketname (Galaxy Store, Droid-ify, F-Droid …) das Ergebnis. */
    static final String GMS = "com.google.android.gms";

    static Map<String, Result> check(Context ctx, String[] fdroidStores, String webViewPkg) {
        PackageManager pm = ctx.getPackageManager();
        List<PackageInfo> installed = pm.getInstalledPackages(0);

        boolean hasGalaxy = isInstalled(pm, GALAXY);
        List<PackageInfo> galaxyApps = new ArrayList<>();
        Map<String, List<PackageInfo>> fdroidApps = new HashMap<>();
        for (String s : fdroidStores) {
            if (isInstalled(pm, s)) fdroidApps.put(s, new ArrayList<>());
        }

        // Welche Apps beim Galaxy Store abgefragt werden:
        //  - über den Galaxy Store installiert, oder Android hat ihn als Update-Zuständigen eingetragen
        //  - vorinstallierte Samsung-Apps (com.samsung.*, com.sec.*), auch ohne Startsymbol
        //  - vorinstallierte Apps mit Startsymbol (Partner-Apps wie Microsoft, Netflix, Facebook …),
        //    die Samsung ebenfalls über den Galaxy Store aktualisiert
        java.util.Set<String> launchable = new java.util.HashSet<>();
        if (hasGalaxy) {
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
                launchable.add(ri.activityInfo.packageName);
            }
        }
        for (PackageInfo p : installed) {
            // Deaktivierte oder für diesen Benutzer entfernte Apps (z. B. mit Canta, ADB oder in
            // den Einstellungen „Deaktivieren“) überspringen – deren Updates will man nicht sehen.
            if (!isActive(pm, p)) continue;
            String inst = installer(pm, p.packageName);
            boolean system = p.applicationInfo != null
                    && (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean samsung = p.packageName.startsWith("com.samsung.")
                    || p.packageName.startsWith("com.sec.");
            if (hasGalaxy && (GALAXY.equals(inst) || GALAXY.equals(updateOwner(pm, p.packageName))
                    || (system && (samsung || launchable.contains(p.packageName))))) {
                galaxyApps.add(p);
            }
            if (inst != null && fdroidApps.containsKey(inst)) {
                fdroidApps.get(inst).add(p);
            }
        }

        Map<String, Result> out = new HashMap<>();
        ExecutorService pool = Executors.newFixedThreadPool(8);

        if (hasGalaxy) {
            Result r = new Result();
            out.put(GALAXY, r);
            AtomicInteger good = new AtomicInteger();
            String mccMnc = simOperator(ctx);
            String mcc = mccMnc.length() >= 3 ? mccMnc.substring(0, 3) : "";
            String mnc = mccMnc.length() > 3 ? mccMnc.substring(3) : "";
            String csc = salesCode();
            r.checked = galaxyApps.size();
            for (PackageInfo p : galaxyApps) {
                pool.execute(() -> {
                    try {
                        String url = "https://vas.samsungapps.com/stub/stubUpdateCheck.as"
                                + "?appId=" + enc(p.packageName)
                                + "&callerId=" + enc(p.packageName)
                                + "&versionCode=" + versionCode(p)
                                + "&deviceId=" + enc(Build.MODEL)
                                + "&mcc=" + mcc + "&mnc=" + mnc + "&csc=" + enc(csc)
                                + "&sdkVer=" + Build.VERSION.SDK_INT
                                + "&pd=0";
                        String body = get(url);
                        if (body == null) return;
                        good.incrementAndGet();
                        // resultCode 2 = neuere Version verfügbar. Zusätzlich: meldet Samsung eine
                        // höhere Versionsnummer als installiert, ist es ebenfalls ein Update.
                        boolean update = "2".equals(tag(body, "resultCode"));
                        try {
                            String vc = tag(body, "versionCode");
                            if (vc != null && Long.parseLong(vc.trim()) > versionCode(p)) update = true;
                        } catch (NumberFormatException ignored) {
                        }
                        if (update) {
                            String l = label(pm, p);
                            r.apps.add(l);
                            r.pkgs.put(p.packageName, l);
                        }
                    } catch (Exception ignored) {
                    }
                });
            }
            awaitAndMark(pool, r, good, galaxyApps.size());
            r.answered = good.get();
            pool = Executors.newFixedThreadPool(8);
        }

        for (Map.Entry<String, List<PackageInfo>> e : fdroidApps.entrySet()) {
            Result r = new Result();
            out.put(e.getKey(), r);
            AtomicInteger good = new AtomicInteger();
            r.checked = e.getValue().size();
            for (PackageInfo p : e.getValue()) {
                pool.execute(() -> {
                    try {
                        String[] repos = {
                                "https://f-droid.org/api/v1/packages/",
                                "https://apt.izzysoft.de/fdroid/api/v1/packages/"};
                        boolean answered = false;
                        boolean update = false;
                        long localCode = versionCode(p);
                        String localName = p.versionName != null ? p.versionName.trim() : "";
                        for (String repo : repos) {
                            String body;
                            try {
                                body = get(repo + enc(p.packageName));
                            } catch (IOException io) {
                                continue;
                            }
                            answered = true;
                            if (body == null) continue;   // App gibt es in dieser Quelle nicht
                            if (hasNewerVersion(new JSONObject(body), localCode, localName)) {
                                update = true;
                            }
                        }
                        if (answered) good.incrementAndGet();
                        if (update) {
                            String l = label(pm, p);
                            r.apps.add(l);
                            r.pkgs.put(p.packageName, l);
                        }
                    } catch (Exception ignored) {
                    }
                });
            }
            awaitAndMark(pool, r, good, e.getValue().size());
            r.answered = good.get();
            pool = Executors.newFixedThreadPool(8);
        }
        pool.shutdownNow();

        // Google Play-Dienste und WebView (eine gemeinsame Quelle)
        String notes = null;
        try {
            notes = get(GoogleChecker.NOTES_URL, true);
        } catch (Exception ignored) {
        }
        java.util.Date now = new java.util.Date();
        if (isInstalled(pm, GMS)) {
            Result r = new Result();
            out.put(GMS, r);
            GoogleChecker.evaluate(r, versionName(pm, GMS), GoogleChecker.parse(notes, true),
                    2, GoogleChecker.GMS_GRACE_DAYS, now);
        }
        if (webViewPkg != null && isInstalled(pm, webViewPkg)) {
            Result r = new Result();
            out.put(webViewPkg, r);
            String wvVersion = versionName(pm, webViewPkg);
            // Zuerst: was liefert Google gerade wirklich aus (genaueste Quelle)
            boolean done = false;
            try {
                String served = get(GoogleChecker.CHROME_SERVED, false);
                if (served != null) done = GoogleChecker.evaluateWebViewServed(r, wvVersion, served);
            } catch (Exception ignored) {
            }
            if (!done) {
                GoogleChecker.evaluate(r, wvVersion, GoogleChecker.parse(notes, false),
                        1, GoogleChecker.WEBVIEW_GRACE_DAYS, now);
            }
            if (!r.ok) {
                try {
                    String json = get(GoogleChecker.CHROME_API, false);
                    if (json != null) GoogleChecker.evaluateWebViewFallback(r, wvVersion, json);
                } catch (Exception ignored) {
                }
            }
        }
        return out;
    }

    private static void awaitAndMark(ExecutorService pool, Result r, AtomicInteger good, int total) {
        pool.shutdown();
        try {
            pool.awaitTermination(90, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        r.ok = total == 0 || good.get() > 0;
        synchronized (r.apps) {
            Collections.sort(r.apps, String.CASE_INSENSITIVE_ORDER);
        }
    }

    /**
     * Prüft eine Antwort der F-Droid-API auf eine echte neue Version.
     * Viele Apps (z. B. RustDesk, Jitsi Meet) haben je Prozessorart (armv7, arm64, x86_64)
     * eine eigene APK mit eigener versionCode, z. B. 105030001/…002/…003 für dieselbe
     * Version 1.5.3. Ein höherer versionCode allein heißt also noch kein Update.
     * Ein Update liegt nur vor, wenn eine stabile Version (versionCode ≤ suggestedVersionCode)
     * mit höherem versionCode UND anderer versionName als der installierten existiert.
     */
    static boolean hasNewerVersion(JSONObject j, long localCode, String localName) {
        long suggested = j.optLong("suggestedVersionCode", -1);
        if (suggested <= localCode) return false;
        org.json.JSONArray pkgs = j.optJSONArray("packages");
        if (pkgs == null || pkgs.length() == 0) {
            return true;   // ohne Versionsliste: bisheriges Verhalten
        }
        for (int i = 0; i < pkgs.length(); i++) {
            JSONObject v = pkgs.optJSONObject(i);
            if (v == null) continue;
            long code = v.optLong("versionCode", -1);
            String name = v.optString("versionName", "").trim();
            if (code <= localCode || code > suggested) continue;
            int cmp = compareVersionNames(name, localName);
            // Gleicher Versionsname (nur andere Prozessor-APK) ist kein Update.
            // Nicht vergleichbare Namen: nur bei echt anderem Namen als Update werten.
            if (cmp > 0 || (cmp == Integer.MIN_VALUE && !name.equals(localName))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Vergleicht Versionsnamen wie "26.0.0" und "26.0.0-fdroid" numerisch.
     * Gibt Integer.MIN_VALUE zurück, wenn einer der Namen keine Zahl enthält.
     */
    static int compareVersionNames(String a, String b) {
        long[] x = parseVersion(a), y = parseVersion(b);
        if (x == null || y == null) return Integer.MIN_VALUE;
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            long xi = i < x.length ? x[i] : 0, yi = i < y.length ? y[i] : 0;
            if (xi != yi) return xi > yi ? 1 : -1;
        }
        return 0;
    }

    private static long[] parseVersion(String s) {
        Matcher m = Pattern.compile("^\\D*(\\d+(?:\\.\\d+)*)").matcher(s == null ? "" : s);
        if (!m.find()) return null;
        String[] parts = m.group(1).split("\\.");
        long[] out = new long[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) out[i] = Long.parseLong(parts[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return out;
    }

    // ------------------------------------------------------------------

    /** HTTP-GET. Gibt null bei 404 zurück, wirft IOException bei Netzwerkfehlern. */
    private static String get(String url) throws IOException {
        return get(url, false);
    }

    private static String get(String url, boolean browser) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", browser
                ? "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) "
                + "Chrome/130.0 Mobile Safari/537.36"
                : "SystemUpdate-App");
        if (browser) c.setRequestProperty("Accept-Language", "en");
        try {
            int code = c.getResponseCode();
            if (code == 404) return null;
            if (code != 200) throw new IOException("HTTP " + code);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                return bos.toString("UTF-8");
            }
        } finally {
            c.disconnect();
        }
    }

    private static String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + ">\\s*([^<]*?)\\s*</" + name + ">").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    @SuppressWarnings("deprecation")
    private static long versionCode(PackageInfo p) {
        return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
    }

    static long[] parseVersionPublic(String s) {
        return parseVersion(s);
    }

    private static String versionName(PackageManager pm, String pkg) {
        try {
            return pm.getPackageInfo(pkg, 0).versionName;
        } catch (Exception e) {
            return null;
        }
    }

    private static String label(PackageManager pm, PackageInfo p) {
        try {
            return pm.getApplicationLabel(p.applicationInfo).toString();
        } catch (Exception e) {
            return p.packageName;
        }
    }

    @SuppressWarnings("deprecation")
    private static String installer(PackageManager pm, String pkg) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                return pm.getInstallSourceInfo(pkg).getInstallingPackageName();
            }
            return pm.getInstallerPackageName(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isInstalled(PackageManager pm, String pkg) {
        try {
            pm.getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Ist die App für diesen Benutzer installiert und eingeschaltet? Nein bei: deaktiviert
     * (Einstellungen, ADB, Canta) oder nur noch als Systemdatei vorhanden, aber für den Benutzer
     * entfernt („pm uninstall --user 0“, wie Canta es macht).
     */
    private static boolean isActive(PackageManager pm, PackageInfo p) {
        ApplicationInfo ai = p.applicationInfo;
        if (ai == null) return false;
        if ((ai.flags & ApplicationInfo.FLAG_INSTALLED) == 0) return false;
        if (!ai.enabled) return false;
        try {
            int st = pm.getApplicationEnabledSetting(p.packageName);
            if (st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    || st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                    || st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED) return false;
        } catch (Exception ignored) {
        }
        return true;
    }

    /** Ab Android 14: App, die für die Updates eines Pakets zuständig ist (sonst null). */
    private static String updateOwner(PackageManager pm, String pkg) {
        if (Build.VERSION.SDK_INT < 34) return null;
        try {
            return pm.getInstallSourceInfo(pkg).getUpdateOwnerPackageName();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Samsung-Ländercode (CSC), z. B. „DBT“ für Deutschland. Samsungs eigene Apps schicken ihn
     * bei der Update-Abfrage mit; ohne ihn findet der Server manche Updates nicht.
     */
    static String salesCode() {
        String[] keys = {"ro.csc.sales_code", "persist.omc.sales_code", "ro.oem.key1", "ril.sales_code"};
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            java.lang.reflect.Method get = sp.getMethod("get", String.class);
            for (String k : keys) {
                String v = (String) get.invoke(null, k);
                if (v != null && v.trim().length() == 3) return v.trim().toUpperCase(java.util.Locale.ROOT);
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static String simOperator(Context ctx) {
        try {
            TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
            String op = tm != null ? tm.getSimOperator() : null;
            return op != null ? op : "";
        } catch (Exception e) {
            return "";
        }
    }
}
