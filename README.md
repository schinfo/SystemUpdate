# System Update – Android-App

Eine kleine Android-App, die auf einen Blick zeigt, wie aktuell das Gerät und seine wichtigsten Komponenten sind. Mit einem Tipp bringt sie dich direkt zur passenden Update-Seite.

Entwickelt für das **Samsung Galaxy S24 FE** (Hochformat) und das **Galaxy Tab S10 FE** (Querformat). Sie läuft aber auf jedem Gerät ab Android 8.

> **Wichtig:** Die App installiert keine System- oder App-Updates selbst. Das dürfen nur der Hersteller bzw. die App-Stores. Sie zeigt den Stand an, warnt per Ampel und öffnet die richtige Seite. Nur sich selbst kann sie aktualisieren (siehe „Selbst-Update“).

---

## Inhalt

1. [Was die App kann](#was-die-app-kann)
2. [Bedienung](#bedienung)
3. [Wie die Ampeln entscheiden](#wie-die-ampeln-entscheiden)
4. [Installieren und Aktualisieren](#installieren-und-aktualisieren)
5. [Wie die APK gebaut wird (GitHub Actions)](#wie-die-apk-gebaut-wird-github-actions)
6. [Hauptversion und Testversionen](#hauptversion-und-testversionen)
7. [Aufbau des Quellcodes](#aufbau-des-quellcodes)
8. [Externe Dienste, die abgefragt werden](#externe-dienste-die-abgefragt-werden)
9. [Bekannte Grenzen](#bekannte-grenzen)
10. [Versionsgeschichte](#versionsgeschichte)

---

## Was die App kann

| Kachel | Zeigt | Antippen öffnet | Ampel |
|---|---|---|---|
| **Große Ampel oben** | Alter des Android-Sicherheitspatches | System-Update-Seite | grün ≤ 60 Tage, gelb ≤ 120 Tage, rot älter |
| **System-Update** | Datum des Sicherheitspatches | Software-Update des Herstellers | ja: Alter des Patches (wie oben) |
| **Play-Systemupdate** | Stand des Google Play-Systemupdates | die Seite in den Einstellungen | ja: Alter des Stands, grün ≤ 60, gelb ≤ 120 Tage, rot älter |
| **Play Store** | – | „Apps verwalten“ mit den App-Updates | – (technisch nicht möglich, siehe unten), Leiste „Updates öffnen“ |
| **Play-Dienste** | Version der Google Play-Dienste | Play-Store-Seite der Play-Dienste | ja |
| **WebView** | Version von Android System WebView | Play-Store-Seite der WebView | ja |
| **Galaxy Store** *(nur Samsung)* | Version | direkt die Update-Liste im Galaxy Store | ja: Anzahl der App-Updates |
| **Droid-ify / F-Droid** *(wenn installiert)* | Version | direkt die Update-Ansicht | ja: Anzahl der App-Updates |
| **Geräteinfos** | Hersteller und Modell | Fenster mit allen Gerätedaten (teilen möglich) | – (Leiste „Anzeigen“) |

Jede Kachel ist gleich aufgebaut: Symbol, Name, Version, eine kurze Beschreibung und unten eine Leiste (Ampel oder Hinweis). Auf jeder Kachel einer App gibt es oben rechts den Knopf **„App Info“**. Er öffnet die App-Info-Seite in den Android-Einstellungen (Speicher, Berechtigungen, Updates deinstallieren …).

## Bedienung

- **Alles auf einer Seite:** Die Kacheln teilen sich die freie Bildschirmhöhe. Auf dem Handy stehen sie in 2 Spalten, auf dem Tablet (Breite ab 700 dp) in 4 Spalten. Auf dem Tablet werden Schrift, Symbole und Abstände passend zur Bildschirmhöhe vergrößert (Tab S10 FE quer: etwa 1,4-fach), damit die großen Kacheln gut gefüllt sind. Nur wenn die Kacheln zu klein würden (z. B. bei sehr großer Systemschrift), lässt sich die Seite scrollen.
- **Kachel antippen:** zur Update-Seite springen.
- **Ampel auf einer Kachel antippen:** ausführlicher Stand, bei den Stores mit der Liste der Apps, die ein Update haben. Mit „Neu prüfen“ wird sofort neu abgefragt.
- **⟳ oben rechts:** alle Ampeln neu prüfen.
- **⋮ oben rechts (Menü):** Geräteinformationen, Geräteinfos teilen, alle Ampeln neu prüfen, nach einer neuen Version von System Update suchen, Galaxy Store: Sprung zu den Updates einstellen, Hinweis.
- Die Ampeln werden beim Start automatisch geprüft, danach höchstens alle 15 Minuten. Nach einem Besuch im Galaxy Store oder in Droid-ify wird bei der Rückkehr sofort neu geprüft.

## Wie die Ampeln entscheiden

**Galaxy Store und Droid-ify / F-Droid:** grün = alle Apps aktuell, gelb = 1–2 Updates, rot = 3 oder mehr, grau = Prüfung nicht möglich (z. B. kein Internet).

- *Galaxy Store:* Geprüft werden alle Apps, die über den Galaxy Store installiert wurden, und alle vorinstallierten Samsung-Apps. Jede App wird einzeln bei Samsungs Update-Schnittstelle abgefragt. Antwort `resultCode 2` bedeutet „neuere Version vorhanden“. Das ist keine offiziell dokumentierte Schnittstelle von Samsung.
- *Droid-ify / F-Droid:* Geprüft werden die Apps, die über Droid-ify bzw. F-Droid installiert wurden. Die App fragt die Paket-Schnittstellen von f-droid.org und IzzyOnDroid ab und vergleicht die Versionen. Dabei werden auch prozessor-spezifische Versionsnummern (ABI) berücksichtigt, damit keine falschen Updates gemeldet werden.

**Play-Dienste und WebView:** Verglichen wird mit den Versionen, die Google tatsächlich veröffentlicht hat (Versionshinweise von Google bzw. die Chrome-Versionsliste). Eine ganz neue Version, die Google noch schrittweise verteilt, gilt einige Wochen lang nicht als fehlendes Update (Play-Dienste 35 Tage, WebView 42 Tage). Die meisten Geräte bekommen sie erst nach und nach.

## Installieren und Aktualisieren

1. Unter **Releases** auf der GitHub-Seite des Projekts die neueste **SystemUpdate.apk** herunterladen.
2. Datei öffnen, „Installation aus dieser Quelle“ erlauben, **Installieren**.

**Selbst-Update:** Die App schaut höchstens alle 6 Stunden auf GitHub nach einer neueren Version. Gibt es eine, erscheint oben ein Hinweis mit **Aktualisieren** und **Später**. „Später“ blendet genau diese Version aus, erst die nächste wird wieder angezeigt. Beim ersten Mal fragt Android, ob die App andere Apps installieren darf.

Alle Versionen sind mit demselben festen Schlüssel signiert (`app/release.keystore`). Deshalb lassen sie sich einfach über die vorhandene Version installieren, und Einstellungen bleiben erhalten. *(Nur die allererste Version 1.0 hatte noch einen anderen Schlüssel.)*

## Wie die APK gebaut wird (GitHub Actions)

Es gibt keinen PC-Bauschritt. Bei jedem Hochladen (`push`) baut GitHub die App automatisch (`.github/workflows/build.yml`):

1. Java 17 und Gradle 8.10.2 einrichten (das Android-SDK ist auf den GitHub-Servern vorinstalliert).
2. `gradle assembleDebug -PbuildNumber=<laufende Nummer>`. Die laufende Nummer des Baus wird zur internen Versionsnummer (`versionCode`) der App.
3. Die APK als Release `build-<Nummer>` veröffentlichen.

Dauer: etwa 3–5 Minuten. Fortschritt im Reiter **Actions** auf GitHub.

Wer einen PC hat, kann den Ordner auch in Android Studio öffnen und mit **Build → Build APK(s)** bauen.

## Hauptversion und Testversionen

- **Zweig `main`:** Hauptversion. Releases von hier sind normale Releases, die Selbst-Update-Funktion bietet sie allen an.
- **Andere Zweige (z. B. `test-kompakt`):** Testversionen. Ihr Versionsname enthält `-test`, und die Releases sind als *Vorabversion* markiert. Normale Installationen bekommen sie nicht angeboten. Eine installierte Testversion bekommt auch neuere Testversionen angeboten.
- Ist eine Testversion für gut befunden, wird der Zweig in `main` übernommen und der Versionsname ohne `-test` gesetzt.

## Aufbau des Quellcodes

```
app/src/main/
├── AndroidManifest.xml        Berechtigungen (Internet, Paketliste, Installieren) und sichtbare Pakete
├── java/de/claude/systemupdate/
│   ├── MainActivity.java      Oberfläche (Kopf, Ampel, Kacheln, Menü, Dialoge) und alle Sprünge in andere Apps
│   ├── UpdateChecker.java     Prüfung Galaxy Store, Droid-ify/F-Droid, Play-Dienste, WebView (im Hintergrund)
│   ├── GoogleChecker.java     Auswertung der Google-Versionshinweise und der Chrome-Versionsliste
│   └── SelfUpdater.java       Neue Version auf GitHub suchen, herunterladen und installieren
└── res/                       Farben (hell/dunkel), Texte, App-Symbol, Hintergründe
```

Die Oberfläche wird bewusst **im Code** aufgebaut (`render()` in `MainActivity`), nicht per XML-Layout. So kann sie sich nach Bildschirmbreite und installierten Apps richten. Die Layout-Datei `activity_main.xml` ist nur ein leerer Rahmen.

Sprünge in andere Apps (alle mit Ausweichlösungen, falls ein Weg auf einem Gerät nicht geht):

- **System-Update:** `android.settings.SYSTEM_UPDATE_SETTINGS`, dann Google-/Xiaomi-Updater, dann „Über das Telefon“.
- **Galaxy Store, Update-Liste:** Methode A liest den Shortcut „Updates“ direkt aus dem Galaxy Store aus (wie beim langen Drücken auf sein Symbol). Die Methoden B–D sind Reserve und im Menü umstellbar.
- **Droid-ify:** Aktion `com.looker.droidify.intent.action.UPDATES`, dieselbe wie bei der eigenen Update-Benachrichtigung von Droid-ify.
- **F-Droid:** `MainActivity` mit dem Extra `VIEW_UPDATES`.
- **Play Store:** `com.google.android.finsky.VIEW_MY_DOWNLOADS`.

## Externe Dienste, die abgefragt werden

| Dienst | Wofür |
|---|---|
| `vas.samsungapps.com` (Samsung) | Gibt es für eine Samsung-App ein Update? |
| `f-droid.org/api/v1/packages/…` | Neueste Version einer F-Droid-App |
| `apt.izzysoft.de/fdroid/api/v1/packages/…` | Neueste Version einer IzzyOnDroid-App |
| `support.google.com` (Versionshinweise) | Veröffentlichte Versionen der Play-Dienste und der WebView |
| `versionhistory.googleapis.com` | Veröffentlichte und ausgelieferte Chrome-/WebView-Versionen |
| `api.github.com` / `github.com` | Neue Version dieser App (Selbst-Update) |

Es werden keine persönlichen Daten gesendet, nur Paketnamen, Versionsnummern, Gerätemodell und Android-Version.

## Bekannte Grenzen

- **Play Store:** Google bietet anderen Apps keine Möglichkeit, verfügbare App-Updates abzufragen. Deshalb gibt es dort keine Ampel, nur den Sprung zu „Apps verwalten“.
- **Galaxy-Store-Abfrage:** Die Samsung-Schnittstelle ist inoffiziell. Ändert Samsung sie, wird die Ampel grau („Nicht prüfbar“).
- **Sprünge in andere Apps:** Sie können sich durch Updates dieser Apps ändern. Dann landet man auf der Startseite statt bei den Updates. Beim Galaxy Store lässt sich das im Menü umstellen.

## Versionsgeschichte

| Version | Datum | Änderungen |
|---|---|---|
| 1.9 *(Test)* | 12.12.2026 | Neue kompakte Oberfläche ohne Scrollen: Kacheln in 2 Spalten (Handy) bzw. 4 Spalten (Tablet), Geräteinfos nur noch per Kachel/Menü, Extras im Menü ⋮, Knopf „Details“ heißt jetzt „App Info“, einheitliche Symbole, kurze Beschreibung auf jeder Kachel, Ampel auch für System-Update und Play-Systemupdate |
| 1.8 | 11.12.2026 | Ampel für Google Play-Dienste und WebView, Selbst-Update über GitHub (Aktualisieren/Überspringen), Programmversion im Kopf |
| 1.7 | 09.12.2026 | Versionen numerisch vergleichen, keine falschen Droid-ify-Updates mehr wegen ABI-Versionsnummern |
| 1.6 | 09.12.2026 | Ampel für App-Updates in Galaxy Store und Droid-ify |
| 1.5 | 09.12.2026 | Droid-ify: Sprung direkt zu den Updates |
| 1.4 | 09.12.2026 | F-Droid-Bereich, Galaxy-Store-Einstellung unter „Erweitert“ |
| 1.3 | 09.12.2026 | Galaxy Store: Shortcut „Updates“ auslesen, Methode wählbar |
| 1.2 | 09.12.2026 | Galaxy Store: Update-Liste und Details |
| 1.1 | 09.12.2026 | Google Play-Dienste und WebView, fester Signaturschlüssel |
| 1.0 | 09.12.2026 | Erste Version: Sicherheitspatch-Ampel, Geräteinfos, Sprünge zu System-, Play-System- und Play-Store-Updates |
