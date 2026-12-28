# Changelog

Alle wichtigen Änderungen an diesem Projekt werden in dieser Datei dokumentiert.

Das Format basiert auf [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
und dieses Projekt folgt der [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Geplant
- Traceroute-Topologie: Hops/IPs pro Ziel sammeln und Netzwerk-Karte zeichnen
- Bekannte Netzwerke: Inkrementelle Datensammlung pro Netzwerk (IP, IP-Verlauf, erste/letzte Sichtung)
- Geräte-Zusammenführung über mDNS-Namen, MAC-Adresse, Gerätenamen, Hostnamen oder Fingerprints

## [2.0.0] - 2026-12-28

### Added
- Komplette Neuentwicklung als native **Android-App (Kotlin & Jetpack Compose)** mit sauberer MVVM-Architektur und adaptiver Telefon-/Tablet-Navigation (`NavigationBar` / `NavigationRail`).
- **Material 3 Expressive UI**: Schwebende Pill-Navigation mit federnder Auswahlkapsel, morphende Lade-Symbole, wellenförmige Fortschrittsbalken, animierte Live-Zähler, pulsierende Statuspunkte, Bento-Layout für die Tools sowie weiche `FadeForwards`- und Tab-Übergänge mit haptischem Feedback.
- **GitHub Auto-Updater (`Grinsefein/andora`)**: Unterstützung für Fine-grained PAT (ausschließlich lokal gespeichert), 3-stufige Token-Diagnose (`/user` → `/repos` → `/releases`), Fallback von `/releases/latest` auf `/releases` (inkl. Prereleases) und `/tags` gegen HTTP 404, sicherer APK-Download ohne Weiterleitung des Auth-Headers bei CDN-Redirects sowie direkter Installer-Start via `FileProvider`.
- **Gehärtete Netzwerk-Tools**: Zweistufiger TCP-Port-Scanner mit Banner-Grabbing, TLS-Erkennung und OS-Hinweis; Sicherheits-Audit mit deutschen Empfehlungen und Export; UPnP/SSDP & passive mDNS-Erkennung (`NsdManager`); Uptime-Monitoring mit Latenz-Sparklines und Snapshot-Diffs; Wake-on-LAN mit gespeicherten Zielen; Diagnose-Konsole (Ping mit TCP-Fallback, Traceroute, RFC-1035 UDP-DNS).

### Changed
- **Freundlichere Typografie**: Wechsel auf **Nunito** (Überschriften & Titel) und **DM Sans** (Texte, Labels, Werte mit tabellarischen Ziffern) für eine moderne, gut lesbare Darstellung auch für Nicht-Techniker. Monospace (`JetBrains Mono`) bleibt gezielt auf das Diagnose-Terminal und die Debug-Logs beschränkt.
- Versionssprung auf **2.0.0** (`versionCode 45`) für den Architekturwechsel von Flutter zu nativem Android samt Design- und Updater-Neubau.
- Verbesserte UI- und Scan-Performance durch parallele, gedrosselte Fortschritts-Updates, Hintergrund-I/O (`Dispatchers.IO`) und optimierte Compose-Zustände.

### Removed
- Ehemaliges Flutter-Projektgerüst sowie aktive offensive/spoofing-Module und vorkompilierte Binaries zugunsten einer rein defensiven Analyse- und Diagnose-App.

## [1.25.1] - 2026-08-14

### Fixed
- Einblend-Animation (Fade + Slide) für neu gefundene Geräte in der Geräteliste spielt wieder vollständig: Die Memoization aus 1.25.0 baute bei jeder Anreicherungs-Aktualisierung eine neue Karte, wodurch die laufende 420-ms-Animation mittendrin abgerissen wurde und Geräte hart einrasteten. Der einmalige Animations-Anspruch lebt jetzt im Zeilenzustand, sodass die Animation bis zum Ende läuft, ohne die Performance-Optimierung aufzugeben.

## [1.25.0] - 2026-08-13

### Changed
- Optimistische Benutzeroberfläche: Der Scan-Start reagiert nun sofort (optimistisches UI), indem der Such-Status und der Lade-Kreis direkt beim Tippen eingeblendet werden, während die Berechtigungs- und Subnetz-Prüfungen asynchron im Hintergrund laufen.
- Performance-Optimierung: Einführung einer memoisierten Zeilensteuerung (`_StableDeviceCard`) in der Gerätesuche. Referenzprüfungen verhindern das überflüssige Neuaufbauen (Rebuilds) unveränderter Karten bei schnellen Status-Aktualisierungen, was die CPU-Last drastisch senkt und Ruckler beim Scrollen eliminiert.
- Performance-Optimierung: Auslagerung der rechenintensiven WLAN-Kanalbelegung in ein vom restlichen Screen isoliertes `Selector`-Widget. Ticks der Signalstärke (RSSI) lösen dadurch keine vollständigen Rebuilds der Kanalliste mehr aus.

## [1.24.0] - 2026-08-13

### Added
- Auto-Updater: Die App fragt das neueste GitHub-Release des privaten Repos ab (Settings → App-Updates bzw. „Nach Updates suchen" im Über-Bildschirm), lädt das zur Geräte-ABI passende APK herunter und installiert es über den Android-Paket-Installer (einmalig „unbekannte Quellen" erlauben)
- Auto-Updater: Option „Automatisch beim Start prüfen" — beim Öffnen der App wird leise nach einer neueren Version gesucht und ein Update-Dialog mit den Release-Notizen angezeigt
- Auto-Updater: Das GitHub-Token (Personal Access Token, feingranuliert mit „Contents: Read") wird vom Nutzer in den Einstellungen eingegeben und nur lokal auf dem Gerät gespeichert — nichts ist eingebettet oder hartkodiert
- CI: Tag-Pushes (`vX.Y.Z`) veröffentlichen jetzt ein GitHub-Release mit den Release-APKs (Split pro ABI), das der Auto-Updater konsumiert

### Fixed
- CI: `flutter build apk --split-per-abi` scheiterte mit „Conflicting configuration" — der `ndk.abiFilters`-Block in `build.gradle.kts` kollidierte mit den von Gradle gesetzten ABI-Splits und ist entfernt (Flutters Standard-ABIs decken die gebündelten nativen Tools exakt ab)
- CI: Redundanter alter `dart.yml`-Workflow entfernt (duplizierte den `android-build.yml`, gleicher Build-Fehler)

### Chore
- Auto-Updater: Download läuft über den `api.github.com`-Asset-Endpunkt (`Accept: application/octet-stream`) mit Bearer-Token, damit auch private Repos funktionieren; Browser-Download als Fallback

## [1.23.0] - 2026-08-13

### Added
- Passive Erkennung: Neuer Foreground-Service (Typ „connectedDevice") lauscht im Hintergrund über den nativen Android-NsdManager auf mDNS/DNS-SD-Dienste (`_ssh._tcp`) — mit MulticastLock und serieller Resolve-Queue gegen `FAILURE_ALREADY_ACTIVE`
- Passive Erkennung: Neues Tool „Passive Erkennung" (Werkzeuge → Netzwerk) mit Start/Stop-Schalter und Live-Liste der entdeckten Dienste
- Passive Erkennung: Benachrichtigung „Neuer Dienst entdeckt" mit Schnellaktionen — „Portscan" (öffnet den Port-Scanner mit dem Ziel) und „Ignorieren" (Blocklist, keine weiteren Meldungen für den Host); läuft auch noch, wenn die App geschlossen ist
- Einstellungen: Neuer Schalter „Discovery-Benachrichtigungen" für die Meldungen der passiven Erkennung

### Changed
- Benachrichtigungen: Schnellaktionen übergeben jetzt ihre Argumente (z. B. Ziel-IP) an die App; der Router unterscheidet Aktion vs. Antippen des Benachrichtigungskörpers

## [1.22.0] - 2026-08-13

### Added
- Benachrichtigungen: Scan-Abschluss erscheint als eigene Ergebnis-Benachrichtigung mit Zusammenfassung und Schnellaktionen — „Teilen" (öffnet das Android-Share-Sheet mit dem Scan als CSV) und „Erneut scannen" (startet denselben Scan im Hintergrund neu). Tippen auf die Meldung öffnet den Scan-Tab
- Benachrichtigungen: Laufender Scan bekommt die Schnellaktion „Abbrechen", um den Scan direkt aus der Benachrichtigung zu stoppen
- Benachrichtigungen: Kanal-Architektur vorbereitet — getrennte Kanäle für Scan-Fortschritt, Scan-Ergebnisse, Uptime-Überwachung, Alarme, Discovery und WoL (aktuell genutzt: Scan-Fortschritt + Ergebnisse), damit Rollen später einzeln stumm geschaltet werden können
- Einstellungen: Neuer Schalter „Ergebnis-Benachrichtigung", um die Abschluss-Zusammenfassung separat vom Fortschritts-Hinweis zu aktivieren

### Changed
- Benachrichtigungen: Fortschritts- und Ergebnis-Benachrichtigung nutzen jetzt getrennte IDs (7310/7311); beim Scan-Ende ersetzt die Zusammenfassung die laufende Fortschritts-Meldung statt diese zu überschreiben

## [1.21.2] - 2026-08-13

### Changed
- Port-Scanner: Scan-Fortschritt und Live-Port-Spiegel laufen jetzt über `ValueNotifier`-Consumer statt `setState` auf dem ganzen Screen — Ticks im 80-ms-Rhythmus bauen nur noch die kleinen Fortschritts-Widgets neu, nicht mehr das Formular und die Ergebnisliste
- Port-Scanner: Das Konfigurationsformular (Ziel, Port-Bereich, Scan-Typ, Button) wird einmal aufgebaut und bei Fortschritts-Rebuilds als identische Widget-Instanz wiederverwendet, sodass Flutter den Teilbaum nicht neu erstellt
- Port-Scanner: Die gefilterte Ergebnisliste wird gegen die aktuelle Ergebnisliste + aktiven Filter memoiziert — das Filtern läuft nur noch bei Ergebnis- oder Filterwechsel statt pro sichtbarer Zeile
- Port-Scanner: Die Sortierung erfolgt jetzt genau einmal nach Abschluss beider Engines statt bei jedem 80-ms-Flush; die Live-Liste kommt vom Pool ohnehin weitgehend aufsteigend

## [1.21.1] - 2026-08-13

### Fixed
- Port-Scanner: Die UI ruckelte bei weiten Sweeps zunehmend, weil jeder Port-Fund die komplette Ergebnisliste linear durchsuchte und neu sortierte (O(n²) auf dem Main-Isolate). Die Merge-Helfer nutzen jetzt Set/Map-Indexe (O(1) pro Event) und sortieren/kopieren nur noch im 80-ms-UI-Throttle
- Port-Scanner: Offene Ports wurden bei Root-SYN-Scans verpasst: Der Dart-Arbeiterpool ist ein Burst echter `connect()`-Aufrufe, den Consumer-Router still verwerfen, weshalb offene Ports fälschlich als „Gefiltert" endeten. Root-SYN-Scans laufen jetzt zusätzlich mit nmap `-sS` (wie UDP/FIN/NULL/XMAS) und dessen Ergebnisse überschreiben die Pool-Schätzung
- Port-Scanner: Die stille Verifikationsrunde des Dart-Pools bekam ein großzügigeres Timeout-Budget (≥ 1 s Basis statt ~600 ms) plus internem Retry, sodass verworfene offene Ports bis zu dreimal antworten dürfen, bevor sie als gefiltert gemeldet werden
- Port-Scanner: Banner-Nachbau (`enrichBanners`) prüft offene Ports jetzt parallel statt sequenziell — ein Host mit vielen offenen Ports hing zuvor sekundenweise pro Port am Scan-Ende fest

## [1.21.0] - 2026-08-13

### Added
- Port-Scanner: Root-nmap-Scans laufen jetzt mit Versionserkennung (`-sV`) — offene Dienste liefern echte Produkt-/Versionsstrings (z. B. „ssh/OpenSSH 8.9p1“), die in den Dienstnamen einfließen. Das funktioniert auch für UDP-Scans, wo die Dart-Banner-Erfassung (nur TCP) bisher gar keine Versionen liefern konnte
- Port-Scanner: Weite Sweeps (z. B. 1–65535) bekommen einen `--host-timeout` von 15 Minuten, damit ein Ziel, das sämtlichen Verkehr verwirft, einen Voll-Scan nicht über eine Stunde blockiert — die bisher erzielten Teilergebnisse werden weiterhin gemeldet

### Changed
- Port-Scanner: UDP-Scans (`-sU`) erben nicht mehr das aggressive `--min-rate` der TCP-Sweeps. UDP-Geschlossen-Erkennung hängt an ICMP-Port-unreachable-Antworten, die Ziele rate-limited — ein erzwungener Burst löste diese Begrenzung aus und verlangsamte den Scan bzw. verlor offene Ports. Natürliche Taktung plus kurzes RTT-Timeout hält UDP-Sweeps schnell und treffsicher
- Port-Scanner: Wird das Sicherheitsbudget (`_boundedDone`) erreicht, bevor nmap beendet ist, wird der verwaiste Root-Prozess jetzt abgetötet, statt im Hintergrund weiterzuscannen. Das Budget ist scan-typ-abhängig: UDP bekommt großzügigere 300 ms/Port, TCP 95 ms/Port

## [1.20.1] - 2026-08-13

### Fixed
- Port-Scanner: Der Fortschrittsbalken blieb während weite Sweeps auf 0 % hängen. Der Dart-Arbeiterpool meldet Fortschritt nur alle 5 Ports (bei 1–1024 ≈ 0,5 %), und `onProgress` verwarf jedes Inkrement unter 0,5 % — jetzt wird jeder echte Fortschrittsschritt durchgereicht (nur das 80-ms-UI-Throttling begrenzt noch die Neubilder)
- Port-Scanner: Beim Standard-SYN-Scan (nmap läuft dort nicht mit) wurden vom Router während des Sweeps verworfene offene Ports (53/443) fälschlich als „Gefiltert" gemeldet und blieben bis zu einem Glückstreffer beim nächsten Scan falsch. Der Arbeiterpool hält solche mehrdeutigen Ports nun zurück und prüft sie in einer leisen Verifikationsrunde nach dem Sweep erneut (geringe Nebenläufigkeit, doppeltes Timeout-Budget); nur harte Ergebnisse (offen/geschlossen) werden live gemeldet
- Traceroute-Topologie: Hops/IPs pro Ziel sammeln und Netzwerk-Karte zeichnen
- Bekannte Netzwerke: Inkrementelle Datensammlung pro Netzwerk (IP, IP-Verlauf, erste/letzte Sichtung)
- Geräte-Zusammenführung über mDNS-Namen, MAC-Adresse, Gerätenamen, Hostnamen oder Fingerprints

## [1.19.1] - 2026-08-13

### Fixed
- Port-Scanner erfasst jetzt alle gescannten Ports (offen/gefiltert/geschlossen) und blendet sie live ein, sobald sie gefunden werden: Der Dart-Arbeiterpool ist die primäre Engine und meldet jeden geprüften Port sofort; nmap läuft nur noch bei gewählten Root-Roh-Scan-Techniken zusätzlich mit und verfeinert dort die Ergebnisse
- Port-Scanner: Banner-Nachbau (`enrichBanners`) greift nur noch offene Ports ab, statt jeden Ergebnis-Eintrag mit 800 ms-Timeout zu verbinden — ein 1–1024-Scan hing zuvor nach der Scan-Phase für Minuten fest und zeigte durchgehend 0 %

## [1.20.0] - 2026-08-13

### Added
- Scan: Neu entdeckte Geräte blenden mit einer weichen Fade/Slide-Animation ein; Tab-Wechsel und Scrollen spielen die Animation nicht erneut ab (einmaliges Claim pro Gerät pro Scan-Lauf)
- Port-Scanner: Letzte Scan-Session bleibt in-memory erhalten — Ziel, Portbereich, Scan-Technik, Ergebnisse und aktiver Status-Filter werden beim Zurückkehren zum Tool wiederhergestellt, ohne erneut scannen zu müssen
- Netzwerk-Scan: Der große zentrierte Lade-Indikator während eines laufenden Scans ist entfernt — stattdessen erscheint der kompakte Lade-Hinweis direkt oben, wo das erste Gerät der Liste stehen würde
- Fortschrittskasten während der Detail-Sammlung „Gerätedetails werden geladen" oberhalb des Balkens; die laufende Technik (z. B. „mDNS · raspberrypi") steht unterhalb des Balkens statt darüber
- ARP-Tabelle wird auf gerooteten Geräten jetzt zuerst rootless gelesen (wie beim Non-Root-Scanner); Root füllt nur noch fehlende Einträge auf, statt die Tabelle zu ersetzen

### Fixed
- Port-Scanner: Router (z. B. Speedport) werfen bei weiten Sweeps SYNs weg, weshalb offene Ports (53/443) in „Basis“/„Alle“ fälschlich als „Geschlossen“ erschienen. `checkPort` erkennt jetzt nur noch einen echten RST (errno 111) als geschlossen, wiederholt verworfene Verbindungen mit verlängertem Timeout und meldet unaufgeklärte Fälle als „Gefiltert“; der Sweep startet zudem mit 30 statt 100 parallelen Verbindungen

### Chore
- Port-Scanner: Hero-Box mit „Standardbetrieb"/„Root-Betrieb"-Hinweis entfernt

## [1.19.0] - 2026-08-12

### Added
- Port-Scan-Ergebnisse lassen sich jetzt nach Status filtern: Filter-Icon oben rechts in der Ergebnisse-Sektion mit „Alle", „Offene Ports", „Geschlossene Ports" und „Gefilterte Ports". Gefilterte Ports erscheinen nur mit Root
- Die Ergebnisliste enthält nun alle gescannten Ports mit Status-Badge (offen/gefiltert/geschlossen) statt nur der offenen
- Ergebnisliste läuft jetzt lazy über `SliverList.builder` statt die komplette Liste beim Scan aufzubauen — ruckelfrei selbst bei vollen 1–65535-Scans

### Changed
- Homescreen-Widgets: Vier native Android Homescreen-Widgets (Scan, Signalstärke, Topologie-Platzhalter, Geräteliste) mit Hintergrund-Sync über SharedPreferences und MethodChannel
- Scan-Benachrichtigung vereinfacht: Während des Scans kein Protokoll-Detail mehr, stattdessen Fortschrittsbalken; nach Abschluss eine wischbare Zusammenfassung mit der Geräteanzahl
- SELinux-Netlink: send()-Verweigerung bei RTM_GETNEIGH auf neueren Geräten als erwarteter Rootless-Pfad dokumentiert, Log-Spam auf Warnungen herabgestuft

## [1.18.3] - 2026-08-12

### Changed
- Port-Auswahl auf ein einziges freies Eingabefeld umgestellt: Einzelne Ports, Bereiche und Kombinationen in einem String (z. B. `22,80,443,1000-2000`) statt getrennter Start-/Endefelder. Whitespace wird gefiltert, die Eingabe streng validiert (1–65535, keine umgekehrten Bereiche, keine Fremdzeichen) mit deutscher Fehlermeldung direkt am Feld
- Der „Nur häufig genutzte Ports"-Schalter ist durch kompakte Preset-Chips ersetzt („Häufige" füllt das Feld mit der bekannten Port-Liste); Presets sind flache Pills und befüllen das Feld per Tap
- Port-Scanner-Screen folgt jetzt durchgängig Material-3-Expressive: animierter Progress mit `ExpressiveLinearProgressIndicator`, M3E-Loader statt Sperr-Spinner während des Scans und sanfte Staffel-Einblendung von Hero, Sektionen und Ergebnistreffern

## [1.18.2] - 2026-08-12

### Fixed
- Port-Scanner-Fortschrittsbalken erstarrte nach dem Start bei ~0 %: Die nmap-Timing-Stamps (`--stats-every`) speisen den Fortschritt jetzt kontinuierlich von 0.1 → 0.9, das Ergebnis-Ende schiebt auf 1.0 — die Anzeige wandert damit während des Scans tatsächlich voran
- Offene Ports werden jetzt live eingeblendet, sobald sie gefunden werden (auch während der Scan noch läuft), statt erst am Ende der komplette Block zu erscheinen
- Doppelter „Port Scanner"-Header: Der Screen baute einen eigenen AppBar, zusätzlich zu dem, den der Tools-Hub erzeugt — der doppelte Titel direkt untereinander ist entfernt
- Port-Scanner-Screen ruckelte sichtbar, weil jeder nmap-Timing-Stamp die komplette Liste neu aufbaute: UI-Updates laufen jetzt maximal alle 80 ms und die animierte Shader-Progressbar ist durch eine schlanke LinearProgressIndicator ersetzt
- Geräte-Auswahl-Blatt („Alle Geräte auswählen") ließ sich nicht hochziehen und klappte sofort zusammen: Das Blatt ist jetzt drag-resizable (30…100 % Höhe) und die Geräteliste scrollt darin

### Changed
- Port-Scan-Geschwindigkeit: Root-Scans laufen mit `--min-rate 1000` (statt 200), unprivilegierte mit `--min-rate 400` plus begrenzten RTT-Timeouts — ein voller 1–65535-Scan braucht deutlich weniger Zeit
- Port-Bereichs-Presets neu geordnet und umbenannt: Basis 1–1024, Web 80–443, Mail 25–587, Datenbank 1433–5432, Alle 1–65535; die Port-Eingabefelder sind kompakter gebaut
- Ziel-Chips in der „Ziel"-Sektion haben jetzt gleichmäßigen Abstand zueinander statt dicht an dicht zu stehen
- Während eines Scans wird der Start-Button zum roten „Scan abbrechen"-Button; abgebrochene Teilergebnisse bleiben sichtbar

## [1.18.1] - 2026-08-12

### Changed
- Port-Scanner-Screen visuell überarbeitet: Hero-Bereich mit Gradient und Radar-Identität, einheitliche Card-Sektionen (Ziel / Port-Bereich / Scan-Optionen) und aufgeräumtes Ergebnis-Layout

## [1.18.0] - 2026-08-12

### Added
- Port-Scan zeigt live, welcher Port gerade gescannt wird („Aktueller Port") — im Port-Scanner-Tool und im Geräte-Dashboard. Im Dart-Arbeitspool exakt, über nmap-Timing-Stempel (`--stats-every 1`) approximiert, damit die Anzeige auf jedem Pfad voranschreitet
- Scan-Typ-Auswahl im Port-Scanner ist jetzt fähigkeitsgesteuert (`ScanCapabilities`): Ohne Root werden nur die tatsächlich nutzbaren Techniken angezeigt (TCP-Connect), mit Root zusätzlich UDP, FIN, NULL und XMAS — ohne ausgegraute „fehlt"-Optionen für Nicht-Root-Nutzer

### Changed
- Device-Cards und Geräte-Details zeigen die MAC-Adresse nur noch an, wenn sie wirklich bekannt ist — statt des Platzhalters „N/A" auf rootlosen Geräten
- Die nmap-Technik wird zentral über die Capability-Schicht gewählt; ein nicht unterstützter Scan-Typ degradiert still auf TCP-Connect (harter Safety-Net in der Engine)

## [1.17.3] - 2026-08-11

### Fixed
- Gerooteter Port-Scan hing endlos: `RootSpawned.exitCode` wurde bislang nur durch explizites Killen des Prozesses abgeschlossen statt bei normalem Prozessende. Spawns laufen jetzt über eine Wrapper-Subshell, die nach `wait` ihre temporären Dateien löscht — die Tail-Erkennung feuert damit auch auf normalem Exit und Streaming-Caller (der nmap-Scan auf gerooteten Geräten) beenden zuverlässig
- Spawn-Temp-Dateien wandern nach `/data/user/0/com.lateinlabs.andora/cache/andora` statt `/tmp`: Auf Builds mit read-only-Rootfs ohne `/tmp` (z. B. Android 14 S22) konnte die Wrapper-Subshell keine Dateien anlegen und jeder gespawnte Prozess brach stillschweigend ab
- `kill` richtet sich bei Kill-by-PID jetzt nach der echten Prozess-PID (aus der PID-Datei), nicht nach der Wrapper-Subshell, und räumt die PID-Datei mit auf
- Port-Scanner-Fortschritt: `done` ist zusätzlich hart begrenzt (`_boundedDone`), sodass hängende nmap-Läufe den laufenden Scan nicht mehr blockieren; der Fortschritt meldet 0.1 beim Start und 0.9 sobald ein Host aufgelöst ist
- AttackResidueCleaner räumt zusätzlich das neue Cache-basierte Wrapper-Verzeichnis ab (Legacy-`/tmp`-Pfad wird weiterhin mitgesäubert)
- Onboarding: Der Benachrichtigungs-Dialog kam nicht zuverlässig, wenn direkt davor der WLAN-/Nearby-Berechtigungsdialog bearbeitet wurde (Android schluckt derart direkt aufeinanderfolgende Requests). Das „Erteilen"-Begehren wird nach kurzem Abstand einmalig wiederholt, damit der Systemdialog erscheint, und bei ausbleibendem Dialog erscheint ein Hinweis auf die Systemeinstellungen

## [1.17.2] - 2026-08-11

### Changed
- Geräte-Anreicherung (MAC, Hersteller, Hostname) läuft jetzt parallel (bis zu 6 Geräte gleichzeitig) statt Gerät für Gerät hintereinander — ein Scan über unbekannte Hosts ist damit deutlich schneller, da nicht mehr jeder Host auf seinen eigenen DNS-/HTTP-Timeout wartet
- UPnP/SSDP-Gerätebeschreibungen werden gleichzeitig statt nacheinander abgerufen — die SSDP-Phase dauert auf größeren Netzwerken spürbar kürzer
- UI-Lag beim Live-Scan behoben: Der 80-ms-Statusticker (laufender IP-Durchlauf, Fortschritt) baut nur noch den kleinen Fortschrittsbereich im Scan-Hero neu auf statt des kompletten animierten Headers — der Header samt Netzwerk-Schaltfläche bleibt während des Scans stabil, Scrollen und Listengrößen ruckeln nicht mehr

## [1.17.1] - 2026-08-11

### Fixed
- Port-Scan verlor Hosts mit offenen Ports: Der nmap-grepable-Parser verlangte ein `Ignored State:`-Feld am Zeilenende. Geräte, bei denen nmap dieses Feld weglässt (z. B. Router, die nur wenige Dienste beantworten), wurden komplett übersprungen und meldeten fälschlich „0 offene Ports". Der Parser akzeptiert jetzt auch Zeilen, die direkt nach dem letzten Port enden.
- „Nur häufig genutzte Ports" im Port-Scanner hat jetzt wirklich nur die ~22 bekannten Dienste gescannt: Zuvor lief über nmap trotzdem der komplette 1–1024er-Bereich, weil der Schalter nicht an den nativen Scanner durchgereicht wurde.
- Port-Scanner-Ergebnisse zeigen jetzt Dienstname, Banner und erkannte Version statt nur der Portnummer (Banner werden nach einem nmap-Scan nachgeholt).
- Neue „Offline-Datenbank (OUI)"-Kachel direkt in den Einstellungen (System-Bereich) mit Status, Eintragszahl und „Aktualisieren"-Button samt Fortschrittsanzeige.

## [1.17.0] - 2026-08-11

### Added
- Offline-OUI-Register: Die App lädt das offizielle IEEE-MA-L-Register (~40k Hersteller) automatisch im Hintergrund, wenn die lokale Kopie fehlt oder älter als 30 Tage ist. Herstellererkennung funktioniert damit vollständig offline mit aktuellen Daten. Die Einstellungen („Datenquellen & Genauigkeit") zeigen die OUI-Datenbank mit Eintragszahl, letztem Update-Datum und einem „Jetzt aktualisieren"-Button mit Fortschrittsanzeige.

## [1.16.2] - 2026-08-11

### Fixed
- Offline-Herstellererkennung funktioniert wieder: Der lokale OUI-Lookup baute seine Suchschlüssel im Bindestrich-Format („XX-XX-XX") auf, während die eingebundene Datenbank Doppelpunkte („XX:XX:XX") verwendet. Dadurch matchte nie ein Eintrag – jeder Gerätehersteller musste über die (ratenbegrenzte) Online-API aufgelöst werden und fiel ohne Netz auf „Unbekannt" zurück

## [1.16.1] - 2026-08-11

### Changed
- Host-Discovery deutlich beschleunigt: der TCP-Connect-Sweep probiert nun 16 Hosts parallel (statt 8) und nutzt ein 300-ms-Connect-Timeout (statt 400 ms). Ein kompletter /24-Durchlauf dauert dadurch im Worst Case nur noch rund ein Drittel

## [1.16.0] - 2026-08-10

### Fixed
- Rootloser Netlink-Helper liefert jetzt wirklich echte MAC-Adressen auf stock-Geräten: `targetSdk` wird auf 31 festgezurrt (wie bei der Ning-App), damit Andora in der SELinux-Domain `untrusted_app_30` läuft. Ab `targetSdk` 32 (Domains `untrusted_app_32`/`untrusted_app`) verweigert SELinux den NETLINK_ROUTE-Dump, wodurch die ARP-/Neighbor-Tabelle ohne Root nicht mehr lesbar war – der seit v1.14.0 vorhandene NDK-Helper griff ins Leere. Mit `targetSdk 31` erscheinen IP→MAC-Zuordnungen samt Hersteller wieder ohne Root im Scan

## [1.15.0] - 2026-08-10

### Changed
- Smart Ordering im Host-Sweep: IPs, die in den letzten Scans (Snapshot-Historie, bis zu 20) wiederholt gesehen wurden, werden zuerst sondiert — bekannte Geräte tauchen dadurch sofort im Ergebnis auf statt erst nach dem kompletten 1..254-Durchlauf. Ties bleiben numerisch aufsteigend

## [1.14.0] - 2026-08-10

### Added
- Rootloser Netlink-Helper (NDK/JNI, `libandora_netlink.so`): liest die ARP-/Neighbor-Tabelle sowie lokale IP-Adressen und Interfaces über einen ungebundenen NETLINK_ROUTE-Socket (Ansatz von `ip-neigh-sdk30`). Umgeht damit die SELinux-Beschränkung, die Apps ab Android 10 ohne Root `/proc/net/arp` und `ip neigh` verweigert – Geräte-Erkennung findet jetzt auch auf stock-Geräten IP→MAC-Zuordnungen
- Neue MethodChannel-Abrufe (`getNeighborTable`, `getLocalAddresses`, `getInterfaces`) als Grundlage für „Bekannte Netzwerke" (lokale Subnetze pro Interface)
- `NeighHelper`-Fallback auf die bisherigen `/proc`- und `ip neigh`-Pfade für Linux/gerootete Geräte

## [1.13.0] - 2026-08-10

### Added
- Non-invasiver Live-Sicherheits-Audit für Geräte & Netzwerk (SecurityAuditService) über 6 Kategorien:
  1. Unsichere Protokolle (Telnet, FTP, HTTP-only, SNMP)
  2. Unauthentifizierte Daten-Dienste (Redis PING/INFO, MongoDB Admin-Probe, Elasticsearch HTTP 200, MQTT CONNACK)
  3. Banner- & CVE-Abgleich (vsftpd 2.3.4, alte OpenSSH <6.7, Apache 2.4.49 Lücke)
  4. Read-Only SNMP-Community-Probe (`public`/`private` GET)
  5. TLS-Zustandsprüfung (Zertifikatsablauf, Selbstsignierung via TLS-Handshake)
  6. UPnP / NAT-Exposition (Gateway-Port-Weiterleitungen per SOAP `GetGenericPortMappingEntry`)
- M3 Expressive Indeterminate Progressbar im Port-Scan des Gerätedetails (spiegelt die nmap-Streaming-Eigenschaft wider, da nmap Hostzeilen erst am Ende liefert; schaltet bei granularen Events automatisch auf Prozent um)
- Risiko-Score (0–100) pro Gerät und Netzwerk-Sicherheitsbericht
- Re-Probing von Banners nach nmap-Scans zur sofortigen Anzeige im Gerätedetail & CVE-Erkennung

### Fixed
- Irreführender Text „Offline / No Banner" in der Port-Zeile durch „Kein Banner erfasst" ersetzt
- Falsches `onProgress(1.0)` beim Eintreffen des ersten Port-Ergebnisses entfernt, das den Ladebalken sofort auf 100% springen ließ

## [1.12.1] - 2026-08-10

### Fixed
- Gerätedetail konnte abstürzen, wenn die Sticky-Schnellaktionen auf dem Gerät höher renderten als die deklarierte Sliver-Höhe (SliverGeometry/Null-Check in der Viewport-Paint). Header füllt nun exakt die deklarierte Höhe

## [1.12.0] - 2026-08-10

### Added
- Gerätedetail als Live-Dashboard: Netzwerk-Details (Hersteller, Hostname, IPv6, Latenz), Offene Ports & Dienste mit direktem Port-Scan und Browser-Öffnen (HTTP/HTTPS), Sicherheits- & Audit-Karte (unsichere Protokolle, Remote-Zugriff)
- Geräte umbenennen: eigene Namen werden lokal gespeichert (per MAC stabil über DHCP) und in Liste + Detail überall angezeigt
- Live-Latenz-Sparkline im Detail-Dashboard aus den Monitoring-History-Daten
- Sticky-Schnellaktionen im Detail (Monitoring, Port-Scan, WoL, Isolieren) auch beim Scrollen sichtbar
- Geräte-Liste bleibt während und nach dem Scan nach IP sortiert
- Scan-Fortschritt zeigt nach abgeschlossenem TCP-Sweep eine unbestimmte Phase „Sammle Gerätedetails“

### Changed
- Interface-Auswahl in den Einstellungen: entdeckte Netzwerk-Interfaces mit IPv4 als Dropdown statt freiem Textfeld
- Geräte-Icon/Farb-Logik in gemeinsames Widget ausgelagert (Liste + Detail konsistent)

### Chore
- Netzwerk-Monitoring, History, SSDP und WoL in eigenen `NetworkMonitoringProvider` ausgelagert
- Wi-Fi-Zustand (Verbindungsdetails, Kanalbelegung, Standort-Heuristik, Auto-Refresh) aus dem `ScannerProvider` in einen eigenen `WifiProvider` ausgelagert

## [1.11.0] - 2026-08-09

### Changed
- Host-Sweep in persistentes Background-Isolate mit Streaming ausgelagert (UI bleibt flüssig, höhere Scan-Parallelität 1–254)
- Port-Scanner als Isolate-Worker-Pool (max. 50–100 Sockets) mit SendPort-Streaming statt Batch-`Isolate.run`
- OUI-Datenbank wird als JSON-String in das Worker-Isolate übergeben und dort geparst (kein Kopieren einer ~40k-Map durch SendPort)

## [1.10.1] - 2026-08-09

### Fixed
- Aufräum-Routine beim Start (Root bestätigt) + vor jeder Attacke: entfernt iptables-REDIRECT/DROP-Regeln, setzt ip_forward zurück und killt verwaiste Daemons aus abgestürzten Sessions, damit DNS/DHCP-Umleitung nach einem App-Kill nicht ohne Neustart kaputt bleibt
- Parse/Scan-Fehler werden nicht mehr verschluckt — nmap `-oG`, SSDP-XML, avahi-browse und die Scan-Pipeline schreiben Ausnahmen in das Tool-Log

## [1.9.1] - 2026-08-09

### Fixed
- Host Discovery als serielles Rolling-Fenster mit Short-Circuit beim ersten offenen Port

## [1.9.0] - 2026-08-09

### Added
- Signalverlauf-Achsen mit reinen Zahlen + dBm/Sekunden-Titeln
- Zahnrad-Einstellungen für Signalverlauf
- 500ms-Sampling für Signalverlauf

### Changed
- Kanalbelegung kompakter (kleinere Titel, weniger Höhe)

### Fixed
- Scan-UI-Lag — Fingerprint-Pool seriell statt 4 parallelen nmap-Prozessen
- Theme-Instanzen gecacht (kein Toggle-Lag)
- Tag/Nacht-Modus persistent

### Removed
- Refresh-FAB aus WiFi-Scan

### Chore
- App-Untertitel auf 'Netzwerk Scanner'
- i18n-Roadmap in AGENTS/README
- Gitignore + getracktes android/build-Artefakt entfernt

## [1.8.0] - 2026-08-09

### Added
- Fingerprint live sobald Hosts gefunden
- Glatter Fortschritt für Fingerprint
- nmap -oG Parser liest alle offenen Ports

### Changed
- Kanal-Beacons mit SSID/BSSID
- Signalverlauf auf fl_chart (Zeit/dBm-Achsen)

## [1.7.1] - 2026-08-09

### Fixed
- Network-diagnose screen missing Material ancestor
- Settings tile text overflow

## [1.7.0] - 2026-08-09

### Added
- Paralleles Fingerprint mit Fortschrittsanzeige
- Early mDNS names
- Runtime permission re-request
- jniLibs packaging

### Fixed
- Real location-gate SSID fix

### Changed
- Live device streaming
- Fleet history
- No-root tool resilience

### Chore
- AGENTS.md workflow rules (commit/version/push-to-devices)
- Full README with TODO roadmap
- M3E design guide

## [1.5.1] - 2026-08-08

### Added
- Animated WiFi pull-to-refresh

### Fixed
- Device-log fixes

### Changed
- Pull-to-refresh uses M3E polygon morph loader (device-sweep style)

## [1.5.0] - 2026-08-07

### Added
- M3E Loading
- Network Diagnostics
- ToolLogService
- Rootless MAC
- mDNS/SSDP Enrichment

### Fixed
- Port-Scan Fix

### Changed
- Linux parity tools (pcap/export paths, avahi fallback, adb pull, log labels, guards)
- Linux system tools, apt install guide, raw-frame helpers
- Persistent root shell (libsu-style)
- Refactor onto RootSession

## [1.4.1] - 2026-08-07

### Changed
- Wifi_scan plugin mit native WifiManager scan ersetzt (drop KGP)

## [1.4.0] - 2026-08-07

### Added
- Bugreport tool
- Linux parity
- Port scanner tool
- Loading-as-list-item
- Location/wifi detection

### Changed
- Card redesign

## [1.3.0] - 2026-08-07

### Added
- Nmap without root
- Progressive streaming scan
- Own-device badge
- ARP-aware MACs

### Fixed
- German fix

## [1.2.0] - 2026-08-07

### Added
- M3E loading trailer
- Background OS fingerprinting

### Removed
- Search/filters

### Changed
- Hostname-anchored cards

## [1.1.0] - 2026-08-07

### Added
- Isolation UI
- Offline MAC/OEM db

### Changed
- Perf & M3 Expressive polish

## [1.0.0] - 2026-08-07

### Added
- Andora network intelligence app
- Settings & Tools tabs
- Permission-free RSSI
- Tightened nav
- Decluttered UI

### Changed
- Cleanup

### Removed
- Offensive network tools (ARP spoof/blackhole, DNS & DHCP spoof, sniffing)

[Unreleased]: https://github.com/Grinsefein/andora/compare/v2.0.0...HEAD
[2.0.0]: https://github.com/Grinsefein/andora/compare/v1.25.1...v2.0.0
[1.25.1]: https://github.com/Grinsefein/andora/compare/v1.25.0...v1.25.1
[1.25.0]: https://github.com/Grinsefein/andora/compare/v1.24.0...v1.25.0
[1.24.0]: https://github.com/Grinsefein/andora/compare/v1.23.0...v1.24.0
[1.23.0]: https://github.com/Grinsefein/andora/compare/v1.22.0...v1.23.0
[1.22.0]: https://github.com/Grinsefein/andora/compare/v1.21.2...v1.22.0
[1.21.2]: https://github.com/Grinsefein/andora/compare/v1.21.1...v1.21.2
[1.21.1]: https://github.com/Grinsefein/andora/compare/v1.21.0...v1.21.1
[1.21.0]: https://github.com/Grinsefein/andora/compare/v1.20.1...v1.21.0
[1.20.1]: https://github.com/Grinsefein/andora/compare/v1.20.0...v1.20.1
[1.20.0]: https://github.com/Grinsefein/andora/compare/v1.19.1...v1.20.0
[1.19.1]: https://github.com/Grinsefein/andora/compare/v1.19.0...v1.19.1
[1.19.0]: https://github.com/Grinsefein/andora/compare/v1.18.3...v1.19.0
[1.18.3]: https://github.com/Grinsefein/andora/compare/v1.18.2...v1.18.3
[1.18.0]: https://github.com/Grinsefein/andora/compare/v1.17.3...v1.18.0
[1.18.1]: https://github.com/Grinsefein/andora/compare/v1.18.0...v1.18.1
[1.18.2]: https://github.com/Grinsefein/andora/compare/v1.18.1...v1.18.2
[1.17.3]: https://github.com/Grinsefein/andora/compare/v1.17.2...v1.17.3
[1.17.2]: https://github.com/Grinsefein/andora/compare/v1.17.1...v1.17.2
[1.17.1]: https://github.com/Grinsefein/andora/compare/v1.17.0...v1.17.1
[1.17.0]: https://github.com/Grinsefein/andora/compare/v1.16.2...v1.17.0
[1.16.2]: https://github.com/Grinsefein/andora/compare/v1.16.1...v1.16.2
[1.16.1]: https://github.com/Grinsefein/andora/compare/v1.16.0...v1.16.1
[1.16.0]: https://github.com/Grinsefein/andora/compare/v1.15.0...v1.16.0
[1.15.0]: https://github.com/Grinsefein/andora/compare/v1.14.0...v1.15.0
[1.14.0]: https://github.com/Grinsefein/andora/compare/v1.13.0...v1.14.0
[1.13.0]: https://github.com/Grinsefein/andora/compare/v1.12.1...v1.13.0
[1.12.1]: https://github.com/Grinsefein/andora/compare/v1.12.0...v1.12.1
[1.12.0]: https://github.com/Grinsefein/andora/compare/v1.11.0...v1.12.0
[1.11.0]: https://github.com/Grinsefein/andora/compare/v1.10.1...v1.11.0
[1.10.1]: https://github.com/Grinsefein/andora/compare/v1.9.1...v1.10.1
[1.9.1]: https://github.com/Grinsefein/andora/compare/v1.9.0...v1.9.1
[1.9.0]: https://github.com/Grinsefein/andora/compare/v1.8.0...v1.9.0
[1.8.0]: https://github.com/Grinsefein/andora/compare/v1.7.1...v1.8.0
[1.7.1]: https://github.com/Grinsefein/andora/compare/v1.7.0...v1.7.1
[1.7.0]: https://github.com/Grinsefein/andora/compare/v1.5.1...v1.7.0
[1.5.1]: https://github.com/Grinsefein/andora/compare/v1.5.0...v1.5.1
[1.5.0]: https://github.com/Grinsefein/andora/compare/v1.4.1...v1.5.0
[1.4.1]: https://github.com/Grinsefein/andora/compare/v1.4.0...v1.4.1
[1.4.0]: https://github.com/Grinsefein/andora/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/Grinsefein/andora/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/Grinsefein/andora/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/Grinsefein/andora/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/Grinsefein/andora/releases/tag/v1.0.0
