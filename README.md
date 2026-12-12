# System Update – Android-App

Eine kleine Android-App, die auf einen Blick zeigt, wie aktuell das Gerät und seine wichtigsten Komponenten sind. Mit einem Tipp bringt sie dich direkt zur passenden Update-Seite.

Entwickelt und angepasst für das **Samsung Galaxy S24 FE** (Hochformat) und das **Samsung Galaxy Tab S10 FE** (Querformat). Sie läuft aber auf jedem Android-Gerät ab Android 8 (siehe [Geräte und Bildschirmanpassung](#geräte-und-bildschirmanpassung)).

| Galaxy S24 FE (Hochformat) | Galaxy Tab S10 FE (Querformat) |
|---|---|
| <img src="docs/screenshot-s24fe.jpg" width="260" alt="System Update auf dem Galaxy S24 FE"> | <img src="docs/screenshot-tab-s10fe.jpg" width="560" alt="System Update auf dem Galaxy Tab S10 FE"> |

> **Wichtig:** Die App installiert keine System- oder App-Updates selbst. Das dürfen nur der Hersteller bzw. die App-Stores. Sie zeigt den Stand an, warnt per Ampel und öffnet die richtige Seite. Nur sich selbst kann sie aktualisieren (siehe „Selbst-Update“).

---

## Inhalt

1. [Was die App kann](#was-die-app-kann)
2. [Geräte und Bildschirmanpassung](#geräte-und-bildschirmanpassung)
3. [Bedienung](#bedienung)
4. [Droid-ify nachinstallieren](#droid-ify-nachinstallieren)
5. [Wie die Ampeln entscheiden](#wie-die-ampeln-entscheiden)
6. [Installieren und Aktualisieren](#installieren-und-aktualisieren)
7. [Wie die APK gebaut wird (GitHub Actions)](#wie-die-apk-gebaut-wird-github-actions)
8. [Hauptversion und Testversionen](#hauptversion-und-testversionen)
9. [Aufbau des Quellcodes](#aufbau-des-quellcodes)
10. [Externe Dienste, die abgefragt werden](#externe-dienste-die-abgefragt-werden)
11. [Bekannte Grenzen](#bekannte-grenzen)
12. [Versionsgeschichte](#versionsgeschichte)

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

**Feste Anordnung:** Die Kacheln stehen immer an denselben Plätzen (Handy: 4 Reihen × 2, Tablet: 2 Reihen × 4): System-Update, Play-Systemupdate, Play Store, Play-Dienste, WebView, Galaxy Store, Droid-ify, Geräteinfos. Fehlt Droid-ify, bleibt seine Kachel stehen und zeigt „Nicht installiert“ mit „Installieren ›“. Ein Tipp lädt es direkt herunter. Ist statt Droid-ify die App F-Droid installiert, steht F-Droid auf diesem Platz. Fehlt der Galaxy Store (Geräte, die nicht von Samsung sind), bleibt sein Platz leer. Die Geräteinfos stehen dadurch immer unten rechts.

Jede Kachel ist gleich aufgebaut: Symbol, Name, Version, eine kurze Beschreibung und unten eine Leiste (Ampel oder Hinweis). Auf jeder Kachel einer App gibt es oben rechts den Knopf **„App Info“**. Er öffnet die App-Info-Seite in den Android-Einstellungen (Speicher, Berechtigungen, Updates deinstallieren …).

## Geräte und Bildschirmanpassung

Ziel der Oberfläche: **alles auf einer Seite, ohne Scrollen**. Die App baut ihre Oberfläche im Code auf und richtet sich nach der Bildschirmbreite.

| | Galaxy S24 FE | Galaxy Tab S10 FE |
|---|---|---|
| Modellnummer (getestet) | SM-S721B | SM-X526B |
| Bildschirm | 6,7 Zoll, 2340 × 1080 Pixel, 385 ppi | 10,9 Zoll, 2304 × 1440 Pixel, 249 ppi |
| Ausrichtung | Hochformat | Querformat (Hochformat geht auch) |
| Layout | Kacheln in **2 Spalten** (4 Reihen) | Kacheln in **4 Spalten** (2 Reihen) |
| Vergrößerung | 1-fach (Originalgröße) | ca. **1,4-fach**: Schrift, Symbole und Abstände passend zur Bildschirmhöhe |
| Getestet mit | Version 1.9, Android 17, dunkles Design | Version 1.9, Android 17, dunkles Design |

**So entscheidet die App (`render()` in `MainActivity.java`):**

- **Schmal (unter 700 dp Breite) = Handy:** 2 Spalten, keine Vergrößerung. Auf dem S24 FE hat jede Kachel nur etwa 157 dp Höhe. Deshalb ist die Beschreibung einzeilig, das Symbol 36 dp groß und die Innenabstände sind knapp.
- **Breit (ab 700 dp Breite) = Tablet:** 4 Spalten. Zusätzlich wird alles mit dem Faktor `Bildschirmhöhe in dp ÷ 640` vergrößert, mindestens 1-fach und höchstens 1,45-fach (Variable `zoom`). Die Beschreibung darf zweizeilig sein.
- **Die Kacheln teilen sich die freie Höhe gleichmäßig.** Andere Geräte bekommen dadurch automatisch eine passende Aufteilung. Wird es zu eng, etwa bei sehr großer Systemschrift oder einem kleinen Handy, lässt sich die Seite scrollen, statt dass etwas abgeschnitten wird.
- Hell- und Dunkelmodus folgen der Systemeinstellung (Farben in `res/values` bzw. `res/values-night`).

**Für ein anderes Gerät anpassen:** Die Grenze zwischen Handy und Tablet steht in `render()` (`screenWidthDp >= 700`), die Vergrößerung direkt darunter (`zoom`), die Kachelgrößen in `makeTile()` und die Spaltenzahl in `makeTileGrid()` (`cols`).

## Bedienung

- **Alles auf einer Seite:** Die Kacheln teilen sich die freie Bildschirmhöhe. Auf dem Handy stehen sie in 2 Spalten, auf dem Tablet (Breite ab 700 dp) in 4 Spalten. Auf dem Tablet werden Schrift, Symbole und Abstände passend zur Bildschirmhöhe vergrößert (Tab S10 FE quer: etwa 1,4-fach), damit die großen Kacheln gut gefüllt sind. Nur wenn die Kacheln zu klein würden (z. B. bei sehr großer Systemschrift), lässt sich die Seite scrollen.
- **Kachel antippen:** zur Update-Seite springen.
- **Ampel auf einer Kachel antippen:** ausführlicher Stand, bei den Stores mit der Liste der Apps, die ein Update haben. Mit „Neu prüfen“ wird sofort neu abgefragt.
- **⟳ oben rechts:** alle Ampeln neu prüfen.
- **⋮ oben rechts (Menü):** Geräteinformationen, Geräteinfos teilen, alle Ampeln neu prüfen, nach einer neuen Version von System Update suchen, Galaxy Store: Sprung zu den Updates einstellen, Hinweis.
- Die Ampeln werden beim Start automatisch geprüft, danach höchstens alle 15 Minuten. Nach einem Besuch im Galaxy Store oder in Droid-ify wird bei der Rückkehr sofort neu geprüft.

## Droid-ify nachinstallieren

Für die Updates freier Apps aus F-Droid-Quellen nutzt System Update die App **Droid-ify** (`com.looker.droidify`).

**Was ist Droid-ify?** Ein kostenloser App-Store für freie Apps, ähnlich wie der Google Play Store. Er holt seine Apps aus F-Droid und anderen Open-Source-Quellen. Was man davon hat:

- quelloffene Apps, deren Programmcode jeder prüfen kann
- keine Werbung und meist keine Datensammelei (Tracking)
- kein Google-Konto nötig
- Apps, die es im Play Store gar nicht gibt
- Updates für all diese Apps an einer Stelle

**Warum System Update es braucht:** Die Kachel Droid-ify zeigt per Ampel, ob es für die freien Apps Updates gibt, und ein Tipp öffnet direkt die Update-Ansicht von Droid-ify. Genau diese Erklärung steht auch im Hinweis, den die App anzeigt.

- **Beim Start** prüft die App, ob Droid-ify oder ein anderer F-Droid-Client (F-Droid, F-Droid Basic) installiert ist.
- **Fehlt er,** erscheint der Hinweis „Droid-ify wird benötigt“ mit drei Möglichkeiten:
  - **Installieren:** Die App lädt die aktuelle Droid-ify-Version herunter und übergibt sie dem Android-Installer. Android fragt dann nach deiner Genehmigung, beim ersten Mal auch, ob System Update Apps installieren darf.
  - **Später:** Beim nächsten Start der App wird wieder gefragt.
  - **Nicht mehr fragen:** Der Hinweis kommt nicht mehr.
- Nach dem Tipp auf „Installieren“ zeigt die Kachel „Wird installiert …“, bis Android die Installation fertig meldet. Ein zweiter Tipp startet keinen zweiten Download. Sobald Android „installiert“ meldet, zeigt die Kachel die Droid-ify-Version, und die Ampel prüft sofort die Updates.
- Über das **Menü ⋮ → „Droid-ify installieren“** geht das jederzeit von Hand, solange Droid-ify fehlt.
- **Herkunft der Datei:** zuerst das offizielle F-Droid-Archiv (`f-droid.org/repo/com.looker.droidify_<Version>.apk`, die Version kommt von der F-Droid-Paket-Schnittstelle). Ist das nicht erreichbar, kommt sie aus den GitHub-Releases des Droid-ify-Projekts (`github.com/Droid-ify/client`).
- Code: `maybeOfferDroidify()` und `installDroidify()` in `MainActivity.java`, `findDroidifyApk()` und `downloadAndInstallApk()` in `SelfUpdater.java`.

## Wie die Ampeln entscheiden

**Galaxy Store und Droid-ify / F-Droid:** grün = alle Apps aktuell, gelb = 1–2 Updates, rot = 3 oder mehr, grau = Prüfung nicht möglich (z. B. kein Internet).

- *Galaxy Store:* Geprüft werden (1) alle Apps, die über den Galaxy Store installiert wurden oder für die Android ihn als Update-Zuständigen eingetragen hat (ab Android 14), (2) alle vorinstallierten Samsung-Apps (`com.samsung.*`, `com.sec.*`) und (3) alle vorinstallierten Apps mit Startsymbol, also auch Partner-Apps wie Microsoft, Netflix oder Facebook, die Samsung über den Galaxy Store aktualisiert. Jede App wird einzeln bei Samsungs Update-Schnittstelle abgefragt, mit Gerätemodell, Android-Version, Mobilfunk-Ländercode (MCC/MNC) und Samsung-Ländercode (CSC, z. B. „DBT“ für Deutschland), genau wie Samsungs eigene Apps es tun. Als Update zählt die Antwort `resultCode 2` oder eine höhere Versionsnummer als die installierte. Das ist keine offiziell dokumentierte Schnittstelle von Samsung. Tippt man die Ampel an, steht dort auch, wie viele Apps geprüft wurden, wie viele Antworten kamen und welcher Ländercode verwendet wurde.
- *Deaktivierte und entfernte Apps zählen nicht:* Apps, die in den Einstellungen deaktiviert oder mit Werkzeugen wie **Canta** bzw. per ADB (`pm uninstall --user 0`) für den Benutzer entfernt wurden, prüft die App nicht. Für sie werden also keine Updates gemeldet, auch wenn der Store welche hätte (Beispiel: Samsung AR-Emoji/Avatar und Kids).
- *Ausblendliste:* Tippt man die Ampel an, gibt es neben „Neu prüfen“ den Knopf **„Ausblenden …“**. Dort hakt man Apps ab, deren Updates nicht gemeldet werden sollen, etwa Reste von Apps, die mit Canta entfernt wurden und für Android noch als installiert gelten (Beispiel: Galaxy-Avatar und Samsung Kids-Installationsprogramm). Ausgeblendete Apps zählen für die Ampel nicht. Im Fenster stehen sie unter „Ausgeblendet“. Haken entfernen meldet sie wieder. Die Liste gilt für alle Stores und bleibt gespeichert.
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
docs/                          Screenshots für diese README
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
| `f-droid.org/repo/…` / `github.com/Droid-ify/client` | Droid-ify herunterladen, wenn es fehlt |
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
| 1.13 | 12.12.2026 | Ausblendliste: Apps, deren Updates man nicht sehen will, lassen sich im Ampel-Fenster mit „Ausblenden …“ abhaken. Anlass: Galaxy-Avatar und Samsung Kids-Installationsprogramm blieben nach dem Entfernen mit Canta für Android aktiv und wurden weiter gemeldet. Getestet auf Galaxy S24 FE |
| 1.12 | 12.12.2026 | Deaktivierte oder mit Canta entfernte Apps werden bei der Update-Prüfung übersprungen. Galaxy Store: Updates werden zuverlässiger erkannt. Der Samsung-Ländercode (CSC) wird mitgeschickt, vorinstallierte Partner-Apps und Apps mit dem Galaxy Store als Update-Zuständigem werden mitgeprüft, und eine höhere Versionsnummer zählt ebenfalls als Update. Beim Antippen der Ampel steht, wie viele Apps geprüft wurden. Anlass: Auf einem älteren Samsung-Handy wurden zwei vorhandene Galaxy-Store-Updates nicht angezeigt. Getestet auf Galaxy S24 FE |
| 1.11 | 12.12.2026 | Feste Anordnung der Kacheln: Plätze verschieben sich nicht mehr, wenn eine App fehlt. Die Droid-ify-Kachel bleibt mit „Installieren ›“ stehen, und die Geräteinfos sind immer unten rechts. Behoben: Nach der Installation von Droid-ify blieb die Kachel auf „Nicht installiert“ (man musste zweimal installieren), und die Ampel stand auf „Nicht geprüft“. Getestet auf Galaxy S24 FE |
| 1.10 | 12.12.2026 | Beim Start prüfen, ob Droid-ify installiert ist, und anbieten, es nachzuinstallieren (auch über das Menü), mit Erklärung, was Droid-ify ist und wozu es dient. Getestet auf Galaxy S24 FE (deinstallieren und über den Hinweis neu installieren) |
| 1.9 | 12.12.2026 | Neue kompakte Oberfläche ohne Scrollen: Kacheln in 2 Spalten (Handy) bzw. 4 Spalten (Tablet), Geräteinfos nur noch per Kachel/Menü, Extras im Menü ⋮, Knopf „Details“ heißt jetzt „App Info“, einheitliche Symbole, kurze Beschreibung auf jeder Kachel, Ampel auch für System-Update und Play-Systemupdate, auf dem Tablet alles ca. 1,4-fach vergrößert. Getestet auf Galaxy S24 FE und Galaxy Tab S10 FE |
| 1.8 | 11.12.2026 | Ampel für Google Play-Dienste und WebView, Selbst-Update über GitHub (Aktualisieren/Überspringen), Programmversion im Kopf |
| 1.7 | 09.12.2026 | Versionen numerisch vergleichen, keine falschen Droid-ify-Updates mehr wegen ABI-Versionsnummern |
| 1.6 | 09.12.2026 | Ampel für App-Updates in Galaxy Store und Droid-ify |
| 1.5 | 09.12.2026 | Droid-ify: Sprung direkt zu den Updates |
| 1.4 | 09.12.2026 | F-Droid-Bereich, Galaxy-Store-Einstellung unter „Erweitert“ |
| 1.3 | 09.12.2026 | Galaxy Store: Shortcut „Updates“ auslesen, Methode wählbar |
| 1.2 | 09.12.2026 | Galaxy Store: Update-Liste und Details |
| 1.1 | 09.12.2026 | Google Play-Dienste und WebView, fester Signaturschlüssel |
| 1.0 | 09.12.2026 | Erste Version: Sicherheitspatch-Ampel, Geräteinfos, Sprünge zu System-, Play-System- und Play-Store-Updates |
