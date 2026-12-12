package de.claude.systemupdate;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {

    /** Zeilen für die Info-Liste und den Teilen-Text: {Bezeichnung, Wert} */
    private final List<String[]> rows = new ArrayList<>();

    private FrameLayout root;
    private LinearLayout selfBox;
    /** Breiter Bildschirm (Tablet): Kacheln in 4 statt 2 Spalten. */
    private boolean wide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.root);
        applySystemBarInsets(root);
        installReceiver = SelfUpdater.registerStatusReceiver(this, msg -> {
            selfDownloading = false;
            selfProgress = -1;
            boolean wasDroidify = droidifyInstalling;
            droidifyInstalling = false;
            toast(msg);
            if (wasDroidify) render(); else renderSelfUpdate();
        }, pkg -> {
            // Installation fertig: Kachel sofort umstellen und die Ampel der neuen App prüfen
            if (DROIDIFY_PKG.equals(pkg) || droidifyInstalling) {
                droidifyInstalling = false;
                toast("Droid-ify wurde installiert.");
                lastStoreCheck = 0;
                render();
                startStoreCheck(true);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(installReceiver);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Bei jeder Rückkehr neu laden – z. B. nachdem ein Update installiert wurde
        render();
    }

    // ------------------------------------------------------------------
    // Anzeige: alles passt auf eine Seite
    //   Kopf, große Ampel, darunter Kacheln: Handy 2 Spalten, Tablet (breit) 4 Spalten.
    //   Geräteinfos öffnen sich nur per Kachel bzw. Menü.
    // Die Kacheln teilen sich die freie Höhe; nur wenn sie zu klein würden
    // (z. B. sehr große Schrift), lässt sich die Seite scrollen.
    // ------------------------------------------------------------------

    private void render() {
        rows.clear();

        Date patchDate = parseDate(Build.VERSION.SECURITY_PATCH);
        long patchAgeDays = patchDate == null ? -1
                : TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - patchDate.getTime());

        String patchText = patchDate == null
                ? nonEmpty(Build.VERSION.SECURITY_PATCH)
                : formatDate(patchDate) + (patchAgeDays >= 0 ? "  (vor " + patchAgeDays + " Tagen)" : "");

        String webViewPkg = getWebViewPackage();
        currentWebViewPkg = webViewPkg;

        rows.add(new String[]{"Hersteller", capitalize(Build.MANUFACTURER)});
        rows.add(new String[]{"Modell", Build.MODEL});
        rows.add(new String[]{"Gerätename", Build.DEVICE});
        rows.add(new String[]{"Android-Version", "Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")"});
        rows.add(new String[]{"Android-Sicherheitsupdate", patchText});
        rows.add(new String[]{"Google Play-Systemupdate", getPlaySystemUpdateVersion()});
        rows.add(new String[]{"Google Play-Dienste", getAppVersion(GMS_PKG)});
        rows.add(new String[]{"Android System WebView", getAppVersion(webViewPkg)});
        rows.add(new String[]{"Build-Nummer", Build.DISPLAY});
        rows.add(new String[]{"Build-Datum", formatDate(new Date(Build.TIME))});
        rows.add(new String[]{"Kernel", nonEmpty(System.getProperty("os.version"))});
        rows.add(new String[]{"Baseband", nonEmpty(Build.getRadioVersion())});
        rows.add(new String[]{"Bootloader", nonEmpty(Build.BOOTLOADER)});
        rows.add(new String[]{"Prozessor-Architektur", Build.SUPPORTED_ABIS.length > 0
                ? Build.SUPPORTED_ABIS[0] : "Unbekannt"});
        rows.add(new String[]{"Laufzeit seit Neustart", formatUptime(SystemClock.elapsedRealtime())});

        syncDroidifyState();
        statusViews.clear();
        wide = getResources().getConfiguration().screenWidthDp >= 700;
        zoom = wide ? Math.max(1f, Math.min(1.45f,
                getResources().getConfiguration().screenHeightDp / 640f)) : 1f;
        root.removeAllViews();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(MATCH, MATCH));

        selfBox = new LinearLayout(this);
        selfBox.setOrientation(LinearLayout.VERTICAL);
        selfBox.setVisibility(View.GONE);

        View header = makeHeader();
        View status = makeStatusCard(patchDate, patchAgeDays);
        View grid = makeTileGrid(webViewPkg);
        int gap = dp(wide ? 14 : 10);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(wide ? 24 : 12), dp(wide ? 8 : 4), dp(wide ? 24 : 12), dp(wide ? 16 : 12));
        col.addView(header, lp(MATCH, WRAP, 0, 0));
        col.addView(selfBox, lp(MATCH, WRAP, 0, dp(6)));
        col.addView(status, lp(MATCH, WRAP, 0, dp(8)));
        LinearLayout.LayoutParams g = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        g.topMargin = gap;
        col.addView(grid, g);
        scroll.addView(col, new FrameLayout.LayoutParams(MATCH, WRAP));

        renderSelfUpdate();
        applyStoreStatus();
        startSelfCheck(false);
        startStoreCheck(false);
        maybeOfferDroidify();
    }

    /** Falls die Erfolgsmeldung von Android verloren ging: installiert ist installiert. */
    private void syncDroidifyState() {
        if (droidifyInstalling && anyFDroidClientInstalled()) {
            droidifyInstalling = false;
            lastStoreCheck = 0;
        }
    }

    // ------------------------------------------------------------------
    // Droid-ify nachinstallieren
    //   Beim Start wird geprüft, ob Droid-ify (oder ein anderer F-Droid-Client) installiert ist.
    //   Wenn nicht, bietet die App an, Droid-ify von f-droid.org herunterzuladen und zu
    //   installieren. Android fragt danach wie gewohnt nach der Genehmigung.
    // ------------------------------------------------------------------

    private static final String PREF_DROIDIFY_NEVER = "droidify_never_ask";
    /** Pro App-Start nur einmal fragen (nicht bei jeder Rückkehr in die App). */
    private static boolean droidifyAskedThisLaunch = false;
    /** Vom Tipp auf „Installieren“ bis Android die Installation fertig meldet (oder abbricht). */
    private static boolean droidifyInstalling = false;

    private boolean anyFDroidClientInstalled() {
        for (String p : FDROID_PKGS) if (isInstalled(p)) return true;
        return false;
    }

    private void maybeOfferDroidify() {
        if (droidifyAskedThisLaunch || droidifyInstalling || anyFDroidClientInstalled()) return;
        if (getPreferences(MODE_PRIVATE).getBoolean(PREF_DROIDIFY_NEVER, false)) return;
        droidifyAskedThisLaunch = true;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Droid-ify wird benötigt")
                .setMessage("Was ist Droid-ify?\n"
                        + "Droid-ify ist ein kostenloser App-Store für freie Apps, ähnlich wie der "
                        + "Google Play Store. Er holt seine Apps aus F-Droid und anderen "
                        + "Open-Source-Quellen.\n\n"
                        + "Was du davon hast:\n"
                        + "• Quelloffene Apps, deren Programmcode jeder prüfen kann\n"
                        + "• Keine Werbung und meist keine Datensammelei (Tracking)\n"
                        + "• Kein Google-Konto nötig\n"
                        + "• Apps, die es im Play Store gar nicht gibt\n"
                        + "• Updates für all diese Apps an einer Stelle\n\n"
                        + "Warum System Update es braucht:\n"
                        + "Die Ampel auf der Kachel Droid-ify zeigt dir, wenn es für deine freien "
                        + "Apps Updates gibt, und ein Tipp bringt dich direkt dorthin.\n\n"
                        + "Droid-ify ist auf diesem Gerät noch nicht installiert. Soll ich es jetzt "
                        + "von f-droid.org herunterladen und installieren? Android fragt dich danach "
                        + "noch, ob du die Installation genehmigst.")
                .setPositiveButton("Installieren", (d, w) -> installDroidify())
                .setNegativeButton("Später", null)
                .setNeutralButton("Nicht mehr fragen", (d, w) -> {
                    getPreferences(MODE_PRIVATE).edit().putBoolean(PREF_DROIDIFY_NEVER, true).apply();
                    toast("Du kannst Droid-ify jederzeit über das Menü ⋮ installieren.");
                })
                .show();
    }

    private void installDroidify() {
        if (droidifyInstalling) {
            toast("Droid-ify wird bereits installiert – bitte die Abfrage von Android bestätigen.");
            return;
        }
        droidifyInstalling = true;
        render();   // Kachel zeigt jetzt „Wird installiert …“
        toast("Droid-ify wird heruntergeladen …");
        final Context app = getApplicationContext();
        new Thread(() -> {
            String error = null;
            try {
                String url = SelfUpdater.findDroidifyApk();
                SelfUpdater.downloadAndInstallApk(app, url, DROIDIFY_PKG, null);
            } catch (Exception e) {
                error = "Droid-ify konnte nicht heruntergeladen werden – keine Internetverbindung?";
            }
            final String err = error;
            runOnUiThread(() -> {
                if (err != null) {
                    droidifyInstalling = false;
                    toast(err);
                    render();
                }
                // Erfolg meldet Android später über den Installations-Empfänger (siehe onCreate)
            });
        }).start();
    }

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private LinearLayout.LayoutParams lp(int w, int h, int left, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.leftMargin = left;
        p.topMargin = top;
        return p;
    }

    /** Kopfzeile: Name, Programmversion und die Knöpfe „Neu prüfen“ und „Menü“. */
    private View makeHeader() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("System Update", wide ? 24 : 21, R.color.text, true);
        TextView sub = text("Version " + getAppVersion(getPackageName()) + " · Build "
                + SelfUpdater.ownBuild(this), 12, R.color.text_muted, false);
        texts.addView(title);
        texts.addView(sub);
        h.addView(texts, new LinearLayout.LayoutParams(0, WRAP, 1f));

        h.addView(iconButton("⟳", "Alle Ampeln neu prüfen", v -> {
            toast("Wird neu geprüft …");
            startStoreCheck(true);
        }));
        h.addView(iconButton("⋮", "Menü", this::showMenu));
        return h;
    }

    private TextView iconButton(String symbol, String description, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(symbol);
        b.setContentDescription(description);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, (22) * zoom);
        b.setTextColor(getColor(R.color.text));
        b.setGravity(Gravity.CENTER);
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
        b.setBackgroundResource(tv.resourceId);
        b.setOnClickListener(click);
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(46), dp(46)));
        return b;
    }

    private TextView text(String s, int sp, int colorRes, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, (sp) * zoom);
        t.setTextColor(getColor(colorRes));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** Menü oben rechts mit allem, was nicht ständig gebraucht wird. */
    private void showMenu(View anchor) {
        android.widget.PopupMenu m = new android.widget.PopupMenu(this, anchor);
        m.getMenu().add(0, 1, 0, "Geräteinformationen");
        m.getMenu().add(0, 2, 0, "Geräteinfos teilen");
        m.getMenu().add(0, 3, 0, "Alle Ampeln neu prüfen");
        m.getMenu().add(0, 4, 0, "System Update: nach neuer Version suchen");
        if (isInstalled(GALAXY_STORE_PKG)) {
            m.getMenu().add(0, 5, 0, "Galaxy Store: Sprung zu den Updates einstellen");
        }
        if (!isInstalled(DROIDIFY_PKG)) m.getMenu().add(0, 7, 0, "Droid-ify installieren");
        m.getMenu().add(0, 6, 0, "Hinweis");
        m.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: showDeviceInfo(); break;
                case 2: shareInfo(); break;
                case 3: toast("Wird neu geprüft …"); startStoreCheck(true); break;
                case 4: startSelfCheck(true); break;
                case 5: chooseGalaxyStoreMethod(); break;
                case 7: installDroidify(); break;
                case 6:
                    new android.app.AlertDialog.Builder(this).setTitle("Hinweis")
                            .setMessage(getString(R.string.note)).setPositiveButton("OK", null).show();
                    break;
            }
            return true;
        });
        m.show();
    }

    // ------------------------------------------------------------------
    // Neue Version dieser App auf GitHub
    // ------------------------------------------------------------------

    private static final String PREF_SKIPPED_BUILD = "skipped_build";
    private static SelfUpdater.Release newRelease;
    private static long lastSelfCheck = 0;
    private static boolean selfChecking = false;
    private static boolean selfDownloading = false;
    private static int selfProgress = -1;
    private android.content.BroadcastReceiver installReceiver;

    /** Fragt GitHub höchstens alle 6 Stunden (oder sofort, wenn manuell ausgelöst). */
    private void startSelfCheck(boolean manual) {
        if (selfChecking || selfDownloading) return;
        if (!manual && System.currentTimeMillis() - lastSelfCheck < 6 * 60 * 60 * 1000L) return;
        selfChecking = true;
        if (manual) getPreferences(MODE_PRIVATE).edit().remove(PREF_SKIPPED_BUILD).apply();
        final Context app = getApplicationContext();
        new Thread(() -> {
            SelfUpdater.Release rel = null;
            boolean failed = false;
            try {
                rel = SelfUpdater.findNewer(app);
            } catch (Exception e) {
                failed = true;
            }
            final SelfUpdater.Release found = rel;
            final boolean err = failed;
            runOnUiThread(() -> {
                selfChecking = false;
                if (!err) {
                    newRelease = found;
                    lastSelfCheck = System.currentTimeMillis();
                }
                if (manual) {
                    if (err) toast("GitHub nicht erreichbar – später noch einmal versuchen.");
                    else if (found == null) toast("System Update ist aktuell.");
                }
                renderSelfUpdate();
            });
        }).start();
    }

    private void renderSelfUpdate() {
        LinearLayout box = selfBox;
        if (box == null) return;
        box.removeAllViews();
        long skipped = getPreferences(MODE_PRIVATE).getLong(PREF_SKIPPED_BUILD, -1);
        if (newRelease == null || (newRelease.build == skipped && !selfDownloading)) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        box.setBackgroundResource(R.drawable.card_bg);
        box.setPadding(dp(14), dp(10), dp(10), dp(10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        String t = "Neue Version: " + newRelease.title + (newRelease.prerelease ? " (Test)" : "");
        if (selfDownloading) {
            t += "\n" + (selfProgress >= 0 ? "Wird heruntergeladen … " + selfProgress + " %"
                    : "Wird heruntergeladen …");
        }
        TextView info = text(t, 13, R.color.text, true);
        row.addView(info, new LinearLayout.LayoutParams(0, WRAP, 1f));

        if (!selfDownloading) {
            TextView later = pillButton("Später", getColor(R.color.divider), getColor(R.color.text));
            later.setOnClickListener(v -> {
                getPreferences(MODE_PRIVATE).edit()
                        .putLong(PREF_SKIPPED_BUILD, newRelease.build).apply();
                toast("Übersprungen. Erst die nächste Version wird wieder angezeigt.");
                renderSelfUpdate();
            });
            TextView go = pillButton("Aktualisieren", getColor(R.color.ok), 0xFFFFFFFF);
            go.setOnClickListener(v -> installNewRelease());
            row.addView(later, lp(WRAP, WRAP, dp(6), 0));
            row.addView(go, lp(WRAP, WRAP, dp(6), 0));
        }
        box.addView(row);
    }

    private TextView pillButton(String label, int bg, int fg) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, (13) * zoom);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(fg);
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(18));
        b.setBackground(d);
        return b;
    }

    private void installNewRelease() {
        if (newRelease == null || selfDownloading) return;
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            toast("Bitte „Apps installieren“ erlauben und dann erneut auf Aktualisieren tippen.");
            tryStart(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        selfDownloading = true;
        selfProgress = -1;
        renderSelfUpdate();
        final SelfUpdater.Release rel = newRelease;
        final Context app = getApplicationContext();
        new Thread(() -> {
            try {
                SelfUpdater.downloadAndInstall(app, rel, p -> runOnUiThread(() -> {
                    selfProgress = p;
                    renderSelfUpdate();
                }));
                runOnUiThread(() -> {
                    selfDownloading = false;
                    selfProgress = -1;
                    renderSelfUpdate();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    selfDownloading = false;
                    selfProgress = -1;
                    toast("Download fehlgeschlagen – bitte später erneut versuchen.");
                    renderSelfUpdate();
                });
            }
        }).start();
    }

    // ------------------------------------------------------------------
    // Ampel für App-Updates in Galaxy Store und Droid-ify / F-Droid
    // ------------------------------------------------------------------

    private static final Map<String, UpdateChecker.Result> storeResults = new HashMap<>();
    private static long lastStoreCheck = 0;
    private static boolean storeChecking = false;
    private String currentWebViewPkg;
    private final Map<String, TextView> statusViews = new HashMap<>();

    /** Startet die Abfrage im Hintergrund (höchstens alle 15 Minuten, außer erzwungen). */
    private static boolean storeRecheckPending = false;
    private static final java.util.Set<String> lastCheckedKeys = new java.util.HashSet<>();

    private void startStoreCheck(boolean force) {
        if (statusViews.isEmpty()) return;
        if (storeChecking) {
            // Läuft gerade – danach noch einmal prüfen, damit z. B. eine frisch installierte App dabei ist
            if (force) storeRecheckPending = true;
            return;
        }
        // Neue Kachel mit Ampel, die bei der letzten Prüfung noch nicht da war (z. B. frisch installiert)?
        boolean missing = !lastCheckedKeys.containsAll(statusViews.keySet());
        if (!force && !missing && System.currentTimeMillis() - lastStoreCheck < 15 * 60 * 1000L
                && !storeResults.isEmpty()) return;
        storeChecking = true;
        lastCheckedKeys.clear();
        lastCheckedKeys.addAll(statusViews.keySet());
        applyStoreStatus();
        final Context app = getApplicationContext();
        new Thread(() -> {
            Map<String, UpdateChecker.Result> r;
            try {
                r = UpdateChecker.check(app, FDROID_PKGS, currentWebViewPkg);
            } catch (Exception e) {
                r = new HashMap<>();
            }
            final Map<String, UpdateChecker.Result> res = r;
            runOnUiThread(() -> {
                storeResults.clear();
                storeResults.putAll(res);
                lastStoreCheck = System.currentTimeMillis();
                storeChecking = false;
                applyStoreStatus();
                if (storeRecheckPending) {
                    storeRecheckPending = false;
                    startStoreCheck(true);
                }
            });
        }).start();
    }

    /** Kurztext für die Ampel auf der Kachel und ausführlicher Text für das Antippen. */
    private final Map<String, String> statusLong = new HashMap<>();

    private void applyStoreStatus() {
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int fg = night ? 0xFF111315 : 0xFFFFFFFF;

        for (Map.Entry<String, TextView> e : statusViews.entrySet()) {
            TextView tv = e.getValue();
            UpdateChecker.Result r = storeResults.get(e.getKey());
            int color;
            String shortText;
            String longText;
            if (storeChecking && r == null) {
                color = getColor(R.color.text_muted);
                shortText = "Prüfe …";
                longText = "Suche nach Updates …";
            } else if (r == null) {
                color = getColor(R.color.text_muted);
                shortText = "Nicht geprüft";
                longText = "Noch nicht geprüft.";
            } else if (r.ok && r.level != null) {
                color = getColor("ok".equals(r.level) ? R.color.ok
                        : "warn".equals(r.level) ? R.color.warn : R.color.bad);
                shortText = "ok".equals(r.level) ? "Aktuell" : "Update verfügbar";
                longText = r.message;
            } else if (!r.ok) {
                color = getColor(R.color.text_muted);
                shortText = "Nicht prüfbar";
                longText = "Prüfung nicht möglich – keine Internetverbindung?";
            } else {
                // Apps auf der Ausblendliste zählen nicht mit
                java.util.Set<String> ignored = ignoredPackages();
                List<String> visible = new ArrayList<>();
                List<String> hidden = new ArrayList<>();
                synchronized (r.pkgs) {
                    for (Map.Entry<String, String> a : r.pkgs.entrySet()) {
                        (ignored.contains(a.getKey()) ? hidden : visible).add(a.getValue());
                    }
                }
                java.util.Collections.sort(visible, String.CASE_INSENSITIVE_ORDER);
                java.util.Collections.sort(hidden, String.CASE_INSENSITIVE_ORDER);
                int n = visible.size();
                if (n == 0) {
                    color = getColor(R.color.ok);
                    shortText = "Alle aktuell";
                    longText = "Alle Apps sind aktuell.";
                } else {
                    color = getColor(n <= 2 ? R.color.warn : R.color.bad);
                    shortText = n == 1 ? "1 Update" : n + " Updates";
                    longText = (n == 1 ? "1 Update verfügbar:" : n + " Updates verfügbar:")
                            + "\n\n• " + String.join("\n• ", visible);
                }
                if (!hidden.isEmpty()) {
                    longText += "\n\nAusgeblendet (" + hidden.size() + "): " + String.join(", ", hidden);
                }
            }
            if (r != null && r.checked > 0) {
                longText += "\n\nGeprüft: " + r.checked + " Apps, Antworten vom Server: " + r.answered
                        + (GALAXY_STORE_PKG.equals(e.getKey()) ? "\nLändercode (CSC): "
                        + (UpdateChecker.salesCode().isEmpty() ? "nicht lesbar" : UpdateChecker.salesCode()) : "");
            }
            if (storeChecking && r != null) {
                shortText += " · prüfe …";
                longText += "\n\n(wird gerade neu geprüft …)";
            }
            statusLong.put(e.getKey(), longText);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(color);
            bg.setCornerRadius(dp(10));
            tv.setBackground(bg);
            tv.setTextColor(fg);
            tv.setText("● " + shortText);
        }
    }

    /** Antippen der Ampel: ausführlicher Stand mit Liste der Apps. */
    private void showStatusDetails(String key, String title) {
        String msg = statusLong.get(key);
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg != null ? msg : "Noch nicht geprüft.")
                .setPositiveButton("OK", null)
                .setNeutralButton("Neu prüfen", (d, w) -> startStoreCheck(true));
        UpdateChecker.Result r = storeResults.get(key);
        boolean hasUpdates = r != null && !r.pkgs.isEmpty();
        if (hasUpdates || !ignoredPackages().isEmpty()) {
            b.setNegativeButton("Ausblenden …", (d, w) -> chooseIgnored(key, title));
        }
        b.show();
    }

    // ------------------------------------------------------------------
    // Ausblendliste: Apps, deren Updates nicht gemeldet werden sollen
    // (z. B. Reste von Apps, die mit Canta entfernt wurden)
    // ------------------------------------------------------------------

    private static final String PREF_IGNORED = "ignored_packages";

    private java.util.Set<String> ignoredPackages() {
        return new java.util.HashSet<>(getPreferences(MODE_PRIVATE)
                .getStringSet(PREF_IGNORED, new java.util.HashSet<>()));
    }

    /** Auswahl: Haken = Updates dieser App nicht mehr melden. Haken entfernen = wieder melden. */
    private void chooseIgnored(String key, String title) {
        java.util.Set<String> ignored = ignoredPackages();
        java.util.TreeMap<String, String> byLabel = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        UpdateChecker.Result r = storeResults.get(key);
        if (r != null) {
            synchronized (r.pkgs) {
                for (Map.Entry<String, String> a : r.pkgs.entrySet()) byLabel.put(a.getValue(), a.getKey());
            }
        }
        for (String pkg : ignored) {
            if (!byLabel.containsValue(pkg)) byLabel.put(isInstalled(pkg) ? getAppLabel(pkg) : pkg, pkg);
        }
        if (byLabel.isEmpty()) {
            toast("Keine Apps zum Ausblenden.");
            return;
        }
        final String[] labels = byLabel.keySet().toArray(new String[0]);
        final String[] pkgs = byLabel.values().toArray(new String[0]);
        final boolean[] checked = new boolean[labels.length];
        for (int i = 0; i < pkgs.length; i++) checked[i] = ignored.contains(pkgs[i]);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Updates nicht melden für …")
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Speichern", (d, w) -> {
                    java.util.Set<String> now = ignoredPackages();
                    for (int i = 0; i < pkgs.length; i++) {
                        if (checked[i]) now.add(pkgs[i]); else now.remove(pkgs[i]);
                    }
                    getPreferences(MODE_PRIVATE).edit().putStringSet(PREF_IGNORED, now).apply();
                    applyStoreStatus();
                    toast(now.isEmpty() ? "Keine App ausgeblendet." : now.size() + " App(s) ausgeblendet.");
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    /** Große Ampel für das Android-Sicherheitsupdate. Antippen öffnet die System-Update-Seite. */
    private View makeStatusCard(Date patchDate, long ageDays) {
        int color;
        String title;
        String text;

        if (patchDate == null) {
            color = getColor(R.color.text_muted);
            title = "Status unbekannt";
            text = "Datum des Sicherheitsupdates nicht lesbar.";
        } else if (ageDays <= 60) {
            color = getColor(R.color.ok);
            title = "Dein Gerät ist aktuell";
            text = "Sicherheitsupdate vom " + formatDate(patchDate);
        } else if (ageDays <= 120) {
            color = getColor(R.color.warn);
            title = "Update bald fällig";
            text = "Sicherheitsupdate ist " + ageDays + " Tage alt";
        } else {
            color = getColor(R.color.bad);
            title = "Sicherheitsupdate veraltet";
            text = "Sicherheitsupdate ist " + ageDays + " Tage alt – bitte nach Updates suchen";
        }

        // Im Dunkelmodus sind die Statusfarben hell – dann dunkle Schrift verwenden
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int fg = night ? 0xFF111315 : 0xFFFFFFFF;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(wide ? 16 : 12), dp(16), dp(wide ? 16 : 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        card.setOnClickListener(v -> openSystemUpdate());

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, (wide ? 20 : 18) * zoom);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        TextView s = new TextView(this);
        s.setText(text);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, (13) * zoom);
        TextView v = new TextView(this);
        v.setText(capitalize(Build.MANUFACTURER) + " " + Build.MODEL
                + "  ·  Android " + Build.VERSION.RELEASE);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, (12) * zoom);
        v.setAlpha(0.9f);
        v.setPadding(0, dp(4), 0, 0);
        for (TextView x : new TextView[]{t, s, v}) {
            x.setTextColor(fg);
            card.addView(x);
        }
        return card;
    }

    // ------------------------------------------------------------------
    // Kacheln
    // ------------------------------------------------------------------

    private static final String GMS_PKG = "com.google.android.gms";
    private static final String PLAY_STORE_PKG = "com.android.vending";

    /**
     * Eine Kachel: Symbol, Name, Version, kurze Beschreibung, unten eine Leiste und optional
     * „App Info“. Die Leiste ist entweder eine Online-Ampel (statusKey), eine feste Ampel
     * (fixedLevel, z. B. Alter des Sicherheitspatches) oder ein neutraler Hinweis „Öffnen“.
     */
    private static final class Tile {
        final int icon, color;
        final String title, subtitle, desc, statusKey, infoPkg;
        final View.OnClickListener click;
        String fixedLevel;   // "ok" / "warn" / "bad" / null
        String fixedText;    // Text der festen Leiste

        Tile(int icon, int color, String title, String subtitle, String desc, String statusKey,
             String infoPkg, View.OnClickListener click) {
            this.icon = icon;
            this.color = color;
            this.title = title;
            this.subtitle = subtitle;
            this.desc = desc;
            this.statusKey = statusKey;
            this.infoPkg = infoPkg;
            this.click = click;
        }

        Tile fixed(String level, String text) {
            fixedLevel = level;
            fixedText = text;
            return this;
        }
    }

    /** Ampel nach Alter in Tagen: bis 60 grün, bis 120 gelb, älter rot. */
    private static String levelForAge(long days) {
        return days < 0 ? null : days <= 60 ? "ok" : days <= 120 ? "warn" : "bad";
    }

    private static String textForAge(long days) {
        if (days < 0) return "Stand unbekannt";
        String age = days == 0 ? "heute" : days == 1 ? "vor 1 Tag" : "vor " + days + " Tagen";
        return (days <= 60 ? "Aktuell" : days <= 120 ? "Bald fällig" : "Veraltet") + " · " + age;
    }

    private static long ageDays(Date d) {
        return d == null ? -1
                : TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - d.getTime());
    }

    private View makeTileGrid(String webViewPkg) {
        List<Tile> tiles = new ArrayList<>();
        Date patch = parseDate(Build.VERSION.SECURITY_PATCH);
        Date module = getPlaySystemUpdateDate();

        tiles.add(new Tile(R.drawable.ic_t_system, 0xFF1E8E3E, "System-Update",
                patch != null ? "Patch " + shortDate(patch) : "Software-Update",
                "Android-Update des Herstellers", null, null, v -> openSystemUpdate())
                .fixed(levelForAge(ageDays(patch)), textForAge(ageDays(patch))));
        tiles.add(new Tile(R.drawable.ic_t_shield, 0xFF00897B, "Play-Systemupdate",
                getPlaySystemUpdateVersion(), "Systemkomponenten von Google",
                null, null, v -> openPlaySystemUpdate())
                .fixed(levelForAge(ageDays(module)), textForAge(ageDays(module))));
        tiles.add(new Tile(R.drawable.ic_t_play, 0xFF01875F, "Play Store", "App-Updates",
                "Apps aus dem Google Play Store", null, PLAY_STORE_PKG,
                v -> openPlayStoreUpdates())
                .fixed(null, "Updates öffnen ›"));
        tiles.add(new Tile(R.drawable.ic_t_puzzle, 0xFF00ACC1, "Play-Dienste",
                shortVersion(getAppVersion(GMS_PKG)), "Google-Dienste für alle Apps",
                GMS_PKG, GMS_PKG, v -> openStorePage(GMS_PKG)));
        tiles.add(new Tile(R.drawable.ic_t_globe, 0xFF5C6BC0, "WebView",
                shortVersion(getAppVersion(webViewPkg)), "Zeigt Webseiten in Apps an",
                webViewPkg, webViewPkg, v -> openStorePage(webViewPkg)));
        // Feste Plätze: Platz 6 = Galaxy Store, Platz 7 = F-Droid-Client, Platz 8 = Geräteinfos.
        // Fehlt eine App, bleibt ihr Platz trotzdem erhalten – die anderen Kacheln rücken nicht nach.
        if (isInstalled(GALAXY_STORE_PKG)) {
            tiles.add(new Tile(R.drawable.ic_t_bag, 0xFFE8407A, "Galaxy Store",
                    shortVersion(getAppVersion(GALAXY_STORE_PKG)), "Samsung-Apps und -Dienste",
                    GALAXY_STORE_PKG, GALAXY_STORE_PKG, v -> openGalaxyStoreUpdates()));
        } else {
            tiles.add(null);   // leerer Platz (Gerät ohne Galaxy Store)
        }
        String fdroid = null;   // Droid-ify bevorzugt, sonst F-Droid / F-Droid Basic
        for (String f : FDROID_PKGS) {
            if (isInstalled(f)) {
                fdroid = f;
                break;
            }
        }
        if (fdroid != null) {
            final String fd = fdroid;
            tiles.add(new Tile(R.drawable.ic_t_android, 0xFF1976D2, getAppLabel(fd),
                    shortVersion(getAppVersion(fd)), "Freie Apps aus F-Droid-Quellen",
                    fd, fd, v -> openFDroidUpdates(fd)));
        } else {
            tiles.add(new Tile(R.drawable.ic_t_android, 0xFF1976D2, "Droid-ify",
                    droidifyInstalling ? "Wird installiert …" : "Nicht installiert",
                    "Freie Apps aus F-Droid-Quellen",
                    null, null, v -> installDroidify())
                    .fixed(null, droidifyInstalling ? "Bitte Installation bestätigen …" : "Installieren ›"));
        }
        tiles.add(new Tile(R.drawable.ic_t_info, 0xFF757575, "Geräteinfos",
                capitalize(Build.MANUFACTURER) + " " + Build.MODEL, "Hardware, Software, Versionen",
                null, null, v -> showDeviceInfo())
                .fixed(null, "Anzeigen ›"));

        int cols = wide ? 4 : 2;
        int gap = dp(wide ? 12 : 8);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < tiles.size(); i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(MATCH, 0, 1f);
            if (i > 0) rp.topMargin = gap;
            grid.addView(row, rp);
            for (int c = 0; c < cols; c++) {
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, MATCH, 1f);
                if (c > 0) cp.leftMargin = gap;
                Tile tile = i + c < tiles.size() ? tiles.get(i + c) : null;
                View cell = tile != null ? makeTile(tile) : new Space(this);
                row.addView(cell, cp);
            }
        }
        return grid;
    }

    private View makeTile(Tile t) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card_bg);
        // Handy: jede Kachel hat nur ca. 157 dp Höhe – deshalb knapp bemessen
        card.setPadding(dp(14), dp(12), dp(14), dp(10));
        card.setClickable(true);
        card.setFocusable(true);
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        card.setForeground(getDrawable(ripple.resourceId));
        card.setOnClickListener(t.click);
        card.setContentDescription(t.title + ", nach Updates suchen");

        // Kopf: Symbol links, „App Info“ rechts
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.ImageView icon = new android.widget.ImageView(this);
        icon.setImageResource(t.icon);
        icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        int ip = dp(wide ? 9 : 8);
        icon.setPadding(ip, ip, ip, ip);
        GradientDrawable ib = new GradientDrawable();
        ib.setColor(t.color);
        ib.setCornerRadius(dp(12));
        icon.setBackground(ib);
        top.addView(icon, new LinearLayout.LayoutParams(dp(wide ? 44 : 36), dp(wide ? 44 : 36)));
        top.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1f));
        if (t.infoPkg != null) {
            TextView info = new TextView(this);
            info.setText("App Info");
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, (12) * zoom);
            info.setTextColor(getColor(R.color.accent));
            info.setPadding(dp(10), dp(6), dp(10), dp(6));
            GradientDrawable chip = new GradientDrawable();
            chip.setStroke(Math.max(1, dp(1)), getColor(R.color.divider));
            chip.setCornerRadius(dp(14));
            info.setBackground(chip);
            final String pkg = t.infoPkg;
            info.setOnClickListener(v -> openAppDetails(pkg));
            top.addView(info);
        }
        card.addView(top);

        TextView title = text(t.title, wide ? 18 : 16, R.color.text, true);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setPadding(0, dp(8), 0, 0);
        card.addView(title);

        TextView sub = text(t.subtitle, wide ? 14 : 13, R.color.text, false);
        sub.setIncludeFontPadding(false);
        sub.setAlpha(0.85f);
        sub.setMaxLines(1);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(sub);

        TextView desc = text(t.desc, wide ? 13 : 12, R.color.text_muted, false);
        desc.setIncludeFontPadding(false);
        desc.setMaxLines(wide ? 2 : 1);
        desc.setEllipsize(android.text.TextUtils.TruncateAt.END);
        desc.setPadding(0, dp(4), 0, 0);
        card.addView(desc);

        card.addView(new Space(this), new LinearLayout.LayoutParams(MATCH, 0, 1f));

        // Leiste unten
        TextView pill = new TextView(this);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, (12) * zoom);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setMaxLines(1);
        pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pill.setPadding(dp(10), dp(5), dp(10), dp(5));
        card.addView(pill, lp(MATCH, WRAP, 0, dp(6)));
        if (t.statusKey != null) {
            final String key = t.statusKey;
            final String name = t.title;
            pill.setOnClickListener(v -> showStatusDetails(key, name));
            statusViews.put(key, pill);
        } else {
            styleFixedPill(pill, t.fixedLevel, t.fixedText);
        }
        return card;
    }

    /** Feste Leiste: farbig wie eine Ampel oder neutral (Hinweis zum Antippen). */
    private void styleFixedPill(TextView pill, String level, String label) {
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (level == null) {
            bg.setColor(getColor(R.color.divider));
            pill.setTextColor(getColor(R.color.text));
            pill.setText(label);
        } else {
            bg.setColor(getColor("ok".equals(level) ? R.color.ok
                    : "warn".equals(level) ? R.color.warn : R.color.bad));
            pill.setTextColor(night ? 0xFF111315 : 0xFFFFFFFF);
            pill.setText("● " + label);
        }
        pill.setBackground(bg);
    }

    private static String shortVersion(String v) {
        if (v == null) return "";
        int sp = v.indexOf(' ');
        return sp > 0 ? v.substring(0, sp) : v;
    }

    private static String shortDate(Date d) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.GERMANY).format(d);
    }

    // ------------------------------------------------------------------
    // Geräteinformationen (Fenster über die Kachel „Geräteinfos“ oder das Menü)
    // ------------------------------------------------------------------

    private View makeInfoList() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < rows.size(); i++) {
            list.addView(makeRow(rows.get(i)[0], rows.get(i)[1], i < rows.size() - 1));
        }
        return list;
    }

    private void showDeviceInfo() {
        ScrollView sv = new ScrollView(this);
        View list = makeInfoList();
        list.setPadding(dp(22), dp(8), dp(22), dp(8));
        sv.addView(list);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Geräteinformationen")
                .setView(sv)
                .setPositiveButton("Schließen", null)
                .setNeutralButton("Teilen", (d, w) -> shareInfo())
                .show();
    }

    // ------------------------------------------------------------------
    // F-Droid
    // ------------------------------------------------------------------

    private static final String DROIDIFY_PKG = "com.looker.droidify";
    private static final String[] FDROID_PKGS = {
            DROIDIFY_PKG, "org.fdroid.fdroid", "org.fdroid.basic"};

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    /** Öffnet in F-Droid bzw. Droid-ify direkt die Update-Ansicht. */
    private void openFDroidUpdates(String pkg) {
        lastStoreCheck = 0; // nach der Rückkehr neu prüfen
        int flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK;

        if (DROIDIFY_PKG.equals(pkg)) {
            // Droid-ify: dieselbe Aktion, die seine Update-Benachrichtigung benutzt
            String action = DROIDIFY_PKG + ".intent.action.UPDATES";
            Intent direct = new Intent(action)
                    .setClassName(pkg, DROIDIFY_PKG + ".MainActivity").addFlags(flags);
            if (tryStart(direct)) return;
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.setAction(action);
                launch.addFlags(flags);
                if (tryStart(launch)) return;
            }
        } else {
            Intent updates = new Intent(Intent.ACTION_MAIN)
                    .setComponent(new ComponentName(pkg, "org.fdroid.fdroid.views.main.MainActivity"))
                    .putExtra("org.fdroid.fdroid.views.main.MainActivity.VIEW_UPDATES", true)
                    .addFlags(flags);
            if (tryStart(updates)) return;
        }

        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null && tryStart(launch)) {
            toast("Tippe unten auf „Updates“.");
            return;
        }
        toast("F-Droid konnte nicht geöffnet werden.");
    }

    private static final String GALAXY_STORE_PKG = "com.sec.android.app.samsungapps";
    private static final String PREF_GS_METHOD = "galaxy_store_method";

    /** Die verschiedenen Wege, im Galaxy Store die Update-Liste zu öffnen. */
    private List<Intent> galaxyStoreMethods() {
        List<Intent> list = new ArrayList<>();

        // A: Genau der Sprung, den der Galaxy Store selbst beim langen Drücken auf sein
        //    Symbol anbietet („Updates“) – direkt aus der App ausgelesen
        Intent fromShortcut = readGalaxyStoreUpdateShortcut();
        list.add(fromShortcut);

        // B: Hauptseite mit Shortcut-Kennung „updates“
        list.add(new Intent(Intent.ACTION_MAIN)
                .setComponent(new ComponentName(GALAXY_STORE_PKG,
                        GALAXY_STORE_PKG + ".SamsungAppsMainActivity"))
                .putExtra("shortcut_id", "updates"));

        // C: Deep-Link Update-Liste
        list.add(new Intent(Intent.ACTION_VIEW, Uri.parse("samsungapps://UpdateList/"))
                .setPackage(GALAXY_STORE_PKG));

        // D: Deep-Link „Meine Apps“
        list.add(new Intent(Intent.ACTION_VIEW, Uri.parse("samsungapps://MyApps/"))
                .setPackage(GALAXY_STORE_PKG));

        for (Intent i : list) {
            if (i != null) {
                // Neu starten statt eine offene Startseite nach vorn zu holen
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            }
        }
        return list;
    }

    /** Öffnet im Galaxy Store die Liste der verfügbaren App-Updates. */
    private void openGalaxyStoreUpdates() {
        lastStoreCheck = 0; // nach der Rückkehr neu prüfen
        List<Intent> methods = galaxyStoreMethods();
        int chosen = getPreferences(MODE_PRIVATE).getInt(PREF_GS_METHOD, -1);

        if (chosen >= 0 && chosen < methods.size() && methods.get(chosen) != null
                && tryStart(methods.get(chosen))) return;

        for (Intent i : methods) {
            if (i != null && tryStart(i)) return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(GALAXY_STORE_PKG);
        if (launch != null && tryStart(launch)) {
            toast("Tippe auf „Menü“ → „Updates“.");
            return;
        }
        toast("Galaxy Store konnte nicht geöffnet werden.");
    }

    /** Lässt den Weg auswählen, der auf diesem Gerät wirklich bei den Updates landet. */
    private void chooseGalaxyStoreMethod() {
        List<Intent> methods = galaxyStoreMethods();
        String[] names = {
                "Methode A – wie Symbol lange drücken" + (methods.get(0) == null ? " (nicht verfügbar)" : ""),
                "Methode B – Shortcut „updates“",
                "Methode C – Link Update-Liste",
                "Methode D – Link Meine Apps"
        };
        int current = getPreferences(MODE_PRIVATE).getInt(PREF_GS_METHOD, -1);
        new android.app.AlertDialog.Builder(this)
                .setTitle("Welche Methode öffnet die Updates?")
                .setSingleChoiceItems(names, current, (d, which) -> {
                    getPreferences(MODE_PRIVATE).edit().putInt(PREF_GS_METHOD, which).apply();
                    d.dismiss();
                    Intent i = methods.get(which);
                    if (i == null || !tryStart(i)) {
                        toast("Diese Methode funktioniert auf deinem Gerät nicht.");
                    } else {
                        toast("Gespeichert. Landest du nicht bei den Updates, probiere die nächste Methode.");
                    }
                })
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    /**
     * Liest aus dem Galaxy Store den Shortcut „Updates“, den er beim langen Drücken auf sein
     * Symbol anbietet (Datei shortcuts.xml), und baut daraus den passenden Intent.
     */
    private Intent readGalaxyStoreUpdateShortcut() {
        final String ns = "http://schemas.android.com/apk/res/android";
        try {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(GALAXY_STORE_PKG);
            List<android.content.pm.ResolveInfo> ris =
                    pm.queryIntentActivities(main, PackageManager.GET_META_DATA);
            android.content.res.Resources res = pm.getResourcesForApplication(GALAXY_STORE_PKG);

            for (android.content.pm.ResolveInfo ri : ris) {
                Bundle meta = ri.activityInfo.metaData;
                if (meta == null) continue;
                int xmlId = meta.getInt("android.app.shortcuts", 0);
                if (xmlId == 0) continue;

                android.content.res.XmlResourceParser p = res.getXml(xmlId);
                boolean inUpdateShortcut = false;
                Intent found = null;
                int ev;
                while ((ev = p.next()) != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (ev == org.xmlpull.v1.XmlPullParser.START_TAG) {
                        String tag = p.getName();
                        if ("shortcut".equals(tag)) {
                            String id = p.getAttributeValue(ns, "shortcutId");
                            inUpdateShortcut = id != null
                                    && id.toLowerCase(Locale.ROOT).contains("update");
                            found = null;
                        } else if (inUpdateShortcut && "intent".equals(tag)) {
                            Intent i = new Intent();
                            String action = p.getAttributeValue(ns, "action");
                            String pkg = p.getAttributeValue(ns, "targetPackage");
                            String cls = p.getAttributeValue(ns, "targetClass");
                            String data = p.getAttributeValue(ns, "data");
                            i.setAction(action != null ? action : Intent.ACTION_VIEW);
                            if (pkg != null && cls != null) i.setClassName(pkg, cls);
                            else i.setPackage(GALAXY_STORE_PKG);
                            if (data != null) i.setData(Uri.parse(data));
                            found = i;
                        } else if (inUpdateShortcut && "extra".equals(tag) && found != null) {
                            String name = p.getAttributeValue(ns, "name");
                            String value = p.getAttributeValue(ns, "value");
                            if (name != null) found.putExtra(name, value);
                        }
                    } else if (ev == org.xmlpull.v1.XmlPullParser.END_TAG
                            && "shortcut".equals(p.getName()) && inUpdateShortcut) {
                        p.close();
                        return found;
                    }
                }
                p.close();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private boolean isInstalled(String pkg) {
        try {
            getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }


    /** Paketname der WebView, die das System gerade benutzt (meist com.google.android.webview). */
    private String getWebViewPackage() {
        try {
            PackageInfo p = android.webkit.WebView.getCurrentWebViewPackage();
            if (p != null && p.packageName != null) return p.packageName;
        } catch (Throwable ignored) {
        }
        return "com.google.android.webview";
    }

    private String getAppVersion(String pkg) {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(pkg, 0);
            String vn = info.versionName;
            return (vn == null || vn.isEmpty()) ? "Unbekannt" : vn;
        } catch (PackageManager.NameNotFoundException e) {
            return "Nicht installiert";
        }
    }

    /** Öffnet die Seite der App im Play Store. Gibt es ein Update, steht dort „Aktualisieren“. */
    private void openStorePage(String pkg) {
        Intent market = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg))
                .setPackage("com.android.vending");
        if (tryStart(market)) return;
        if (tryStart(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=" + pkg)))) return;
        toast("Google Play Store konnte nicht geöffnet werden.");
    }

    /** Öffnet die App-Infos in den Einstellungen (Version, Speicher, Deinstallieren von Updates …). */
    private void openAppDetails(String pkg) {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + pkg));
        if (!tryStart(i)) toast("App-Infos konnten nicht geöffnet werden.");
    }

    /** Eine Zeile der Geräteinfos: Bezeichnung links, Wert rechts. */
    private View makeRow(String label, String value, boolean withDivider) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));
        TextView l = text(label, 13, R.color.text_muted, false);
        TextView v = text(value, 13, R.color.text, false);
        v.setTextIsSelectable(true);
        v.setGravity(Gravity.END);
        v.setPadding(dp(8), 0, 0, 0);
        row.addView(l, new LinearLayout.LayoutParams(0, WRAP, 1f));
        row.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1.2f));
        wrap.addView(row);

        if (withDivider) {
            View div = new View(this);
            div.setBackgroundColor(getColor(R.color.divider));
            wrap.addView(div, new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(1) / 2)));
        }
        return wrap;
    }

    // ------------------------------------------------------------------
    // Aktionen
    // ------------------------------------------------------------------

    /** Öffnet die System-Update-Seite. Probiert mehrere Wege, weil jeder Hersteller sie anders nennt. */
    private void openSystemUpdate() {
        List<Intent> candidates = new ArrayList<>();
        // 1. Offizieller (versteckter) Einstellungs-Eintrag, funktioniert auf vielen Geräten (Pixel, Samsung, Motorola …)
        candidates.add(new Intent("android.settings.SYSTEM_UPDATE_SETTINGS"));
        // 2. Google-Updater (ältere Pixel/Android One)
        candidates.add(new Intent().setComponent(new ComponentName(
                "com.google.android.gms", "com.google.android.gms.update.SystemUpdateActivity")));
        // 3. Xiaomi / Redmi / POCO
        candidates.add(new Intent().setComponent(new ComponentName(
                "com.android.updater", "com.android.updater.MainActivity")));

        for (Intent i : candidates) {
            if (tryStart(i)) return;
        }

        // Rückfall: "Über das Telefon" bzw. die Einstellungen
        if (tryStart(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))) {
            toast("Tippe dort auf „Softwareinformationen“ bzw. „Software-Update“.");
            return;
        }
        if (tryStart(new Intent(Settings.ACTION_SETTINGS))) {
            toast("Suche in den Einstellungen nach „Software-Update“.");
            return;
        }
        toast("Die Update-Seite konnte nicht geöffnet werden.");
    }

    /** Google Play-Systemupdate (Mainline-Module). Hat keinen offiziellen Direkteinstieg. */
    private void openPlaySystemUpdate() {
        // Auf Pixel-Geräten öffnet dieser Eintrag die Seite direkt
        Intent module = new Intent("android.settings.MODULE_UPDATE_SETTINGS");
        if (tryStart(module)) return;

        if (tryStart(new Intent(Settings.ACTION_SECURITY_SETTINGS))) {
            toast("Unter „Updates“ bzw. „System- & Updates“ findest du das Google Play-Systemupdate.");
            return;
        }
        if (tryStart(new Intent(Settings.ACTION_SETTINGS))) {
            toast("Suche in den Einstellungen nach „Google Play-Systemupdate“.");
        }
    }

    /** Öffnet im Play Store die Seite „Apps verwalten“ mit den verfügbaren App-Updates. */
    private void openPlayStoreUpdates() {
        Intent myApps = new Intent("com.google.android.finsky.VIEW_MY_DOWNLOADS")
                .setPackage("com.android.vending");
        if (tryStart(myApps)) return;

        Intent store = getPackageManager().getLaunchIntentForPackage("com.android.vending");
        if (store != null && tryStart(store)) {
            toast("Tippe oben rechts auf dein Profilbild → „Apps und Gerät verwalten“.");
            return;
        }
        toast("Google Play Store ist auf diesem Gerät nicht verfügbar.");
    }

    private void shareInfo() {
        StringBuilder sb = new StringBuilder("Geräteinformationen\n\n");
        for (String[] r : rows) {
            sb.append(r[0]).append(": ").append(r[1]).append('\n');
        }
        String text = sb.toString().trim();

        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Geräteinformationen", text));

        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Geräteinformationen")
                .putExtra(Intent.EXTRA_TEXT, text);
        tryStart(Intent.createChooser(send, "Geräteinfos teilen"));
    }

    // ------------------------------------------------------------------
    // Hilfsfunktionen
    // ------------------------------------------------------------------

    private boolean tryStart(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    /** Version des Google Play-Systemupdates, wie in den Einstellungen angezeigt. */
    private String getPlaySystemUpdateVersion() {
        String[] pkgs = {"com.google.android.modulemetadata", "com.android.modulemetadata"};
        PackageManager pm = getPackageManager();
        for (String p : pkgs) {
            try {
                PackageInfo info = pm.getPackageInfo(p, 0);
                String vn = info.versionName;
                if (vn == null || vn.isEmpty()) continue;
                Date d = parseDate(vn);
                if (d == null) d = parseDate(vn, "yyyy-MM");
                return d != null ? formatDate(d) : vn;
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        return "Nicht verfügbar";
    }

    /** Datum des Google Play-Systemupdates (oder null, wenn nicht lesbar). */
    private Date getPlaySystemUpdateDate() {
        String[] pkgs = {"com.google.android.modulemetadata", "com.android.modulemetadata"};
        for (String p : pkgs) {
            try {
                String vn = getPackageManager().getPackageInfo(p, 0).versionName;
                Date d = parseDate(vn);
                if (d == null) d = parseDate(vn, "yyyy-MM");
                if (d != null) return d;
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        return null;
    }

    private static Date parseDate(String s) {
        return parseDate(s, "yyyy-MM-dd");
    }

    private static Date parseDate(String s, String pattern) {
        if (s == null || s.isEmpty()) return null;
        try {
            SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
            f.setLenient(false);
            return f.parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static String formatDate(Date d) {
        return DateFormat.getDateInstance(DateFormat.LONG, Locale.GERMANY).format(d);
    }

    private static String formatUptime(long ms) {
        long days = TimeUnit.MILLISECONDS.toDays(ms);
        long hours = TimeUnit.MILLISECONDS.toHours(ms) % 24;
        long mins = TimeUnit.MILLISECONDS.toMinutes(ms) % 60;
        if (days > 0) return days + " T. " + hours + " Std. " + mins + " Min.";
        return hours + " Std. " + mins + " Min.";
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty() || "unknown".equalsIgnoreCase(s)) ? "Unbekannt" : s;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }

    /**
     * Vergrößerung für große Bildschirme: Auf dem Tablet werden Schrift, Symbole und Abstände
     * passend zur Bildschirmhöhe hochskaliert (Handy: 1, Tab S10 FE quer: ca. 1,4).
     */
    private float zoom = 1f;

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density * zoom);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    /** Ab Android 15 zeichnen Apps bis unter die Statusleiste – hier wird Abstand hinzugefügt. */
    private void applySystemBarInsets(View root) {
        final int l = root.getPaddingLeft(), t = root.getPaddingTop(),
                r = root.getPaddingRight(), b = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout());
                top = i.top; bottom = i.bottom; left = i.left; right = i.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            v.setPadding(l + left, t + top, r + right, b + bottom);
            return insets;
        });
    }
}
