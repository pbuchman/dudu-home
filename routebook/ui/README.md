# Routebook UI

[Zasady Material 3 dotyczące dodawania i zmiany widoków, przykłady i testy](MATERIAL.md) · [Rejestr widoków](inventory.json)

Prywatna konsola w React, TypeScript, Vite i MapLibre wyświetla historię GPS
z serwera. Backend wyznacza dystans, postoje i ciągłe odcinki trasy. Przeglądarka
przelicza metry na kilometry, formatuje czas w strefie Europe/Warsaw i upraszcza
geometrię na mapie zakresu. Zapisuje tylko zmiany nazwanych miejsc. Nie używa
tokenu radia ani nie steruje kolektorem.

## Instalacja i lokalne demo

Uruchom [demo z katalogu routebook](../README.md#run-the-synthetic-console).
Na ekranie **Dzień** sprawdź trzyminutowy postój. Otwórz **Scenariusze demonstracyjne**
i wybierz **Luka GPS**. Aplikacja powinna pokazać brak obserwacji bez postoju.
Dla daty bez pomiarów kliknij **Aktualizacja SSE** i sprawdź, czy data pozostała
bez zmian. Zatrzymaj Vite przed testami przeglądarkowymi.

[Adapter demonstracyjny](src/fixtures.ts) korzysta ze wspólnych
[przykładów](../contract/fixtures.json). Obejmuje widoki **Dzień**, **Na żywo**
i **Zakres**. Każdy scenariusz ma osobny stan i rewizję. **Analizy** wymagają
odpowiedzi API. Zobacz [syntetyczne testy analiz](tests/analytics.browser.test.ts)
oraz [zrzuty z komputera i telefonu](../../docs/ROUTEBOOK_GALLERY.md).

## Analizy i pomiary

Wybierz **Analizy**, wskaż okres i porównaj w tabeli trasy, czas, dystans GPS,
czas w ruchu i jakość zapisu. W wybranym wierszu kliknij **Pokaż pomiary**.
Pod tabelą znajdziesz mapę i wykres prędkości tego samego przejazdu. Na
telefonie są ułożone jeden pod drugim. Kliknięcie trasy, wykresu lub przesunięcie
suwaka wskazuje jeden zapisany pomiar i zatrzymuje odtwarzanie. Kreskowanie oznacza
przedział bez rozstrzygnięcia, także przy ciągłym zapisie.
**Wróć do podróży** przenosi fokus do wybranej pozycji.

## Runtime prywatnego UI

Po instalacji zależności przejdź do katalogu `routebook/ui/`. Do zbudowania
interfejsu nie potrzebujesz klucza mapowego.

```sh
npm run build --workspaces=false
```

Wynik: `dist/`. Prywatny serwer powinien dostarczać na tym samym origin:

- statyczne `dist/` oraz skompilowany worker MapLibre z `dist/assets/`;
- `GET /routebook-config.json`, `Cache-Control: no-store`, z prywatnego pliku poza repo;
- `GET /v1/latest`, `/v1/day`, `/v1/range`, `/v1/live` według [kontraktu GPS](../contract/CONTRACT.md);
- odczyty `/v1/analytics`, `/v1/analytics/journey` i prywatne CRUD `/v1/places`
  według [kontraktu analiz](../contract/ANALYTICS.md).

Konfiguracja JSON zawiera `mode` (`api`), po sparowaniu `deviceId` (UUID instalacji) oraz opcjonalne
`mapTilerKey` (klucz mapowy do przeglądarki) i `mapTilerStyle` (domyślnie `streets-v4`).
Nie dodawać ingest tokenu, danych uwierzytelniających serwer lub innych sekretów do JSON.
Klucz MapTiler jest z natury widoczny przeglądarce, odrębny od machine Bearer; przy wdrożeniu
ograniczyć go do prywatnego origin. Bez `mapTilerKey` UI działa z podsumowaniami i jawnym
stanem „Mapa niedostępna”. Błąd dostawcy także pozostawia podsumowania. Brak deviceId
pokazuje ekran konfiguracji zamiast pozornych pustych danych. Nie ma publicznego UI.

Do lokalnego testu API możesz podać w `ROUTEBOOK_RUNTIME_CONFIG` ścieżkę do
syntetycznego pliku **wyłącznie dla przeglądarki**. Vite udostępnia całą
zawartość tego pliku. Nigdy nie wskazuj konfiguracji backendu ani danych
działającej instalacji. W trybie deweloperskim skonfiguruj osobny lokalny
serwer pośredniczący, aby UI i API miały wspólny adres. W działającej
instalacji plik udostępnia [prywatny serwer](../docs/HOME_DEV.md).

Interfejs zachowuje tekstową atrybucję i logo linkujące do dostawcy. Nie zakłada
stałych limitów planu. Style/tiles i logo idą do MapTiler, GeoJSON trasy pozostaje lokalnym
źródłem MapLibre. Żądania kafelków mogą ujawnić dostawcy oglądany obszar. Zobacz
[MapLibre Vite/worker](https://maplibre.org/maplibre-gl-js/docs/),
[MapTiler API](https://docs.maptiler.com/cloud/api/reference/),
[atrybucja MapTiler](https://docs.maptiler.com/guides/map-design/attribution/add-attribution/).

## Odczyt i ograniczenia geometrii

SSE snapshot oraz reconnect ponawiają wybrany odczyt. Aktualizacja odświeża wybór, jeśli
affected_dates go obejmują lub rewizja przeskoczyła. Niższe rewizje są odrzucane. Świeżość
używa server_time i monotonicznego czasu przeglądarki; gdy od pomiaru minie ponad 30 s, pozycja
staje się „Ostatnio widziany”. future_clock nie dostaje znacznika live przed czasem pomiaru.
Wybrana data nie przeskakuje na dzisiejszą po SSE. Klient EventSource reconnectuje natywnie;
Last-Event-ID nie jest traktowany jako gwarancja replay.

Mapa zakresu pobiera dni kolejno, w porcjach po siedem, dwoma workerami. Anuluje żądania
poprzedniego wyboru i odrzuca ich wyniki. Anulowanie samej mapy nie anuluje /range z
podsumowaniem. Aktualizacje podczas ładowania zakresu są łączone w odświeżenie po zakończeniu,
żeby regularne GPS nie restartowało pobierania bez końca; istniejąca mapa pozostaje widoczna
podczas odświeżania. Postęp pokazuje częściowe pobranie, anulowanie i daty błędów.

Do 1000 punktów na dzień zakresu; wszystkie końce runów, edge_from i postoje zachowane
nawet ponad budżet. Dzień ma pełną geometrię. Nie ma linii między runami, edge_from to
odrębna krawędź. Luka GPS ma oba czasy pomiarów i nie jest postojem. Podczas częściowego
ładowania UI nie wnioskuje luki przez dni, których jeszcze nie pobrano. Pełny czas postoju
przez północ nie jest sumowany ponownie: UI pokazuje także overlap_seconds danego dnia.

## Weryfikacja

Wykonaj [testy jednostkowe, przeglądarkowe i przykład](MATERIAL.md#verification)
z katalogu `routebook/`. Testy uruchamiają własny serwer i wymagają wolnego
portu 5178. Zostaw wyniki poza repozytorium. Do publikacji wybierz wyłącznie
sprawdzone, syntetyczne kadry według [instrukcji galerii](../../docs/ROUTEBOOK_GALLERY.md).

Odpowiedzi API, zdarzenia SSE i styl mapy w testach UI są syntetyczne.
[Osobny test integracyjny](../README.md#real-local-androidbackendui-acceptance)
łączy emulator z lokalnym serwerem i bazą. Żaden z tych testów nie potwierdza
dostępności rzeczywistego dostawcy map ani działania radia.

## Dziennik i analizy

Zakładka **Analizy** pobiera metryki bezpośrednio z pełnych obserwacji backendu;
nie wylicza ich z uproszczonej mapy zakresu. Dzień, tydzień od poniedziałku i miesiąc
wyznaczają daty w Europe/Warsaw. Brak obserwacji pokazuje brak danych. Czas/dystans
podsumowania obejmują przejazdy, bez parkingu ≥10 min między nimi; obserwowane wizyty
mają osobne pełne czasy i część przypadającą na okres. Podróż przecinająca granicę
okresu ma pełne metryki w dzienniku, podsumowanie stosuje zakres kontraktu.

Wybrana podróż ma osobną mapę i wykres SVG z jednym kursorem. Dotyk/kliknięcie mapy
wybiera najbliższy zapisany pomiar, wykres i suwak wybierają pomiar czasowy; strzałki,
Home i End działają na wykresie. Odtwarzanie 1–120× nigdy nie interpoluje brakującej
trasy: skacze między rozłączonymi runami i pokazuje komunikat o pominięciu. Fioletowy
znacznik jest historyczny, nie live. Brak/odrzucona prędkość przerywa linię; maksimum
i średnie pochodzą z backendowego filtra jakości, a średnia całej podróży jest pusta
przy niekompletnym zapisie.

Każda nowa rewizja SSE odświeża analizy, nawet bez daty w affected_dates. Zmiana
okresu/podróży anuluje poprzednie żądanie. Refresh usuwa poprzedni replay; lista i
szczegóły wymagają identycznej pary rewizji danych/metadanych i wersji algorytmu.
Wyścig rewizji ma dwa automatyczne ponowienia, potem jawny komunikat z odświeżeniem.

Nazwane miejsca zapisuje backend z optymistyczną rewizją i nagłówkiem
`X-Routebook-Write: 1`, bez tokenu ingest w przeglądarce. Formularz przyjmuje nazwę,
środek i promień 25–1000 m; można go otworzyć z wizyty lub kursora. React renderuje
nazwy jako tekst. Usuwanie wymaga potwierdzenia w wierszu i usuwa tylko metadane.
Porównania zachowują kierunek A→B, pokazują medianę czasu/dystansu/postojów,
liczebność i liczbę kompletnych zapisów oraz podział według godziny wyjazdu.
Te same końce nie oznaczają identycznej geometrii. Demo bazowego kontraktu nie
udaje analiz; browser QA używa jawnych syntetycznych odpowiedzi nowego API.

Zajęty backend analiz (429) ma najwyżej dwa automatyczne ponowienia odczytu,
po podanym Retry-After (1–5 s). Oczekiwanie nie blokuje UI i reaguje na anulowanie.
Zapisy metadanych nigdy nie są ponawiane automatycznie; konflikt zachowuje szkic formularza.

Odczyt analiz obejmuje najwyżej 31 dni i 650000 punktów z ograniczonym kontekstem;
szczegóły jednej podróży mają limit 100000 punktów. Przekroczenie limitu daje jawny
błąd, bez obcinania danych. Statystyki oblicza backend; ten UI nie zmienia Androida,
kolektora GPS ani danych źródłowych.

## Czas w samochodzie

Widoki Dzień/Na żywo, Zakres i jego tabela dni/miesięcy oraz analizy okresów,
podróży i kierunków pokazują przede wszystkim `in_car_seconds` z backendu.
`recorded_seconds` pozostaje surowym czasem ciągłego zapisu GPS, niezależnym od
segmentacji podróży i geometrii mapy. Rozwijane „Zapis GPS i korekta” pokazuje
surowy czas, `excluded_tail_seconds` i podział wykluczenia: potwierdzone sygnałem
zasilania, szacowane GPS oraz tymczasową część otwartej końcówki. Szacunek i wynik
tymczasowy są jawnie opisane; nie stanowią pomiaru obecności w samochodzie.
Ręczny licznik radia pozostaje niezależny. Mapa, postoje, dystans i średnie
zachowują oryginalne dane i znaczenie.

Starszy backend bez korekty pokazuje surowy czas i „korekta niedostępna”.
Nie zastępujemy brakującej korekty zerem ani potwierdzeniem. Starsza podróż bez
surowej metryki zachowuje jawnie opisany czas podróży z lukami. Porównania
zachowują ten czas osobno od mediany i średniej poprawionej oraz surowego zapisu.

Power-only aktualizacje korzystają z istniejącej rewizji SSE i odświeżają metryki
także przy identycznym ostatnim GPS. `correction_next_refresh_at` uruchamia odczyt
po dojrzeniu tymczasowej końcówki bez nowego pomiaru/zdarzenia. Powtórzony nieaktualny
deadline nie tworzy pętli żądań. Późny backlog może cofnąć wcześniejsze wykluczenie.

Brak pola, `null` i nieprawidłowa liczba pokazują „Niedostępne”, a poprawne zero
przy obserwacjach pokazuje „0 s”. Potwierdzony `point_count: 0` pokazuje „Brak danych”.
Opcjonalny licznik obserwacji w analizach pozwala rozpoznać pusty okres niezależnie
od liczby podróży; starszy backend bez licznika nadal może podać poprawny czas.
Ładowanie i błędy mają własne komunikaty. Zaokrąglenie następuje tylko podczas
formatowania sekund, bez zawijania po 24 godzinach.

`recorded-time.unit.test.ts` sprawdza semantykę braków i wiązanie odpowiedzi;
`recorded-time.browser.test.ts` używa wyłącznie wymyślonych odpowiedzi API dla
dnia 14 października (45 min), 15 października (10 min) i sumy 55 min. Sprawdza
też SSE po późnym dosłaniu danych, opóźnioną odpowiedź starego wyboru, błąd,
brak/null/zero oraz desktop i telefon.

`corrected-time.browser.test.ts` sprawdza dzień → zakres/tabelę → analizy okresów,
szczegóły podróży i porównania kierunkowe, cofnięcie szacunku przez backlog,
aktualizację samych sygnałów zasilania oraz dojrzenie końcówki bez SSE. Wszystkie
dane są wymyślone; screenshoty desktop/mobile pozostają poza repo.
