# Dudu Home - wygląd i materiały

## 1.6.0 • Material 3

Use the [shared design rules](MATERIAL.md) and [current gallery](UI_GALLERY.md).
Keep the launcher mark, navy gradient, sand gate, mint cleaning, sky mop and
the four-column action order. Seven purpose-made generated images use the
lighting, material detail and framing of studio product photography. They depict
a metal gate, white robot, separate mop with blue pad and tank, compass on
fictional paper map, model house, racket with ball and physical gauge.
These are synthetic assets. They document neither specific hardware nor places.

The four large art files in drawable-nodpi use 512 px maximum dimension.
House, sport and speed use 320 px. Preserve alpha, consistent scale and clear
silhouettes on each tile. Routebook uses the same compass at 320 px. Keep
controls such as Close, Back, Retry, Settings and connection type as high
contrast vectors at small sizes. Name each action once on its parent. Retain
the address card geometry, native marquee and independent hide action.
The following earlier designs describe historical builds.


## 1.5.1 menu and location card

The four main actions stay in the first row. **Test internetu** appears alongside the
navigation shortcuts and opens a separate native screen. Its running and result states show
connection type and three measurements. On narrow screens the metrics stack vertically.

The street card starts in the top-right corner, then follows the saved relative position
within safe window bounds. Its 75% opaque background keeps underlying content visible.
Street typography is 18.75 sp with two rows at most, and locality is 16 sp. The first row
stays still. Only an overflowing second row uses the native marquee. The independent × and
350 ms hold-and-drag gesture remain available. Tap the address to see the complete street
in the passive trip view. Its [display and input contract](WHERE_AM_I.md) covers short
viewports, accessibility and automation priority.

The [current gallery](UI_GALLERY.md) records how to reproduce the seven updated captures
and distinguishes the standard APK from the loopback HTTPS fixture APK.

## Historical four-tile layout and trip presentation

The 1.2 candidate adds a fourth tile using the existing pin illustration and mint tile styling.
All four actions share equal width in the landscape row; narrow screens retain the existing
vertical layout. The current trip view uses the existing dark gradient, 24 sp locality,
32 sp primary street, 36 sp distance and 56 dp trip-session buttons in a scrollable layout.
The full street has unlimited lines. In the October 9 implementation, the top-right location card was at most 390 dp wide,
with 16 dp window margins and content-dependent height. The street naturally wraps into up
to three lines; text does not shrink or scroll. Measured overflow exposes an ellipsis and
**Pełna nazwa** with a minimum 76 dp touch target. The complete address stays available in
accessibility text and the expanded notification. The card yields to automation presentation.

The October 9 street-only captures in `docs/images/cancellation` identify their
code 21 implementation build. The earlier three-tile assets below are also historical.


## Kierunek historyczny

To panel trzech konkretnych akcji i trzech celów nawigacji w samochodzie, nie dashboard smart home. Duże cele dotykowe,
krótkie podpisy, rozpoznawalne ilustracje i brak rozpraszających animacji w stanie spoczynku.
Budynek z rozbłyskiem zastępuje dawny symbol listy: łączy wjazd do domu z jego sprzątaniem.

Paleta: tło `#101B27`, głęboki błękit `#172C3A`, tekst kafelków `#162934`, piaskowa brama
`#F0D5AE`, miętowe Cleaning `#C0E8D8`, błękitne Mop `#BDDAF4`. Kolor rozróżnia akcje, ale nie
zastępuje nazwy. Roborock Mop ma dodatkowo własną ilustrację z wyraźną kroplą.
Platformowy sans-serif / sans-serif-medium: nagłówek 32 sp, kafelki 26 sp.
Bez pobierania fontów, zależności UI i logotypów Google/Roborock.

Układ: nagłówek z ikoną po lewej, ustawienia po prawej; poniżej trzy równe cele dotykowe
o minimalnej wysokości 234 dp. Ilustracja nad nazwą, razem wyśrodkowane w pionie. Na prośbę właściciela
usunięto podpis nagłówka i opisy powielające nazwy akcji. Pod akcjami jest podpis Nawigacja i trzy poziome kafelki o minimalnej wysokości 132 dp.
Ilustracja po lewej, etykieta 22 sp do dwóch wierszy, opis 16 sp i strzałka po prawej.
Puste miejsce ma przerywaną ramkę i obrys pinezki. Status automatyzacji pod nawigacją,
bez udawania potwierdzonej pozycji czy działania robota. Poniżej 600 dp szerokości kafelki
układają się pionowo w przewijanej zawartości. Ekrany postępu/sukcesu używają ilustracji akcji.

Przegląd projektu: odrzucono miniaturową kroplę nakładaną na ten sam bitmapowy robot - była
nieczytelna po skalowaniu. Finalny Mop ma osobną wysokiej rozdzielczości ilustrację.
Nie dodano ozdobnych liczników, wykresów, dekoracyjnych etykiet ani kolejnych ekranów.

## Dostępność i zachowanie

Od wersji 0.5 istniejący styl uzupełnia pasek rozpoznawania GPS, bez przebudowy menu.
Ta sama ikona, nagłówek 22 sp, opis 18 sp i pasek występują nad inną aplikacją lub w menu.
Od 1.3.0-rc2 przycisk „Anuluj tę próbę” ma cel dotykowy minimum 76 x 76 dp i po
naciśnięciu od razu się blokuje. Nakładka odbiera dotyk w swoich granicach, bez fokusu;
poza nią dotyk przechodzi do aplikacji pod spodem. Jest też akcja w powiadomieniu,
gdy nakładki są niedostępne. Bez procentów. Kontrakt: [PROGRESS_UI.md](PROGRESS_UI.md).
Zrzuty `progress-*.png` pochodzą z emulatora, na syntetycznych danych. Widok wykonywania
akcji jest podglądem renderera, nie dowodem telefonu do bramy.

- Cały kafelek jest przyciskiem z jedną etykietą dostępności; ilustracje nie są osobnymi celami.
- Widoczny fokus klawiatury i reakcja ripple; tekst o wysokim kontraście na pastelowych kafelkach.
- Treść jest tekstem Androida, nie wypalonym napisem w grafice. Powiększenie tekstu pozostaje możliwe.
- Sukces pozostaje przez 5000 ms; animacja nie opóźnia wysłania polecenia. Błąd wymaga decyzji.
- Ilustracja nie jest dowodem otwartej bramy ani ruchu robota; komunikaty pozostają zgodne z API.

## Pliki i pochodzenie

- `app/src/main/res/drawable/ic_launcher.xml`: edytowalny wektor domu z rozbłyskiem, bez zewnętrznego logo.
- `app/src/main/res/drawable-nodpi/art_gate.png`: wygenerowana ilustracja wejścia/bramy.
- `app/src/main/res/drawable-nodpi/art_cleaning.png`: wygenerowany robot dla Full Cleaning.
- `app/src/main/res/drawable-nodpi/art_mop.png`: wariant tego robota z wodną kroplą dla Full Mop.
- `docs/images/menu-v3.png`: rzeczywisty zrzut emulatora, bez prywatnej konfiguracji.
- `docs/images/menu-dudu7.png`: historyczny zrzut z fizycznego radia DUDU7 z wcześniejszej wersji README.
- `docs/images/routine-success-v3.png`: ekran wyniku z testu syntetycznego, nie dowód wykonania rutyny na robocie.

Grafiki rasterowe powstały wbudowanym narzędziem image generation (nie CLI), zachowują kanał
przezroczystości i są skopiowane do repozytorium. Nie wykorzystano zdjęć domu użytkownika,
map, danych lokalizacyjnych ani zrzutów prywatnej aplikacji. Robot jest ilustracją, nie
deklaracją fotograficznej zgodności z konkretnym modelem. Oryginały zachowano poza projektem.

## Historyczne prompty materiałów

### Brama

Use case: stylized-concept. Asset type: production illustration for a large touch tile in a
car head-unit home automation app. Create a premium, beautifully crafted 3D miniature of a
modern home entrance with an OPEN sliding driveway gate: two simple porcelain gate posts,
thick horizontal pale-metal slats slid to the side, a small welcoming roof silhouette behind,
a curved clear driveway. Close-up three-quarter orthographic view, generous margins, all
objects fully within frame. Rounded precision-machined shapes, soft ceramic and frosted glass,
muted apricot and ivory materials with deep midnight-blue details. Beautiful studio lighting,
subtle realistic contact shadow only. Genuinely transparent background, no floor plate,
no enclosing square, no backdrop, no words, no letters, no numbers, no brand logos, no watermark.
Distinct readable silhouette at small size; no tiny ornament, no trees, no car. Render at
highest available quality, square composition.

### Full Cleaning

Use case: stylized-concept. Final production illustration for an automotive home-control app's
Full Cleaning tile. A single white round robot vacuum, small lidar turret, midnight blue bumper,
pearl ceramic surfaces and restrained mint-teal accent, viewed three-quarter orthographic,
fully visible centered with generous margin. Two small clean sparkles. Premium tactile
industrial-design render, soft studio light, crisp silhouette readable when small. Genuine
transparent background, soft contact shadow only, no floor or scene, no words, no brand or
watermark. Highest available quality.

### Full Mop - edycja ilustracji Full Cleaning

Use case: precise-object-edit. Edit target: the attached robot vacuum production illustration.
Create its matching Full Mop routine illustration: preserve the same white robot shape,
angle, framing, generous margins, studio lighting and genuine transparent background. Change
mint accents to cool sky blue. Replace both floating sparkles with one clearly readable large
glossy blue water droplet just above the robot, fully inside frame. Show a subtle short clean
watery swoosh beside its base, not a puddle. No words, no logos, no extra objects. This is a
distinct companion tile for manual mopping in the same app. Highest quality, keep transparent alpha.

## Historyczne materiały nawigacji

`art_navigation_home.png`, `art_navigation_squash.png` i `art_navigation_pin.png` to nowe
wygenerowane ilustracje na przezroczystym tle: budynek z pinezką, rakiety z piłką oraz zwykła
pinezka nad złożoną mapą. Nie przedstawiają rzeczywistych miejsc. Ogólne prompty określały
zaokrąglone formy 3D, matową ceramikę, pastelową paletę i brak tekstu, logo oraz oznaczeń relacji.
Metadane tekstowe PNG zostały usunięte bez zmiany pikseli. Prywatne makiety i wizytówki miejsc
pozostają poza repozytorium. Publiczne zrzuty nowego menu używają wyłącznie danych syntetycznych.
