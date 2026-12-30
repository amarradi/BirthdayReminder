# Birthday Reminder

[English](README.md) | **Deutsch**

### 📱 More apps by Marcus Radisch / Weitere Apps von Marcus Radisch

➡️ [More apps by Marcus Radisch on Google Play](https://play.google.com/store/search?q=pub%3AMarcus%20Radisch&c=apps)  
➡️ [Weitere Apps von Marcus Radisch bei Google Play](https://play.google.com/store/search?q=pub%3AMarcus%20Radisch&c=apps)

Birthday Reminder ist eine Android-App, die dich an die nächsten Geburtstage
aus deinem Adressbuch erinnert, damit du keinen mehr verpasst.

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="200" alt="Geburtstagsliste mit dem heutigen Geburtstag ganz oben">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="200" alt="Gratulieren per Anruf oder einer anderen App, jeweils mit der passenden Nummer">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="200" alt="Geburtstag eines Kontakts bearbeiten">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="200" alt="Benachrichtigungen für einen Geburtstag heute und für die nächsten Geburtstage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/5.png" width="200" alt="Kompakte Einstellungen für Erinnerungen und Farben">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/6.png" width="200" alt="Über-Seite mit Projektidee, Danksagung und „Was ich glaube“">
</p>

Im dunklen Design:

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/7.png" width="200" alt="Geburtstagsliste im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/8.png" width="200" alt="Gratulieren im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/9.png" width="200" alt="Geburtstag eines Kontakts bearbeiten, im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/10.png" width="200" alt="Benachrichtigungen im dunklen Design">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/11.png" width="200" alt="Einstellungen im dunklen Design, Design auf Dunkel gestellt">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/12.png" width="200" alt="Über-Seite im dunklen Design">
</p>

## Funktionen

- **Alle Geburtstage auf einen Blick:** jeder Kontakt mit Geburtstag, sortiert
  nach dem nächsten Geburtstag und nach Monaten gruppiert, mit Kontaktfoto
  (oder Anfangsbuchstaben) und dem neuen Alter.
- **Heute zuerst:** Die Geburtstage von heute bekommen ganz oben eine eigene
  Karte mit einem *Gratulieren*-Button.
- **Mit einem Tipp gratulieren:** anrufen, auf WhatsApp, Signal oder Threema
  schreiben (nur die, die der Kontakt nutzt) oder mit jeder anderen App
  teilen, mit einer vorbereiteten Nachricht wie
  *„Alles Gute zum Geburtstag, Emma! 🎂“*.
- **Einen Geburtstag verpasst?** Der Button *Vergangene Geburtstage* in der
  Symbolleiste zeigt die Geburtstage der letzten 3, 7, 14 oder 30 Tage (deine
  Auswahl wird gespeichert). So kannst du noch nachträglich gratulieren, etwa
  mit *„Alles Gute nachträglich zum Geburtstag, Emma! 🎂“*.
- **Tägliche Erinnerungen:** Jede Person, die heute Geburtstag hat, bekommt
  eine eigene Benachrichtigung mit Buttons, um gleich zu gratulieren. Eine
  zweite Benachrichtigung listet die Geburtstage der nächsten Tage auf, eine
  Zeile pro Tag, die Namen durch Kommas getrennt. Beide haben einen eigenen
  Schalter und eine eigene Uhrzeit, z. B. die Geburtstage am Morgen und die
  kommenden am Abend. Eine Erinnerung, die verpasst wurde, während das Handy
  schlief, erscheint, sobald du die App öffnest.
- **Runde Geburtstage hervorgehoben:** der 18., 30., 40., … sind in der Liste
  und in der Benachrichtigung markiert.
- **Geburtstage bearbeiten:** Geburtstage (auch ohne Jahr) direkt in deinem
  Adressbuch hinzufügen, ändern oder löschen, für jedes Konto eines Kontakts.
- **Messenger öffnen:** Tippe auf ein Messenger-Konto (WhatsApp, Signal,
  Threema, Telegram, …), um den Chat zu öffnen; lange tippen für Sprach- und
  Videoanrufe.
- **Suche** nach Kontakten über den Namen, unabhängig von Groß- und
  Kleinschreibung und Akzenten.
- **Kontakte ohne Geburtstag** haben über der Liste einen eigenen Filter,
  so kannst du sie dir gezielt ansehen und fehlende Geburtstage ergänzen.
- **Material-3-Design** mit hellem und dunklem Design und, ab Android 12,
  wahlweise den Systemfarben (Material You).
- Englisch und Deutsch.

## Datenschutz

Birthday Reminder respektiert deine Privatsphäre: Die App liest und schreibt
nur dein lokales Adressbuch und sendet keine Daten. Sie braucht keine
Internet-Berechtigung.

Mehr dazu in der [Datenschutzerklärung](PRIVACY.de.md).

## Voraussetzungen und Bauen

Die App läuft ab Android 6.0 (API 23).

Um sie selbst zu bauen, brauchst du JDK 17:

```sh
./gradlew assembleDebug
```

Die APK liegt dann in `app/build/outputs/apk/debug/`.

## Mitmachen

Fehlerberichte, Übersetzungen und Pull Requests sind sehr willkommen!

Diese App wird „wie besehen“ bereitgestellt, ohne ausdrückliche oder
stillschweigende Gewährleistung.

## Danke an sealor

Birthday Reminder wurde von **Stefan Richter
([sealor](https://github.com/sealor))** entwickelt, der die App viele Jahre
lang gepflegt hat. Er hat mir freundlicherweise erlaubt, seine App
weiterzuführen. Danke, Stefan!

Aller Ruhm und alle Ehre gebühren sealor.

## Lizenz

[MIT-Lizenz](LICENSE), Copyright (c) 2017 Stefan Richter,
Copyright (c) 2023-2026 Marcus Radisch

Die Lizenzen der App und aller verwendeten Bibliotheken (Apache License 2.0)
findest du auch in der App unter
*Einstellungen › Über die App › Open-Source-Lizenzen*.
