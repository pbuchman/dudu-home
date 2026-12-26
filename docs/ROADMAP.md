# Otwarte zagadnienia

Zakres wdrożonych funkcji opisuje [kontrakt](FUNCTIONAL.md), a historię zmian
[CHANGELOG](../CHANGELOG.md). Poniższe pytania wymagają dowodów. Nie stanowią
zlecenia wdrożenia ani harmonogramu.

- **Aktualizacja mapy.** Jak zagwarantować brak czytelników SQLite podczas wymiany
  pliku mimo możliwego restartu procesu? Do rozwiązania tej kwestii
  [instalator](OPERATIONS.md) wymaga identycznej mapy.
- **Wybudzenie.** Czy po pełnym starcie oba kolejne rzeczywiste cykle uśpienia
  przywracają monitoring i dokładnie jedną okazję dla multimediów? Zbieraj
  [dowody sprzed ręcznego uruchomienia](STARTUP_DIAGNOSTICS.md).
- **Jakość pomiaru.** Jak [dopasowanie ulicy](STREET_PANEL_ACCEPTANCE.md)
  i [korekta czasu postoju](PARKING_TIME.md) wypadają na niezależnie opisanych
  danych? Zachowaj osobno wynik surowy, prezentację i rzeczywiste obserwacje.

Pozostałe warunki odbioru sprzętowego są w [rejestrze gotowości](RELEASE_READINESS.md).
