# Schlauer Tanken

Ein Java-Programm, das beim Tanken Geld sparen hilft. Es sammelt rund um die Uhr die Spritpreise der Tankstellen im Umkreis von Soltau, wertet sie statistisch aus, sagt die Preise der nächsten 24 Stunden voraus und verschickt Empfehlungen per E-Mail.

**Selbst entwickelt · Java · März bis April 2026**

## Funktionen

- **Datensammlung:** ruft alle 15 Minuten die aktuellen Preise für Super E5 im eingestellten Umkreis ab (HTTP-Abfrage, Auswertung des HTML mit Jsoup) und speichert sie
- **Statistik:** günstigster Preis heute, diese Woche und diesen Monat, Durchschnitt pro Wochentag und pro Uhrzeit, Rangliste der Tankstellen nach Durchschnittspreis
- **Preisprognose** für die nächsten 24 Stunden aus den Verläufen der letzten Wochen
- **Diagramme:** Preisentwicklung heute, gestern, vorgestern, der letzten 7 Tage und 4 Wochen, Durchschnitt nach Uhrzeit, Heatmap nach Wochentag und Uhrzeit, Vorhersage, gespeichert als Bilder
- **E-Mail-Dienst:** Nutzer melden sich per Mail an und ab (`add`, `remove`, `help`), wählen ihre Spritsorte und bekommen eine Bewertung, ob sich Tanken gerade lohnt
- **Statusfenster und Fehler-Mails**, falls im Dauerbetrieb etwas schiefgeht

## Einrichtung

1. Java 17 oder neuer installieren
2. Bibliotheken in `lib/` legen und einbinden: [jsoup 1.22.1](https://jsoup.org), [Jakarta Mail 2.0.1](https://jakartaee.github.io/mail-api/) und Jakarta Activation 2.0.1
3. [`config.example.properties`](config.example.properties) nach `C:\ProgramData\Schlauer Tanken\config.properties` kopieren und ausfüllen. Benötigt wird ein Gmail-Konto mit App-Passwort.
4. `schlauer_tanken.Main` starten

Zugangsdaten stehen bewusst nicht im Code, sondern nur in der lokalen Konfigurationsdatei. Diese ist per `.gitignore` vom Repository ausgeschlossen.

## Aufbau des Codes

| Klasse | Aufgabe |
|---|---|
| `WebsiteReader` | Preise abrufen und aus dem HTML herauslesen |
| `Update` | zeitgesteuerter Ablauf: sammeln, auswerten, Diagramme, Mails |
| `DataAnalysis` | Statistik und Prognose |
| `Graph` | Diagramme zeichnen und als Bild speichern |
| `SendMail`, `ReceiveMail`, `MailCommandHandler` | Mails senden, empfangen und Befehle auswerten |
| `UserManager` | angemeldete Nutzer und ihre Spritsorte |
