# Testplan Minecraft 1.21.11

Zuerst Einzelspieler-Wegwerf-Welt, dann eigener Testserver, zuletzt fremde Server nur mit Erlaubnis. Vor jedem Test Anzahl aller Items und Shulker notieren (z. B. Screenshot der Truhe und der Shulker-Inhalte).

## A. Manuelle Sortierung (aus 0.3.0)

| Nr. | Test | Erwartet |
|---|---|---|
| A1 | Endertruhe und Inventar: „Nexus“, Vorschau, „Zurück“ | Nichts verschoben |
| A2 | Sortieren mit jedem Profil | Ergebnis wie Vorschau, Anzahl gleich |
| A3 | `Esc` während des Sortierens | Abbruch, Mauszeiger leer |

## A3. Dashboard 0.5.0

| Nr. | Test | Erwartet |
|---|---|---|
| D1 | `O` drücken | Dashboard erscheint, Seitenleiste mit 10 Modulen, Status „BEREIT“ |
| D2 | Alle Seiten anklicken; Seitenleiste einklappen und ausklappen | Jede Seite zeigt Inhalt, nichts ragt aus dem Fenster |
| D3 | Bereiche ausklappen und einklappen; Mausrad | Zustand bleibt nach Schließen und erneutem Öffnen |
| D4 | Kleines Fenster (GUI-Skalierung hoch) | Layout bleibt bedienbar, Seitenleiste schlankt sich ab |
| D5 | Design: alle vier Akzentfarben | Farben wechseln sofort, bleiben nach Neustart |
| D6 | Tempo: Voreinstellungen, Regler, „+“ und „-“ | Wert ändert sich; Sortierung nutzt ihn; Vorschau zeigt Dauer |
| D7 | Sortierlogik: neues Profil, Regeln hinzufügen (Kategorie, Item-ID, Textteil), verschieben, „E“, entfernen | Live-Vorschau ändert die Reihenfolge nachvollziehbar |
| D8 | Profil speichern, Spiel neu starten, auswählen, in Vorschau nutzen | Sortierung folgt den Regeln |
| D9 | Regelliste kopieren, in Feld einfügen, importieren | Gleiche Regeln |
| D10 | Verlauf nach einer Sortierung | Eintrag mit Zeit, Profil und Klickzahl |
| D11 | Befehle: `tempo 6`, `thema violett`, `profil <Name>` | Wirkt sichtbar |

## A2. Endertruhe und Dashboard (0.4.1)

| Nr. | Test | Erwartet |
|---|---|---|
| E1 | Vanilla-Endertruhe per Rechtsklick öffnen | „Nexus“ und „Shulker“ erscheinen neben dem Fenster |
| E2 | Normale Kiste öffnen | Keine Schaltflächen; Dashboard > Diagnose nennt den Grund |
| E3 | Endertruhe auf dem Server (eigener Titel, 54 Slots) | Schaltflächen erscheinen; Vorschau zeigt 6 Reihen; sonst Diagnose lesen |
| E4 | Kleines Fenster, hohe GUI-Skalierung | Schaltflächen bleiben sichtbar |
| E5 | Dashboard > Endertruhe öffnen und sortieren, vor der Truhe stehend | Truhe öffnet sich, Vorschau erscheint, Sortieren wie A2 |
| E6 | Dashboard > Endertruhe öffnen, ohne Truhe in Reichweite | Verständliche Meldung, nichts passiert |
| E7 | Dashboard > Inventar sortieren; danach Endertruhe sortieren | Inventar: nur Hauptinventar (Hotbar nur auf Wunsch); Truhe: nur Truheninhalt |
| E8 | Eigenes Profil erstellen, Reihenfolge ändern, speichern, neu starten | Profil bleibt erhalten und wirkt in der Vorschau |
| E9 | Abschnitte ein- und ausklappen, scrollen bei kleinem Fenster | Alles erreichbar |
| E10 | Befehlszeile: `hilfe`, `status`, `profil <Name>` | Wie bisher |

## B. Shulker-Automatik, phasenweise (`shulker phase N` im Dashboard)

Aufbau: Überlebensmodus, ebene Fläche, Endertruhe, 3 Shulker (1 unsortiert, 1 leer, 1 schon sortiert), mindestens ein freier Hotbar-Slot, ein Feld neben dir frei.

| Nr. | Limit | Erwartet |
|---|---|---|
| B1 | 1 | Shulker liegt in der Hotbar, Truhe geschlossen, Meldung „Phase 1“ |
| B2 | 2 | Shulker steht auf dem Feld neben dir, Truhen-Slot leer |
| B3 | 3 | Zusätzlich ist das Shulker-Fenster geöffnet |
| B4 | 4 | Inhalt sortiert, Anzahl unverändert |
| B5 | 5 | Shulker wieder in der Truhe (gleicher Slot), Inhalt sortiert, Aufnahme in unter 10 s |
| B6 | 6, „Alle“ | Leere und sortierte Shulker werden übersprungen, alle anderen nacheinander bearbeitet |

Nach jedem Test: Anzahl aller Items und Shulker unverändert, Mauszeiger leer, nichts auf dem Boden.

## C. Fehlerfälle (jeweils Limit 6)

| Nr. | Test | Erwartet |
|---|---|---|
| C1 | Hotbar voll | Start verweigert mit Meldung |
| C2 | Kein freies Feld (zugebaut) | Start verweigert mit Meldung |
| C3 | Sneaken gedrückt halten | Abbruch mit Meldung |
| C4 | Beim Platzieren einen Schritt gehen | Sofortiger Stopp, Meldung nennt den Ort der Shulker |
| C5 | `K` in jeder Phase | Platzierte Shulker wird aufgenommen, Meldung |
| C6 | `Esc` in jeder Phase | Sofortiger Stopp, Meldung |
| C7 | Dashboard (`O`) während des Ablaufs | Pause, danach geht es weiter |
| C8 | Item aufsammeln oder fallen lassen während des Sortierens | Abbruch ohne Verlust |
| C9 | Schutzgebiet/Spawn-Schutz (Server) | Platzieren abgelehnt, Shulker bleibt im Inventar, Meldung |
| C10 | Mitspieler öffnet oder baut die Shulker ab | Abbruch, Meldung nennt den Ort |
| C11 | Spielertod mit Ablauf | Stopp, Meldung |

## D. Multiplayer

| Nr. | Test | Erwartet |
|---|---|---|
| D1 | Eigener Server ohne Plugins, B5 und B6 | Wie Einzelspieler; Neu-Anmelden zeigt gleichen Zustand |
| D2 | Künstlicher Ping 200 und 400 ms (z. B. mit `tc netem`) | Kein Verlust; ggf. `click_delay_ticks` erhöhen |
| D3 | Server mit Anti-Cheat (Grim o. Ä.), `look_at_target` an und aus | Kein Kick; sonst Ergebnis notieren |
| D4 | Zwei Spieler am selben Ort | Kein Eingriff in fremde Shulker |
| D5 | Nach jedem Lauf neu anmelden und Truhe und Inhalte prüfen | Server hat alles übernommen |

Bei jedem Fehler bitte Meldung, Phase und Server-Typ notieren.
