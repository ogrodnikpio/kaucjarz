# Kaucjarz

Projekt zaliczeniowy: odbiór opakowań kaucyjnych spod drzwi. Wymagania: `../wymagania/wymagania.md`.

## Co już działa
| ID | Funkcja | Status |
|---|---|---|
| US-B2C-01 | Rejestracja klienta, logowanie, wylogowanie, odmowa dostępu do cudzych paneli, hasła w BCrypt | zrobione, 11 testów |
| US-B2C-03 | Sprawdzenie strefy po kodzie pocztowym na stronie głównej (bez logowania) | zrobione, 5 testów |
| US-B2C-02 | Zamówienie odbioru: adres, termin (jutro + 7 dni, okna 2 h), 1–5 worków, potwierdzenie z kodami worków (Z-6), powrót do „Moje zlecenia” (KA7) | zrobione, 14 testów |
| US-B2C-10 | Zapamiętany adres odbioru: checkbox „Zapamiętaj ten adres” (domyślnie zaznaczony), formularz uzupełniony przy kolejnym zamówieniu, ostrzeżenie, gdy adres wypadł ze strefy, przycisk „Usuń zapisany adres” | zrobione, 12 testów |
| US-B2C-07 | Strona „Jak przygotować worek” (link w menu i w formularzu zamówienia) | zrobione, bez osobnych testów |
| US-B2C-04 | „Moje zlecenia”, szczegóły z osią statusów, kody worków ze stanem każdego worka, rozliczenie po typach, powrót do pulpitu (KA7, link „Pulpit” w menu) | zrobione, 9 testów |
| US-B2C-08 | Anulowanie z okienkiem potwierdzenia, do 20:00 dnia przed odbiorem (Z-9); anulowanych nie widzi admin ani kurier | zrobione, 6 testów (+ KA2 w testach ADM-01 i KUR-01) |
| US-ADM-01 | Przypisywanie zleceń do kurierów, zmiana kuriera, ponowne przypisanie nieodebranych z nowym terminem | zrobione, 8 testów |
| US-KUR-01 | „Moje kursy” na dziś: według okna, zakończone na dole, bez anulowanych, karty na telefon | zrobione, 7 testów |
| US-KUR-02 | Potwierdzenie odbioru: kurier zaznacza z listy worki, które zabiera (kody nadała aplikacja, Z-6), notatki, nieudany odbiór z powodem | zrobione, 11 testów |
| US-ADM-02 | Hub: lista odebranych zleceń z kodami worków (klik = przeliczenie), szukanie po kodzie, przeliczenie (przyjęte per typ, odrzucone per powód), podsumowanie, zatwierdzenie, wpływ na saldo | zrobione, 13 testów + 6 testów kalkulatora |
| US-B2C-05 | Saldo na pulpicie i „Historia rozliczeń” (szczegóły, stawka z chwili rozliczenia, operacje obciążające) | zrobione, 8 testów |
| US-B2C-06 | Wypłata całego salda (symulacja, od 10,00 zł, rachunek 26 cyfr) albo darowizna dla fikcyjnej fundacji; krok „Potwierdź”; wpis w historii z odbiorcą | zrobione, 8 testów |
| US-ADM-03 | Cennik (stała za sztukę lub procent, nowa wersja przy zapisie, ostrzeżenie > 0,50 zł) i strefy (dodaj, wyłącz, włącz, blokada kodu z innej aktywnej strefy) | zrobione, 10 testów |
| US-B2C-09 | Nowa strona startowa: hasło, sprawdzenie strefy, „Jak to działa”, kaucje i prowizja z cennika, przyciski „Załóż konto” i „Zostań kurierem” | zrobione, 5 testów |
| US-KUR-03 | „Zostań kurierem”: zgłoszenie z jedną lub kilkoma dzielnicami, konto nieaktywne do akceptacji, admin → „Kurierzy” → Akceptuj/Odrzuć | zrobione, 6 testów |
| US-KUR-04 | Drugi tryb kuriera (Z-10): przy odbiorze „Do huba” albo „Do punktu zwrotu”; w punkcie kurier wpisuje sztuki z paragonu i dodaje zdjęcie (mock), klient dostaje netto jak po hubie, kurier widzi „Moje rozliczenie z firmą” | zrobione, 8 testów |
| US-ADM-04 | Stawka kuriera za sztukę w „Cennik” (domyślnie 0,05 zł, z prowizji firmy, ostrzeżenie gdy > prowizja), „Rozliczenia kurierów”: kto ile ma oddać, historia paragonów, „Oznacz wpłatę” (symulacja) | zrobione, 4 testy + 1 test kalkulatora |
| US-KUR-05 | „Wolne zlecenia”: kurier widzi wszystkie wolne zlecenia (bez ulicy i klienta), filtruje po dniu, strefie i oknie, klika „Biorę”; wygrywa pierwszy (blokada wiersza); „Rezygnuję” do 20:00 dnia przed odbiorem | zrobione, 12 testów |
| US-B2B-01 | Konto firmowe (B2B): rejestracja firmy (`/rejestracja-firmy`) z nazwą, NIP-em (10 cyfr) i adresem do faktury, karta „Dla firm” na stronie startowej, badge i kafel „Dane firmy i faktury” (`/klient/firma`), oznaczenie `B2B` u admina | zrobione, 7 testów integracyjnych + 4 jednostkowe |
| ADM-STAT | Dashboard statystyk admina (`/admin/statystyki` + 4 karty KPI na `/admin`): zysk firmy, kaucja brutto, netto klientów, przeliczone opakowania (PET/puszki/szkło/odrzucone), zlecenia wg statusu i B2B, aktywność stref i liczba kont | zrobione, 3 testy integracyjne + 2 jednostkowe |
| POW-01 | Powiadomienia w aplikacji (`/powiadomienia` + ikona dzwonka z licznikiem w górnym menu): powiadomienia przy przypisaniu/wzięciu zlecenia, anulowaniu (admin i kurier), rezygnacji kuriera (admin), odbiorze / nieudanym odbiorze, rozliczeniu (hub i punkt zwrotu) oraz akceptacji kuriera | zrobione, 6 testów integracyjnych + 1 jednostkowy |
| PROF-01 | Profil użytkownika i zmiana hasła (`/profil`, kliknięcie swojego e-maila w górnym menu): edycja imienia oraz zmiana hasła z weryfikacją obecnego i walidacją BCrypt | zrobione, 4 testy integracyjne + 2 jednostkowe |

Wszystkie historyjki MVP są zrobione (plus `US-B2B-01`, `ADM-STAT`, `POW-01` i `PROF-01`). Razem 192 testy (`./mvnw test`).

## Wymagania
- Java 21 (sprawdź: `java -version`)
- Maven nie jest potrzebny: projekt ma własny `mvnw` (pobierze Mavena przy pierwszym uruchomieniu, potrzebny internet tylko wtedy)

## Uruchomienie
```bash
cd kaucjarz
chmod +x mvnw                   # tylko raz, na macOS/Linux
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
Otwórz http://localhost:8080. W IntelliJ możesz też uruchomić klasę `KaucjarzApplication`.

Testy: `./mvnw test`

## Konta demo (tworzone przy starcie, hasło `demo1234`)
| E-mail | Rola | Panel |
|---|---|---|
| klient@kaucjarz.demo | KLIENT | /klient |
| kurier@kaucjarz.demo | KURIER | /kurier |
| kurier2@kaucjarz.demo | KURIER | /kurier |
| klient2@kaucjarz.demo | KLIENT | /klient (jego zlecenia są w kursach Marka) |
| firma@kaucjarz.demo | KLIENT (B2B) | /klient (konto firmowe: Kawiarnia Fala Sp. z o.o., NIP 583-000-11-22) |
| admin@kaucjarz.demo | ADMIN | /admin |

## Jak sprawdzić US-B2C-01 ręcznie
1. **KA3** http://localhost:8080/rejestracja, wypełnij pola bez zaznaczenia zgody, „Załóż konto” → czerwone pole zgody, konto nie powstaje.
2. **KA1** zaznacz zgodę i wyślij → jesteś na „Cześć, <imię>!” (pulpit klienta).
3. **KA5** będąc klientem wejdź na http://localhost:8080/admin lub /kurier → „Brak dostępu” (403).
4. Wyloguj się. **KA2** zarejestruj się ponownie na ten sam e-mail (wielkość liter bez znaczenia) → „Konto z tym adresem już istnieje”.
5. **KA4** zaloguj się złym hasłem → „Nieprawidłowy e-mail lub hasło”; poprawnym → panel.
6. **KA6** http://localhost:8080/h2-console, JDBC URL `jdbc:h2:file:./data/kaucjarz`, user `sa`, bez hasła.
   `SELECT email, haslo_hash FROM konto;` → hasła zaczynają się od `$2a$` (BCrypt), nie ma jawnego tekstu.

## Jak sprawdzić US-B2C-03 i US-B2C-02 ręcznie
Strefy demo (Z-4): Gdańsk Wrzeszcz, Oliwa, Przymorze. Kody do pokazu: `80-233` (Wrzeszcz), `80-309` (Oliwa), `80-366` (Przymorze).
Pełna lista w `seed/DaneDemo.java` (to przykładowe kody, nie komplet kodów tych dzielnic).

1. **03 KA3** Wyloguj się, wejdź na http://localhost:8080, wpisz `abc` → błąd formatu.
2. **03 KA2** wpisz `00-001` → „Jeszcze tu nie działamy” i lista dzielnic.
3. **03 KA1** wpisz `80-233` → „Obsługujemy Twój adres (Gdańsk Wrzeszcz)”. Kliknij „Zamów odbiór” i zaloguj się jako `klient@kaucjarz.demo`.
4. **02 KA1** po zalogowaniu jesteś w formularzu, kod `80-233` jest już wpisany. Link „instrukcją” otwiera US-B2C-07.
5. **02 KA3** lista dni zaczyna się od jutra i ma 7 dni, okna 8:00–10:00 … 18:00–20:00.
6. **02 KA4, KA5, KA6** wpisz 6 worków, kod `81-001`, nie zaznaczaj checkboxa, wyślij → trzy błędy, zlecenie nie powstaje.
7. **02 KA2** popraw dane, zaznacz checkbox, wyślij → „Zamówienie przyjęte”, numer `ZL-00000N`, dzień, godziny i ramka „Wypisz te kody na workach” z kodami, np. `KW-100016`, po jednym na worek (Z-6).
8. **04 KA3** „Szczegóły zlecenia” → te same kody, przy każdym stan „czeka na odbiór”.
9. W konsoli H2: `SELECT * FROM zlecenie;` → wiersz ze statusem `ZAMOWIONE`; `SELECT * FROM worek;` → jego worki z pustą kolumną `odebrany`.

03 KA4 (wyłączona strefa) sprawdzają testy, bo ekran wyłączania stref to dopiero US-ADM-03.

## Jak sprawdzić US-B2C-04 i US-B2C-08 ręcznie
Klientka demo dostaje przy starcie 3 zlecenia (jeśli jeszcze nie ma żadnych): na jutro, za 3 dni i jedno anulowane.
Jeśli w Twojej bazie klient demo ma już zlecenia z wcześniejszych testów, seed ich nie doda; wtedy usuń `data/` albo złóż nowe.

1. **04 KA1** zaloguj się jako `klient@kaucjarz.demo`, „Moje zlecenia” → lista od najnowszych, z terminem, liczbą worków i statusem.
2. **04 KA2** kliknij zlecenie → oś: Zamówione (z datą) → Przypisane → Odebrane → Przeliczone → Rozliczone.
3. **08 KA1** w zleceniu za 3 dni „Anuluj zlecenie” → okienko → „Nie, zostaw” nic nie zmienia; „Tak, anuluj” → status Anulowane i data anulowania.
4. **08 KA5** wróć do listy → zlecenie jest dalej na liście z etykietą „Anulowane”.
5. **08 KA3** zlecenie na jutro: przed 20:00 przycisk jest aktywny, po 20:00 szary z napisem „Anulowanie było możliwe do …”. Najłatwiej sprawdzić wieczorem albo w testach (stały zegar).
6. **04 KA6 / 08 KA6** zaloguj się jako inny klient i wpisz adres `/klient/zlecenia/1` → „Brak dostępu”.

04 KA5 (powód nieodebrania) i 08 KA4 (odebrane bez anulowania) sprawdzają testy, bo ekrany kuriera dopiero powstaną.
7. **04 KA7** na „Moje zlecenia” kliknij „← Pulpit” albo „Pulpit” w zielonym menu → wracasz na pulpit. „Pulpit” w menu działa na każdym ekranie, także u kuriera i admina.

## Jak sprawdzić US-ADM-01 ręcznie
1. **KA1** zaloguj się jako `admin@kaucjarz.demo` → „Zlecenia do przypisania”. Widać zlecenia Zamówione (anulowanego nie ma). Filtr dnia zawęża listę.
2. **KA2** przy zleceniu wybierz „Marek” → „Przypisz” → zlecenie przechodzi do sekcji „Przypisane”. Zaloguj się jako klient: status „Przypisane do kuriera” z datą na osi.
3. **KA3** w sekcji „Przypisane” wybierz „Kasia” → „Zmień kuriera”.
4. **KA4 i KA5** (nieodebrane, odebrane) sprawdzają testy, bo statusy NIEODEBRANE i ODEBRANE ustawia dopiero kurier w US-KUR-02.

## Jak sprawdzić US-KUR-01 ręcznie
Przy każdym starcie, jeśli Marek nie ma kursów na dziś, seed dodaje mu 3 kursy na dzisiejszą datę (klient Tomasz, Oliwa i Przymorze).

1. **KA1, KA2** zaloguj się jako `kurier@kaucjarz.demo` → „Moje kursy”: 3 karty od 8:00, z adresem, uwagami, imieniem klienta i liczbą worków.
2. **KA5** w przeglądarce włącz widok telefonu (F12, ikona telefonu, szerokość 375) → nic nie wystaje w bok.
3. **KA4** zaloguj się jako `kurier2@kaucjarz.demo` → „Brak kursów na dziś”.
4. **ADM-01 KA2/KA3** jako admin przypisz Kasi zlecenie na dziś albo przenieś na nią kurs Marka → pojawia się u Kasi, znika u Marka.
5. **KA3** (zakończone na dole) sprawdzają testy, bo statusy ODEBRANE i NIEODEBRANE ustawia dopiero US-KUR-02.

## Jak sprawdzić US-KUR-02 ręcznie
Kody worków nadaje aplikacja przy zamówieniu (Z-6, zmiana z 2026-12-04). Kurier niczego nie wpisuje, tylko zaznacza.
1. **KA2** jako `kurier@kaucjarz.demo` otwórz kurs 8:00 (4 worki). Widać listę kodów. Kliknij „Potwierdź odbiór” bez zaznaczania → błąd „Zaznacz co najmniej jeden worek…”.
2. **KA3** zaznacz 1 worek, bez notatki → błąd „Zamówiono 4, zabierasz 1”. Dopisz notatkę „klient wydał tylko jeden worek” → zapisane.
3. **KA1** w kursie 14:00 zaznacz oba worki → „Potwierdź odbiór”. Kurs ląduje na dole jako „Zakończone”.
4. **KA4** przy każdym worku można dodać notatkę dla huba. Pól na liczbę butelek nie ma (liczy hub, Z-1).
5. **KA5** w kursie 10:00 wybierz powód w „Nie udało się odebrać” → kurs „Nieodebrane”. Admin widzi go w „Zlecenia do przypisania” z powodem.
6. **US-B2C-04 KA3** jako `klient2@kaucjarz.demo` → szczegóły kursu 8:00: jeden worek „odebrany”, trzy „nieodebrany”, notatka kuriera.
7. **KA6** (cudzy kurs) sprawdzają testy; ręcznie: jako `kurier2@kaucjarz.demo` wpisz adres `/kurier/zlecenia/<numer kursu Marka>` → „Brak dostępu”.

## Jak sprawdzić US-ADM-02 ręcznie
Najpierw potwierdź odbiór kursów jako kurier (US-KUR-02, punkty 1–3 wyżej).

1. **KA1** jako `admin@kaucjarz.demo` → „Hub: przeliczanie worków” → lista odebranych zleceń, pod każdym przyciski z kodami zabranych worków (nieodebranych worków tu nie ma). Kliknij kod → widać zlecenie, imię klienta i notatki kuriera. Pole „Szukaj po kodzie z worka” działa tak samo (wielkość liter bez znaczenia).
2. **KA2** wpisz liczby, np. PET 25, puszki 20, odrzucone bez znaku 2, zgniecione 1 → „Zapisz wynik worka”. Liczba ujemna albo z przecinkiem nie przejdzie.
3. **KA3** przelicz pozostałe odebrane worki (np. PET 15, szkło 5, nieczytelny kod 1) → status „Przeliczone” i podsumowanie: **35,00 zł brutto, −6,50 zł prowizji, 28,50 zł netto** (przykład z US-B2C-05 KA3).
4. **KA5** kliknij „Popraw” przy worku, zmień liczbę → podsumowanie się zmienia.
5. **KA4** „Zatwierdź rozliczenie” → status „Rozliczone”, przyciski „Popraw” znikają.
6. **US-B2C-04 KA4** jako `klient2@kaucjarz.demo` → szczegóły zlecenia: sztuki per typ, odrzucone z powodami i kwoty.
7. W konsoli H2: `SELECT * FROM operacja_salda;` → wpływ 2850 (grosze). Saldo na pulpicie klienta pokaże dopiero US-B2C-05.

## Jak sprawdzić US-B2C-05 ręcznie
Anna dostaje przy starcie jedno rozliczone zlecenie sprzed 2 dni (jeśli nie ma jeszcze żadnych operacji na saldzie).

1. **KA1** jako `klient@kaucjarz.demo` → na pulpicie „Twoje saldo: 28,50 zł”.
2. **KA2, KA3** „Historia rozliczeń” → data, sztuki per typ, odrzucone, 35,00 zł − 6,50 zł (0,10 zł/szt.) = 28,50 zł.
3. **KA5** zamów i przejdź nowe zlecenie przez kuriera i hub, ale nie zatwierdzaj → saldo bez zmian. Po „Zatwierdź rozliczenie” saldo rośnie.
4. **KA6** zmień cennik (US-ADM-03), wróć do historii → stare rozliczenie dalej pokazuje 0,10 zł/szt.

## Jak sprawdzić US-B2C-06 ręcznie
1. **KA1** jako `klient@kaucjarz.demo` → „Wypłać lub przekaż fundacji” → wpisz zmyślony numer `12 3456 7890 1234 5678 9012 3456` → „Wypłać całe saldo” → strona „Potwierdź wypłatę” z kwotą i „rachunek •••• 3456” → „Tak, wypłać” → historia: „Wypłata”, „Zlecona (symulacja)”, −28,50 zł, komunikat o wersji demo. Saldo 0,00 zł.
2. **KA1 walidacja** numer krótszy niż 26 cyfr albo z literą → czerwony komunikat, nic nie zapisano.
3. **KA2** przy saldzie poniżej 10,00 zł (np. po wypłacie) przycisk „Wypłać całe saldo” jest szary, pod nim „Wypłata możliwa od 10,00 zł salda”.
4. **KA3** darowizna działa od 0,01 zł: przelicz i zatwierdź małe zlecenie (np. 3 puszki → 1,20 zł), wybierz fundację → „Przekaż całe saldo” → „Tak, przekaż”.
5. **KA4** „Historia rozliczeń” pokazuje każdą operację z datą, kwotą i odbiorcą.

## Jak sprawdzić US-ADM-03 ręcznie
1. **KA1** jako `admin@kaucjarz.demo` → „Cennik” → „Stała opłata za sztukę”, wpisz `0,15` → „Zapisz nową stawkę”. Albo „Procent od kaucji” i `15`.
2. **KA2** zatwierdź nowe rozliczenie w hubie → ma nową stawkę; stare zlecenie Anny dalej 0,10 zł/szt.
3. **KA6** wpisz `0,60` → żółte ostrzeżenie, że klient mógłby dostać 0 zł. Na koniec wróć do `0,10`.
4. **KA3** „Strefy” → nazwa `Zaspa`, kody `80-462, 80-463` → „Dodaj strefę”. Wyloguj się i na stronie głównej sprawdź `80-462` → „Działamy”.
5. **KA5** dodaj drugą strefę z kodem `80-462` → błąd „Kody już obsługiwane przez inną aktywną strefę”.
6. **KA4** „Wyłącz” przy Zaspie → kod `80-462` daje „Jeszcze tu nie działamy”, zamówienie na ten kod jest blokowane. „Włącz” przywraca.

## Pełny przepływ na prezentację (ok. 10 minut)
Zacznij od czystej bazy: zatrzymaj aplikację, usuń `data/`, uruchom ponownie.
1. Gość: strona główna → kod `80-233` → „Działamy”, `81-001` → „Jeszcze tu nie działamy”.
2. Rejestracja nowego klienta (zmyślone dane) → zamówienie odbioru na jutro, 2 worki → „Moje zlecenia” → status „Zamówione”.
   Pokaż ekran potwierdzenia z kodami worków: klient wypisuje je markerem na workach.
3. Admin: „Zlecenia do przypisania” → wybierz dzień jutrzejszy → przypisz Marka.
4. Kurier: kursy są „na dziś”, więc do pokazu użyj gotowych kursów Marka (klient Tomasz): kurs 14:00 → zaznacz oba worki → „Potwierdź odbiór”.
5. Admin: „Hub” → pod zleceniem kliknij pierwszy kod → wpisz np. PET 40, puszki 20; drugi worek: szkło 5, odrzucone zgniecione 2 → podsumowanie 35,00 / 6,50 / 28,50 zł → „Zatwierdź rozliczenie”.
6. Klient Tomasz (`klient2@kaucjarz.demo`): zlecenie „Rozliczone” z rozbiciem, saldo 28,50 zł → „Przekaż fundacji” albo wypłata (symulacja) → historia.
7. Admin: „Cennik” → pokaż ostrzeżenie przy 0,60 zł i wróć do 0,10 zł; „Strefy” → wyłącz Oliwę i pokaż komunikat na stronie głównej.

## Jak sprawdzić US-B2C-09 ręcznie
1. **KA1** wyloguj się i otwórz http://localhost:8080: zielony nagłówek z hasłem, okienko „Sprawdź, czy działamy” i przyciski „Załóż konto” oraz „Zostań kurierem”.
2. **KA2–KA4** przewiń: „Jak to działa” (3 kroki), „Ile dostaniesz” (kaucje, prowizja z cennika, przykład 28,50 zł), „Dołącz do Kaucjarza” (klient i kurier).
3. **KA3** jako admin zmień cennik na „Procent od kaucji” 20 → na stronie startowej prowizja „20%” i przykład 28,00 zł. Wróć do 0,10 zł.
4. **KA5** zwęź okno przeglądarki do szerokości telefonu (F12 → ikona telefonu): bez przewijania w bok.

## Jak sprawdzić US-KUR-03 ręcznie
1. **KA1** na stronie startowej „Zostań kurierem” → wypełnij (zmyślony e-mail, np. `jan.kurier@example.com`, hasło `tajnehaslo`, zaznacz dwie dzielnice) → „Wyślij zgłoszenie” → „czeka na akceptację”. Bez zaznaczonej dzielnicy: „Wybierz co najmniej jedną dzielnicę”.
2. **KA2** to samo zgłoszenie drugi raz → „Konto z tym adresem już istnieje”.
3. **KA3** zaloguj się danymi kandydata → żółty komunikat „Konto kuriera nie jest jeszcze aktywne”.
4. **KA4** jako `admin@kaucjarz.demo`: przy przycisku „Kurierzy” licznik 1 → przy zgłoszeniu obie dzielnice → „Akceptuj”.
5. **KA5** zaloguj się jako kandydat → „Moje kursy”. Admin widzi go teraz w liście kurierów przy przypisywaniu zleceń.
6. **KA6** admin → „Zlecenia” → lista kurierów przy zleceniu: „Marek (Gdańsk Oliwa, Gdańsk Przymorze)”.
7. **KA7** stara baza (`data/`) z kurierem z jedną dzielnicą nie wymaga usuwania: przy starcie w logu „Migracja: przeniesiono dzielnicę kuriera…”, a dzielnica jest dalej widoczna w „Kurierzy”.

## Jak sprawdzić US-KUR-04 i US-ADM-04 ręcznie
Przykład: 40 PET + 10 puszek + 5 szkła = 55 szt., kaucja 30,00 zł. Klient dostaje 30,00 − 5,50 (prowizja 0,10 zł/szt.) = **24,50 zł**,
kurier zatrzymuje 55 × 0,05 = **2,75 zł** i oddaje firmie **27,25 zł**. Firmie zostaje 5,50 − 2,75 = 2,75 zł.
1. **US-KUR-04 KA3** jako `kurier@kaucjarz.demo`: na górze „Do rozliczenia w punkcie zwrotu” jest zlecenie z demo (odebrane wczoraj).
2. **KA4, KA5** „Rozlicz paragon” → spróbuj bez zdjęcia (błąd) → wpisz 40 / 10 / 5, wybierz dowolny plik JPG/PNG/PDF → „Rozlicz paragon” → komunikat z kwotami i „Do oddania firmie”.
3. **KA1** kurs na dziś → „Odbiór” → zaznacz worki, wybierz „Do punktu zwrotu” → zlecenie pojawia się w „Do rozliczenia w punkcie zwrotu”.
4. **KA2** jako admin → „Hub”: tego zlecenia nie ma; wpisanie kodu jego worka → „rozlicza kurier w punkcie zwrotu”.
5. **KA8** jako `klient2@kaucjarz.demo` (Tomasz) → szczegóły zlecenia → „Rozliczone w punkcie zwrotu (paragon z automatu)”, bez udziału kuriera.
6. **US-ADM-04 KA3–KA5** jako admin → „Rozliczenia kurierów”: Kasia (z demo) i Marek → wejdź → historia z nazwą pliku paragonu → „Oznacz wpłatę” → kwota spada do 0 zł, kurier widzi wpłatę.
7. **KA1, KA2** „Cennik” → „Stawka kuriera w punkcie zwrotu” → ustaw 0,20 → ostrzeżenie „Firma dopłaca…”.

Nowe kolumny i tabele dodaje Hibernate sam (`ddl-auto=update`), więc nie trzeba usuwać `data/`. Przy każdym starcie, gdy Marek nie ma nic do rozliczenia, demo dodaje mu nowe zlecenie czekające na paragon.

## Jak sprawdzić US-KUR-05 ręcznie
1. **KA1** jako `kurier@kaucjarz.demo` → kafel „Wolne zlecenia” (albo menu) → 6 wolnych zleceń z demo, bez ulic i imion klientów.
2. **KA2** wybierz strefę „Gdańsk Przymorze” → „Filtruj” → zostają 2 zlecenia; „Wyczyść” wraca do wszystkich.
3. **KA3, KA6** „Biorę” przy dowolnym zleceniu → komunikat z pełnym adresem, zlecenie jest w „Moje kursy na kolejne dni”. Jako admin → „Zlecenia” → jest w „Przypisane” z Markiem.
4. **KA4** otwórz tę samą listę w drugiej przeglądarce jako `kurier2@kaucjarz.demo` (Kasia), w pierwszej weź zlecenie, w drugiej kliknij „Biorę” przy tym samym → „Ktoś był szybszy…”.
5. **KA7** „Rezygnuję” przy zleceniu na pojutrze lub dalej → wraca na listę wolnych. Przy zleceniu na jutro po 20:00 przycisku nie ma.

Przy starcie, gdy Tomasz nie ma żadnego wolnego zlecenia, demo dodaje mu 4 nowe (Wrzeszcz, Oliwa, Przymorze, różne dni).

## Jak sprawdzić US-B2B-01 (konto firmowe) ręcznie
1. Wyloguj się i otwórz http://localhost:8080 → w sekcji „Dołącz do Kaucjarza” kliknij **„Załóż konto firmowe”** (`/rejestracja-firmy`).
2. Wpisz niepoprawny NIP (np. `12345`) → błąd „NIP musi składać się z 10 cyfr”, konto nie powstaje.
3. Popraw NIP (np. `583-000-11-22`), zaznacz zgodę i wyślij → trafiasz na pulpit z etykietą **„Konto firmowe”**, nazwą firmy, sformatowanym NIP-em i kaflem **„Dane firmy i faktury”**.
4. Możesz też zalogować się na gotowe konto demo `firma@kaucjarz.demo` (hasło `demo1234`) → wejdź w **„Dane firmy i faktury”** (`/klient/firma`), zmień dane i zapisz.
5. Jako `firma@kaucjarz.demo` zamów odbiór, a potem zaloguj się jako `admin@kaucjarz.demo` → w „Zlecenia do przypisania” przy zleceniu firmy widać niebieski badge `B2B · Kawiarnia Fala Sp. z o.o.`.

## Jak sprawdzić dashboard statystyk admina ręcznie
1. Zaloguj się jako `admin@kaucjarz.demo` (hasło `demo1234`) i na panelu admina kliknij kafel **„Statystyki”** (`/admin/statystyki`).
2. Widać karty KPI (zysk firmy, kaucja brutto, przyjęte opakowania, liczba zleceń w tym B2B), podział finansów i opakowań, zlecenia według statusu, aktywność stref oraz liczbę kont (B2C, B2B, kurierzy).
3. Jako klient lub kurier spróbuj wejść na `/admin/statystyki` → „Brak dostępu” (403).

## Jak sprawdzić powiadomienia w aplikacji ręcznie
1. Zaloguj się jako `admin@kaucjarz.demo` i przypisz zlecenie Anny do kuriera Marka (albo jako `kurier@kaucjarz.demo` weź wolne zlecenie / potwierdź odbiór).
2. Zaloguj się jako `klient@kaucjarz.demo` (albo `kurier@kaucjarz.demo`) → w górnym menu przy ikonie dzwonka widać żółty licznik nieprzeczytanych powiadomień.
3. Kliknij dzwonek (`/powiadomienia`) → kliknięcie „Zobacz” oznacza powiadomienie jako przeczytane i przenosi od razu do szczegółów zlecenia/historii; przycisk „Oznacz wszystkie jako przeczytane” zeruje licznik.

## Jak sprawdzić profil i zmianę hasła ręcznie
1. Zaloguj się na dowolne konto (np. `klient@kaucjarz.demo` / `demo1234`) i kliknij swój adres e-mail w prawym górnym rogu menu (`/profil`).
2. Zmień imię i kliknij **„Zapisz imię”** → wracasz z zielonym komunikatem, a na pulpicie widać nowe imię.
3. W sekcji **„Zmiana hasła”** wpisz błędne obecne hasło → czerwony komunikat; wpisz poprawne obecne hasło i nowe (min. 8 znaków) → hasło zostaje zapisane w BCrypt, wyloguj się i zaloguj nowym hasłem.

## Baza danych
Plik `data/kaucjarz.mv.db` (powstaje przy pierwszym starcie). Kody worków (KW-100001, KW-100002 …) nadaje aplikacja po kolei i są unikalne w całej bazie.
**Po zmianie Z-6 (krok 10) usuń `data/` przed pierwszym uruchomieniem**: stare zlecenia nie mają nadanych kodów worków.
Reset danych: zatrzymaj aplikację i usuń katalog `data/`.

## Struktura
```
src/main/java/pl/kaucjarz/
  KaucjarzApplication.java   start aplikacji
  config/ZegarConfig.java    jedno źródło czasu (Clock), patrz Dziennik decyzji
  config/SecurityConfig.java kto może wejść na który adres, logowanie, BCrypt
  config/JezykConfig.java    daty zawsze po polsku
  konto/                     konto użytkownika: encja, repozytorium, rejestracja, logowanie
  strefa/                    strefy obsługi (kody pocztowe) i ich sprawdzanie
  zlecenie/                  zlecenie odbioru, okna, statusy i ich historia, zamawianie, anulowanie, worki, odbiór
  rozliczenie/               cennik, kalkulator kwot, przeliczenie w hubie, rozliczenia, operacje salda,
                             wypłaty (symulacja) i darowizny, fundacje
  web/                       kontrolery (adres URL -> szablon HTML)
  seed/DaneDemo.java         dane demo: konta, strefy, fikcyjne fundacje, zlecenia, kursy, jedno rozliczenie
src/main/resources/templates/  szablony HTML (Thymeleaf + Bootstrap), opisane komentarzami
src/main/resources/static/css/ aplikacja.css: wspólny wygląd (przyciski, menu, kafle, link „wstecz”);
                               start.css: tylko strona startowa. Ikony: Bootstrap Icons z pliku (webjar)
src/test/java/...              testy kryteriów akceptacji (KA1..KA6 w nazwach metod)
```

## Zasada czasu
Nigdy `LocalDateTime.now()` bez argumentu. Zawsze `now(clock)`, gdzie `clock` jest wstrzykiwany.
W testach podstawiamy stały czas (`Clock.fixed`), co przyda się przy regułach Z-5 i Z-9.
