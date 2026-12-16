# Testplan Minecraft 1.21.11

Zuerst Einzelspieler-Wegwerf-Welt, dann eigener Testserver, zuletzt fremde Server nur mit Erlaubnis. Vor jedem Test Anzahl aller Items und Shulker notieren (z. B. Screenshot der Truhe und der Shulker-Inhalte).

## A. Manuelle Sortierung (aus 0.3.0)

| Nr. | Test | Erwartet |
|---|---|---|
| A1 | Endertruhe und Inventar: „Nexus“, Vorschau, „Zurück“ | Nichts verschoben |
| A2 | Sortieren mit jedem Profil | Ergebnis wie Vorschau, Anzahl gleich |
| A3 | `Esc` während des Sortierens | Abbruch, Mauszeiger leer |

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
