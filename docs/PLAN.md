# Plan odbioru Dudu Home

Przed zmianą wybierz scenariusze z [kontraktu](FUNCTIONAL.md) i sprawdź
[dotychczasowe dowody](VERIFICATION.md). Dawną kolejność wdrażania funkcji można
odtworzyć z historii Git tego pliku. Aktualne zasady opisują [decyzje](DECISIONS.md).

| Cel | Bez urządzenia | Na radiu po uzyskaniu zgody |
| --- | --- | --- |
| Potwierdzić, że konfiguracja nie wykonuje akcji | Walidacja plików, zapis i anulowanie formularzy, ponowny start emulatora | Zachowanie danych, blokad i podpisu po aktualizacji, kolejność i rzeczywisty cel w Maps |
| Odróżnić zdarzenie od wykonania | Detektor, kolejka, unieważnienie starej próby i rezerwacja przy wysyłce | Czas GPS, własny telefon, outgoing i idle, osobno faktyczny skutek |
| Sprawdzić wyjazd i powrót | Udany i odrzucony wyjazd, użyty limit, zmiana dnia, anulowanie, tylko brama przy powrocie | Naturalny wyjazd, powrót, drugi wyjazd tego dnia i brak ponownego sprzątania |
| Zweryfikować niezależność danych | Licznik sesji, stabilizacja nazw, trwała kolejka GPS i kontrakt Routebook | Rzeczywista trasa, jakość GPS, dostarczenie zaległych punktów po odzyskaniu sieci |
| Rozpoznać awarię po starcie | Testy licznika wybudzeń, utraty GPS i dzienników | Pełny rozruch, kolejne uśpienia i krótki postój bez ponownego uzbrojenia |

Uruchom [testy lokalne](LOCAL_DEVELOPMENT.md) przed [sesją na radiu](OPERATIONS.md#minimalna-sesja-akceptacyjna-na-radiu).
Nie powtarzaj rzeczywistych połączeń ani sprzątania tylko w celu odtworzenia dawnych
wyników. Nie zmieniaj zegara, liczników ani konfiguracji chmury, aby wymusić przypadek
brzegowy. Osiem prywatnych przejazdów służyło do kalibracji, więc ich powtórne
odtworzenie sprawdza regresję, ale nie mierzy skuteczności na niezależnych trasach.

Zapisz wersję, warunki, wynik i ograniczenia bez danych prywatnych. Dla każdej
nieobserwowanej próby zachowaj status oczekujący. [Warunki wydania](RELEASE_READINESS.md)
oddzielają publikację źródeł od wdrożenia i prób sprzętowych.
