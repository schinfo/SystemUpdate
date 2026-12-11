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
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        applySystemBarInsets(findViewById(R.id.scroll));
        ((TextView) findViewById(R.id.app_version)).setText("System Update "
                + getAppVersion(getPackageName()) + "  ·  Build " + SelfUpdater.ownBuild(this));

        findViewById(R.id.btn_check).setOnClickListener(v -> openSystemUpdate());
        findViewById(R.id.btn_play_system).setOnClickListener(v -> openPlaySystemUpdate());
        findViewById(R.id.btn_apps).setOnClickListener(v -> openPlayStoreUpdates());
        findViewById(R.id.btn_share).setOnClickListener(v -> shareInfo());
        installReceiver = SelfUpdater.registerStatusReceiver(this, msg -> {
            selfDownloading = false;
            selfProgress = -1;
            toast(msg);
            renderSelfUpdate();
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
    // Anzeige
    // ------------------------------------------------------------------

    private void render() {
        rows.clear();

        Date patchDate = parseDate(Build.VERSION.SECURITY_PATCH);
        long patchAgeDays = patchDate == null ? -1
                : TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - patchDate.getTime());

        renderStatusCard(patchDate, patchAgeDays);

        String patchText = patchDate == null
                ? nonEmpty(Build.VERSION.SECURITY_PATCH)
                : formatDate(patchDate) + (patchAgeDays >= 0 ? "  (vor " + patchAgeDays + " Tagen)" : "");

        rows.add(new String[]{"Hersteller", capitalize(Build.MANUFACTURER)});
        rows.add(new String[]{"Modell", Build.MODEL});
        rows.add(new String[]{"Gerätename", Build.DEVICE});
        rows.add(new String[]{"Android-Version", "Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")"});
        rows.add(new String[]{"Android-Sicherheitsupdate", patchText});
        rows.add(new String[]{"Google Play-Systemupdate", getPlaySystemUpdateVersion()});
        String webViewPkg = getWebViewPackage();
        currentWebViewPkg = webViewPkg;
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

        statusViews.clear();
        renderSelfUpdate();
        startSelfCheck(false);
        renderComponents(webViewPkg);
        applyStoreStatus();
        startStoreCheck(false);

        LinearLayout list = findViewById(R.id.info_list);
        list.removeAllViews();
        for (int i = 0; i < rows.size(); i++) {
            list.addView(makeRow(rows.get(i)[0], rows.get(i)[1], i < rows.size() - 1));
        }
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
        LinearLayout box = findViewById(R.id.self_update);
        box.removeAllViews();
        long skipped = getPreferences(MODE_PRIVATE).getLong(PREF_SKIPPED_BUILD, -1);
        if (newRelease == null || (newRelease.build == skipped && !selfDownloading)) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        box.setBackgroundResource(R.drawable.card_bg);
        box.setPadding(dp(18), dp(16), dp(18), dp(10));
        LinearLayout.LayoutParams outer = (LinearLayout.LayoutParams) box.getLayoutParams();
        outer.setMargins(0, 0, 0, dp(16));
        box.setLayoutParams(outer);

        TextView title = new TextView(this);
        title.setText("Neue Version von System Update");
        title.setTextColor(getColor(R.color.text));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);

        TextView info = new TextView(this);
        String t = newRelease.title + (newRelease.prerelease ? "  ·  Testversion" : "")
                + "\nInstalliert: Build " + SelfUpdater.ownBuild(this);
        if (selfDownloading) {
            t += "\n" + (selfProgress >= 0 ? "Wird heruntergeladen … " + selfProgress + " %"
                    : "Wird heruntergeladen …");
        }
        info.setText(t);
        info.setTextColor(getColor(R.color.text_muted));
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        info.setPadding(0, dp(4), 0, dp(6));
        box.addView(info);

        if (!selfDownloading) {
            box.addView(makeActionRow("⬇", "Aktualisieren", getColor(R.color.ok),
                    v -> installNewRelease()));
            box.addView(makeActionRow("⏭", "Diese Version überspringen", 0xFF757575, v -> {
                getPreferences(MODE_PRIVATE).edit()
                        .putLong(PREF_SKIPPED_BUILD, newRelease.build).apply();
                toast("Übersprungen. Erst die nächste Version wird wieder angezeigt.");
                renderSelfUpdate();
            }));
        }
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
    private void startStoreCheck(boolean force) {
        if (storeChecking || statusViews.isEmpty()) return;
        if (!force && System.currentTimeMillis() - lastStoreCheck < 15 * 60 * 1000L
                && !storeResults.isEmpty()) return;
        storeChecking = true;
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
            });
        }).start();
    }

    private void applyStoreStatus() {
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int fg = night ? 0xFF111315 : 0xFFFFFFFF;

        for (Map.Entry<String, TextView> e : statusViews.entrySet()) {
            TextView tv = e.getValue();
            UpdateChecker.Result r = storeResults.get(e.getKey());
            int color;
            String text;
            if (storeChecking && r == null) {
                color = getColor(R.color.text_muted);
                text = "Suche nach App-Updates …";
            } else if (r == null) {
                color = getColor(R.color.text_muted);
                text = "Noch nicht geprüft – tippen zum Prüfen";
            } else if (r.ok && r.level != null) {
                color = getColor("ok".equals(r.level) ? R.color.ok
                        : "warn".equals(r.level) ? R.color.warn : R.color.bad);
                text = r.message;
                if (storeChecking) text += "\n(wird gerade neu geprüft …)";
            } else if (!r.ok) {
                color = getColor(R.color.text_muted);
                text = "Prüfung nicht möglich – keine Internetverbindung? Tippen zum Wiederholen";
            } else {
                int n = r.apps.size();
                if (n == 0) {
                    color = getColor(R.color.ok);
                    text = "Alle Apps sind aktuell";
                } else {
                    color = getColor(n <= 2 ? R.color.warn : R.color.bad);
                    text = (n == 1 ? "1 Update verfügbar" : n + " Updates verfügbar")
                            + "\n" + String.join(", ", r.apps);
                }
                if (storeChecking) text += "\n(wird gerade neu geprüft …)";
            }
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(color);
            bg.setCornerRadius(dp(14));
            tv.setBackground(bg);
            tv.setTextColor(fg);
            tv.setText(text);
        }
    }

    private void renderStatusCard(Date patchDate, long ageDays) {
        int color;
        String title;
        String text;

        if (patchDate == null) {
            color = getColor(R.color.text_muted);
            title = "Status unbekannt";
            text = "Das Datum des Sicherheitsupdates konnte nicht gelesen werden.";
        } else if (ageDays <= 60) {
            color = getColor(R.color.ok);
            title = "Dein Gerät ist aktuell";
            text = "Sicherheitsupdate vom " + formatDate(patchDate) + ".";
        } else if (ageDays <= 120) {
            color = getColor(R.color.warn);
            title = "Update bald fällig";
            text = "Das letzte Sicherheitsupdate ist " + ageDays
                    + " Tage alt. Schau nach, ob ein neues bereitsteht.";
        } else {
            color = getColor(R.color.bad);
            title = "Sicherheitsupdate veraltet";
            text = "Das letzte Sicherheitsupdate ist " + ageDays
                    + " Tage alt. Bitte nach Updates suchen.";
        }

        // Im Dunkelmodus sind die Statusfarben hell – dann dunkle Schrift verwenden
        boolean night = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int fg = night ? 0xFF111315 : 0xFFFFFFFF;

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(24));
        View card = findViewById(R.id.status_card);
        card.setBackground(bg);

        TextView t = findViewById(R.id.status_title);
        TextView s = findViewById(R.id.status_text);
        TextView v = findViewById(R.id.status_version);
        t.setText(title);
        s.setText(text);
        v.setText(capitalize(Build.MANUFACTURER) + " " + Build.MODEL
                + "  ·  Android " + Build.VERSION.RELEASE);
        t.setTextColor(fg);
        s.setTextColor(fg);
        v.setTextColor(fg);
    }

    // ------------------------------------------------------------------
    // Google Play-Dienste und WebView
    // ------------------------------------------------------------------

    private static final String GMS_PKG = "com.google.android.gms";

    private void renderComponents(String webViewPkg) {
        LinearLayout box = findViewById(R.id.components);
        box.removeAllViews();
        box.addView(makeComponentSection("Google Play-Dienste", GMS_PKG, 0xFF00ACC1));
        box.addView(makeComponentSection("Android System WebView", webViewPkg, 0xFF5C6BC0));
        // Galaxy Store nur zeigen, wenn er installiert ist (Samsung-Geräte)
        if (isInstalled(GALAXY_STORE_PKG)) {
            box.addView(makeComponentSection("Galaxy Store", GALAXY_STORE_PKG, 0xFFE8407A,
                    v -> openGalaxyStoreUpdates()));
        }
        // Alle installierten F-Droid-Apps (F-Droid, Droid-ify …) bekommen einen eigenen Bereich
        for (String fdroid : FDROID_PKGS) {
            if (!isInstalled(fdroid)) continue;
            box.addView(makeComponentSection(getAppLabel(fdroid), fdroid, 0xFF1976D2,
                    v -> openFDroidUpdates(fdroid)));
        }

        // Ganz unten: erweiterte Einstellungen
        LinearLayout adv = findViewById(R.id.advanced);
        adv.removeAllViews();
        {
            TextView head = new TextView(this);
            head.setText("Erweitert");
            head.setTextColor(getColor(R.color.text));
            head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setPadding(dp(2), dp(28), 0, dp(10));
            adv.addView(head);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.card_bg);
            card.setPadding(dp(18), dp(4), dp(18), dp(4));
            card.addView(makeActionRow("↻", "System Update: nach neuer Version suchen",
                    0xFF757575, v -> startSelfCheck(true)));
            if (isInstalled(GALAXY_STORE_PKG)) {
                card.addView(makeActionRow("⚙", "Galaxy Store: Sprung zu den Updates einstellen",
                        0xFF757575, v -> chooseGalaxyStoreMethod()));
            }
            adv.addView(card);
        }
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

    private View makeComponentSection(String title, String pkg, int color) {
        return makeComponentSection(title, pkg, color, v -> openStorePage(pkg));
    }

    /** Ein Bereich mit Titel, Version und den Knöpfen „Nach Updates suchen“ und „Details“. */
    private View makeComponentSection(String title, String pkg, int color,
                                      View.OnClickListener onCheck) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);

        TextView head = new TextView(this);
        head.setText(title);
        head.setTextColor(getColor(R.color.text));
        head.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        head.setTypeface(Typeface.DEFAULT_BOLD);
        head.setPadding(dp(2), dp(28), 0, dp(10));
        section.addView(head);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.card_bg);
        card.setPadding(dp(18), dp(14), dp(18), dp(8));

        TextView ver = new TextView(this);
        ver.setText("Version: " + getAppVersion(pkg));
        ver.setTextColor(getColor(R.color.text_muted));
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        ver.setTextIsSelectable(true);
        ver.setPadding(0, 0, 0, dp(6));
        card.addView(ver);

        // Ampel für App-Stores, die sich abfragen lassen
        if (GALAXY_STORE_PKG.equals(pkg) || java.util.Arrays.asList(FDROID_PKGS).contains(pkg)
                || GMS_PKG.equals(pkg) || (pkg != null && pkg.equals(currentWebViewPkg))) {
            TextView status = new TextView(this);
            status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            status.setTypeface(Typeface.DEFAULT_BOLD);
            status.setPadding(dp(16), dp(12), dp(16), dp(12));
            status.setOnClickListener(v -> startStoreCheck(true));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, dp(4), 0, dp(8));
            card.addView(status, lp);
            statusViews.put(pkg, status);
        }

        card.addView(makeActionRow("↻", "Nach Updates suchen", color, onCheck));
        View div = new View(this);
        div.setBackgroundColor(getColor(R.color.divider));
        card.addView(div, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1) / 2)));
        card.addView(makeActionRow("ⓘ", "Details", color, v -> openAppDetails(pkg)));

        section.addView(card);
        return section;
    }

    private View makeActionRow(String symbol, String label, int color, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        row.setClickable(true);
        row.setFocusable(true);
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        row.setForeground(getDrawable(tv.resourceId));
        row.setOnClickListener(click);

        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setTextColor(0xFFFFFFFF);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        icon.setGravity(android.view.Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(14));
        icon.setBackground(bg);
        row.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextColor(getColor(R.color.text));
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        text.setPadding(dp(16), 0, 0, 0);
        row.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextColor(getColor(R.color.text_muted));
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        row.addView(chevron);
        return row;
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

    private View makeRow(String label, String value, boolean withDivider) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, dp(12));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(getColor(R.color.text_muted));
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(getColor(R.color.text));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        v.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        v.setTextIsSelectable(true);
        v.setPadding(0, dp(2), 0, 0);

        row.addView(l);
        row.addView(v);

        if (!withDivider) return row;

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(row);
        View div = new View(this);
        div.setBackgroundColor(getColor(R.color.divider));
        wrap.addView(div, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1) / 2)));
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

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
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
