# Instalacja, konfiguracja i odzyskiwanie

## Wybór procedury

| Cel | Procedura |
| --- | --- |
| Testy lokalne bez radia | [Emulator z danymi syntetycznymi](LOCAL_DEVELOPMENT.md#android-emulator). Nie uruchamiaj testów instalatora ani galerii na radiu. |
| Analiza braku akcji | [Pobierz diagnostykę](#read-only-failure-capture-before-opening-or-updating-the-app) przed otwarciem menu lub zmianą wersji. |
| Zmiana starego identyfikatora aplikacji | [Migracja](MIGRATION.md) ma osobne kroki i zabezpieczenia. Nie używaj zwykłego instalatora. |
| Aktualizacja APK na tym samym radiu | [Aktualizacja bez kopii](#current-normal-update-one-map-no-backups) wymaga zgodności mapy, geometrii i całego pliku nawigacji z urządzeniem. |
| Zmiana celów w zgodnej aplikacji | [Import pełnego pliku](NAVIGATION.md) przez systemowy selektor. Aktualizacja samego APK nie służy do zmiany listy. |
| Odnowienie poświadczeń | [Logowanie i odczyt rutyn](#odnowienie-danych-roborock), potem zapis bez uruchamiania sprzątania. |

Działania na urządzeniu wymagają osobnej zgody. Zachowaj lokalny klucz podpisu.
Wersja publiczna po ręcznym wyborze Maps blokuje oczekujący start multimediów.
Wariant lokalny może zachowywać się inaczej. Porównaj działanie przed wymianą
i zachowaj zainstalowane funkcje. Sam numer wersji nie potwierdza zgodności.
Aktualizacja [Routebook](../routebook/docs/HOME_DEV.md) jest niezależna od radia.

## Ręczny test internetu

W menu wybierz **Test internetu**. Pomiar korzysta z domyślnego łącza Androida.
Przy połączeniu przez hotspot widoczny transport to Wi-Fi. Jedna próba przesyła
maksymalnie 32 MiB danych pomiarowych, do czego operator może doliczyć narzut sieci.
Po zmianie łącza rozpocznij nową próbę, aby uzyskać wynik dla aktualnej sieci.
Informacja o braku dostępu przy aktywnej sieci komórkowej może pomóc w diagnostyce
karty SIM. Stan konta i termin ważności usługi potwierdza operator.

## Read-only failure capture before opening or updating the app

Resolve an owner-only `PRIVATE_DIR` outside every Git repository (0700). With the existing
authorized radio connection, collect to a new directory whose parent already exists:

```sh
python3 scripts/automation-diagnostics.py collect --serial DEVICE_SERIAL \
  --output "$PRIVATE_DIR/new-capture"
python3 scripts/automation-diagnostics.py summarize "$PRIVATE_DIR/new-capture"
```

The tool checks the existing ADB device state, reads app-private `diagnostics.txt` and
up to seven retained older segments via `run-as`, and captures allowlisted service dump fields. It never
starts/stops/installs the app or reads configuration, firmware logcat or the Routebook
database. It creates a 0700 capture directory and 0600 journal, monitor and summary files;
an existing output directory is rejected. Console output is category-only. Keep all captures
private, including coarse location-quality and action timing evidence.

The summary groups process/attempt timelines with original observation wall/elapsed times,
current departure rejection/GPS buckets and cycle/reservation state. Bounded retention,
dropped asynchronous rows and process death can leave gaps: absence of a row is not proof
that no action occurred. Read the complete correlation before blaming GPS, detector, queue
or phone IPC. See STARTUP_DIAGNOSTICS.md. Missing hardware blocks capture; do not open/reset
the app merely to produce a success result.

## Current normal update: one map, no backups

The normal updater creates no APK/data/map backup, sidecar manifest/audit or saved installation
receipt and performs no automatic rollback. The [migration](MIGRATION.md) is a separate operation.

Build the signed local APK and reuse the exact existing `$PRIVATE_DIR/maps/places.sqlite`.
Do not rebuild or overwrite the matching local map for an APK update. Even a rebuild
with the same OSM source may change bytes and block installation. Set `PRIVATE_DIR`
as described [below](#prywatny-katalog), `DUDU_CURRENT_NAVIGATION` to the complete
private file matching the radio, and `DUDU_ADB` to the existing authorized adb executable
or wrapper. The normal updater requires all four private inputs, including navigation.
The builder keeps schema/source/date/policy metadata and heading source proof inside SQLite.
Existing schema2/3 packs are validated directly without a companion file. Schema2 requires
code23+; schema3 requires code29+. APK/map compatibility and the supplied APK signature are
checked before mutation; Android `install -r` enforces replacement signing identity. Never
uninstall or downgrade to bypass a rejection.

```sh
python3 scripts/install-radio.py --config "$PRIVATE_DIR/config.json" \
  --roborock "$PRIVATE_DIR/roborock/routine-credentials.json" \
  --navigation "$DUDU_CURRENT_NAVIGATION" --map "$PRIVATE_DIR/maps/places.sqlite" \
  --apk app/build/outputs/apk/debug/app-debug.apk --adb "$DUDU_ADB"
```

Repeat `--adb` for another existing server wrapper. Discovery uses existing authorization,
cached private endpoint and mDNS; no pairing or broad LAN scan. Missing/ambiguous devices stop.
It compares installed geometry/navigation and preserves the actual enabled state. Audio mode,
visible UI and service state provide repeated conservative idle observations; they do not prove
fresh vendor HFP idle. Unknown/busy state prevents stopping the app. After the first idle check,
maintenance/install-verification block new admission; a second idle check waits for any existing
cleanup. Only then does it force-stop and compare safety/session state in memory.

The October19 radio path reads the existing Wispr steering adapter's permission-protected
`ProbeReceiver` DUMP into its private redacted `window-tree.json`. It checks a connected
service, a fresh device-monotonic timestamp, exact node counts and complete child/root trees.
Missing/disconnected/stale/truncated probes block the operation; there is no UIAutomator
fallback or accessibility-setting change. A running Dudu process requires explicit
`action_busy=false`; a missing service is accepted only with a successful parsed process
listing proving no Dudu process. These observations still cannot certify vendor HFP idle.

Equal map SHA-256 skips transfer and preserves map mtime. **Changed/missing/corrupt remote
maps currently block before overwrite or SQLite sidecar cleanup.** The admission marker is
not a map-reader lock: a notification listener/task can restart the process, and monitor/trip
construction is not universally guarded before map access. Process-absence checks surround
equal-map cleanup, but cannot enforce exclusion across a large transfer. That stronger gate
must be implemented and verified before direct replacement/repair is enabled. No `.new`,
previous or second map is made. Local malformed maps
are rejected before touching the radio. Input/managed directory symlinks are refused. Cleanup
only removes the exact recognized `places.*` historical artifact names in `radio_update.py`
from the selected map parent and radio `no_backup`. It never searches other directories or
infers ownership from extensions.

**Separate destructive cleanup, only with explicit authorization.** The following commands
delete verified historical artifacts. Skip both during normal updates. For a one-time cleanup,
select only the approved managed directories.

```sh
python3 scripts/cleanup-update-artifacts.py "$PRIVATE_DIR/maps"
python3 scripts/cleanup-update-artifacts.py "$PRIVATE_DIR/radio-backups"
```

This nonrecursive helper removes old maps only when an old builder manifest, computed hash,
actual database metadata/counts and any bound heading-audit hash all agree. It preserves
canonical `places.sqlite`. Historical `before-update-*` directories require exactly the known
files, matching SHA manifest and a recognized optional receipt. All candidates are inspected
before deletion; symlinks/path escapes/unexpected backup contents reject the run. Unrelated
files and unproven map versions remain untouched. No owner cleanup was run during development.

The persistent install-verification block survives successful import until configuration,
full navigation, daily quota/dial cooldown/journey/departure/overlay preferences, trip state,
APK/map hashes and effective permissions pass verification. Then the wrapper releases it,
starts monitoring and checks the visible passive trip resource/control structure. The probe
redacts Dudu strings, so Start/Pauza/Reset/time text is not verified by this smoke. Existing
trip sessions may resume counting.
Preflight refusal leaves the existing installation alone. After blocking starts, the updater
attempts to retain or re-establish the block on failure. If contact was lost, verify the markers
before recovery. There is no automatic restore, rollback or data clearing. It never force-stops a call that may have begun after release. Repeat the same command
with valid inputs to finish after an already-consumed import when the map already matches.
Map repair remains blocked pending the enforced quiescence gate described above.
Do not remove the block manually to open an incomplete map.

The script prints a sanitized result and saves no receipt. A successful local/emulator update
is not physical-radio acceptance. This change performed no physical installation, driving/wake
check or cleanup of owner archives. The older national-map and RC3 evidence remains historical.


## Instalacja i konfiguracja

Komponent menu to `.ui.MainActivity`, a wybudzenia `.startup.HomeWakeActivity`.
Konfiguracja zadania DUDU jest konieczna po vendorowym force-stop. Procedura i status
testów są w [diagnostyce startu](STARTUP_DIAGNOSTICS.md).

## Zasady dla operatora i kolejnego agenta

Pracuj w tym repozytorium, nie w prywatnym poprzedniku. Nie potrzebujesz starej sesji czatu:
kontrakt jest w [FUNCTIONAL.md](FUNCTIONAL.md), technika w [ROBOROCK.md](ROBOROCK.md),
aktualne dowody w [VERIFICATION.md](VERIFICATION.md). Nigdy nie zakładaj, że historyczny numer,
adres ADB lub pakiet poświadczeń nadal są poprawne. Nie wyświetlaj sekretów w terminalu/chacie.

Aktualizacja radia wymaga: żadnej trwającej rozmowy ani akcji,
autoryzowane ADB oraz przygotowane prywatne pliki. Nie odinstalowuj aplikacji i nie czyść danych.
Testy fizycznych akcji wykonujemy dopiero w aplikacji zainstalowanej na radiu - nie z komputera.

## Prywatny katalog

`PRIVATE_DIR` wskazuje katalog poza wszystkimi repozytoriami (0700); pliki mają 0600.
W instalacji właściciela jest to sąsiedni katalog `dudu-home-private`. Jego
`CURRENT_IMPLEMENTATION.md` wskazuje lokalne archiwum, konfigurację i ostatni stan bez potrzeby
odtwarzania czatu. Nie kopiuj zawartości do Git ani publicznych issue.

```text
PRIVATE_DIR/
  config.json                       # prywatny numer, GPS, źródła i instalacyjne metadane
  roborock/routine-credentials.json  # minimalny pakiet do wykonania Full Cleaning
  navigation.json                   # trzy prywatne sloty/listy, schemat w NAVIGATION.md
  maps/                            # one final places.sqlite; no update backups
  archive-.../                      # oryginalny projekt, APK, podpis i pełne logi kalibracji
  replay/                          # prywatne dane wejściowe detektora
```

Archiwów nie usuwamy. Pierwotne osiem przejazdów jest zachowane poza repozytorium wraz z sumami
kontrolnymi i audytem. Dane historyczne są opisane oddzielnie od odczytanych z aktualnego radia.
Google Password Manager **nie jest wykonanym backupem**: poprzednia próba automatycznego zapisu
została zablokowana przez zabezpieczenia przeglądarki. Nie obchodź tej blokady. Użytkownik może
wykonać dodatkowy zapis ręcznie; działanie aplikacji nie zależy od tego menedżera.

## Format konfiguracji

Publiczny `config.example.json` dokumentuje nazwy pól, nie jest gotowy do jazdy.
W prywatnej kopii uzupełnij cztery punkty albo ustaw `points: null` bez `--enable-automation`,
aby wyłączyć zdarzenia domowe. Niezależne wykrywanie jazdy może nadal uruchamiać multimedia.
Współrzędne są w stopniach WGS84; punkt parkingu jest odniesieniem, a nie jedynym dopuszczalnym miejscem.

| Pole | Kontrakt |
|---|---|
| `schema_version` | Instalator przyjmuje historyczne 1 i aktualne 2; do aplikacji wysyła 2 |
| `gate_number` | Poprawny, znormalizowany numer lub null; null zachowuje istniejący numer |
| `gate_number_verified_on_current_device` | Nie wystarczy historyczne true: instalator porówna numer z bieżącymi preferencjami radia |
| `points.parking` | Środek obszaru parkowania |
| `points.gate` | Brama; RC3 nie wymaga ruchu w jej kierunku dla wczesnego wyjazdu |
| `points.approach` | Punkt podejścia przy powrocie. Przy wyjeździe tylko obserwacja trasy, bez komendy sprzątania |
| `points.junction` | Skrzyżowanie identyfikujące właściwy powrót i dalszy wyjazd |
| `automation_enabled` | Samodzielny `configure-device.py` używa flagi `--enable-automation`. Zwykła aktualizacja APK odczytuje i zachowuje stan z radia |
| `roborock` | Minimalny pakiet z [ROBOROCK.md](ROBOROCK.md), zwykle dostarczany oddzielnym plikiem przez `--roborock`; null zachowuje istniejący |

Sekrety nie są Gradle properties, BuildConfig, zasobami ani argumentami ADB. Instalator przesyła
zawartość przez stdin. Ścieżki plików mogą być argumentami; ich zawartość nie.

## Przygotowanie i aktualizacja

1. Sprawdź `git status`, aktywną gałąź i [VERIFICATION.md](VERIFICATION.md). Zbuduj
   `./gradlew assembleDebug assembleDebugAndroidTest lintDebug`. Zachowaj prywatny klucz podpisu.
2. Odczytaj aktualny stan ADB. Jeśli brak radia, zakończ możliwe prace lokalne; nie zaznaczaj
   instalacji lub testów jako wykonanych. Historyczny adres może się zmienić.
3. Uruchom walidację bez kontaktu z radiem:

   ```sh
   python3 scripts/configure-device.py DEVICE_SERIAL "$PRIVATE_DIR/config.json" \
     --roborock "$PRIVATE_DIR/roborock/routine-credentials.json" --enable-automation --dry-run
   ```

   To sprawdza format, zakres geometrii i dozwolony endpoint; **nie** sprawdza ważności autoryzacji,
   numeru z urządzenia, fizycznej lokalizacji ani podpisu zainstalowanego APK.

4. Aktualizację APK z dotychczasową mapą wykonaj przez `install-radio.py` z bieżącej procedury powyżej.
   Nie dodawaj katalogu backupu. Instalator zachowuje dane aplikacji i sprawdza je przed odblokowaniem.
5. Sama wymiana konfiguracji w już zgodnym APK używa `configure-device.py` bez `--apk`:

   ```sh
   python3 scripts/configure-device.py DEVICE_SERIAL "$PRIVATE_DIR/config.json" \
     --roborock "$PRIVATE_DIR/roborock/routine-credentials.json" \
     --navigation "$PRIVATE_DIR/navigation.json" --enable-automation
   ```

   Porównuje numer z urządzeniem, czeka na idle, zakłada maintenance i atomowo zapisuje
   jednorazowy import. Nie zmienia bieżącego pliku konfiguracji tylko po to, by zatrzymać automat.
   Bez `--enable-automation` docelowa konfiguracja celowo wyłącza automat; to jawna zmiana konfiguracji.
6. Otwórz menu, aby zużyć inertny import. Sprawdź sekcje i uprawnienia bez wypisywania wartości.
   Import usuwa własny maintenance, zachowuje zewnętrzny install-verification, jeśli taki istnieje.
   Niskopoziomowe `configure-device.py --apk` zawsze zostawia install-verification; pełne
   aktualizacje APK kończy `install-radio.py`, który weryfikuje stan przed odblokowaniem.
   Dzienny limit, cooldown, sesja podróży i stan przejazdu pozostają zachowane. W razie błędu
   popraw wejście i ponów import; nie kasuj danych ani blokad na ślepo.
7. Autostart DUDU powinien wskazywać `.startup.HomeWakeActivity`; BOOT_COMPLETED nie potwierdza
   vendorowego wybudzenia. Próby fizyczne i świeży GPS pozostają osobną weryfikacją.

Świeża instalacja dla innego użytkownika: `scripts/install-on-device.sh DEVICE_SERIAL`, potem
formularz numeru na postoju. Helper odmawia aktualizacji już istniejącej aplikacji. Dla tego
radia używamy wyłącznie zabezpieczonej aktualizacji bez kopii. Nie uruchamiaj baseline'u
automatycznie po instalacji - stary baseline po starcie z zapisanym numerem dzwoni.

Helper świeżej instalacji wymaga dokładnie jednego jawnego DEVICE_SERIAL. Przed buildem
odczytuje listę pakietów, również tych z zachowanymi danymi (`pm list packages -u`). Błąd ADB,
pusta lista lub nierozpoznany format przerywają pracę, zamiast oznaczać brak aplikacji.
Instalacja nie używa `-r`: pojawienie się pakietu po sprawdzeniu nie pozwala na jego cichą
aktualizację. Nie ma automatycznego ponowienia ani uruchomienia aplikacji. Regresję sprawdza
`python3 scripts/test-fresh-installer.py` na atrapach ADB/Gradle, bez operacji na urządzeniu.

## Minimalna sesja akceptacyjna na radiu

Wybierz tylko próby objęte zgodą, których nadal brakuje dla badanego wydania.
[Rejestr weryfikacji](VERIFICATION.md) oddziela wcześniejsze wyniki od nowych obserwacji.
Przed otwarciem menu zachowaj diagnostykę startu. Po pełnym rozruchu sprawdź bazę
licznika, automatyczny monitoring i pierwszy dobry GPS. Po zużyciu okazji jazdy
obserwuj dwa rzeczywiste cykle uśpienia i wybudzenia, a także krótki postój bez
wzrostu licznika. Nie kasuj preferencji ani nie wprowadzaj sztucznego sygnału zapłonu.

W „Ustawienia > Yanosik i Spotify: dostęp” sprawdź zgodę i faktyczne połączenie
obserwatora powiadomień. Obecna usługa Yanosika oznacza pominięcie startu. Brak
sygnału przy prawidłowym odczycie pozwala na próbę. Nieznany stan oznacza pominięcie
bez ponowienia. Żadna ścieżka nie żąda powrotu do pulpitu. Po żądaniu startu
Yanosika trzeba odczekać 10 s przed Spotify. Sprawdź słyszalny dźwięk oddzielnie
od wyniku PLAYING oraz upewnij się, że multimedia nie zasłaniają ręcznie wybranej
nawigacji. Samo nadanie zgody nie rozpoczyna akcji.

Zanim kierowca ruszy, operator ma potwierdzony dostęp do logów i gotowość konfiguracji.
Podczas jazdy kierowca nie obsługuje UI ani terminala. Nie potrzeba kolejnych ośmiu tras.

1. **Na postoju:** otwórz menu. Zapis numeru/formularza nie wywołuje akcji. Jeśli numer był
   zmieniany, zrestartuj aplikację w ciągu 60 s i sprawdź blokadę bez dial. Nie podmieniaj
   prawdziwej autoryzacji na fikcyjną tylko po to, żeby wymuszać błąd na chmurze.
2. **Brama ręczna:** po cooldown wybierz kafelek. W logach własny dial → outgoing → hangup → idle;
   ekran wraca do menu. Jedna próba. Przy istniejącej rozmowie aplikacja ma odmówić i jej nie rozłączyć.
3. **Full Cleaning ręczne:** kafelek na radiu, jedno żądanie, wynik, powrót do menu. Potwierdź
   uruchomienie właściwej rutyny w telefonie. **Nie zatrzymuj automatycznie sprzątania.** Użytkownik
   decyduje w aplikacji Roborock, co dalej. Ręczny start nie zużywa limitu automatycznego.
4. **Wyjazd:** z zaparkowanego auta uruchom radio i silnik. Sam start niczego nie wywołuje.
   Potwierdź dobry GPS w obszarze parkowania, rusz w dowolnym kierunku, także cofając:
   po 3 s kwalifikowanego ciągłego ruchu powstaje zdarzenie jednej próby bramy. Snapshot i
   świeży idle telefonu nadal poprzedzają dial, więc czas zdarzenia nie jest czasem połączenia.
   Sprawdź postój/zły GPS/przerwę ponad 2 s oraz brak ponowienia po restarcie/menu.
   Sukces własnego automatycznego połączenia przy wyjeździe tworzy próbę Full Cleaning,
   następnie kolejkuje dostępne multimedia. Auto może nadal stać pod bramą. Punkt kontrolny
   nie uruchamia sprzątania. Rozróżnij przyjęcie przez API i faktyczny start robota.
5. **Powrót:** jedź przez skonfigurowane skrzyżowanie i podejście: jedna próba bramy, bez sprzątania.
   Zaparkuj także w sąsiednim miejscu w dozwolonym obszarze.
6. **Drugi wyjazd tego dnia.** Po wcześniejszym dopuszczeniu automatycznej wysyłki kolejny
   udany wyjazd powinien pokazać wykorzystany limit, bez drugiego żądania sprzątania.
   Jeżeli poprzednia próba wygasła lub została anulowana przed wysyłką, dzień pozostaje
   dostępny. Ręczny kafelek działa niezależnie.
7. **Zasilanie:** na postoju sprawdź rozruch dwuetapowy oraz bezpośredni, wybudzenie i powrót
   monitoringu bez akcji/odtworzenia checkpointu. Obserwuj dwa rzeczywiste wzrosty licznika
   wybudzeń i nową okazję parkingową w każdym cyklu. Pierwsza obserwacja licznika jest bazą;
   restart procesu/aktualizacja/przerwa GPS nie odblokowują użytej okazji. Pierwszy dobry GPS
   poza parkingiem wymaga rzeczywistego powrotu i postoju 5 s przed ponownym wyjazdem.
   Ponowne uruchomienie nie resetuje dziennej rezerwacji sprzątania.

Jeżeli robot nadal sprząta przy automatycznej próbie, aplikacja zgodnie z decyzją użytkownika
nie sprawdza stanu - wysyła rutynę. Zaplanuj kolejność prób, świadomie uwzględniając tę możliwość.
Nie dodawaj automatycznego stop/status tylko dla wygody testów. Dni/rollback, błędny JSON, timeout,
auth rejection i duplikaty są testowane syntetycznie; radio służy do realnej integracji.

## Odnowienie danych Roborock

Nie znamy stałego TTL. Po odrzuceniu użyj komputerowego helpera, który wyłącznie loguje
się kodem email i odczytuje listę rutyn. Wymaga dokładnie jednej rutyny „Full Cleaning”.

```sh
python3.13 -m venv "$PRIVATE_DIR/roborock/.venv"
"$PRIVATE_DIR/roborock/.venv/bin/pip" install 'python-roborock==7.4.1'
"$PRIVATE_DIR/roborock/.venv/bin/python" scripts/bootstrap-roborock.py \
  "$PRIVATE_DIR/roborock/routine-credentials-new.json"
```

Nie twórz ponownie istniejącego venv bez potrzeby. Email i kod są wprowadzane interaktywnie,
nie w argumentach. Helper zapisuje tylko minimalny pakiet z uprawnieniami właściciela i odmawia
nadpisania starego pliku. Nie wyświetla danych konta, nie wykonuje rutyny. Przy wielu rutynach
o tej nazwie nie zgaduje urządzenia. Zweryfikuj wybrany pakiet przez dry-run i dostarcz
instalatorem lub wklej w ustawieniach. Zapis nie ponawia wcześniej nieudanej próby.
Nowy helper ma test ekstrakcji i walidacji; pełnego nowego logowania nie uruchamiamy bez potrzeby.

### Uzupełnienie Full Mop

Od `0.3.0-local` helper szuka także dokładnej nazwy `Full Mop` na tym samym urządzeniu,
na którym znalazł jedyną rutynę `Full Cleaning`. Więcej niż jeden pasujący Mop jest błędem,
nie wyborem pierwszej pozycji. Brak Mop zachowuje zgodny starszy pakiet tylko do Cleaning.
Identyfikator zapisuje jako `full_mop_routine_id` w prywatnym JSON. Nie wpisuj ID do kodu,
testów ani dokumentacji. Pełny import zapisuje oba ID zaszyfrowane i nie uruchamia rutyn.
Próba sprzętowa Mop wymaga świadomego ręcznego wybrania kafelka, jednego polecenia, wyniku
i powrotu do menu po pięciu sekundach. Nie zatrzymuj robota po teście i nie resetuj limitu dziennego.

## Diagnostyka i odzyskiwanie

- Brak automatyzacji: sprawdź maintenance/staging, włączenie, GPS, uprawnienia i autostart.
  Brak numeru/pakietu blokuje tylko odpowiadającą akcję; zużyty limit dzienny nie jest błędem GPS.
- Brak ekranu z tła: sprawdź uprawnienie overlay oraz systemowy log blokady BAL. Nie obchodź
  ograniczeń Accessibility ani klikaniem innych aplikacji. Wstrzymaj odbiór wersji jako sprawdzonej.
- Odrzucenie autoryzacji Roborock wymaga wymiany pakietu. Ręczna próba otwiera formularz,
  automatyczna pokazuje krótki komunikat. Nie loguj treści odpowiedzi ani nagłówków. Błąd czasu wymaga
  sprawdzenia zegara. Brak Internetu lub timeout nie tworzy kolejki. Ręcznie sprawdź telefon przed retry.
- Przerwany import: pozostaw maintenance, popraw prywatny plik i ponownie uruchom instalator.
  Nie usuwaj blokady na ślepo. Jeżeli staging już zniknął, ale maintenance pozostał, ponowny
  kompletny import jest bezpieczniejszy od ręcznego odblokowania niesprawdzonych danych.
- Nieudana normalna aktualizacja zachowuje blokadę. Ponów bieżący instalator z poprawnym APK,
  mapą i pełną konfiguracją. Nie ma automatycznego rollbacku, kopii APK/danych/map ani `install -d`.
  Nie odinstalowuj aplikacji i nie czyść danych: utracisz konfigurację, stan bezpieczeństwa i Keystore.

Logi `DuduHome` zawierają nazwy zdarzeń, pominięcia i kategorie wyniku. `DuduGate` opisuje
bezpieczną sesję Binder. Pełne logi firmware mogą zawierać numer, więc są zawsze prywatne.
Przed publikacją wykonaj [pełny skan prywatny](NAVIGATION.md#privacy-and-verification)
oraz [kontrole współtwórcy](../CONTRIBUTING.md). Sprawdź ręcznie tekst, metadane i piksele.
Wyniki sprzętowe raportuj dla konkretnej wersji według [zasad wydania](RELEASE_READINESS.md).

## Grupy lokalizacji od 1.0.0-rc4/code 17

[Instrukcja nawigacji](NAVIGATION.md) opisuje schemat, walidację, import oraz wybór
trzeciego miejsca. Opcja `--navigation` jest obowiązkowa dla `install-radio.py`.
W samodzielnym `configure-device.py` można ją pominąć, aby zachować bieżące cele.
Dołączenie pustych slotów czyści cele. Nie importuj publicznych przykładów na radio.

Po zatwierdzeniu automatycznej instalacji wykonaj ją po uzyskaniu zweryfikowanego ADB bez
pytań o jazdę/postój: stan bez aktywnej rozmowy/akcji, walidacja i sumy, zgodny podpis, aktualizacja
bez kasowania danych, pełny import, kontrola staging/maintenance/limitów, test kafelków i modalu,
powrót do menu. Gdy trwa akcja, poczekaj na cleanup. Gdy brak ADB, zachowaj artefakty do wznowienia;
nie raportuj instalacji jako wykonanej. Do testu tej funkcji nie potrzeba dzwonienia ani robota.

Sprawdź prywatnie gotowość prowadzenia do właściwego celu. Zachowaj zrzuty i intenty
z rzeczywistymi danymi poza Git. Zaktualizuj wskaźnik pełnego pliku w prywatnej
dokumentacji po potwierdzonym imporcie.
