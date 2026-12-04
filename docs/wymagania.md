# Kaucjarz: wymagania (wersja 0.3)

> Status: zakres MVP ustalony (B2C + kurier + admin). Wszystkie założenia Z-1 … Z-11 potwierdzone. Wszystkie historyjki MVP zaimplementowane (stan 2026-12-04). Zmiany w sekcji 10.
> Data: 2026-12-03

## 1. Wizja produktu
„Glovo dla butelek”: użytkownik zamawia w aplikacji odbiór worków z opakowaniami kaucyjnymi spod drzwi. Kurier je odbiera, opakowania są liczone, a klient dostaje kaucję pomniejszoną o prowizję. Firmy (gastronomia, biura, eventy) mogą zamówić regularny odbiór i dostać raport do celów ESG/CSR.

**Problem klienta:** trzeba trzymać butelki w domu, butelkomaty się psują, w sklepach są kolejki, a firmy nie mają kogo wysłać z workami.

## 2. Konkurencja (stan na grudzień 2026, do uzupełnienia)
| Gracz | Model | Wniosek dla nas |
|---|---|---|
| KaucjaGo | odbiór na zlecenie, opłata 0,15 zł za opakowanie, minimum 1 worek 60 l, klient nie liczy butelek | bezpośredni konkurent; nasza cena musi się do niego odnosić |
| Frisco (z operatorem Kaucja.pl) | odbiór przy dostawie zakupów, kupon kaucyjny, działa m.in. w Trójmieście | wygoda, ale tylko dla klientów sklepu |
| Żabka (Delio / Jush) | odbiór przy dostawie zakupów, wybrane miasta | jak wyżej |

**Do ustalenia:** czym się wyróżniamy? Kandydaci: B2B i eventy (konkurencja skupia się na B2C), stały harmonogram dla osiedli i wspólnot, darowizna kaucji na fundację, raport ESG dla firm.

## 3. Zasady systemu kaucyjnego (ograniczenia domenowe)
- System działa w Polsce od 1.10.2025.
- Obejmuje tylko opakowania oznaczone znakiem kaucji:
  - butelki plastikowe do 3 l: 0,50 zł
  - puszki metalowe do 1 l: 0,50 zł
  - butelki szklane wielokrotnego użytku do 1,5 l: 1,00 zł
- Do zwrotu nie trzeba paragonu.
- **Opakowanie nie może być zgniecione** ani uszkodzone tak, że nie da się odczytać znaku i kodu kreskowego. To wpływa na instrukcje dla klienta, rozmiar worków i logistykę.
- Opakowania bez znaku kaucji (np. promocje sieci sklepów) nie są objęte systemem. Trzeba ustalić, co robimy z takimi „odpadami” w worku.

## 4. Role
- **Klient B2C**: osoba prywatna zamawiająca odbiór.
- **Klient B2B**: firma (HoReCa, biuro, organizator eventu) z cyklicznym lub jednorazowym odbiorem.
- **Kurier**: sam bierze wolne zlecenia albo dostaje je od admina (Z-11), odbiera worki, potwierdza odbiór; wiezie je do huba albo sam rozlicza w punkcie zwrotu i oddaje firmie kaucję minus swój udział (Z-10).
- **Operator / Admin**: przypisuje kursy, liczy opakowania, rozlicza salda, zarządza strefami i cennikiem.

## 5. Wymagania funkcjonalne

## 5.0 Założenia i ustalenia dla MVP

> Wszystkie założenia Z-1 … Z-9 zostały potwierdzone 2026-12-03 i są w Dzienniku decyzji.

| ID | Założenie | Dlaczego tak | Na co wpływa |
|---|---|---|---|
| Z-1 **(decyzja)** | Opakowania liczy **operator w hubie**, nie kurier pod drzwiami. Kurier odbiera zamknięty worek z kodem i nie zagląda do środka. | Liczenie pod drzwiami trwa i kusi do upychania/zgniatania. Hub pozwala sprawdzić znak kaucji i kod kreskowy przy dobrym świetle. Tak działa też KaucjaGo („klient nie liczy”). | US-KUR-02, US-ADM-02 |
| Z-2 **(decyzja)** | Prowizja w MVP to **stała opłata za każde przyjęte opakowanie, domyślnie 0,10 zł**, konfigurowalna przez admina. Model procentowy jest możliwy w konfiguracji (US-ADM-03), ale nie domyślny. | Prosto policzyć i wytłumaczyć klientowi; niżej niż KaucjaGo (0,15 zł/szt.), co daje argument na prezentację. Przy modelu % prowizja od szkła (1 zł) byłaby 2× wyższa niż od PET za tę samą pracę. | US-B2C-05, US-ADM-02, US-ADM-03 |
| Z-3 **(decyzja)** | Opakowania **odrzucone** (bez znaku kaucji, zgniecione, nieczytelny kod) nie dają kaucji ani prowizji. Nie zwracamy ich klientowi; trafiają do zwykłego recyklingu. Klient widzi liczbę odrzuconych sztuk z powodem. | Zwrot odrzuconych sztuk wymagałby drugiego kursu, który kosztuje więcej niż te opakowania są warte. | US-B2C-04, US-B2C-05, US-B2C-07, US-ADM-02 |
| Z-4 **(decyzja)** | Strefa obsługi = **lista kodów pocztowych** (seed: wybrane dzielnice Gdańska, np. Wrzeszcz, Oliwa, Przymorze). | Najprościej sprawdzić bez map i zewnętrznych API, działa offline na prezentacji. | US-B2C-03, US-ADM-03 |
| Z-5 **(decyzja)** | Okna odbioru: **2-godzinne, 8:00–20:00, od jutra do 7 dni naprzód, wszystkie dni tygodnia, także niedziele i święta**. Na zlecenie **1–5 worków po max 60 l**. | Proste do pokazania; 60 l jak u konkurencji. Bez odbiorów „na dziś”, żeby admin zdążył przypisać kursy. | US-B2C-02, US-KUR-01 |
| Z-6 **(decyzja, zmieniona 2026-12-04)** | Kod worka (np. `KW-000123`, unikalny w systemie) **nadaje aplikacja przy złożeniu zamówienia**, po jednym na każdy zamówiony worek. Klient widzi kody w potwierdzeniu i w szczegółach zlecenia i wypisuje je markerem na workach (albo na kartce przyklejonej taśmą). Kurier przy odbiorze **zaznacza na liście**, które worki zabrał. Niezaznaczone worki mają stan „nieodebrany”: nie trafiają do huba i nie blokują rozliczenia. Worka bez kodu ani nadmiarowego (spoza listy) kurier nie zabiera; klient zamawia na niego kolejny odbiór. | Bez kodu nie da się powiązać przeliczenia w hubie z klientem. Kurier nie musi wozić naklejek, nikt nie przepisuje kodów ręcznie, więc nie ma literówek ani duplikatów. | US-B2C-02, US-B2C-04, US-B2C-07, US-KUR-02, US-ADM-02 |
| Z-7 **(decyzja, zmieniona 2026-12-04)** | Konto admina jest **tworzone w seedzie**. Klient zakłada konto sam (US-B2C-01). Kurier **składa zgłoszenie** ze strony startowej (US-KUR-03): konto powstaje jako nieaktywne i można się na nie zalogować dopiero po akceptacji przez admina. Kurierzy demo nadal są w seedzie. | Firma musi zweryfikować kuriera, zanim dostanie kursy i adresy klientów; strona startowa ma zachęcać też kurierów (prośba Piotra). | US-B2C-01, US-B2C-09, US-KUR-01, US-KUR-03, US-ADM-01 |
| Z-8 **(decyzja)** | Kwoty przechowujemy **w groszach (liczby całkowite)**, nie w `double`. | Unika błędów zaokrągleń przy rozliczeniach. | US-B2C-05, US-ADM-02 |
| Z-9 **(decyzja)** | Klient może anulować zlecenie bezpłatnie **do 20:00 dnia poprzedzającego odbiór**, o ile nie zostało odebrane. Później anulowanie jest zablokowane. | Lista kursów na dany dzień jest wtedy stała, a kurier nie jedzie na próżno. Bez opłat za anulowanie, bo w MVP nie ma płatności. | US-B2C-08, US-KUR-01 |
| Z-10 **(decyzja, 2026-12-04)** | Kurier ma **drugi tryb pracy**: po odbiorze sam wybiera, czy wiezie worki **do huba** (jak dotąd, liczy operator [Z-1]), czy **do punktu zwrotu** (sklep, butelkomat, punkt przyjmujący duże ilości). W punkcie zwrotu liczy automat, a kurier wpisuje w aplikacji liczby sztuk z paragonu i dołącza zdjęcie paragonu (w MVP mock: zapisujemy tylko nazwę pliku). Klient dostaje na saldo **netto według cennika, tak samo jak po hubie**. Kurier zatrzymuje swój **udział = stawka kuriera × przyjęte sztuki** (stawkę ustawia admin, domyślnie 0,05 zł/szt.), który **pochodzi z prowizji firmy**. Resztę kaucji (brutto − udział) kurier jest winny firmie: to **saldo kuriera**, które admin zeruje, oznaczając wpłatę (mock). | Kurier nie musi jechać do huba, gdy punkt zwrotu jest po drodze; klient nie traci na tym, którędy pojedzie kurier. Paragon z automatu jest dowodem liczby sztuk. | US-KUR-02, US-KUR-04, US-ADM-02, US-ADM-03, US-ADM-04, US-B2C-04, US-B2C-05 |
| Z-11 **(decyzja, 2026-12-04)** | Zlecenie dostaje kuriera na **dwa sposoby**: przypisuje je admin (US-ADM-01) **albo kurier sam bierze je z listy wolnych zleceń** (US-KUR-05). Kurier widzi wszystkie wolne zlecenia (ZAMÓWIONE bez kuriera) i filtruje je po dniu, strefie i oknie; przed wzięciem nie widzi ulicy ani klienta. Gdy dwie osoby biorą to samo zlecenie naraz, wygrywa pierwszy zapis. Kurier może zrezygnować do 20:00 dnia przed odbiorem (ta sama granica co Z-9). | Kurier nie czeka na admina, a admin nie musi ręcznie rozdzielać każdego odbioru; adresy klientów widzi tylko kurier, który zlecenie faktycznie wykonuje. | US-KUR-05, US-ADM-01, US-KUR-01 |

**Cykl życia zlecenia (wspólny dla wszystkich historyjek):**
`ZAMÓWIONE → PRZYPISANE → ODEBRANE → PRZELICZONE → ROZLICZONE`
oraz gałęzie:
- `PRZYPISANE → NIEODEBRANE → (admin przypisuje ponownie) PRZYPISANE`,
- `ZAMÓWIONE / PRZYPISANE → ANULOWANE` (klient, US-B2C-08; stan końcowy).
- `ODEBRANE → ROZLICZONE` bez kroku PRZELICZONE, gdy kurier rozliczył worki w punkcie zwrotu (Z-10, US-KUR-04).
- PRZELICZONE = operator wpisał wyniki dla wszystkich worków, ale ich jeszcze nie zatwierdził.
- ROZLICZONE = operator zatwierdził przeliczenie i kwota netto trafiła na saldo klienta.

---

## 5.1 Klient B2C

### US-B2C-01 Rejestracja i logowanie
- **Rola:** Klient B2C
- **Historyjka:** Jako osoba prywatna chcę założyć konto e-mailem i hasłem i się logować, aby zamawiać odbiory i widzieć swoje saldo.
- **Kryteria akceptacji:**
  1. **Given** nie mam konta, **When** podam e-mail, hasło (min. 8 znaków), imię, zaakceptuję politykę prywatności i kliknę „Załóż konto”, **Then** konto zostaje utworzone z rolą KLIENT, jestem zalogowany i widzę pulpit klienta.
  2. **Given** e-mail jest już zarejestrowany, **When** próbuję założyć konto na ten sam e-mail, **Then** widzę komunikat „Konto z tym adresem już istnieje” i konto nie powstaje.
  3. **Given** nie zaznaczę zgody na politykę prywatności, **When** wyślę formularz, **Then** konto nie powstaje i pole zgody jest oznaczone jako wymagane.
  4. **Given** mam konto, **When** podam poprawny e-mail i hasło, **Then** jestem zalogowany; **When** podam złe hasło, **Then** widzę ogólny komunikat „Nieprawidłowy e-mail lub hasło” (bez zdradzania, które pole jest złe).
  5. **Given** jestem zalogowany jako klient, **When** wchodzę na adres panelu kuriera lub admina, **Then** dostaję odmowę dostępu.
  6. **Given** dowolny użytkownik, **When** konto jest zapisywane, **Then** hasło jest przechowywane jako hash (BCrypt), nigdy jawnym tekstem.
- **Priorytet:** Must · **Status:** zrobione (2026-12-03)
- **Uwagi:** konta kuriera i admina z seeda [Z-7]. Bez weryfikacji e-maila i resetu hasła w MVP (Won't w MVP).

### US-B2C-02 Zamówienie odbioru
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę zamówić odbiór worków z opakowaniami spod drzwi w wybranym oknie czasowym, aby nie nosić butelek do sklepu ani butelkomatu.
- **Kryteria akceptacji:**
  1. **Given** jestem zalogowany, **When** otwieram formularz zamówienia, **Then** widzę pola: ulica i numer, kod pocztowy, miasto, uwagi dla kuriera (np. piętro, domofon) z opcją „Zapamiętaj ten adres” (US-B2C-10), data, okno czasowe, liczba worków (1–5), opcjonalna szacowana liczba opakowań, oraz checkbox „Przygotowałem worki zgodnie z instrukcją” z linkiem do US-B2C-07.
  2. **Given** formularz wypełniony poprawnie i adres w strefie, **When** klikam „Zamów odbiór”, **Then** zlecenie zapisuje się ze statusem ZAMÓWIONE i widzę ekran potwierdzenia z numerem zlecenia, datą, oknem oraz kodami worków (po jednym na każdy zamówiony worek) z prośbą, by wypisać je na workach [Z-6]. *(kody dodane 2026-12-04)*
  3. **Given** wybieram datę, **When** przeglądam dostępne terminy, **Then** mogę wybrać tylko dni od jutra do 7 dni naprzód i okna 2-godzinne 8:00–20:00 [Z-5].
  4. **Given** podam liczbę worków spoza zakresu 1–5, **When** wysyłam formularz, **Then** widzę błąd walidacji, a zlecenie nie powstaje.
  5. **Given** nie zaznaczę checkboxa o przygotowaniu worków, **When** wysyłam formularz, **Then** zlecenie nie powstaje i widzę, że trzeba potwierdzić instrukcję.
  6. **Given** kod pocztowy jest poza strefą, **When** wysyłam formularz, **Then** zlecenie nie powstaje i widzę komunikat z US-B2C-03.
  7. **Given** jestem na formularzu zamówienia, **When** klikam „Moje zlecenia”, **Then** wracam do listy moich zleceń (US-B2C-04) bez wysyłania formularza i bez używania przycisku „wstecz” przeglądarki. *(dodane 2026-12-03 po uwadze Piotra)*
- **Priorytet:** Must · **Status:** zrobione (2026-12-03, KA7 dodane i zrobione tego samego dnia; KA2 zmienione 2026-12-04 przez Z-6, czeka na sprawdzenie)
- **Uwagi:** szacowana liczba opakowań jest tylko informacyjna; o kwocie decyduje przeliczenie w hubie [Z-1]. Anulowanie: US-B2C-08.

### US-B2C-03 Sprawdzenie strefy obsługi
- **Rola:** Klient B2C (również niezalogowany gość)
- **Historyjka:** Jako potencjalny klient chcę sprawdzić, czy mój adres jest w obsługiwanej strefie, aby nie zakładać konta i nie zamawiać na próżno.
- **Kryteria akceptacji:**
  1. **Given** jestem na stronie głównej (bez logowania), **When** wpiszę kod pocztowy z listy stref i kliknę „Sprawdź”, **Then** widzę „Obsługujemy Twój adres” z nazwą strefy i przyciskiem „Zamów odbiór”.
  2. **Given** wpiszę kod spoza listy, **When** kliknę „Sprawdź”, **Then** widzę „Jeszcze tu nie działamy” i listę obsługiwanych dzielnic.
  3. **Given** wpiszę tekst niebędący kodem w formacie `NN-NNN`, **When** kliknę „Sprawdź”, **Then** widzę błąd formatu.
  4. **Given** admin wyłączył strefę (US-ADM-03), **When** ktoś sprawdza kod z tej strefy, **Then** wynik to „Jeszcze tu nie działamy”, a nowe zamówienia na ten kod są blokowane (zlecenia już złożone pozostają bez zmian).
- **Priorytet:** Must · **Status:** zrobione (2026-12-03)
- **Uwagi:** strefa = lista kodów pocztowych [Z-4]. Ta sama walidacja działa w formularzu US-B2C-02.

### US-B2C-04 Podgląd statusu zlecenia
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę widzieć, na jakim etapie jest moje zlecenie, aby wiedzieć, kiedy przyjdzie kurier i kiedy dostanę pieniądze.
- **Kryteria akceptacji:**
  1. **Given** mam złożone zlecenia, **When** otwieram „Moje zlecenia”, **Then** widzę listę (od najnowszych) z numerem, datą i oknem odbioru, liczbą worków i aktualnym statusem.
  2. **Given** otwieram szczegóły zlecenia, **When** strona się ładuje, **Then** widzę oś statusów ZAMÓWIONE → PRZYPISANE → ODEBRANE → PRZELICZONE → ROZLICZONE z zaznaczonym aktualnym krokiem i datą każdego osiągniętego kroku.
  3. **Given** złożyłem zlecenie, **When** oglądam szczegóły, **Then** widzę kody wszystkich worków [Z-6] i stan każdego: „czeka na odbiór”, „odebrany”, „nieodebrany” albo „przeliczony”. *(zmienione 2026-12-04)*
  4. **Given** zlecenie ma status ROZLICZONE, **When** oglądam szczegóły, **Then** widzę przeliczenie per typ opakowania, liczbę odrzuconych sztuk z powodem (bez znaku kaucji / zgniecione / nieczytelny kod) oraz kwoty brutto, prowizja, netto [Z-3].
  5. **Given** kurier oznaczył odbiór jako nieudany, **When** oglądam szczegóły, **Then** widzę status NIEODEBRANE z powodem podanym przez kuriera.
  6. **Given** jestem zalogowany jako inny klient, **When** wpiszę w adres numer cudzego zlecenia, **Then** dostaję odmowę dostępu.
  7. **Given** jestem na dowolnym ekranie po zalogowaniu (w tym „Moje zlecenia”), **When** klikam „Pulpit” w górnym menu albo link „← Pulpit”, **Then** wracam do swojego pulpitu bez przycisku „wstecz” przeglądarki. *(dodane 2026-12-04 po uwadze Piotra)*
- **Priorytet:** Must · **Status:** zrobione (2026-12-04; KA7 dodane i zrobione 2026-12-04; KA3 z US-KUR-02, KA4 z US-ADM-02; KA3 zmienione przez Z-6, czeka na sprawdzenie)
- **Uwagi:** zmiany statusu bez powiadomień push/SMS (w MVP status widać po odświeżeniu; ewentualny mock powiadomień to Could).

### US-B2C-05 Saldo i historia rozliczeń
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę widzieć swoje saldo i historię rozliczeń, aby wiedzieć, ile zarobiłem na kaucjach i ile pobrała prowizja.
- **Kryteria akceptacji:**
  1. **Given** jestem zalogowany, **When** otwieram pulpit, **Then** widzę aktualne saldo w zł (z groszami).
  2. **Given** mam rozliczone zlecenia, **When** otwieram „Historia”, **Then** widzę dla każdego: datę rozliczenia, liczbę przyjętych opakowań per typ, liczbę odrzuconych, kaucję brutto, prowizję i kwotę netto, a także operacje obciążające saldo (wypłata, darowizna z US-B2C-06).
  3. **Given** zlecenie z przyjętymi 40 butelkami PET, 20 puszkami i 5 butelkami szklanymi oraz prowizją 0,10 zł/szt. [Z-2], **When** zostanie rozliczone, **Then** brutto = 40×0,50 + 20×0,50 + 5×1,00 = 35,00 zł, prowizja = 65×0,10 = 6,50 zł, netto = 28,50 zł, a saldo rośnie o 28,50 zł.
  4. **Given** w zleceniu są odrzucone sztuki, **When** jest rozliczane, **Then** odrzucone sztuki nie zwiększają ani kaucji, ani prowizji [Z-3].
  5. **Given** zlecenie nie jest jeszcze ROZLICZONE, **When** patrzę na saldo, **Then** kwota z tego zlecenia nie jest w nim uwzględniona.
  6. **Given** zmieniono cennik (US-ADM-03), **When** oglądam historię, **Then** stare rozliczenia pokazują prowizję według stawki obowiązującej w chwili rozliczenia.
- **Priorytet:** Must · **Status:** zrobione (2026-12-04)
- **Uwagi:** kwoty w groszach [Z-8]. Saldo liczone jako suma operacji (wpływy minus wypłaty/darowizny), nie jako pole edytowane ręcznie.

### US-B2C-06 Wypłata salda (mock) lub darowizna na fundację
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę wypłacić saldo na konto albo przekazać je fundacji, aby skorzystać z kaucji w wygodny dla mnie sposób.
- **Kryteria akceptacji:**
  1. **Given** mam saldo ≥ 10,00 zł, **When** wybieram „Wypłać”, podaję numer rachunku (26 cyfr, walidacja formatu) i potwierdzam, **Then** powstaje operacja wypłaty ze statusem „Zlecona (symulacja)”, saldo maleje o całą kwotę i widzę komunikat, że w wersji demo przelew nie jest wykonywany.
  2. **Given** mam saldo < 10,00 zł, **When** próbuję wypłacić, **Then** przycisk jest nieaktywny z informacją o minimalnej kwocie.
  3. **Given** mam saldo > 0 zł, **When** wybieram „Przekaż fundacji”, wybieram fundację z listy i potwierdzam, **Then** powstaje operacja darowizny na tę fundację i saldo maleje o przekazaną kwotę (darowizna nie ma minimum).
  4. **Given** wykonałem wypłatę lub darowiznę, **When** otwieram historię (US-B2C-05), **Then** widzę tę operację z datą, kwotą i odbiorcą.
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** wypłata wyłącznie symulowana, bez prawdziwych płatności. Fundacje w seedzie mają fikcyjne nazwy (bez użycia prawdziwych organizacji). Minimum 10 zł i „cała kwota naraz” to założenia upraszczające. Numer rachunku sprawdzany tylko co do formatu (26 cyfr, spacje, myślniki i prefiks PL dozwolone); zapisujemy tylko 4 ostatnie cyfry.

### US-B2C-07 Instrukcja „jak przygotować worek”
- **Rola:** Klient B2C (również gość)
- **Historyjka:** Jako klient chcę wiedzieć, jak przygotować worek, aby wszystkie moje opakowania zostały przyjęte i nie stracić kaucji.
- **Kryteria akceptacji:**
  1. **Given** jestem na dowolnej stronie klienta, **When** klikam „Jak przygotować worek”, **Then** widzę instrukcję zawierającą co najmniej: (a) **nie zgniataj** opakowań, (b) znak kaucji i kod kreskowy muszą być czytelne, (c) tylko opakowania ze znakiem kaucji: plastik do 3 l, puszki do 1 l (0,50 zł), szkło wielorazowe do 1,5 l (1,00 zł), (d) opakowania bez znaku (np. z promocji sklepów) nie są przyjmowane, (e) opróżnij opakowania, (f) maks. 60 l na worek, (g) paragon nie jest potrzebny, (h) wypisz na każdym worku jego kod z zamówienia; worek bez kodu nie zostanie zabrany [Z-6] *(punkt (h) dodany 2026-12-04)*.
  2. **Given** instrukcja, **When** czytam informację o odrzuceniach, **Then** jest napisane wprost, że odrzucone sztuki nie dają kaucji i nie są zwracane [Z-3].
  3. **Given** wypełniam formularz zamówienia (US-B2C-02), **When** chcę go wysłać, **Then** muszę zaznaczyć, że przygotowałem worki zgodnie z instrukcją.
- **Priorytet:** Should · **Status:** zrobione (2026-12-03)
- **Uwagi:** realia domeny z sekcji 3. Ta historyjka jest tania, a mocno zmniejsza liczbę odrzuceń, więc warto ją zrobić razem z US-B2C-02.

### US-B2C-08 Anulowanie zlecenia
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę anulować zamówiony odbiór, aby kurier nie przyjeżdżał, gdy zmienię plany lub oddam butelki w inny sposób.
- **Kryteria akceptacji:**
  1. **Given** moje zlecenie ma status ZAMÓWIONE lub PRZYPISANE i jest przed 20:00 dnia poprzedzającego odbiór [Z-9], **When** w szczegółach zlecenia klikam „Anuluj zlecenie” i potwierdzam w oknie potwierdzenia, **Then** status zmienia się na ANULOWANE i zapisuje się data anulowania.
  2. **Given** zlecenie zostało anulowane, **When** kurier otwiera listę kursów (US-KUR-01), **Then** tego zlecenia na niej nie ma; **When** admin otwiera „Zlecenia do przypisania” (US-ADM-01), **Then** też go nie ma.
  3. **Given** jest już po 20:00 dnia poprzedzającego odbiór, **When** oglądam szczegóły zlecenia, **Then** przycisk „Anuluj zlecenie” jest nieaktywny z informacją, do kiedy można było anulować.
  4. **Given** zlecenie ma status ODEBRANE lub dalszy, **When** oglądam szczegóły, **Then** opcji anulowania nie ma.
  5. **Given** zlecenie ANULOWANE, **When** oglądam „Moje zlecenia”, **Then** widzę je na liście z oznaczeniem „Anulowane”; nie ma wpływu na saldo.
  6. **Given** jestem innym klientem, **When** próbuję anulować cudze zlecenie (np. przez adres URL), **Then** dostaję odmowę dostępu i status się nie zmienia.
- **Priorytet:** Should · **Status:** zrobione (2026-12-03): KA1–KA6 (KA2 po stronie admina w US-ADM-01, po stronie kuriera w US-KUR-01)
- **Uwagi:** anulowanie bezpłatne (brak płatności w MVP). Zlecenia ANULOWANE nie są usuwane z bazy, żeby została historia. Powiadomienie kuriera o anulowaniu nie jest potrzebne, bo po 20:00 dnia poprzedniego lista jest już stała.

---

### US-B2C-09 Strona startowa zachęcająca do założenia konta
- **Rola:** Gość (potencjalny klient lub kurier)
- **Historyjka:** Jako gość chcę od razu zrozumieć, co oferuje Kaucjarz i jak zacząć, aby założyć konto jako klient albo zgłosić się jako kurier.
- **Kryteria akceptacji:**
  1. **Given** jestem niezalogowany na stronie głównej, **When** strona się ładuje, **Then** u góry widzę hasło o odbiorze opakowań spod drzwi, formularz sprawdzenia strefy (US-B2C-03) oraz dwa przyciski: „Załóż konto” (US-B2C-01) i „Zostań kurierem” (US-KUR-03).
  2. **Given** przewijam stronę, **When** dochodzę do sekcji „Jak to działa”, **Then** widzę 3 kroki zgodne z Z-1 i Z-6: zamów odbiór → wypisz kody i wystaw worki → hub liczy, kaucja trafia na saldo (wypłata lub darowizna).
  3. **Given** sekcja „Ile dostaniesz”, **When** ją czytam, **Then** widzę kaucje 0,50 / 0,50 / 1,00 zł i aktualną prowizję z cennika (US-ADM-03), a nie wpisaną na sztywno, oraz link do „Jak przygotować worek”.
  4. **Given** sekcja dla kurierów, **When** ją czytam, **Then** widzę, na czym polega praca (odbiór zawiązanych worków z kodami, bez liczenia na miejscu [Z-1]) i przycisk do zgłoszenia (US-KUR-03).
  5. **Given** otwieram stronę na telefonie (szerokość 360 px), **When** ją przewijam, **Then** nie ma przewijania w poziomie, a strona działa bez internetu (bez zewnętrznych czcionek i skryptów).
  6. **Given** jestem zalogowany, **When** wchodzę na stronę główną, **Then** trafiam do panelu swojej roli (bez zmian).
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** bez zmyślonych liczb klientów i opinii: na prezentacji pokazujemy tylko prawdziwe parametry usługi. Dodane 2026-12-04 na prośbę Piotra („strona startowa pusta i niezachęcająca”).

### US-B2C-10 Zapamiętany adres odbioru
- **Rola:** Klient B2C
- **Historyjka:** Jako klient chcę, żeby aplikacja pamiętała mój adres odbioru, aby nie wpisywać go przy każdym zamówieniu.
- **Kryteria akceptacji:**
  1. **Given** wypełniam formularz zamówienia (US-B2C-02) i pole „Zapamiętaj ten adres na następne zamówienia” jest zaznaczone (domyślnie tak), **When** zamówienie zapisze się poprawnie, **Then** ulica, kod pocztowy, miasto i uwagi dla kuriera zapisują się w moim koncie i zastępują poprzednio zapisany adres (jeden adres na konto).
  2. **Given** mam zapisany adres, **When** otwieram formularz zamówienia, **Then** pola adresu są już uzupełnione, widzę informację „Wpisaliśmy Twój zapisany adres” i mogę je zmienić przed wysłaniem.
  3. **Given** odznaczę „Zapamiętaj ten adres”, **When** zamawiam, **Then** zlecenie idzie na wpisany adres, a zapisany adres (albo jego brak) się nie zmienia.
  4. **Given** formularz ma błędy (np. kod poza strefą, brak potwierdzenia instrukcji), **When** go wysyłam, **Then** zlecenie nie powstaje i adres nie jest zapisywany.
  5. **Given** zapisany adres ma kod, którego już nie obsługujemy (np. admin wyłączył strefę, US-ADM-03), **When** otwieram formularz, **Then** od razu widzę ostrzeżenie z komunikatem z US-B2C-03, a zamówienie na ten kod jest zablokowane jak w US-B2C-02 KA6.
  6. **Given** mam zapisany adres, **When** klikam „Usuń zapisany adres”, **Then** adres znika z konta, a formularz jest pusty. Złożone wcześniej zlecenia zachowują swój adres.
  7. **Given** mam zapisany adres i przychodzę z „Sprawdź strefę” (US-B2C-03) z innym kodem, **When** otwiera się formularz, **Then** wpisany jest kod ze sprawdzenia, a ulica i uwagi są puste (nie łączymy zapisanej ulicy z innym kodem).
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** dodane 2026-12-04 na prośbę Piotra („wpisywanie adresu za każdym razem jest męczące”). Zlecenie ma własną kopię adresu, więc zmiana lub usunięcie zapisanego adresu nie zmienia złożonych zleceń ani kursów kuriera. Kilka adresów (np. dom i praca) to **Could** na później.

## 5.2 Klient B2B (poza MVP, decyzja z 2026-12-03)
- **US-B2B-01** Konto firmowe z danymi do faktury. *Should, szkic, poza MVP*
- **US-B2B-02** Cykliczny harmonogram odbiorów (np. wtorek i piątek). *Should, szkic, poza MVP*
- **US-B2B-03** Raport miesięczny: liczba opakowań i szacowana masa, kwota przekazana na fundację (pod ESG/CSR). *Could, szkic, poza MVP*
- **US-B2B-04** Jednorazowe zlecenie dla eventu (duży wolumen, kontener zamiast worków). *Could, szkic, poza MVP*

---

## 5.3 Kurier

### US-KUR-01 Lista kursów na dziś
- **Rola:** Kurier
- **Historyjka:** Jako kurier chcę widzieć na telefonie listę dzisiejszych odbiorów z adresami i oknami czasowymi, aby zaplanować trasę i zdążyć na czas.
- **Kryteria akceptacji:**
  1. **Given** jestem zalogowany jako kurier, **When** otwieram „Moje kursy”, **Then** widzę tylko zlecenia przypisane do mnie na dziś, posortowane według początku okna czasowego.
  2. **Given** lista kursów, **When** patrzę na pozycję, **Then** widzę: okno czasowe, adres, uwagi klienta, liczbę zamówionych worków, imię klienta i status; **nie** widzę salda ani historii klienta (minimum danych, RODO).
  3. **Given** zlecenie ma status ODEBRANE lub NIEODEBRANE, **When** patrzę na listę, **Then** jest oznaczone jako zakończone i przeniesione na dół listy. Zlecenia ANULOWANE nie są pokazywane (US-B2C-08).
  4. **Given** nie mam kursów na dziś, **When** otwieram listę, **Then** widzę komunikat „Brak kursów na dziś”.
  5. **Given** ekran telefonu (szer. ok. 375 px), **When** otwieram listę, **Then** jest czytelna bez przewijania w poziomie.
- **Priorytet:** Must · **Status:** zrobione (2026-12-03)
- **Uwagi:** konta kurierów z seeda [Z-7]. Bez optymalizacji trasy i map (Won't w MVP). Na prezentację seed powinien mieć kursy na „dziś” liczone względem daty uruchomienia.

### US-KUR-02 Potwierdzenie odbioru
- **Rola:** Kurier
- **Historyjka:** Jako kurier chcę potwierdzić odbiór worków i zapisać ich kody, aby hub wiedział, które worki należą do którego klienta.
- **Kryteria akceptacji:**
  1. **Given** zlecenie przypisane do mnie ze statusem PRZYPISANE, **When** klikam „Potwierdź odbiór”, zaznaczam na liście kodów worków tego zlecenia te, które zabieram [Z-6], i zapisuję, **Then** zlecenie zmienia status na ODEBRANE, zapisuje się czas odbioru, a zaznaczone worki mają stan „odebrany”. Kurier nie wpisuje kodów ręcznie. *(zmienione 2026-12-04)*
  2. **Given** nie zaznaczę żadnego worka, **When** zapisuję, **Then** widzę błąd „Zaznacz co najmniej jeden worek albo wybierz »Nie udało się odebrać«” i odbiór nie zostaje zapisany. Worka spoza listy nie da się dodać. *(zastępuje dawne KA2 o zajętym kodzie, 2026-12-04)*
  3. **Given** zaznaczam mniej worków, niż zamówiono, **When** zapisuję, **Then** system to przyjmuje, ale wymaga krótkiej notatki z powodem (np. „klient wydał 2 zamiast 3”), a niezaznaczone worki dostają stan „nieodebrany” i nie trafiają do huba.
  4. **Given** worek jest wyraźnie niezgodny z instrukcją (np. przepełniony, zgniecione opakowania na wierzchu), **When** potwierdzam odbiór, **Then** mogę dodać do worka notatkę dla huba; kurier **nie** liczy ani nie sortuje opakowań na miejscu [Z-1].
  5. **Given** nie mogę odebrać (brak klienta, brak dostępu), **When** wybieram „Nie udało się odebrać” i podaję powód z listy, **Then** zlecenie przechodzi w status NIEODEBRANE i trafia do admina do ponownego przypisania.
  6. **Given** zlecenie przypisane do innego kuriera, **When** próbuję je potwierdzić (np. przez adres URL), **Then** dostaję odmowę dostępu.
- **Priorytet:** Must · **Status:** zrobione (2026-12-04; KA1–KA3 zmienione przez Z-6, czeka na sprawdzenie)
- **Uwagi:** zdjęcie worka przy odbiorze: **Could**, poza pierwszą iteracją MVP (upload plików to dodatkowa praca bez wpływu na przepływ). Status NIEODEBRANE to rozszerzenie modelu statusów z v0.1.

### US-KUR-03 Zgłoszenie kandydata na kuriera i akceptacja przez admina
- **Rola:** Kandydat na kuriera (gość), Admin
- **Historyjka:** Jako osoba chcąca dorobić chcę zgłosić się jako kurier, aby po akceptacji dostawać kursy; jako admin chcę akceptować zgłoszenia, aby adresy klientów widzieli tylko sprawdzeni kurierzy.
- **Kryteria akceptacji:**
  1. **Given** jestem gościem, **When** klikam „Zostań kurierem” i podaję imię, e-mail, hasło (min. 8 znaków), **jedną lub kilka** dzielnic, w których chcę jeździć (pola wyboru z listą aktywnych stref), oraz akceptuję politykę prywatności, **Then** powstaje konto kuriera ze statusem „czeka na akceptację” z zapisanymi wszystkimi zaznaczonymi dzielnicami i widzę komunikat, że admin musi zatwierdzić zgłoszenie. *(kilka dzielnic: zmienione 2026-12-04)*
  2. **Given** e-mail jest już użyty albo dane są niepoprawne, **When** wysyłam zgłoszenie, **Then** widzę błąd jak w US-B2C-01 i zgłoszenie nie powstaje. **Given** nie zaznaczę żadnej dzielnicy albo przyślę dzielnicę spoza listy aktywnych stref (np. ręcznie zmieniony formularz), **When** wysyłam zgłoszenie, **Then** widzę błąd „Wybierz co najmniej jedną dzielnicę” albo „Wybierz dzielnice z listy”, zaznaczone wcześniej dzielnice zostają zaznaczone, a zgłoszenie nie powstaje.
  3. **Given** moje zgłoszenie czeka albo zostało odrzucone, **When** próbuję się zalogować, **Then** logowanie się nie udaje i widzę „Konto kuriera nie jest jeszcze aktywne”.
  4. **Given** jestem adminem, **When** otwieram „Kurierzy”, **Then** widzę zgłoszenia czekające (imię, e-mail, wszystkie wybrane dzielnice alfabetycznie, data) z przyciskami „Akceptuj” i „Odrzuć” oraz listę aktywnych kurierów z ich dzielnicami.
  5. **Given** zaakceptowałem zgłoszenie, **When** kandydat się loguje, **Then** trafia do „Moje kursy”, a admin może mu przypisywać zlecenia (US-ADM-01). Nieaktywni kurierzy nie pojawiają się na liście do przypisania.
  6. **Given** jestem adminem i przypisuję zlecenie (US-ADM-01), **When** rozwijam listę kurierów, **Then** przy imieniu każdego kuriera widzę jego dzielnice (np. „Marek (Gdańsk Oliwa, Gdańsk Przymorze)”), żeby łatwiej wybrać kogoś z okolicy. Kurier bez dzielnic jest pokazany samym imieniem. *(dodane 2026-12-04)*
  7. **Given** baza z wcześniejszej wersji, w której konto kuriera ma zapisaną jedną dzielnicę, **When** uruchamiam nową wersję aplikacji, **Then** ta dzielnica jest przeniesiona na listę dzielnic konta (bez utraty danych i bez usuwania katalogu `data/`). *(dodane 2026-12-04)*
- **Priorytet:** Should · **Status:** zrobione (2026-12-04; KA1, KA2, KA4 zmienione i KA6, KA7 dodane tego samego dnia), czeka na sprawdzenie przez Piotra
- **Uwagi:** wybór wariantu „zgłoszenie, admin akceptuje” przez Piotra 2026-12-04. Bez weryfikacji dokumentów i umów (poza MVP). Dzielnice są tylko informacją dla admina: przypisanie dalej jest ręczne, a lista wolnych zleceń (US-KUR-05) dalej pokazuje kurierowi wszystkie strefy [Z-11]. Kilka dzielnic na prośbę Piotra 2026-12-04. Zmiana dzielnic już po akceptacji (przez kuriera w profilu albo przez admina) i filtr „Moje dzielnice” na liście wolnych zleceń to **Could** na później.

### US-KUR-04 Rozliczenie worków w punkcie zwrotu
- **Rola:** Kurier
- **Historyjka:** Jako kurier chcę sam oddać odebrane worki w punkcie zwrotu (sklep, butelkomat, punkt dla dużych ilości) i rozliczyć paragon w aplikacji, aby nie jechać do huba, gdy punkt jest po drodze, i od razu zarobić swój udział.
- **Kryteria akceptacji:**
  1. **Given** potwierdzam odbiór (US-KUR-02), **When** w polu „Dokąd wieziesz worki” wybieram „Do huba” (domyślnie) albo „Do punktu zwrotu” i zapisuję, **Then** zlecenie jest ODEBRANE z zapisanym celem. Przy „Do huba” wszystko działa jak dotąd (US-ADM-02).
  2. **Given** zlecenie ODEBRANE z celem „punkt zwrotu”, **When** admin otwiera „Hub”, **Then** tego zlecenia nie ma na liście, a wyszukanie jego worka po kodzie pokazuje komunikat, że worki rozlicza kurier w punkcie zwrotu; wyniku worka nie da się zapisać.
  3. **Given** mam zlecenia ODEBRANE z celem „punkt zwrotu” (także z poprzednich dni), **When** otwieram „Moje kursy”, **Then** u góry widzę sekcję „Do rozliczenia w punkcie zwrotu” z przyciskiem „Rozlicz paragon” przy każdym zleceniu.
  4. **Given** formularz paragonu, **When** wpisuję liczby przyjętych sztuk per typ z paragonu (PET, puszka, szkło wielorazowe; liczby całkowite ≥ 0, razem więcej niż 0), dołączam zdjęcie paragonu (JPG, PNG albo PDF, do 5 MB) i zapisuję, **Then** zlecenie przechodzi z ODEBRANE na ROZLICZONE, na saldzie klienta pojawia się kwota netto według aktualnego cennika [Z-2] (tak samo jak po hubie), a ja widzę podsumowanie: kaucja z paragonu (brutto), mój udział (stawka kuriera × sztuki, US-ADM-04) i kwota do oddania firmie (brutto − udział).
  5. **Given** nie dołączyłem zdjęcia, plik ma zły typ albo wszystkie liczby są 0, **When** zapisuję, **Then** widzę błąd i nic się nie zapisuje.
  6. **Given** rozliczyłem paragony, **When** otwieram „Moje rozliczenie z firmą”, **Then** widzę kwotę, którą mam oddać firmie (suma kwot z paragonów minus wpłaty oznaczone przez admina, US-ADM-04), i historię operacji z datą, numerem zlecenia i kwotą.
  7. **Given** zlecenie innego kuriera, **When** próbuję rozliczyć jego paragon (np. przez adres URL), **Then** dostaję odmowę dostępu; **Given** zlecenie z celem „hub” albo już rozliczone, **Then** formularz się nie pokazuje i nic się nie zapisuje.
  8. **Given** klient otwiera szczegóły zlecenia rozliczonego w punkcie zwrotu (US-B2C-04) albo historię (US-B2C-05), **When** patrzy na rozliczenie, **Then** widzi przyjęte sztuki, brutto, prowizję i netto z dopiskiem „rozliczone w punkcie zwrotu (paragon z automatu)”; udziału kuriera nie widzi.
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** decyzje Piotra z 2026-12-04 (Z-10). Kurier wybiera tryb przy każdym kursie. Liczy automat w punkcie, nie kurier pod drzwiami [Z-1 bez zmian]. Zdjęcie paragonu to mock: zapisujemy tylko nazwę pliku, treści nie przechowujemy. Rozliczenie jest od razu ROZLICZONE, bez zatwierdzania przez admina (admin widzi paragony w US-ADM-04). Opakowania odrzucone przez automat nie są modelowane: kurier sam wiezie je do huba albo do utylizacji (**Won't** w tej iteracji); w rozliczeniu klienta liczba odrzuconych wynosi 0. Wybór konkretnego punktu zwrotu: **Won't**. Zdjęcie odrzuconych opakowań jako dowód: **Could**. Zmiana decyzji „punkt → hub” po odbiorze: **Could**.

### US-KUR-05 Wolne zlecenia: kurier sam bierze zlecenie
- **Rola:** Kurier
- **Historyjka:** Jako kurier chcę przeglądać wolne zlecenia i sam brać te, które mi pasują, aby planować pracę bez czekania, aż admin mi coś przypisze.
- **Kryteria akceptacji:**
  1. **Given** jestem zalogowany jako aktywny kurier, **When** otwieram „Wolne zlecenia”, **Then** widzę wszystkie zlecenia ZAMÓWIONE bez kuriera, których okno odbioru jeszcze się nie skończyło, posortowane według dnia i okna, z licznikiem. Przy każdym widzę: dzień, okno, strefę, kod pocztowy i miasto, liczbę worków i szacowaną liczbę opakowań. Ulicy, uwag i imienia klienta **nie** widzę, dopóki nie wezmę zlecenia (minimum danych, RODO).
  2. **Given** lista wolnych zleceń, **When** wybieram dzień, strefę lub okno i klikam „Filtruj”, **Then** widzę tylko pasujące zlecenia; pusty filtr oznacza „wszystkie”; „Wyczyść” wraca do pełnej listy. Gdy nic nie pasuje, widzę „Brak wolnych zleceń”.
  3. **Given** wolne zlecenie, **When** klikam „Biorę”, **Then** zlecenie ma status PRZYPISANE z moim kontem jako kurierem (wpis w historii statusów, klient widzi „Przypisane do kuriera”), znika z listy wolnych, admin widzi je w sekcji „Przypisane” (US-ADM-01), a ja widzę komunikat z numerem i pełnym adresem.
  4. **Given** dwóch kurierów bierze to samo zlecenie w tej samej chwili, **When** obaj klikają „Biorę”, **Then** wygrywa tylko pierwszy zapis; drugi widzi „Ktoś był szybszy: to zlecenie ma już kuriera” i nic się u niego nie zmienia. Admin nadal może zmienić kuriera w zleceniu wziętym przez kuriera (US-ADM-01 KA3).
  5. **Given** moje konto kuriera czeka na akceptację albo zostało odrzucone (US-KUR-03), **When** próbuję wziąć zlecenie, **Then** system odmawia. Admin też nie może przypisać zlecenia nieaktywnemu kurierowi.
  6. **Given** wziąłem zlecenia na kolejne dni, **When** otwieram „Wolne zlecenia”, **Then** u góry widzę sekcję „Moje kursy na kolejne dni” z dniem, oknem i pełnym adresem (dzisiejsze są w „Moje kursy”, US-KUR-01).
  7. **Given** moje zlecenie PRZYPISANE i jest przed 20:00 dnia poprzedzającego odbiór [Z-9], **When** klikam „Rezygnuję”, **Then** zlecenie wraca do ZAMÓWIONE bez kuriera i jest znowu na liście wolnych. Po tym terminie przycisku nie ma, a próba (np. przez adres URL) jest odrzucana; zostaje „Nie udało się odebrać” (US-KUR-02) albo zmiana kuriera przez admina.
  8. **Given** zlecenie przypisane do innego kuriera, **When** próbuję z niego zrezygnować (np. przez adres URL), **Then** dostaję odmowę dostępu.
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** prośba Piotra z 2026-12-04: kurier widzi **wszystkie** wolne zlecenia i może je filtrować (Z-11). Przypisywanie przez admina (US-ADM-01) zostaje bez zmian. Zlecenia NIEODEBRANE nie trafiają na listę wolnych, bo wymagają nowego terminu, który ustala admin (US-ADM-01 KA4). Wyścig rozstrzyga blokada wiersza zlecenia w bazie na czas zapisu (`SELECT … FOR UPDATE`). Termin rezygnacji (KA7) potwierdzony przez Piotra 2026-12-04. Limit zleceń na kuriera, mapa i optymalizacja trasy: **Won't** w MVP.

---

## 5.4 Operator / Admin

### US-ADM-01 Przypisywanie zleceń do kurierów
- **Rola:** Admin
- **Historyjka:** Jako admin chcę przypisywać zamówione odbiory do kurierów, aby każde zlecenie miało wykonawcę i kurier widział je na swojej liście.
- **Kryteria akceptacji:**
  1. **Given** jestem zalogowany jako admin, **When** otwieram „Zlecenia do przypisania”, **Then** widzę zlecenia ze statusem ZAMÓWIONE lub NIEODEBRANE, z datą, oknem, adresem (kod pocztowy i strefa) i liczbą worków, z filtrem po dacie.
  2. **Given** zlecenie ZAMÓWIONE, **When** wybieram kuriera z listy i klikam „Przypisz”, **Then** status zmienia się na PRZYPISANE, a zlecenie pojawia się na liście kuriera w dniu odbioru (US-KUR-01).
  3. **Given** zlecenie PRZYPISANE, które nie zostało jeszcze odebrane, **When** zmieniam kuriera, **Then** zlecenie znika z listy poprzedniego kuriera i pojawia się u nowego.
  4. **Given** zlecenie NIEODEBRANE, **When** przypisuję je ponownie i ustalam nową datę i okno, **Then** status wraca do PRZYPISANE z nowym terminem, a klient widzi nowy termin w szczegółach (US-B2C-04).
  5. **Given** zlecenie ODEBRANE lub dalsze, **When** próbuję zmienić kuriera, **Then** system na to nie pozwala.
- **Priorytet:** Must · **Status:** zrobione (2026-12-03)
- **Uwagi:** w MVP przypisanie ręczne, bez automatycznego rozdziału ani limitów pojemności kuriera. Od 2026-12-04 kurier może też sam wziąć wolne zlecenie (US-KUR-05, Z-11); oba sposoby korzystają z tej samej blokady wiersza zlecenia, więc zapisy nie nadpisują się nawzajem. Lista kurierów do wyboru i zapis przyjmują tylko aktywnych kurierów (US-KUR-03 KA5).

### US-ADM-02 Wprowadzenie wyniku przeliczenia i rozliczenie
- **Rola:** Operator huba (rola ADMIN w MVP)
- **Historyjka:** Jako operator chcę wpisać wynik przeliczenia każdego worka i zatwierdzić rozliczenie, aby klient dostał na saldo właściwą kwotę.
- **Kryteria akceptacji:**
  1. **Given** są zlecenia ODEBRANE lub PRZELICZONE przywiezione do huba, **When** otwieram „Hub”, **Then** na górze strony widzę listę tych zleceń (numer, imię klienta, data odbioru, strefa, notatka kuriera), a pod każdym przyciski jego odebranych worków z kodem i stanem („przelicz” albo „przeliczony, popraw”) oraz notatką kuriera do worka; **When** klikam worek, **Then** otwiera się jego formularz przeliczenia, bez wpisywania kodu. Na stronie worka widzę zlecenie, klienta (imię, nr zlecenia) i notatki kuriera. Wyszukiwanie po kodzie z worka [Z-6] jest tylko dodatkiem pod listą („Nie widzisz worka na liście?”). Zlecenia rozliczane przez kuriera w punkcie zwrotu (US-KUR-04) i worki nieodebrane nie pojawiają się na liście. *(zmienione 2026-12-04, drugi raz: po uwadze Piotra, że w hubie trzeba wpisywać kody)*
  2. **Given** formularz przeliczenia worka, **When** wpisuję liczby przyjętych sztuk per typ (PET do 3 l, puszka do 1 l, szkło wielorazowe do 1,5 l) oraz liczby odrzuconych per powód (bez znaku kaucji, zgniecione/uszkodzone, nieczytelny kod) i zapisuję, **Then** wynik zapisuje się przy worku; liczby muszą być całkowite ≥ 0.
  3. **Given** wszystkie odebrane worki zlecenia mają zapisany wynik, **When** zapisuję ostatni, **Then** zlecenie przechodzi w PRZELICZONE i widzę podsumowanie: brutto, prowizja według aktualnego cennika [Z-2], netto.
  4. **Given** zlecenie PRZELICZONE, **When** klikam „Zatwierdź rozliczenie”, **Then** status zmienia się na ROZLICZONE, na saldzie klienta pojawia się operacja z kwotą netto, a stawka prowizji jest zapamiętana w rozliczeniu (zmiana cennika później jej nie zmienia).
  5. **Given** zlecenie PRZELICZONE (jeszcze niezatwierdzone), **When** poprawiam wynik worka, **Then** podsumowanie przelicza się ponownie; **Given** ROZLICZONE, **Then** edycja jest zablokowana.
  6. **Given** odrzucone sztuki, **When** liczone jest rozliczenie, **Then** nie wpływają na brutto ani prowizję [Z-3].
- **Priorytet:** Must · **Status:** zrobione (2026-12-04; KA1 zmienione drugi raz 2026-12-04 i zrobione, czeka na sprawdzenie przez Piotra)
- **Uwagi:** jedna rola ADMIN obejmuje operatora huba i admina (upraszczamy MVP). Korekta po zatwierdzeniu (reklamacja) poza MVP. Dane demo mają zawsze dwa zlecenia czekające w hubie (jeden worek z notatką kuriera, jeden już przeliczony); gdy wszystko zostanie rozliczone, restart aplikacji dodaje nowe.

### US-ADM-03 Konfiguracja cennika i stref
- **Rola:** Admin
- **Historyjka:** Jako admin chcę ustawiać prowizję i obsługiwane strefy, aby dopasować ofertę do kosztów i obszaru działania bez zmiany kodu.
- **Kryteria akceptacji:**
  1. **Given** jestem w „Cennik”, **When** wybieram model „stała opłata za sztukę” i ustawiam kwotę (np. 0,10 zł) albo model „procent od kaucji” i ustawiam procent (0–100%), i zapisuję, **Then** nowe stawki obowiązują dla rozliczeń zatwierdzonych od tej chwili.
  2. **Given** zmieniłem cennik, **When** oglądam wcześniej rozliczone zlecenia, **Then** ich kwoty się nie zmieniają (patrz US-ADM-02 kryt. 4).
  3. **Given** jestem w „Strefy”, **When** dodaję strefę z nazwą i listą kodów pocztowych w formacie `NN-NNN`, **Then** te kody przechodzą sprawdzenie z US-B2C-03.
  4. **Given** strefa istnieje, **When** ją wyłączam, **Then** nowe zamówienia na jej kody są blokowane, a istniejące zlecenia realizują się normalnie.
  5. **Given** wpisuję kod pocztowy, który jest już w innej aktywnej strefie, **When** zapisuję, **Then** widzę błąd i strefa nie zostaje zapisana.
  6. **Given** ustawiam prowizję, **When** stała opłata jest wyższa niż kaucja najtańszego opakowania (0,50 zł), **Then** widzę ostrzeżenie, że klient mógłby dostać 0 lub mniej (system nie dopuszcza ujemnej kwoty netto).
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** wartości kaucji (0,50 / 0,50 / 1,00 zł) wynikają z prawa i są stałymi w kodzie, nie w cenniku admina. Stała opłata przyjmowana w zakresie 0,00–10,00 zł, procent 0–100 (liczba całkowita). Ostrzeżenie KA6 nie blokuje zapisu. Kod z wyłączonej strefy można dodać do nowej strefy; ponowne włączenie starej jest wtedy blokowane (KA5).

### US-ADM-04 Stawka kuriera i rozliczenia z kurierami
- **Rola:** Admin
- **Historyjka:** Jako admin chcę ustawiać, ile kurier zatrzymuje za sztukę rozliczoną w punkcie zwrotu, i widzieć, ile każdy kurier jest winny firmie, aby odebrać od kurierów pieniądze klientów.
- **Kryteria akceptacji:**
  1. **Given** jestem w „Cennik”, **When** ustawiam stawkę kuriera za sztukę w punkcie zwrotu (0,00–10,00 zł, domyślnie 0,05 zł) i zapisuję, **Then** nowa stawka obowiązuje dla paragonów rozliczanych od tej chwili, a wcześniejsze rozliczenia zachowują swoją stawkę i kwoty.
  2. **Given** model prowizji to stała opłata, **When** stawka kuriera jest wyższa niż ta opłata, **Then** na ekranie „Cennik” widzę ostrzeżenie, że firma dopłaca do rozliczeń w punkcie zwrotu (zapis nie jest blokowany).
  3. **Given** otwieram „Rozliczenia kurierów”, **When** strona się ładuje, **Then** widzę kurierów, którzy mają cokolwiek do oddania, z imieniem, e-mailem i kwotą, oraz sumę do odebrania od wszystkich kurierów.
  4. **Given** wchodzę w kuriera, **When** oglądam jego historię, **Then** widzę paragony (data, numer zlecenia, przyjęte sztuki, brutto, udział kuriera, kwota do oddania, nazwa pliku zdjęcia paragonu) i wpłaty.
  5. **Given** kurier ma do oddania kwotę > 0, **When** klikam „Oznacz wpłatę” i potwierdzam, **Then** powstaje operacja wpłaty na całą kwotę (symulacja, bez prawdziwego przelewu), a kwota do oddania spada do 0 zł i kurier widzi wpłatę w „Moje rozliczenie z firmą” (US-KUR-04 KA6).
  6. **Given** kurier ma do oddania 0 zł, **When** próbuję oznaczyć wpłatę (np. przez adres URL), **Then** widzę komunikat i nic się nie zapisuje.
- **Priorytet:** Should · **Status:** zrobione (2026-12-04), czeka na sprawdzenie przez Piotra
- **Uwagi:** wpłata zawsze na całą kwotę, jak wypłata klienta (US-B2C-06). Stawka kuriera jest wersjonowana jak cennik; jej wartość i udział są kopiowane do rozliczenia. Udział kuriera nigdy nie przekracza kaucji brutto. Weryfikacja zdjęcia paragonu przez admina i korekta rozliczenia: poza MVP (**Could**).

---

## 6. Wymagania niefunkcjonalne (szkice)
- Aplikacja webowa, responsywna (klient i kurier głównie na telefonie).
- Dane demonstracyjne (seed), żeby dało się pokazać pełny przepływ na prezentacji.
- Płatności, wypłaty i powiadomienia są mockowane.
- Podstawowe RODO: polityka prywatności, minimum danych.

## 7. Kontekst biznesowy (pozyskanie klientów, do prezentacji)
- **B2C:** reklamy w promieniu ok. 500 m od marketów z butelkomatami; plakaty na osiedlach we współpracy z zarządcami (stały dzień odbioru); posty w lokalnych grupach sąsiedzkich jako twórca, z darmowym testem.
- **B2B HoReCa:** sprzedaż bezpośrednia rano przed ruchem; abonament albo procent od kaucji; odbiór np. 2 razy w tygodniu.
- **Biura:** kontakt z Office Managerami (LinkedIn); estetyczny pojemnik w kuchni; kaucja na fundację w imieniu firmy (ESG/CSR).
- **Eventy:** agencje eventowe; kompleksowa zbiórka po imprezie.

## 8. Otwarte pytania
- [x] Zakres MVP: tylko B2C + kurier + admin, czy też B2B? → B2C + kurier + admin (Dziennik decyzji)
- [x] Stack technologiczny i sposób uruchomienia (lokalnie czy hosting do pokazania)? → Spring Boot + Thymeleaf + Bootstrap + H2, lokalnie (Dziennik decyzji)
- [x] Model przychodu: % od kaucji, stała opłata za sztukę, abonament B2B? → stała opłata 0,10 zł za przyjętą sztukę (Z-2)
- [x] Kto i gdzie liczy opakowania (kurier na miejscu czy hub)? Co z odrzuconymi sztukami? → hub; odrzucone bez kaucji i bez zwrotu (Z-1, Z-3)
- [ ] Wyróżnik względem KaucjaGo / Frisco / Żabki? (na razie: niższa prowizja niż KaucjaGo, darowizna na fundację)
- [ ] Wymagania prowadzącego: co jest oceniane, termin, forma prezentacji?
- [ ] Projekt robię sam czy w zespole?
- [x] Potwierdzić założenia Z-4 … Z-9 z sekcji 5.0. → potwierdzone 2026-12-03 (Dziennik decyzji)

## 9. Dziennik decyzji
| Data | Decyzja | Powód | Odrzucone alternatywy |
|---|---|---|---|
| 2026-12-03 | Zakres MVP: B2C + kurier + admin. B2B poza MVP. | Ograniczony czas projektu; pełny przepływ B2C pokazuje cały produkt na prezentacji. | MVP z B2B (konto firmowe, harmonogram, raport ESG) |
| 2026-12-03 | Aplikacja uruchamiana lokalnie na prezentację, bez hostingu. | Brak kosztów i zależności od sieci w trakcie prezentacji. | Hosting w chmurze |
| 2026-12-03 | Stack: Spring Boot + Thymeleaf + Bootstrap, baza H2 w pliku, seed danych demo. | Znajomość Javy; jedna aplikacja bez osobnego frontendu; Bootstrap daje responsywność bez pisania CSS. | Osobny frontend (React/Angular), PostgreSQL |
| 2026-12-03 | Opakowania liczy operator w hubie; kurier odbiera zamknięte worki z kodem (Z-1). | Brak pośpiechu i zgniatania pod drzwiami; czytelna kontrola znaku kaucji i kodu kreskowego. | Liczenie przez kuriera u klienta |
| 2026-12-03 | Prowizja: stała 0,10 zł za każde przyjęte opakowanie, konfigurowalna przez admina (Z-2). | Prosta do wyjaśnienia; niższa niż 0,15 zł/szt. w KaucjaGo; nie karze klienta za szkło. | Procent od kaucji, abonament |
| 2026-12-03 | Odrzucone sztuki (bez znaku, zgniecione, nieczytelny kod) nie dają kaucji ani prowizji i nie są zwracane klientowi (Z-3). | Zwrot wymagałby drugiego kursu droższego niż wartość opakowań. | Zwrot odrzuconych sztuk przy kolejnym odbiorze |
| 2026-12-03 | Strefa obsługi = lista kodów pocztowych; seed: wybrane dzielnice Gdańska (Z-4). | Sprawdzenie bez map i zewnętrznych API, działa offline na prezentacji. | Mapa z poligonami stref, zewnętrzne API geokodowania |
| 2026-12-03 | Okna odbioru 2-godzinne, 8:00–20:00, od jutra do 7 dni naprzód, 7 dni w tygodniu (kurier jeździ także w niedziele i święta); 1–5 worków po max 60 l (Z-5). | Proste do pokazania, 60 l jak u konkurencji; brak odbiorów „na dziś” daje adminowi czas na przypisanie kursów. | Odbiory tego samego dnia, dowolna godzina, worki bez limitu |
| 2026-12-03 | ~~Każdy worek ma unikalny kod (np. `KW-000123`) wpisywany ręcznie przez kuriera przy odbiorze (Z-6).~~ Zastąpione wpisem z 2026-12-04. | Bez kodu nie da się powiązać przeliczenia w hubie z klientem. | Brak kodu (worek przypisany tylko do zlecenia), skanowanie kodów kamerą |
| 2026-12-03 | ~~Konta kurierów i admina tylko z seeda; rejestracja dotyczy wyłącznie klientów B2C (Z-7).~~ Zmienione 2026-12-04. | MVP lokalne do prezentacji; zarządzanie kontami pracowników to osobna funkcja. | Rejestracja z wyborem roli, panel zarządzania pracownikami |
| 2026-12-03 | Kwoty przechowywane w groszach jako liczby całkowite (Z-8). | Brak błędów zaokrągleń przy rozliczeniach. | `double`, `BigDecimal` w złotych |
| 2026-12-03 | Bezpłatne anulowanie zlecenia do 20:00 dnia poprzedzającego odbiór, jeśli nie zostało odebrane; później zablokowane (Z-9). | Lista kursów na dany dzień jest stała, kurier nie jedzie na próżno; w MVP nie ma płatności, więc brak opłat. | Anulowanie do momentu odbioru, płatne późne anulowanie |
| 2026-12-03 | Bieżący czas aplikacja pobiera z wstrzykiwanego `java.time.Clock` (bean Springa), nie z `LocalDateTime.now()` bez argumentu. | Reguły czasowe (Z-5, Z-9) da się przetestować i pokazać na prezentacji, ustawiając sztuczną datę. | Bezpośrednie wywołania `now()` |
| 2026-12-04 | Kurier zgłasza się sam ze strony startowej; konto nieaktywne do akceptacji przez admina (Z-7, US-KUR-03, wybór Piotra). | Strona startowa ma zachęcać kurierów, a firma musi sprawdzić kuriera, zanim zobaczy adresy klientów. | Tylko formularz kontaktowy, konto kuriera aktywne od razu |
| 2026-12-04 | Kody worków nadaje aplikacja przy zamówieniu; klient wypisuje je na workach; kurier zaznacza odebrane worki z listy; niezaznaczone worki są „nieodebrane” i nie blokują rozliczenia (Z-6, zmiana na prośbę Piotra). | Nie trzeba logistyki naklejek; brak ręcznego przepisywania kodów i błędów; hub wybiera worek z listy. | Naklejki wożone przez kuriera, wydruk etykiet z kodem kreskowym, odebrane worki bez kodów |
| 2026-12-04 | Wypłata i darowizna zawsze obejmują całe saldo; obie z osobnym krokiem „Potwierdź” (US-B2C-06). | Prościej pokazać i przetestować; brak częściowych kwot i ich walidacji. | Dowolna kwota wypłaty, potwierdzenie w okienku JavaScript |
| 2026-12-04 | Numer rachunku sprawdzany tylko co do formatu (26 cyfr), zapisywane 4 ostatnie cyfry; przelew symulowany. | Bez prawdziwych płatności i bez przechowywania pełnych danych (RODO, minimum danych). | Walidacja sumy kontrolnej IBAN, zapis pełnego numeru |
| 2026-12-04 | Jeden zapamiętany adres w koncie klienta, zapisywany przy udanym zamówieniu (checkbox domyślnie zaznaczony), z przyciskiem „Usuń zapisany adres”; zlecenie dostaje kopię adresu (US-B2C-10, prośba Piotra). | Najmniej kliknięć dla klienta i brak osobnego ekranu; klient może adres usunąć (RODO, minimum danych); stare zlecenia się nie zmieniają. | Książka kilku adresów, osobny ekran „Mój adres” w profilu, podpowiadanie adresu z ostatniego zlecenia (nie da się go usunąć bez usuwania zlecenia) |
| 2026-12-04 | Zmiana cennika tworzy nową wersję; stała opłata > 0,50 zł tylko ostrzega, a prowizja jest obcinana do kaucji (netto ≥ 0) (US-ADM-03). | Admin może świadomie ustawić wysoką stawkę, ale klient nigdy nie dopłaca. | Blokada zapisu powyżej 0,50 zł, edycja istniejącego cennika |
| 2026-12-04 | Drugi tryb kuriera: po odbiorze kurier sam wybiera hub albo punkt zwrotu; w punkcie wpisuje sztuki z paragonu i dołącza zdjęcie (mock); zlecenie od razu ROZLICZONE (Z-10, US-KUR-04, decyzja Piotra). | Szybciej, gdy punkt jest po drodze; paragon z automatu jest dowodem liczby sztuk. | Tryb ustawiany przez admina dla strefy, zatwierdzanie każdego paragonu przez admina |
| 2026-12-04 | Udział kuriera = stała stawka za sztukę ustawiana przez admina (domyślnie 0,05 zł), **pobierany z prowizji firmy**; klient dostaje netto jak po hubie; reszta kaucji to dług kuriera (saldo kuriera = suma operacji), zerowany wpłatą oznaczaną przez admina (mock) (US-ADM-04, wybór Piotra). | Klient nie traci na tym, którędy pojedzie kurier; jedna kwota netto łatwa do wytłumaczenia. | Udział potrącany z kwoty klienta, procent od kaucji dla kuriera, częściowe wpłaty |
| 2026-12-04 | Odrzucone przez automat opakowania, zdjęcie odrzuconych i wybór konkretnego punktu zwrotu nie są modelowane (Won't/Could w US-KUR-04). | Kurier sam decyduje, co z nimi zrobi (hub albo utylizacja) i gdzie jedzie; to nie zmienia przepływu pieniędzy. | Rejestr punktów zwrotu, zwrot odrzuconych do huba w aplikacji |
| 2026-12-04 | Kurier sam bierze wolne zlecenia z listy; widzi wszystkie i filtruje po dniu, strefie i oknie; admin dalej może przypisywać (Z-11, US-KUR-05, prośba Piotra). | Kurier planuje pracę sam, admin nie musi rozdzielać każdego odbioru. | Tylko przypisywanie przez admina, kurier widzi tylko zlecenia ze swojej dzielnicy |
| 2026-12-04 | Przed wzięciem zlecenia kurier nie widzi ulicy, uwag ani imienia klienta; NIEODEBRANE nie są na liście wolnych (US-KUR-05). | Minimum danych (RODO): adres dostaje tylko wykonawca; NIEODEBRANE wymaga nowego terminu ustalanego przez admina. | Pełny adres na liście wolnych, kurier ustala nowy termin NIEODEBRANYCH |
| 2026-12-04 | Kandydat na kuriera wybiera **jedną lub kilka** dzielnic (pola wyboru); zapisujemy nazwy stref w osobnej tabeli `konto_strefa_kuriera`; stara kolumna z jedną dzielnicą jest przenoszona przy starcie aplikacji (US-KUR-03, prośba Piotra). | Kurier często jeździ w kilku sąsiednich dzielnicach; pola wyboru są wygodniejsze na telefonie niż lista wielokrotnego wyboru z Ctrl. Nazwy zamiast kluczy obcych do STREFA, bo dzielnice są tylko informacją dla admina, a strefy nie zmieniają nazw. | Lista z Ctrl+klik, dzielnice po przecinku w jednym polu tekstowym, powiązanie ManyToMany ze STREFA, usunięcie `data/` zamiast migracji |
| 2026-12-04 | Wyścig o zlecenie rozstrzyga blokada wiersza w bazie (`SELECT … FOR UPDATE`) i sprawdzenie statusu; wygrywa pierwszy zapis, drugi dostaje komunikat (US-KUR-05 KA4). | Prosta, pewna w H2 i w innych bazach, bez zmiany schematu. | Kolumna wersji (`@Version`, wymaga migracji istniejącej bazy), brak zabezpieczenia |
| 2026-12-04 | Rezygnacja kuriera z wziętego zlecenia do 20:00 dnia przed odbiorem; zlecenie wraca do ZAMÓWIONE bez kuriera (US-KUR-05 KA7, wybór Piotra). | Ta sama granica co anulowanie przez klienta (Z-9): lista kursów dnia jest stała od wieczora dnia przed. | Brak rezygnacji (tylko admin), rezygnacja do początku okna |

## 10. Zmiany względem v0.2
**Zmienione:**
- Sekcja 5.0: Z-4 … Z-9 oznaczone jako decyzje (potwierdzone 2026-12-03).
- Sekcja 8: zamknięte pytanie o potwierdzenie Z-4 … Z-9.
- Sekcja 9: siedem nowych wpisów w Dzienniku decyzji (Z-4 … Z-9 oraz wstrzykiwany `Clock`).

- Z-5: doprecyzowane, że odbiory są we wszystkie dni tygodnia, także w niedziele i święta (decyzja Piotra 2026-12-03).
- US-B2C-02: dodane KA7 (powrót z formularza do „Moje zlecenia”), zgłoszone przez Piotra.
- US-B2C-05: status „szkic” → „zrobione” (sprawdzone przez Piotra 2026-12-04).
- US-KUR-02, US-ADM-02, US-B2C-04: status → „zrobione” (sprawdzone przez Piotra 2026-12-04).
- US-ADM-02 (krok 7): Cennik jako tabela wersji (najnowsza obowiązuje), domyślnie 0,10 zł/szt.; prowizja nie większa niż brutto (netto ≥ 0). Saldo = suma operacji salda.
- US-B2C-04: KA4 (rozliczenie u klienta) zrobione razem z US-ADM-02.
- US-KUR-02 (krok 6): Kod worka: format KW + 6 cyfr. Powody nieodebrania: brak klienta, brak dostępu do budynku, brak worków, klient zrezygnował.
- US-B2C-04: KA3 (kody worków) zrobione razem z US-KUR-02.
- US-KUR-01: status „szkic” → „zrobione” (sprawdzone przez Piotra 2026-12-03).
- US-B2C-08: KA2 domknięte przez US-ADM-01 i US-KUR-01; status „zrobione częściowo” → „zrobione”.
- US-ADM-01: status „szkic” → „zrobione” (sprawdzone przez Piotra 2026-12-03).
- US-B2C-04, US-B2C-08: status „zrobione częściowo”, z listą zrobionych KA i historyjek, od których zależy reszta.
- US-B2C-02, US-B2C-03, US-B2C-07: status „szkic” → „zrobione” (zaimplementowane, zatwierdzone przez Piotra 2026-12-03).
- US-B2C-01: status „szkic” → „zrobione” (zaimplementowane, sprawdzone przez Piotra 2026-12-03).

- US-B2C-06, US-ADM-03: status „szkic” → „zrobione” (2026-12-04, czekają na sprawdzenie przez Piotra); doprecyzowane uwagi (format rachunku, zakresy stawek, włączanie strefy z kodem zajętym).
- Sekcja 9: trzy nowe wpisy w Dzienniku decyzji (cała kwota naraz, rachunek tylko format, wersje cennika i ostrzeżenie).

- Z-6 zmienione (2026-12-04, Piotr): kody worków nadaje aplikacja przy zamówieniu, kurier zaznacza odebrane z listy. Skutki: US-B2C-02 KA2, US-B2C-04 KA3, US-B2C-07 KA1 (h), US-KUR-02 KA1–KA3 (dawne KA2 o zajętym kodzie usunięte), US-ADM-02 KA1 i KA3. Dziennik decyzji: stary wpis przekreślony, nowy dodany.

- US-B2C-04: dodane KA7 (powrót do pulpitu z „Moje zlecenia” i link „Pulpit” w menu na każdym ekranie), zgłoszone przez Piotra 2026-12-04.

- Z-7 zmienione (2026-12-04): kurier zgłasza się sam, admin akceptuje.

- US-B2C-10 dodane (2026-12-04, prośba Piotra): zapamiętany adres odbioru; nowy wpis w Dzienniku decyzji.

**Dodane ID historyjek (2026-12-04):** US-B2C-09 Strona startowa zachęcająca do założenia konta (Should), US-KUR-03 Zgłoszenie kandydata na kuriera i akceptacja przez admina (Should), US-B2C-10 Zapamiętany adres odbioru (Should). **Usunięte:** brak.

- Z-10 dodane (2026-12-04, Piotr): drugi tryb pracy kuriera (punkt zwrotu) i saldo kuriera. Cykl życia: nowa gałąź `ODEBRANE → ROZLICZONE`. Sekcja 4: opis roli kuriera. Sekcja 9: trzy nowe wpisy w Dzienniku decyzji.
- US-KUR-04 dodane: rozliczenie worków w punkcie zwrotu (Should). US-ADM-04 dodane: stawka kuriera i rozliczenia z kurierami (Should). Dotyka US-KUR-02 (wybór celu przy odbiorze), US-ADM-02 (hub pomija zlecenia z punktu zwrotu), US-ADM-03 (ekran „Cennik”), US-B2C-04 i US-B2C-05 (dopisek o punkcie zwrotu).

**Dodane ID historyjek (2026-12-04, później):** US-KUR-04 Rozliczenie worków w punkcie zwrotu (Should), US-ADM-04 Stawka kuriera i rozliczenia z kurierami (Should). **Usunięte:** brak.

- Z-11 dodane (2026-12-04, Piotr): kurier sam bierze wolne zlecenia z listy z filtrami; admin dalej przypisuje. US-ADM-01: uwaga o drugim sposobie i tylko aktywnych kurierach. Sekcja 9: cztery nowe wpisy w Dzienniku decyzji.

**Dodane ID historyjek (2026-12-04, wolne zlecenia):** US-KUR-05 Wolne zlecenia: kurier sam bierze zlecenie (Should). **Usunięte:** brak.

- US-ADM-02 KA1 zmienione (2026-12-04, uwaga Piotra „w hubie muszę wpisywać kody z worka”): hub zaczyna się od listy zleceń z przyciskami worków do kliknięcia, wyszukiwanie po kodzie przeniesione pod listę jako dodatek. Uwagi: dane demo zawsze mają zlecenia czekające w hubie. **Dodane / usunięte ID:** brak.

- US-KUR-03 zmienione (2026-12-04, uwaga Piotra „można wybrać tylko jedną strefę”): KA1, KA2 i KA4 dla kilku dzielnic; dodane KA6 (dzielnice przy wyborze kuriera w US-ADM-01) i KA7 (przeniesienie jednej dzielnicy ze starej bazy). Nowy wpis w Dzienniku decyzji. **Dodane / usunięte ID:** brak.

## Zmiany względem v0.1
**Dodane:**
- US-B2C-08 Anulowanie zlecenia (Should, szkic) i status ANULOWANE.
- Status NIEODEBRANE (US-B2C-04, US-KUR-02, US-ADM-01).
- Sekcja 5.0: założenia Z-1 … Z-9 i cykl życia zlecenia.
- Sześć wpisów w Dzienniku decyzji.

**Zmienione (rozpisane do pełnego formatu: historyjka, Given/When/Then, MoSCoW, status szkic):**
- US-B2C-01 … US-B2C-07
- US-KUR-01 (ukrywa anulowane), US-KUR-02 (zdjęcie worka przesunięte na Could)
- US-ADM-01, US-ADM-02 (osobny krok „zatwierdź rozliczenie”), US-ADM-03
- US-B2B-01 … 04: oznaczone „poza MVP”, treść bez zmian.
- Sekcja 8: zamknięte 4 pytania, dodane potwierdzenie Z-4 … Z-9.

**Usunięte:** brak.
