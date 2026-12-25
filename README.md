# Update-Cockpit – Android-App

**Deutsch** · [English](README.en.md)

*Bis Version 1.31.0 hieß die App „System Update“.*

Eine kleine Android-App, die auf einen Blick zeigt, wie aktuell das Gerät und seine wichtigsten Komponenten sind. Mit einem Tipp bringt sie dich direkt zur passenden Update-Seite.

Entwickelt und angepasst für das **Samsung Galaxy S24 FE** (Hochformat) und das **Samsung Galaxy Tab S10 FE** (Querformat). Sie läuft aber auf jedem Android-Gerät ab Android 8 (siehe [Geräte und Bildschirmanpassung](#geräte-und-bildschirmanpassung)).

**Sprache:** Die App ist deutsch, wenn die Systemsprache Deutsch ist, sonst englisch. Im Menü ⋮ lässt sich auf die jeweils andere Sprache umschalten.

| Galaxy S24 FE (Hochformat) | Galaxy Tab S10 FE (Querformat) |
|---|---|
| <img src="docs/screenshot-s24fe.jpg" width="260" alt="Update-Cockpit auf dem Galaxy S24 FE"> | <img src="docs/screenshot-tab-s10fe.jpg" width="560" alt="Update-Cockpit auf dem Galaxy Tab S10 FE"> |

> **Wichtig:** Die App installiert keine System- oder App-Updates selbst. Das dürfen nur der Hersteller bzw. die App-Stores. Sie zeigt den Stand an, warnt per Ampel und öffnet die richtige Seite. Nur sich selbst kann sie aktualisieren (siehe „Selbst-Update“).

---

## Inhalt

1. [Was die App kann](#was-die-app-kann)
2. [Geräte und Bildschirmanpassung](#geräte-und-bildschirmanpassung)
3. [Bedienung](#bedienung)
4. [Droid-ify nachinstallieren](#droid-ify-nachinstallieren)
5. [Wie die Ampeln entscheiden](#wie-die-ampeln-entscheiden)
6. [Installieren und Aktualisieren](#installieren-und-aktualisieren)
10. [Externe Dienste, die abgefragt werden](#externe-dienste-die-abgefragt-werden)
11. [Bekannte Grenzen](#bekannte-grenzen)
12. [Versionsgeschichte](#versionsgeschichte)

---

## Was die App kann

| Kachel | Zeigt | Antippen öffnet | Ampel |
|---|---|---|---|
| **Große Ampel oben** | Alter des Android-Sicherheitspatches | Infofenster „Sicherheitsupdates“: letztes Update mit Datum und Alter, Samsung-Rhythmus, voraussichtlich nächstes Update („in etwa X Tagen“ bzw. „seit X Tagen überfällig“), Restlaufzeit laut Samsungs Supportzusage und Knopf „Nach Updates suchen“ | grün ≤ 60 Tage, gelb ≤ 120 Tage, rot älter |
| **Zeile unten in der großen Ampel** *(wenn Droid-ify/F-Droid installiert)* | Wann die Paketquellen zuletzt abgefragt wurden und wann frühestens wieder. Ist IzzyOnDroid nicht erreichbar oder gesperrt, wird die Zeile gelb und nennt den Grund und den nächsten Versuch | Erklärung zur Abfrage der Paketquellen | gelb bei Fehler |
| **System-Update** | Datum des Sicherheitspatches | Software-Update des Herstellers | ja: Alter des Patches (wie oben) |
| **Play-Systemupdate** | Stand des Google Play-Systemupdates | die Seite in den Einstellungen | ja: Alter des Stands, grün ≤ 60, gelb ≤ 120 Tage, rot älter |
| **Play Store** | – | „Apps verwalten“ mit den App-Updates | – (technisch nicht möglich, siehe unten), Leiste „Updates öffnen“ |
| **Play-Dienste** | Version der Google Play-Dienste | Play-Store-Seite der Play-Dienste | ja |
| **WebView** | Version von Android System WebView | Play-Store-Seite der WebView | ja |
| **Galaxy Store** *(nur Samsung)* | Version | direkt die Update-Liste im Galaxy Store | ja: Anzahl der App-Updates |
| **Droid-ify / F-Droid** *(wenn installiert)* | Version | direkt die Update-Ansicht | ja: Anzahl der App-Updates |
| **Geräteinfos** | Hersteller und Modell | Fenster mit allen Gerätedaten (teilen möglich) | – (Leiste „Anzeigen“) |

**Feste Anordnung:** Die Kacheln stehen immer an denselben Plätzen (Handy: 4 Reihen × 2, Tablet: 2 Reihen × 4): System-Update, Play-Systemupdate, Play Store, Play-Dienste, WebView, Galaxy Store, Droid-ify, Geräteinfos. Fehlt Droid-ify, bleibt seine Kachel stehen und zeigt „Nicht installiert“ mit „Installieren ›“. Ein Tipp lädt es direkt herunter. Ist statt Droid-ify die App F-Droid installiert, steht F-Droid auf diesem Platz. Fehlt der Galaxy Store (Geräte, die nicht von Samsung sind), bleibt sein Platz leer. Die Geräteinfos stehen dadurch immer unten rechts.

Jede Kachel ist gleich aufgebaut: Symbol, Name, Version, eine kurze Beschreibung und unten eine Leiste (Ampel oder Hinweis). Antippen einer farbigen Leiste zeigt Einzelheiten (bei System-Update und Play-Systemupdate seit 1.34.0). Auf jeder Kachel einer App gibt es oben rechts den Knopf **„App Info“**. Er öffnet die App-Info-Seite in den Android-Einstellungen (Speicher, Berechtigungen, Updates deinstallieren …).

## Geräte und Bildschirmanpassung

Ziel der Oberfläche: **alles auf einer Seite, ohne Scrollen**. Die App baut ihre Oberfläche im Code auf und richtet sich nach der Bildschirmbreite.

| | Galaxy S24 FE | Galaxy Tab S10 FE |
|---|---|---|
| Modellnummer (getestet) | SM-S721B | SM-X526B |
| Bildschirm | 6,7 Zoll, 2340 × 1080 Pixel, 385 ppi | 10,9 Zoll, 2304 × 1440 Pixel, 249 ppi |
| Ausrichtung | Hochformat | Querformat (Hochformat geht auch) |
| Layout | Kacheln in **2 Spalten** (4 Reihen); quer gedreht kompakt in 4 Spalten (siehe unten) | Kacheln in **4 Spalten** (2 Reihen): oben System-Update, Play-Systemupdate, Play Store, Geräteinfos; unten Play-Dienste, WebView, Galaxy Store, Droid-ify |
| Vergrößerung | 1-fach (Originalgröße) | ca. **1,4-fach**: Schrift, Symbole und Abstände passend zur Bildschirmhöhe |
| Getestet mit | Version 1.9, Android 17, dunkles Design | Version 1.9, Android 17, dunkles Design |

**So entscheidet die App:**

- **Schmal (unter 700 dp Breite) = Handy:** 2 Spalten, keine Vergrößerung. Auf dem S24 FE hat jede Kachel nur etwa 157 dp Höhe. Deshalb ist die Beschreibung einzeilig, das Symbol 36 dp groß und die Innenabstände sind knapp.
- **Breit (ab 700 dp Breite) = Tablet:** 4 Spalten. Zusätzlich wird alles mit dem Faktor `Bildschirmhöhe in dp ÷ 640` vergrößert, mindestens 1-fach und höchstens 1,45-fach (Variable `zoom`). Die Beschreibung darf zweizeilig sein.
- **Die Kacheln teilen sich die freie Höhe gleichmäßig.** Andere Geräte bekommen dadurch automatisch eine passende Aufteilung. Wird es zu eng, etwa bei sehr großer Systemschrift oder einem kleinen Handy, lässt sich die Seite scrollen, statt dass etwas abgeschnitten wird.
- **Handy quer (breit, aber weniger als 480 dp hoch):** 4 Spalten wie am Tablet, aber kompakt (Variable `flat`): Name und Version in einer Zeile, Ampel zweizeilig plus Quellenzeile, in den Kacheln Symbol und Name nebeneinander, darunter Stand und „App Info“, keine Beschreibung. Anlass: Auf dem S24 FE quer passte die zweite Kachelreihe nicht auf die Seite.
- Hell- und Dunkelmodus folgen der Systemeinstellung (Farben in `res/values` bzw. `res/values-night`).

## Bedienung

- **Alles auf einer Seite:** Die Kacheln teilen sich die freie Bildschirmhöhe. Auf dem Handy stehen sie in 2 Spalten, auf dem Tablet (Breite ab 700 dp) in 4 Spalten. Auf dem Tablet werden Schrift, Symbole und Abstände passend zur Bildschirmhöhe vergrößert (Tab S10 FE quer: etwa 1,4-fach), damit die großen Kacheln gut gefüllt sind. Nur wenn die Kacheln zu klein würden (z. B. bei sehr großer Systemschrift), lässt sich die Seite scrollen.
- **Kachel antippen:** zur Update-Seite springen.
- **Ampel auf einer Kachel antippen:** ausführlicher Stand, bei den Stores mit der Liste der Apps, die ein Update haben. Mit „Neu prüfen“ wird sofort neu abgefragt.
- **⟳ oben rechts:** alle Ampeln neu prüfen und nach einer neuen Version von Update-Cockpit suchen.
- **⋮ oben rechts (Menü):** Geräteinformationen, Geräteinfos teilen, alle Ampeln neu prüfen, nach einer neuen Version von Update-Cockpit suchen, Galaxy Store: Sprung zu den Updates einstellen, **Testversionen erhalten** (Schalter), **Hilfe** (öffnet diese Anleitung auf GitHub im Browser), Hinweis, **Sprache umschalten** (Deutsch ↔ Englisch, beschriftet in der Zielsprache: „Switch to English“ bzw. „Auf Deutsch umstellen“), Copyright (öffnet www.schinfo.de).
- Die Ampeln werden beim Start automatisch geprüft, danach höchstens alle 15 Minuten. Nach einem Besuch im Galaxy Store oder in Droid-ify wird bei der Rückkehr sofort neu geprüft.

## Droid-ify nachinstallieren

Für die Updates freier Apps aus F-Droid-Quellen nutzt Update-Cockpit die App **Droid-ify** (`com.looker.droidify`).

**Was ist Droid-ify?** Ein kostenloser App-Store für freie Apps, ähnlich wie der Google Play Store. Er holt seine Apps aus F-Droid und anderen Open-Source-Quellen. Was man davon hat:

- quelloffene Apps, deren Programmcode jeder prüfen kann
- keine Werbung und meist keine Datensammelei (Tracking)
- kein Google-Konto nötig
- Apps, die es im Play Store gar nicht gibt
- Updates für all diese Apps an einer Stelle

**Warum Update-Cockpit es braucht:** Die Kachel Droid-ify zeigt per Ampel, ob es für die freien Apps Updates gibt, und ein Tipp öffnet direkt die Update-Ansicht von Droid-ify. Genau diese Erklärung steht auch im Hinweis, den die App anzeigt.

- **Beim Start** prüft die App, ob Droid-ify oder ein anderer F-Droid-Client (F-Droid, F-Droid Basic) installiert ist.
- **Fehlt er,** erscheint der Hinweis „Droid-ify wird benötigt“ mit drei Möglichkeiten:
  - **Installieren:** Die App lädt die aktuelle Droid-ify-Version herunter und übergibt sie dem Android-Installer. Android fragt dann nach deiner Genehmigung, beim ersten Mal auch, ob Update-Cockpit Apps installieren darf.
  - **Später:** Beim nächsten Start der App wird wieder gefragt.
  - **Nicht mehr fragen:** Der Hinweis kommt nicht mehr.
- Nach dem Tipp auf „Installieren“ zeigt die Kachel „Wird installiert …“, bis Android die Installation fertig meldet. Ein zweiter Tipp startet keinen zweiten Download. Sobald Android „installiert“ meldet, zeigt die Kachel die Droid-ify-Version, und die Ampel prüft sofort die Updates.
- Über das **Menü ⋮ → „Droid-ify installieren“** geht das jederzeit von Hand, solange Droid-ify fehlt.
- **Herkunft der Datei:** zuerst das offizielle F-Droid-Archiv (`f-droid.org/repo/com.looker.droidify_<Version>.apk`, die Version kommt von der F-Droid-Paket-Schnittstelle). Ist das nicht erreichbar, kommt sie aus den GitHub-Releases des Droid-ify-Projekts (`github.com/Droid-ify/client`).

## Wie die Ampeln entscheiden

### Woher weiß die App, was „aktuell“ ist?

Nur ein Teil der Ampeln beruht auf dem Alter. Wo es eine Quelle mit echten Versionsnummern gibt, wird damit verglichen:

| Kachel | Vergleich mit | Art |
|---|---|---|
| **Galaxy Store** | Samsungs Update-Schnittstelle, für jede App einzeln, mit Modell, Android-Version und Ländercode (CSC). Apps anderer Anbieter: Version auf der Galaxy-Store-Webseite | Versionsvergleich, bei Samsung-Apps passend zum Gerät |
| **Droid-ify / F-Droid** | Paketlisten von f-droid.org und IzzyOnDroid | Versionsvergleich |
| **WebView** | Googles Chrome-Versionsliste mit dem Anteil der Geräte, die eine Version schon bekommen | Versionsvergleich, aber nicht gerätegenau |
| **Play-Dienste** | Googles Versionshinweise („Google System Release Notes“) mit Version und Datum | Versionsvergleich plus Wartefrist, nicht gerätegenau |
| **System-Update, große Ampel** | Alter des Sicherheitspatches, gemessen an Samsungs Update-Rhythmus für das Gerät. Zusätzlich Samsungs Firmware-Server für Modell und Region, außerdem für dasselbe Modell in anderen Regionen (Korea und einige Länder) | Ampelfarbe: Schätzung nach Alter. Hinweis auf neue Firmware: Versionsvergleich, bei anderen Regionen Patch-Monat |
| **Play-Systemupdate** | nur das Datum des installierten Stands | reine Schätzung nach Alter |

**Play-Dienste genauer:** Eine öffentliche Schnittstelle, die einer fremden App sagt, ob es für genau dieses Gerät etwas Neueres gibt, bietet Google nicht. Die App behauptet das auch nicht. So geht sie vor:

- Verglichen werden nur die ersten beiden Stellen, bei 26.49.65 also **26.49**. Die Varianten je nach Gerät, Prozessor und Android-Version spielen dadurch keine Rolle.
- **„Aktuell“:** Installiert ist mindestens die neueste Version aus Googles Versionshinweisen.
- **„Verteilung gestartet“ (System-Update, seit 1.34.0):** Samsungs Firmware-Server nennt für dein Modell in einer anderen Region (z. B. Korea, wo Samsung meist zuerst verteilt) eine Firmware mit neuerem Patch-Monat, für deine Region aber noch nicht. Das Update dürfte in Kürze folgen. Die Ampelfarbe ändert sich dadurch nicht. Beim Antippen der Leiste oder der großen Ampel steht „in deiner Region noch nicht“ und die Firmware unter „Andere Region“.
- **„Neue Version unterwegs“ (grün):** Google hat eine neuere Version veröffentlicht, verteilt sie aber gestaffelt. Ob das eigene Gerät schon dran ist, zeigt nur der Play Store.
- **„Update verfügbar“ (rot):** Es fehlt sogar eine Version, die Google schon vor mindestens 35 Tagen veröffentlicht hat. Die 35 Tage sind ein Erfahrungswert, keine Angabe von Google.

**Galaxy Store genauer:** Auch Samsung verteilt manche Updates gestaffelt, und die normale Abfrage nennt dann noch die alte Version. Deshalb fragt die App höchstens einmal am Tag zusätzlich mit zufälligen Gerätekennungen nach. Treffer stehen beim Antippen der Ampel unter „Wird gerade verteilt“, die Farbe ändert sich dadurch nicht. Ist sonst alles aktuell, zeigt die Leiste z. B. „2 Updates unterwegs“ statt „Alle aktuell“ (seit 1.34.1). Die Schnittstelle ist von Samsung nicht offiziell dokumentiert. Ganz frische Verteilungen können durchrutschen, und einige Apps lässt Samsung so nicht abfragen.

### Die Ampeln im Einzelnen

**Große Ampel oben (Android-Sicherheitsupdate):** Auf Samsung-Geräten richtet sich die Ampel nach dem offiziellen Update-Rhythmus des Geräts. Den liest die App aus Samsungs eigener Liste auf [security.samsungmobile.com](https://security.samsungmobile.com/workScope.smsb), dort sind alle Geräte nach monatlichen, vierteljährlichen und halbjährlichen Sicherheitsupdates sortiert:

| Rhythmus laut Samsung | grün bis | gelb bis | danach |
|---|---|---|---|
| monatlich (z. B. Galaxy S24 FE) | 45 Tage | 75 Tage | rot |
| vierteljährlich (z. B. Galaxy Tab S10 FE) | 105 Tage | 135 Tage | rot |
| halbjährlich | 200 Tage | 240 Tage | rot |
| unbekannt / kein Samsung-Gerät | 60 Tage | 120 Tage | rot |

- **Gerät nicht mehr in Samsungs Listen:** Steht der Verkaufsname (bestätigt über Googles offizielle Geräteliste) in keiner von Samsungs Update-Listen, zeigt die Ampel sofort „Keine regelmäßigen Updates mehr – Samsung führt dein Gerät nicht mehr in seinen Update-Listen“ und das Datum des letzten Sicherheitsupdates. Gelb, solange dieses Update höchstens 120 Tage alt ist, danach rot. Seit 1.21; vorher stand bei frischem Patch nur „Update bald fällig“. Anlass: Galaxy A23 5G (SM-A236B), Stand Dezember 2026 auf Samsungs Seite nicht mehr gelistet, letztes Update September 2026. Hinweis: Samsungs Seite nennt zwar halbjährliche Updates, führt aber keine halbjährliche Liste.
- **Antippen der großen Ampel** öffnet das Fenster „Sicherheitsupdates“. Das voraussichtlich nächste Update ist eine Schätzung: Datum des letzten Patches plus Samsung-Rhythmus (monatlich 30, vierteljährlich 91, halbjährlich 182 Tage). Ist der Termin vorbei, steht dort „seit X Tagen überfällig“. Samsung nennt keine festen Termine, und Updates kommen oft erst ein bis drei Wochen nach dem Monatsersten. Bei unbekanntem Rhythmus wird nichts geschätzt. Die Ampel selbst bleibt dabei so kompakt wie bisher.
- **Installationsdatum:** Android nennt nur die Patch-Ebene (z. B. 5. November), nicht den Tag, an dem das Update installiert wurde (z. B. 25. November). Deshalb prüft die App nach jedem Neustart und bei jedem Öffnen die Patch-Ebene. Hat sie sich geändert, merkt sie sich diesen Tag als Installationsdatum. Für die aktuell installierte Patch-Ebene lässt sich das Datum im Fenster „Sicherheitsupdates“ über den Knopf **„Installationsdatum“** selbst eintragen oder ändern. Das Datum wird nur auf dem jeweiligen Gerät gespeichert, Handy und Tablet haben also jeweils ihr eigenes. „Nächstes Update“ und „überfällig“ werden ab dem Installationsdatum gerechnet, ohne Datum ab der Patch-Ebene.
- **Die dritte Zeile** zeigt den Rhythmus, die One-UI-Version und die Android-Version, z. B. „Samsung-Updates monatlich · One UI 9.0 · Android 17“. Mehr steht in den Geräteinfos (Verkaufsname, One UI, Update-Rhythmus mit Quelle und Stand).
- **Nur offizielle Quellen:** Samsung listet Geräte nur mit Verkaufsnamen („Galaxy S24 FE“), nicht mit Modellnummer („SM-S721B“). Den Verkaufsnamen nimmt die App aus dem Gerätenamen in den Einstellungen, auch in Kurzform: Aus „S24 FE“ wird „Galaxy S24 FE“. Wurde der Name ganz anders umbenannt, schlägt sie ihn einmalig in Googles offizieller Geräteliste nach (`storage.googleapis.com/play_public/supported_devices.csv`). Daten von Drittseiten werden bewusst nicht verwendet.
- **Restlaufzeit** (seit 1.31.0): Das Fenster „Sicherheitsupdates“ zeigt außerdem, wie viele große Updates (Android und One UI) noch kommen und bis zu welcher Android-Version, bis wann es Sicherheitsupdates gibt (mit verbleibender Zeit), bis wann monatlich und ab wann vierteljährlich, und ab wann nur noch Sicherheitsupdates kommen. Samsung bietet das nicht zum Auslesen an. Die Zusagen sind deshalb in der App hinterlegt (`SupportPlan.java`): aus Samsungs Übersicht für die Enterprise Edition (Stand 10/2026) und für das Galaxy A16 aus Samsungs Pressemitteilung (6 große Updates, 6 Jahre Sicherheitsupdates). Das Jahr der letzten großen Version ist geschätzt (eine pro Jahr). Für Modelle, die dort fehlen, steht „keine Supportzusage hinterlegt“. Neue Modelle müssen von Hand nachgetragen werden.
- Klappt die Zuordnung nicht, steht in den Geräteinfos unter „Samsung-Update-Rhythmus“ ein Hinweis mit dem Grund (z. B. welche Namen gesucht wurden und welche Listen gefunden wurden).
- Samsungs Liste wird höchstens einmal pro Woche geladen. ⟳ oben rechts lädt sie sofort neu.

**Galaxy Store und Droid-ify / F-Droid:** grün = alle Apps aktuell, gelb = 1–2 Updates, rot = 3 oder mehr, grau = Prüfung nicht möglich (z. B. kein Internet).

- *Galaxy Store:* Geprüft werden (1) alle Apps, die über den Galaxy Store installiert wurden oder für die Android ihn als Update-Zuständigen eingetragen hat (ab Android 14), (2) alle vorinstallierten Samsung-Apps (`com.samsung.*`, `com.sec.*`, `com.osp.*` = Samsung Account) und (3) alle vorinstallierten Apps mit Startsymbol, also auch Partner-Apps wie Microsoft, Netflix oder Facebook, die Samsung über den Galaxy Store aktualisiert. Jede App wird einzeln bei Samsungs Update-Schnittstelle abgefragt, mit Gerätemodell, Android-Version, Mobilfunk-Ländercode (MCC/MNC) und Samsung-Ländercode (CSC, z. B. „DBT“ für Deutschland), genau wie Samsungs eigene Apps es tun. Apps anderer Anbieter kennt diese Schnittstelle nicht („not approved as stub“). Für sie fragt die App die Version auf der Webseite des Galaxy Store ab (`galaxystore.samsung.com/api/detail/<Paketname>`) und vergleicht die Versionsnamen. Gefundene Versionen werden 1 Stunde gespeichert, „nicht im Store“ 3 Tage. Geprüft werden auch Module, die Good Lock installiert hat. Sie tragen den Zusatz „in Good Lock“, weil ihre Updates nur dort stehen. Gibt es nur solche Updates, zeigt die Ampel z. B. „2 in Good Lock“. Apps aus dem Play Store werden hier bewusst nicht geprüft, auch wenn der Galaxy Store für sie ein Update anzeigt (Beispiel: Wikipedia), denn aktualisieren soll der Store, aus dem die App stammt. Als Update zählt die Antwort `resultCode 2` oder eine höhere Versionsnummer als die installierte. Das ist keine offiziell dokumentierte Schnittstelle von Samsung. Tippt man die Ampel an, steht dort auch, wie viele Apps geprüft wurden, wie viele Antworten kamen und welcher Ländercode verwendet wurde.
- *Deaktivierte und entfernte Apps zählen nicht:* Apps, die in den Einstellungen deaktiviert oder mit Werkzeugen wie **Canta** bzw. per ADB (`pm uninstall --user 0`) für den Benutzer entfernt wurden, prüft die App nicht. Für sie werden also keine Updates gemeldet, auch wenn der Store welche hätte (Beispiel: Samsung AR-Emoji/Avatar und Kids).
- *Schonende Abfrage der Paketquellen:* IzzyOnDroid hatte die App wegen zu vieler Einzelanfragen vorübergehend gesperrt. Seitdem lädt die App von IzzyOnDroid nur noch einmal die komplette Paketliste (`apt.izzysoft.de/fdroid/repo/index-v1.json`, dieselbe Datei, die auch Droid-ify liest) und speichert eine kompakte Kopie **2 Stunden** lang. Danach fragt sie mit ETag nach, ob sich etwas geändert hat. Wenn nicht, wird nichts erneut heruntergeladen. Bei f-droid.org werden die Antworten pro App bis zu **4 Stunden** gespeichert. Vor jeder Prüfung fragt die App dort aber die kleine Datei `entry.json` ab: Gibt es eine neue Paketliste, holt sie alle Antworten sofort neu (seit 1.34.3). In der ersten Stunde nach einer neuen Liste gelten Antworten nur 15 Minuten, falls die Schnittstelle nachhinkt. Lehnt IzzyOnDroid ab oder sperrt, fragt die App dort 2 Stunden lang nicht erneut und lädt die Liste von einem Ersatzserver. Ist auch der nicht erreichbar, nutzt die App die gespeicherte Kopie bis zu **7 Tage** lang weiter. Höchstens 3 Anfragen laufen gleichzeitig, bei „zu viele Anfragen“ (HTTP 429), Serverfehlern oder Zeitüberschreitung wird bis zu zweimal wiederholt.
- *Ehrliche Anzeige bei Serverproblemen:* Bleibt eine App trotzdem ungeprüft, zeigt die Ampel grau „Nicht alle prüfbar“ statt „Alle aktuell“. Im Fenster steht dann, welche Apps betroffen sind.
- *Ausblendliste (nur Galaxy Store):* Tippt man die Galaxy-Store-Ampel an, gibt es neben „Neu prüfen“ den Knopf **„Ausblenden …“**. Dort hakt man Apps ab, deren Updates nicht gemeldet werden sollen, etwa Reste von Apps, die mit Canta entfernt wurden und für Android noch als installiert gelten (Beispiel: Galaxy-Avatar und Samsung Kids-Installationsprogramm). Ausgeblendete Apps zählen für die Ampel nicht. Im Fenster stehen sie unter „Ausgeblendet“. Haken entfernen meldet sie wieder. Die Liste bleibt gespeichert. Bei Droid-ify / F-Droid gibt es den Knopf nicht (seit 1.33.2).
- *Droid-ify / F-Droid:* Geprüft werden alle selbst installierten Apps, die nicht aus dem Play Store, dem Galaxy Store oder einem anderen Hersteller-Store stammen. Android trägt Droid-ify nämlich nicht immer als Installationsquelle ein, etwa bei Installation über Shizuku oder Root oder wenn eine App früher mit F-Droid oder direkt von GitHub installiert wurde. Droid-ify zeigt für diese Apps trotzdem Updates an. Jede App wird bei den Paket-Schnittstellen von f-droid.org und IzzyOnDroid abgefragt, Apps, die es dort nicht gibt, fallen von selbst heraus. Dabei werden auch prozessor-spezifische Versionsnummern (ABI) berücksichtigt, damit keine falschen Updates gemeldet werden. Versionen mit anderer Signatur als die installierte App zählen nicht als Update, weil Android sie nicht darüber installiert (seit 1.34.3). Beim Antippen der Ampel stehen sie getrennt. Bei f-droid.org liest die App die Signatur aus dem Ende der APK, ohne sie ganz zu laden. Lässt sie sich nicht feststellen, wird das Update gemeldet. Anlass für diese Erweiterung: WG Tunnel und SimpMusic hatten in Droid-ify Updates, die die App nicht gemeldet hat.

**Play-Dienste und WebView:** Die Play-Dienste sind [oben](#woher-weiß-die-app-was-aktuell-ist) erklärt. Bei WebView zählt die volle Versionsnummer, die Google an mindestens die Hälfte der Geräte verteilt. Ist die installierte älter, wird die Ampel rot. Ist sie mindestens so neu, aber Google verteilt schon eine noch neuere, steht dort grün „Neue Version unterwegs“. Nur wenn diese Quelle ausfällt, gelten ersatzweise Googles Versionshinweise mit 42 Tagen Wartefrist.

## Installieren und Aktualisieren

1. Unter [Releases](https://github.com/schinfo/UpdateCockpit/releases) die neueste **UpdateCockpit-<Build>.apk** herunterladen (z. B. `UpdateCockpit-110.apk`; bis 1.31.0 hieß sie `SystemUpdate-<Build>.apk`, bis 1.29 `SystemUpdate.apk`). Installationen bis 1.31.0 finden neue Versionen nicht mehr selbst: dort die APK einmal von Hand installieren.
2. Datei öffnen, „Installation aus dieser Quelle“ erlauben, **Installieren**.

**Selbst-Update:** Die App schaut beim Öffnen und bei jeder Rückkehr höchstens alle 30 Minuten auf GitHub nach einer neueren Version, beim Antippen von ⟳ sofort. Gibt es eine, erscheint oben ein Hinweis mit **Aktualisieren** und **Später**. „Später“ blendet genau diese Version aus, erst die nächste wird wieder angezeigt. Beim ersten Mal fragt Android, ob die App andere Apps installieren darf.

**Testversionen erhalten:** Im Menü ⋮ lässt sich umschalten, ob die App auch Testversionen (Vorabversionen von Testzweigen) zum Aktualisieren anbietet oder nur normale Versionen. Ohne Einstellung gilt: Ist gerade eine Testversion installiert, ist der Schalter an, sonst aus.

## Externe Dienste, die abgefragt werden

| Dienst | Wofür |
|---|---|
| `vas.samsungapps.com` (Samsung) | Gibt es für eine Samsung-App ein Update? |
| `fota-cloud-dn.ospserver.net` (Samsung) | Neueste Firmware für Modell und Region, dazu für dasselbe Modell in anderen Regionen (nur Samsung-Geräte, höchstens alle 6 Stunden) |
| `galaxystore.samsung.com/api/detail/…` (Samsung) | Version im Galaxy Store für Apps anderer Anbieter |
| `f-droid.org/api/v1/packages/…` | Neueste Version einer F-Droid-App |
| `f-droid.org/repo/entry.json` | Gibt es eine neue Paketliste? |
| `f-droid.org/repo/<Paket>_<Version>.apk` | Signatur einer neueren Version (nur ein kleiner Teil der Datei) |
| `f-droid.org/repo/…` / `github.com/Droid-ify/client` | Droid-ify herunterladen, wenn es fehlt |
| `apt.izzysoft.de/fdroid/repo/index-v1.json` | Paketliste von IzzyOnDroid (höchstens alle 2 Stunden, sonst nur ETag-Nachfrage) |
| `izzy.zw.is`, `izzy.binsky.dev` | Ersatzserver für die IzzyOnDroid-Paketliste, nur wenn IzzyOnDroid nicht antwortet |
| `support.google.com` (Versionshinweise) | Veröffentlichte Versionen der Play-Dienste und der WebView |
| `versionhistory.googleapis.com` | Veröffentlichte und ausgelieferte Chrome-/WebView-Versionen |
| `api.github.com` / `github.com` | Neue Version dieser App (Selbst-Update) |
| `security.samsungmobile.com` (Samsung) | Offizieller Update-Rhythmus des Geräts (nur Samsung-Geräte, höchstens wöchentlich) |
| `storage.googleapis.com/play_public/supported_devices.csv` (Google) | Verkaufsname zur Modellnummer, nur falls der Gerätename umbenannt wurde (einmalig) |

Es werden keine persönlichen Daten gesendet, nur Paketnamen, Versionsnummern, Gerätemodell, Android-Version und Ländercodes (Mobilfunk, Samsung). Wo Samsung eine Gerätekennung verlangt, schickt die App Zufallswerte.

## Bekannte Grenzen

- **Play Store:** Google bietet anderen Apps keine Möglichkeit, verfügbare App-Updates abzufragen. Deshalb gibt es dort keine Ampel, nur den Sprung zu „Apps verwalten“.
- **Play-Dienste, WebView, Play-Systemupdate:** Google sagt anderen Apps nicht, ob ein Update für genau dieses Gerät bereitsteht. Verbindlich ist nur der Play Store bzw. die Update-Seite in den Einstellungen. Einzelheiten unter [Woher weiß die App, was „aktuell“ ist?](#woher-weiß-die-app-was-aktuell-ist)
- **Galaxy-Store-Abfrage:** Die Samsung-Schnittstelle ist inoffiziell. Ändert Samsung sie, wird die Ampel grau („Nicht prüfbar“).
- **Sprünge in andere Apps:** Sie können sich durch Updates dieser Apps ändern. Dann landet man auf der Startseite statt bei den Updates. Beim Galaxy Store lässt sich das im Menü umstellen.

## Versionsgeschichte

**Tags und Releases** (seit 20.12.2026): dreistellig mit „v“. Eine Version mit neuer Funktion bekommt `vX.Y.0` (z. B. `v1.30.0`), nur Korrekturen oder Doku erhöhen die letzte Stelle (`v1.30.1`, `v1.30.2` …). Der `versionName` in `app/build.gradle` ist dieselbe Nummer ohne „v“. Tag und Release legt der Bau auf GitHub selbst an, der Release-Text ist die Zeile aus dieser Tabelle. Testversionen heißen `vX.Y.Z-test.<Build>`. Nachgetragen: `v1.29.0` (= Build 100). Ältere Releases heißen weiter `build-<Nummer>`.

| Version | Datum | Änderungen |
|---|---|---|
| 1.34.4 *(Build 126)* | 24.12.2026 | Korrektur: Die Galaxy-Store-Ampel prüft jetzt auch Samsung Account (`com.osp.app.signin`). Die System-App hat kein Startsymbol und einen anderen Paketnamen als die übrigen Samsung-Apps, deshalb wurde sie nie abgefragt. Anlass: Der Galaxy Store zeigte auf Galaxy S24 FE und Galaxy Tab S10 FE ein Update, die Ampel nicht. Getestet auf Galaxy S24 FE und Galaxy Tab S10 FE (Testversion Build 125): Update wird gemeldet. Die Play-Protect-Warnung wurde nicht geprüft |
| 1.34.3 *(Build 124)* | 24.12.2026 | Korrektur: Die Droid-ify-Ampel fragt f-droid.org sofort neu ab, wenn dort eine neue Paketliste erschienen ist. Vorher galten gespeicherte Antworten bis zu 4 Stunden, auch nach ⟳. Anlass: Droid-ify zeigte auf Galaxy S24 FE und Tablet mehrere Updates (z. B. Acode 1.13.11, SimpMusic 2.9.0), die Ampel „Alle aktuell“. Außerdem zählen Versionen mit anderer Signatur nicht mehr als Update, sie stehen beim Antippen getrennt (Anlass: Exodus 3.4.0, Testversion Build 122 zeigte 8 statt 7 Updates). Getestet auf Galaxy S24 FE und Galaxy Tab S10 FE (Testversion Build 123): je 7 Updates wie in Droid-ify, Exodus steht getrennt. Play Protect ist am Handy abgeschaltet, die Warnung wurde deshalb nicht geprüft |
| 1.34.2 | 21.12.2026 | Korrektur: In den Infofenstern (z. B. Geräteinfos) bekommen lange Werte ohne Leerzeichen wie Build-Nummer oder Kernel jetzt die Breite, die sie brauchen, die Bezeichnung links wird dafür schmaler. Vorher brachen sie in der schmalen rechten Spalte mitten im Wort um (bei der Build-Nummer rutschte die letzte Ziffer in die nächste Zeile). Build 119 (Wert in eigener Zeile) war ein erster Versuch und wurde verworfen, weil rechts die Seitenleiste liegt. Getestet auf Galaxy S24 FE (Testversion Build 120): Build-Nummer steht in einer Zeile |
| 1.34.1 | 21.12.2026 | Galaxy Store: Leiste zeigt „N Updates unterwegs“ (grün) statt „Alle aktuell“, wenn Samsung Updates gerade schrittweise verteilt. Vorher standen sie nur beim Antippen unter „Wird gerade verteilt“ und wurden leicht übersehen. Anlass: SmartThings 1.8.55.25 und Samsung Checkout 5.1.05.2 standen im Galaxy Store an, die Leiste zeigte „Alle aktuell“. Getestet auf Galaxy S24 FE (Testversion Build 117): Leiste zeigte grün „2 Updates unterwegs“, nach dem Aktualisieren im Galaxy Store wieder „Alle aktuell“. Galaxy-Avatar und Kids-Installationsprogramm bleiben ausgeblendet (vorinstalliert, im Galaxy Store nicht als App angeboten, Samsungs Schnittstelle meldet trotzdem ein Update) |
| 1.34.0 | 21.12.2026 | Kachel System-Update zeigt „Verteilung gestartet“, wenn Samsungs Firmware-Server für dasselbe Modell in einer anderen Region (Korea, dazu einige Länder) schon eine Firmware mit neuerem Patch-Monat nennt, für die eigene Region aber noch nicht. Beim Antippen steht sie unter „Andere Region“. Außerdem öffnet das Antippen der farbigen Leiste bei System-Update und Play-Systemupdate jetzt Infos wie bei den anderen Kacheln (System-Update: Fenster „Sicherheitsupdates“, Play-Systemupdate: Version, Stand, Alter), statt direkt in die Einstellungen zu springen. Anlass: Berichte über den Start des Dezember-Rollouts, während die App für Deutschland noch nichts zeigte. Testversion Build 114 auf Galaxy S24 FE: Hinweis kam, Text war aber abgeschnitten, deshalb kürzer. Getestet auf Galaxy S24 FE (Testversion Build 115): Hinweis und Infofenster passen. Installation nur mit Play-Protect-Scan, „Ohne Scannen installieren“ klappt nicht (liegt bei Google). Galaxy Tab S10 FE noch offen (nur vierteljährliche Updates) |
| 1.33.2 | 21.12.2026 | Korrektur: Der Knopf „Ausblenden …“ erscheint nur noch beim Galaxy Store. Vorher stand er auch beim Antippen der Droid-ify-Ampel (z. B. bei „Alle aktuell“), sobald irgendeine App ausgeblendet war. Getestet am Handy (Testversion Build 112). Keine Play-Protect-Warnung mehr, weil der Scan von Play Protect am Handy ausgeschaltet ist |
| 1.33.1 | 20.12.2026 | Korrektur: Nach dem Umschalten der Sprache werden alle Ampeln sofort neu geprüft. Vorher zeigten die Texte beim Antippen einer Ampel (z. B. „Alle aktuell“) noch die alte Sprache, bis man ⟳ tippte. Die alten Ergebnisse werden beim Umschalten verworfen (Ampel zeigt „Prüfe …“), und ein Ergebnis, das noch in der alten Sprache entstand, wird nicht übernommen, sondern neu geprüft. Erster Versuch (Testversion Build 109) prüfte nur neu: Bis das Ergebnis da war, zeigte die erste angetippte Ampel noch die alte Sprache. Getestet auf Galaxy S24 FE (Testversion Build 110): beide Richtungen, Ampel zeigt kurz „Checking …“, danach richtige Sprache. Keine Play-Protect-Warnung mehr, weil der Scan von Play Protect am Handy ausgeschaltet wurde (Play Store → Profilbild → Play Protect → Zahnrad) |
| 1.33.0 | 20.12.2026 | Englische Version: Die App ist deutsch, wenn die Systemsprache Deutsch ist, sonst englisch. Im Menü ⋮ lässt sich auf die andere Sprache umschalten („Switch to English“ bzw. „Auf Deutsch umstellen“), die Wahl bleibt gespeichert. Datumsangaben passend zur Sprache. Hilfe im Menü öffnet je nach Sprache die deutsche oder die neue englische Anleitung (`README.en.md`). Anlass: Der neue Name Update-Cockpit passt für beide Sprachen. Getestet auf Galaxy S24 FE (Testversion Build 107): Umschalten in beide Richtungen, Texte auf Englisch geprüft. Play-Protect-Warnung wie bei allen Builds seit 19.12.2026, bewusst trotzdem veröffentlicht. Galaxy Tab S10 FE und Galaxy A16 noch offen |
| 1.32.0 | 20.12.2026 | Neuer Name: **Update-Cockpit** (App) bzw. `UpdateCockpit` (APK `UpdateCockpit-<Build>.apk`, Repos `schinfo/UpdateCockpit` und `schinfo/UpdateCockpit-Code`). Anlass: „System Update“ ist in Suchmaschinen durch zweifelhafte Apps negativ belegt. Paket-ID `de.claude.systemupdate` bleibt, damit die neue Version über die alte installiert wird. Übergang: Jedes Release hängt zusätzlich `SystemUpdate-<Build>.apk` an (zuerst), damit Installationen bis 1.31.0 das Update finden; das alte Repo leitet GitHub weiter. Selbst-Update erkennt beide Dateinamen. Getestet auf Galaxy S24 FE (Testversion Build 105): die installierte Testversion fand Build 105 von selbst, App heißt danach Update-Cockpit. Die Play-Protect-Warnung kommt weiterhin wie bei allen Builds seit 19.12.2026, deshalb bewusst trotzdem veröffentlicht. Galaxy Tab S10 FE und Galaxy A16 noch offen |
| 1.31.0 | 20.12.2026 | Fenster „Sicherheitsupdates“ (Antippen der großen Ampel) zeigt die Restlaufzeit laut Samsungs Supportzusage: noch X große Updates bis Android Y (Jahr geschätzt), Sicherheitsupdates bis MM/JJJJ mit verbleibender Zeit, monatlich bis / danach vierteljährlich, ab wann nur noch Sicherheitsupdates. Hinterlegt für rund 40 Modelle (Quelle: Samsung Enterprise Edition, Stand 10/2026; Galaxy A16: Samsung-Pressemitteilung 11/2024). Beispiel Galaxy S24 FE: große Updates bis Android 21, Sicherheitsupdates bis 10/2031, monatlich bis 10/2027. Anlass: Wunsch, auf einen Blick zu sehen, wie lange ein Gerät noch versorgt wird. Getestet auf Galaxy S24 FE (Testversion Build 103): Werte stimmen. Dabei auch das neue Selbst-Update getestet: 1.30.0 fand die Testversion von selbst. Galaxy Tab S10 FE und Galaxy A16 noch offen |
| 1.30.0 | 20.12.2026 | Neues Versionsschema wie in den anderen Repos: Tags und Releases dreistellig mit „v“ (`v1.30.0`), APK heißt `SystemUpdate-<Build>.apk`, Release-Text aus der Versionsgeschichte. Das Selbst-Update liest die Build-Nummer jetzt aus dem Dateinamen der APK, alte `build-<Nummer>`-Releases weiter aus dem Tag. Übergang: Diese Version erscheint einmalig zusätzlich als `build-<Nummer>`, damit Installationen bis Build 100 sie finden. Anlass: einheitliche Nummerierung in allen Repos. Getestet auf Galaxy S24 FE (Testversion Build 101, von Hand installiert): startet. Die Play-Protect-Warnung kommt weiterhin wie bei allen Builds seit 19.12.2026, deshalb bewusst trotzdem veröffentlicht |
| 1.29 *(Build 100)* | 19.12.2026 | Rückbau auf den Code von Build 93. Grund: Beim Installieren kam die Play-Protect-Warnung „möglicherweise schädliche App“. Ursache noch offen: Die Warnung kam bei allen Builds vom 19.12., auch beim unveränderten Code von 93 (Build 99), auf Galaxy A16 und Galaxy S24 FE. Am Code liegt es also nicht |
| 1.29 *(Build 96–99, zurückgenommen)* | 19.12.2026 | Droid-ify/F-Droid: Versionen von IzzyOnDroid mit anderer Signatur werden nicht mehr als Update gemeldet, weil Android sie ohnehin ablehnt (Anlass: DAVx⁵ 4.5.23-OSE). Getestet auf Galaxy A16 (Build 96): funktioniert. Build 97 kam ohne Test als normale Version heraus (am 19.12.2026 gelöscht), 96, 98 und 99 waren Testversionen. Builds 94 und 95 sind beim Bauen fehlgeschlagen (Tippfehler im Code), davon gibt es keine APK. Zurückgenommen wegen der Play-Protect-Warnung, siehe Build 100 |
| 1.29 | 17.12.2026 | Copyright im Menü ⋮, Antippen öffnet www.schinfo.de |
| 1.28 | 17.12.2026 | Kachel System-Update zeigt „Neue Version unterwegs“, sobald Samsungs Firmware-Server für Modell und Region eine neuere Firmware nennt (auch neue Android- und One-UI-Versionen). Einzelheiten beim Antippen der großen Ampel. Server-Abfrage getestet auf Galaxy S24 FE und Galaxy Tab S10 FE |
| 1.27 *(nur Test, in 1.28 enthalten)* | 17.12.2026 | Galaxy Store: Apps aus Samsungs Update Center (z. B. Samsung Notes, Taschenrechner) werden mitgeprüft. Updates, die Samsung erst schrittweise verteilt, stehen beim Antippen der Ampel unter „Wird gerade verteilt“, die Ampelfarbe ändert sich dadurch nicht. Play-Dienste und WebView zeigen „Neue Version unterwegs“ (grün), solange Google eine neuere Version schrittweise verteilt. Anlass: Update für das En-De Language Pack (2.2.10.2) wurde nicht gemeldet |
| 1.26 | 17.12.2026 | Antwortet IzzyOnDroid nicht, lädt die App die Paketliste von einem Ersatzserver. Kommt auch von dort nichts, steht beim Antippen der Droid-ify-Ampel, von wann die benutzte Liste ist, und statt „Alle aktuell“ steht „Nicht alle prüfbar“. Die genaue Fehlermeldung steht im Fenster „Paketquellen“. Anlass: Ein Update für Beam fehlte. Am 17.12.2026 bei echtem Ausfall auf dem Smartphone getestet |
| 1.25 | 16.12.2026 | WebView-Ampel erkennt verteilte Updates zuverlässig, auch innerhalb derselben Hauptversion. Vorher galten alte Versionen als aktuell, weil Google sie mit Anteil 0 % weiter auflistet. Getestet: Galaxy S24 FE (vor dem Update rot, danach grün) |
| 1.24 | 16.12.2026 | Galaxy Store: Updates für Good-Lock-Module sind mit „in Good Lock“ gekennzeichnet, weil sie nicht im Galaxy Store stehen. Auf dem Galaxy Tab S10 FE bestätigt: NavStar und QuickStar werden richtig erkannt |
| 1.23 | 16.12.2026 | Galaxy Store: Samsung Kids wird nicht mehr fälschlich mitgeprüft, zusätzlich geprüft werden nur noch Good-Lock-Module. „Nicht geprüft: Wörterbuch“ behoben (Samsung bietet die App auf der Store-Webseite für das Gerät nicht an) |
| 1.22 | 16.12.2026 | Galaxy Store: Apps anderer Anbieter (z. B. ARTE) werden über die Store-Webseite geprüft, vorher galten sie immer als aktuell. Good-Lock-Module (z. B. NavStar, QuickStar) werden mitgeprüft. Neu im Menü: „Galaxy Store: Diagnose“. Bau als Release statt Debug, dadurch keine Gefahren-Warnung mehr beim Installieren. Quellcode privat in `SystemUpdate-Code`, APKs öffentlich in `SystemUpdate`. Offene Punkte stehen in `OFFEN.md` |
| 1.21 | 13.12.2026 | Querformat (4 Spalten) neu angeordnet: oben System-Update, Play-Systemupdate, Play Store, Geräteinfos; unten Play-Dienste, WebView, Galaxy Store, Droid-ify. Gilt auf dem Tablet auch hochkant (dort ebenfalls 4 Spalten). Handy quer (z. B. S24 FE gedreht): kompakte Darstellung, damit alles auf eine Seite passt. Geräte, die Samsung nicht mehr listet, zeigen sofort „Keine regelmäßigen Updates mehr“ (Anlass: Galaxy A23 5G). Neue Version von System Update wird jetzt auch beim Antippen von ⟳ und bei jeder Rückkehr in die App gesucht (höchstens alle 30 Minuten, vorher alle 6 Stunden), nicht erst nach dem Schließen der App. Neu im Menü: „Hilfe“ öffnet diese Anleitung auf GitHub. Getestet: Galaxy S24 FE hochkant und quer, Galaxy Tab S10 FE quer und hochkant, Selbst-Update per ⟳ (Build 69 → 70) |
| 1.20 | 13.12.2026 | Installationsdatum der Patch-Ebene: wird nach jedem Neustart automatisch erkannt und lässt sich im Fenster „Sicherheitsupdates“ selbst eintragen. Nächstes Update und überfällige Tage werden ab diesem Datum gerechnet. Anlass: Der Patch vom 5. November kam erst am 25. November auf das Gerät. Neu im Menü: Schalter „Testversionen erhalten“, damit sich auch Testversionen per Knopfdruck aktualisieren lassen. Getestet auf Galaxy S24 FE (Installationsdatum 25.11. eingetragen, nächstes Update geschätzt 25.12.) |
| 1.19 | 13.12.2026 | Antippen der großen Ampel öffnet das Fenster „Sicherheitsupdates“ mit letztem Update, Samsung-Rhythmus und voraussichtlich nächstem Update bzw. überfälligen Tagen (vorher öffnete es dasselbe wie die Kachel System-Update). Die Ampel bleibt kompakt. Infofenster „Sicherheitsupdates“ und „Paketquellen“ sauber formatiert: Bezeichnung links, Wert rechts, untereinander wie in den Geräteinfos. Getestet auf Galaxy S24 FE |
| 1.18 | 13.12.2026 | Zeile unten in der großen Ampel: „Quellen geprüft“ und „Nächste“ Abfrage; gelb mit Grund, wenn IzzyOnDroid nicht erreichbar ist. Kürzere Speicherzeiten: IzzyOnDroid-Paketliste 2 Stunden (vorher 6), f-droid.org-Antworten 4 Stunden (vorher 12). Nach einer Ablehnung oder Sperre fragt die App IzzyOnDroid 2 Stunden lang nicht erneut (ohne Internet sofort beim nächsten Öffnen). Die Kacheln werden dafür etwas niedriger, alles bleibt auf einer Seite. Getestet auf Galaxy S24 FE |
| 1.17 | 13.12.2026 | IzzyOnDroid: eine Paketliste statt vieler Einzelanfragen, 6 Stunden gespeichert. f-droid.org: Antworten 12 Stunden gespeichert. Bei Sperre oder ohne Netz wird die gespeicherte Kopie bis zu 7 Tage genutzt. Anlass: IzzyOnDroid hatte die IP-Adresse wegen zu vieler Anfragen gesperrt |
| 1.16 *(nur Test, in 1.17 enthalten)* | 13.12.2026 | Droid-ify/F-Droid: weniger gleichzeitige Anfragen, automatische Wiederholung bei „zu viele Anfragen“, und „Nicht alle prüfbar“ statt „Alle aktuell“, wenn eine Paketquelle nicht geantwortet hat. Anlass: Mit Build 48 wurden WG Tunnel und SimpMusic plötzlich wieder als aktuell angezeigt |
| 1.15 | 13.12.2026 | Droid-ify/F-Droid: Alle selbst installierten Apps außerhalb von Play Store und Galaxy Store werden geprüft, nicht nur die, bei denen Android Droid-ify als Quelle eingetragen hat. Anlass: Updates für WG Tunnel und SimpMusic wurden nicht gemeldet. Getestet auf Galaxy S24 FE |
| 1.14 | 12.12.2026 | Große Ampel richtet sich nach Samsungs offiziellem Update-Rhythmus des Geräts (monatlich, vierteljährlich, halbjährlich) und meldet, wenn ein Gerät aus Samsungs Update-Listen gefallen ist. One-UI-Version in der Ampel und in den Geräteinfos, Verkaufsname auch aus Kurznamen wie „S24 FE“, Hinweis mit Grund, falls die Zuordnung nicht klappt. Getestet: Galaxy S24 FE (monatlich) und Galaxy Tab S10 FE (vierteljährlich) |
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
