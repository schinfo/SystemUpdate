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
import java.util.List;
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

        findViewById(R.id.btn_check).setOnClickListener(v -> openSystemUpdate());
        findViewById(R.id.btn_play_system).setOnClickListener(v -> openPlaySystemUpdate());
        findViewById(R.id.btn_apps).setOnClickListener(v -> openPlayStoreUpdates());
        findViewById(R.id.btn_share).setOnClickListener(v -> shareInfo());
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

        renderComponents(webViewPkg);

        LinearLayout list = findViewById(R.id.info_list);
        list.removeAllViews();
        for (int i = 0; i < rows.size(); i++) {
            list.addView(makeRow(rows.get(i)[0], rows.get(i)[1], i < rows.size() - 1));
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
    }

    private static final String GALAXY_STORE_PKG = "com.sec.android.app.samsungapps";

    /** Öffnet im Galaxy Store die Liste der verfügbaren App-Updates. */
    private void openGalaxyStoreUpdates() {
        Intent updates = new Intent(Intent.ACTION_VIEW, Uri.parse("samsungapps://UpdateList/"))
                .setPackage(GALAXY_STORE_PKG);
        if (tryStart(updates)) return;
        Intent launch = getPackageManager().getLaunchIntentForPackage(GALAXY_STORE_PKG);
        if (launch != null && tryStart(launch)) {
            toast("Tippe auf „Menü“ → „Updates“.");
            return;
        }
        toast("Galaxy Store konnte nicht geöffnet werden.");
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
