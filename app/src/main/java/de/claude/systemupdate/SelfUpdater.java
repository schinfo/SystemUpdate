package de.claude.systemupdate;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Prüft auf GitHub (schinfo/SystemUpdate), ob es eine neuere Version dieser App gibt,
 * und installiert sie auf Wunsch. Die Releases heißen „build-N“; N ist zugleich der
 * versionCode der App (wird beim Bauen auf GitHub gesetzt).
 */
final class SelfUpdater {

    static final String RELEASES_API =
            "https://api.github.com/repos/schinfo/SystemUpdate/releases?per_page=15";
    static final String ACTION_INSTALL_STATUS = "de.claude.systemupdate.INSTALL_STATUS";

    /** Gefundene neue Version. */
    static final class Release {
        long build;
        String title;
        String apkUrl;
        boolean prerelease;
    }

    interface Progress {
        void onProgress(int percent);
    }

    private SelfUpdater() {
    }

    static long ownBuild(Context ctx) {
        try {
            PackageInfo p = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    static boolean isTestBuild(Context ctx) {
        try {
            String vn = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
            return vn != null && vn.toLowerCase().contains("test");
        } catch (Exception e) {
            return false;
        }
    }

    /** Sucht die neueste passende Version. Null = nichts Neueres. Wirft IOException bei Netzproblemen. */
    static Release findNewer(Context ctx) throws IOException {
        long own = ownBuild(ctx);
        boolean includeTest = isTestBuild(ctx);
        String body = get(RELEASES_API);
        Release best = null;
        try {
            JSONArray arr = new JSONArray(body);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject rel = arr.getJSONObject(i);
                if (rel.optBoolean("draft")) continue;
                boolean pre = rel.optBoolean("prerelease");
                if (pre && !includeTest) continue;
                long n = parseBuild(rel.optString("tag_name"));
                if (n <= own) continue;
                String apk = null;
                JSONArray assets = rel.optJSONArray("assets");
                for (int a = 0; assets != null && a < assets.length(); a++) {
                    JSONObject as = assets.getJSONObject(a);
                    if (as.optString("name").endsWith(".apk")) {
                        apk = as.optString("browser_download_url");
                        break;
                    }
                }
                if (apk == null || apk.isEmpty()) continue;
                if (best == null || n > best.build) {
                    best = new Release();
                    best.build = n;
                    best.title = rel.optString("name", "Build " + n);
                    best.apkUrl = apk;
                    best.prerelease = pre;
                }
            }
        } catch (Exception e) {
            throw new IOException("Antwort von GitHub nicht lesbar", e);
        }
        return best;
    }

    /**
     * Download-Adresse der aktuellen Droid-ify-Version: zuerst aus dem offiziellen
     * F-Droid-Archiv (f-droid.org), sonst aus den GitHub-Releases des Droid-ify-Projekts.
     */
    static String findDroidifyApk() throws IOException {
        try {
            JSONObject j = new JSONObject(get("https://f-droid.org/api/v1/packages/com.looker.droidify"));
            long vc = j.optLong("suggestedVersionCode", -1);
            if (vc > 0) return "https://f-droid.org/repo/com.looker.droidify_" + vc + ".apk";
        } catch (Exception ignored) {
        }
        try {
            JSONObject rel = new JSONObject(
                    get("https://api.github.com/repos/Droid-ify/client/releases/latest"));
            JSONArray assets = rel.optJSONArray("assets");
            for (int a = 0; assets != null && a < assets.length(); a++) {
                JSONObject as = assets.getJSONObject(a);
                String name = as.optString("name").toLowerCase();
                if (name.endsWith(".apk") && !name.contains("debug")) {
                    return as.optString("browser_download_url");
                }
            }
        } catch (Exception e) {
            throw new IOException("Droid-ify nicht gefunden", e);
        }
        throw new IOException("Droid-ify nicht gefunden");
    }

    static long parseBuild(String tag) {
        if (tag == null) return -1;
        String digits = tag.replaceAll("^\\D*", "").replaceAll("\\D.*$", "");
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Lädt die APK herunter und übergibt sie dem Android-Paketinstaller. Android fragt
     * danach selbst nach einer Bestätigung. Blockiert – nicht auf dem UI-Thread aufrufen.
     */
    static void downloadAndInstall(Context ctx, Release rel, Progress progress) throws IOException {
        downloadAndInstallApk(ctx, rel.apkUrl, ctx.getPackageName(), progress);
    }

    /**
     * Lädt eine beliebige APK (diese App selbst oder z. B. Droid-ify) und übergibt sie dem
     * Android-Paketinstaller. Android fragt danach selbst nach einer Bestätigung.
     * Blockiert – nicht auf dem UI-Thread aufrufen.
     */
    static void downloadAndInstallApk(Context ctx, String apkUrl, String packageName,
                                      Progress progress) throws IOException {
        PackageInstaller installer = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(packageName);
        int sessionId = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(sessionId)) {
            HttpURLConnection c = open(apkUrl);
            try {
                int code = c.getResponseCode();
                if (code != 200) throw new IOException("HTTP " + code);
                long total = c.getContentLengthLong();
                try (InputStream in = c.getInputStream();
                     OutputStream out = session.openWrite("app.apk", 0,
                             total > 0 ? total : -1)) {
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n, last = -1;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0 && progress != null) {
                            int p = (int) (done * 100 / total);
                            if (p != last) progress.onProgress(last = p);
                        }
                    }
                    session.fsync(out);
                }
            } finally {
                c.disconnect();
            }
            Intent status = new Intent(ACTION_INSTALL_STATUS).setPackage(ctx.getPackageName());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, sessionId, status, flags);
            session.commit(pi.getIntentSender());
        } catch (IOException | RuntimeException e) {
            try {
                installer.abandonSession(sessionId);
            } catch (Exception ignored) {
            }
            throw e;
        }
    }

    /** Empfängt die Rückmeldungen des Paketinstallers (Bestätigung nötig, Fehler …). */
    static BroadcastReceiver registerStatusReceiver(Context ctx, java.util.function.Consumer<String> onError) {
        return registerStatusReceiver(ctx, onError, null);
    }

    /**
     * Wie oben, meldet aber zusätzlich eine erfolgreiche Installation (mit Paketname).
     * Wichtig, damit die Oberfläche sofort merkt, dass z. B. Droid-ify jetzt installiert ist.
     */
    static BroadcastReceiver registerStatusReceiver(Context ctx, java.util.function.Consumer<String> onError,
                                                    java.util.function.Consumer<String> onSuccess) {
        BroadcastReceiver r = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
                if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) {
                        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(confirm);
                    }
                } else if (st == PackageInstaller.STATUS_SUCCESS) {
                    if (onSuccess != null) {
                        onSuccess.accept(intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME));
                    }
                } else {
                    String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                    onError.accept(st == PackageInstaller.STATUS_FAILURE_ABORTED
                            ? "Installation abgebrochen."
                            : "Installation fehlgeschlagen" + (msg != null ? ": " + msg : "."));
                }
            }
        };
        IntentFilter f = new IntentFilter(ACTION_INSTALL_STATUS);
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            ctx.registerReceiver(r, f);
        }
        return r;
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "SystemUpdate-App");
        c.setRequestProperty("Accept", "application/vnd.github+json, application/octet-stream");
        return c;
    }

    private static String get(String url) throws IOException {
        HttpURLConnection c = open(url);
        try {
            int code = c.getResponseCode();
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
}
