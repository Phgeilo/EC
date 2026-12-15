# Testplan Minecraft 1.21.11 (zuerst in einer Wegwerf-Welt)

Vor jedem Test die Items zählen oder einen Screenshot machen.

| Nr. | Test | Erwartet |
|---|---|---|
| 1 | Endertruhe und Inventar öffnen | Schaltfläche „Nexus“ erscheint; bei normaler Kiste nicht |
| 2 | Vorschau öffnen, „Zurück“ | Nichts verschoben |
| 3 | Gemischte Teilstapel sortieren | Ergebnis wie „Nach Sortierung“, Anzahl gleich |
| 4 | Volle Endertruhe (27/27) | Sortiert über Tausch |
| 5 | Items mit Stapelgröße 1, 16, 64 und verschiedenen Verzauberungen | Nur identische werden zusammengelegt |
| 6 | Volle und leere Bündel, Shulker-Boxen | Inhalte unverändert |
| 7 | Inventar ohne freien Platz | Meldung, kein Klick |
| 8 | Während des Sortierens `Esc` | Abbruch, Mauszeiger leer |
| 9 | Während des Sortierens Item aufsammeln | Abbruch mit Meldung |
| 10 | Kiste während des Sortierens abbauen (zweiter Spieler) | Abbruch, nichts verschwindet |
| 11 | Jedes Profil, Custom ändern, „Aktualisieren“ | Vorschau ändert sich |
| 12 | Hotbar aus/an; Rüstung und Offhand | Hotbar nur bei „an“; Rüstung/Offhand bleiben |
| 13 | Neu öffnen nach dem Sortieren | Gleiche Anordnung (Server hat übernommen) |
| 14 | Multiplayer mit hohem Ping | Kein Verlust; ggf. `click_delay_ticks` erhöhen |
