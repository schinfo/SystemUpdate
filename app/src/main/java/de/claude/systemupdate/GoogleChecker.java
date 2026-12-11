package de.claude.systemupdate;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ampel für Google Play-Dienste und Android System WebView (Testversion).
 *
 * Google bietet keine offizielle Schnittstelle für „neueste Version“. Quelle ist daher die
 * Seite „Google System Release Notes“, auf der Google jede neue Version mit Datum einträgt,
 * z. B. „Google Play services v26.48 (2026-12-07)“ oder „Android Webview v160 (2026-12-09)“.
 *
 * Google verteilt neue Versionen schrittweise über Tage bis Wochen. Deshalb:
 *  grün = installiert ist mindestens die neueste Version
 *  grün mit Hinweis = eine neuere Version wird gerade schrittweise verteilt
 *                     (im Play Store meist noch nicht sichtbar, kommt von allein)
 *  rot  = auch eine Version, die schon länger verteilt wird, fehlt noch
 */
final class GoogleChecker {

    static final String NOTES_URL =
            "https://support.google.com/product-documentation/answer/14343500?hl=en";
    static final String CHROME_API =
            "https://versionhistory.googleapis.com/v1/chrome/platforms/android/channels/stable/versions";

    /** Tage, nach denen eine neue Version bei (fast) allen angekommen sein sollte. */
    static final int GMS_GRACE_DAYS = 35;
    static final int WEBVIEW_GRACE_DAYS = 42;

    static final Pattern GMS = Pattern.compile(
            "Google Play services v(\\d+)\\.(\\d+)\\s*\\((\\d{4}-\\d{2}-\\d{2})\\)",
            Pattern.CASE_INSENSITIVE);
    static final Pattern WEBVIEW = Pattern.compile(
            "Android Web\\s?view v(\\d+)\\s*\\((\\d{4}-\\d{2}-\\d{2})\\)",
            Pattern.CASE_INSENSITIVE);

    static final class Entry {
        final long[] version;
        final Date date;
        final String label;

        Entry(long[] version, Date date, String label) {
            this.version = version;
            this.date = date;
            this.label = label;
        }
    }

    private GoogleChecker() {
    }

    /** Liest alle Einträge (Version + Datum) für ein Muster aus der Seite. */
    static List<Entry> parse(String html, boolean gms) {
        List<Entry> out = new ArrayList<>();
        if (html == null) return out;
        String text = html.replaceAll("<[^>]+>", " ").replace("&nbsp;", " ")
                .replaceAll("\\s+", " ");
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Matcher m = (gms ? GMS : WEBVIEW).matcher(text);
        while (m.find()) {
            try {
                if (gms) {
                    long[] v = {Long.parseLong(m.group(1)), Long.parseLong(m.group(2))};
                    out.add(new Entry(v, f.parse(m.group(3)), v[0] + "." + v[1]));
                } else {
                    long[] v = {Long.parseLong(m.group(1))};
                    out.add(new Entry(v, f.parse(m.group(2)), String.valueOf(v[0])));
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    /**
     * Bewertet die installierte Version. parts = wie viele Stellen verglichen werden
     * (Play-Dienste: 2, z. B. 26.48; WebView: 1, die Hauptversion, z. B. 160).
     */
    static void evaluate(UpdateChecker.Result r, String installedName, List<Entry> entries,
                         int parts, int graceDays, Date now) {
        long[] inst = UpdateChecker.parseVersionPublic(installedName);
        if (inst == null || entries.isEmpty()) {
            r.ok = false;
            return;
        }
        Entry newest = null, baseline = null;
        long graceMs = TimeUnit.DAYS.toMillis(graceDays);
        for (Entry e : entries) {
            if (newest == null || cmp(e.version, newest.version, parts) > 0) newest = e;
            if (now.getTime() - e.date.getTime() >= graceMs
                    && (baseline == null || cmp(e.version, baseline.version, parts) > 0)) {
                baseline = e;
            }
        }
        r.ok = true;
        SimpleDateFormat d = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        if (cmp(inst, newest.version, parts) >= 0) {
            r.level = "ok";
            r.message = "Aktuell (neueste Version: " + newest.label + ")";
        } else if (baseline != null && cmp(inst, baseline.version, parts) < 0) {
            r.level = "bad";
            r.message = "Update verfügbar: Version " + newest.label
                    + "\nBitte im Play Store aktualisieren";
        } else {
            // Google verteilt neue Versionen schrittweise – im Play Store ist sie für dieses
            // Gerät oft noch gar nicht sichtbar. Deshalb kein Alarm, nur ein Hinweis.
            r.level = "ok";
            r.message = "Aktuell für dein Gerät\nVersion " + newest.label
                    + " wird seit " + d.format(newest.date)
                    + " schrittweise verteilt und kommt von allein";
        }
    }

    /** Ersatzquelle für WebView: neueste stabile Chrome-Version (gleiche Nummern wie WebView). */
    static void evaluateWebViewFallback(UpdateChecker.Result r, String installedName, String json) {
        try {
            String latest = new JSONArray(json).getJSONObject(0).getString("version");
            long[] inst = UpdateChecker.parseVersionPublic(installedName);
            long[] rem = UpdateChecker.parseVersionPublic(latest);
            if (inst == null || rem == null) return;
            r.ok = true;
            long major = rem[0];
            if (inst[0] >= major) {
                r.level = "ok";
                r.message = "Aktuell (neueste Version: " + major + ")";
            } else {
                r.level = "ok";
                r.message = "Aktuell für dein Gerät\nVersion " + major
                        + " wird gerade schrittweise verteilt und kommt von allein";
            }
        } catch (Exception ignored) {
        }
    }

    static final String CHROME_SERVED =
            "https://versionhistory.googleapis.com/v1/chrome/platforms/android/channels/stable"
            + "/versions/all/releases?filter=endtime=none";

    /**
     * WebView-Prüfung anhand der Versionen, die Google gerade tatsächlich ausliefert
     * (inkl. Anteil der Geräte). WebView nutzt dieselben Nummern wie Chrome.
     * Verglichen wird nur die Hauptversion (z. B. 158 / 160): kleine Patches kommen bei
     * WebView still und erscheinen nicht als Update im Play Store.
     * grün = installierte Hauptversion wird noch ausgeliefert oder ist neuer,
     * rot  = installierte Hauptversion ist älter als alles, was Google noch ausliefert.
     * Gibt false zurück, wenn die Antwort nicht auswertbar war.
     */
    static boolean evaluateWebViewServed(UpdateChecker.Result r, String installedName, String json) {
        try {
            long[] inst = UpdateChecker.parseVersionPublic(installedName);
            org.json.JSONArray rel = new org.json.JSONObject(json).getJSONArray("releases");
            long[] min = null, max = null;
            String maxName = null;
            for (int i = 0; i < rel.length(); i++) {
                String v = rel.getJSONObject(i).optString("version", "");
                long[] p = UpdateChecker.parseVersionPublic(v);
                if (p == null) continue;
                if (min == null || cmp(p, min, 4) < 0) min = p;
                if (max == null || cmp(p, max, 4) > 0) {
                    max = p;
                    maxName = v;
                }
            }
            if (inst == null || min == null) return false;
            r.ok = true;
            if (cmp(inst, max, 1) >= 0) {
                r.level = "ok";
                r.message = "Aktuell (neueste Version: " + max[0] + ")";
            } else if (cmp(inst, min, 1) >= 0) {
                r.level = "ok";
                r.message = "Aktuell für dein Gerät\nVersion " + max[0]
                        + " wird gerade schrittweise verteilt und kommt von allein";
            } else {
                r.level = "bad";
                r.message = "Update verfügbar: Version " + max[0]
                        + "\nBitte im Play Store aktualisieren";
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static int cmp(long[] a, long[] b, int parts) {
        for (int i = 0; i < parts; i++) {
            long x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x > y ? 1 : -1;
        }
        return 0;
    }
}
