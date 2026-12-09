# System-Update – Android-App

Zeigt auf einen Blick, wie aktuell dein Android-Gerät ist, und öffnet mit einem Tipp die passende Update-Seite.

**Funktionen**
- Ampel-Status: grün (Sicherheitsupdate ≤ 60 Tage alt), orange (≤ 120 Tage), rot (älter)
- Android-Version, Sicherheitspatch, Google Play-Systemupdate, Build-Nummer, Kernel, Baseband, Bootloader, Laufzeit
- Knopf **„Nach System-Updates suchen“**: öffnet direkt die Update-Seite des Herstellers (Pixel, Samsung, Xiaomi u. a., mit Rückfall auf „Über das Telefon“)
- Knopf **Google Play-Systemupdate** und **App-Updates im Play Store**
- Geräteinfos teilen bzw. in die Zwischenablage kopieren
- Hell- und Dunkelmodus, ab Android 8

> Wie alle solchen Apps im Play Store installiert sie keine Updates selbst – das darf nur der Hersteller. Sie zeigt den Stand und bringt dich direkt zur richtigen Stelle.

## APK bauen – nur mit dem Handy (über GitHub)

1. Kostenloses Konto auf **github.com** anlegen (im Handy-Browser).
2. Oben rechts **+ → New repository**, Name z. B. `SystemUpdate`, **Create**.
3. **uploading an existing file** wählen und den *Inhalt* dieses ZIP-Ordners hochladen (inklusive des Ordners `.github`). Falls der Browser den Ordner `.github` nicht hochlädt: **Add file → Create new file**, als Namen `.github/workflows/build.yml` eintippen und den Inhalt der Datei einfügen.
4. **Commit changes** drücken. GitHub baut die App jetzt automatisch (Reiter **Actions**, dauert ca. 3–5 Minuten).
5. Danach unter **Releases** (rechts auf der Startseite des Repos) die Datei **SystemUpdate.apk** herunterladen.
6. APK öffnen → Installation aus dieser Quelle erlauben → **Installieren**.

## Mit einem PC (Android Studio)

Ordner in Android Studio öffnen → **Build → Build APK(s)**.
