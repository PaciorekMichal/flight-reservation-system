# System rezerwacji lotów

Zadanie rekrutacyjne: prosty system do rezerwacji lotów oparty na operacjach CRUD.
Aplikacja udostępnia REST API do zarządzania **lotami**, **pasażerami** i **rezerwacjami**,
wysyła e-mail z potwierdzeniem rezerwacji i ma prosty frontend w przeglądarce.

## Spis treści

- [Technologie](#technologie)
- [Wymagania](#wymagania)
- [Uruchomienie](#uruchomienie)
- [Adresy](#adresy)
- [Powiadomienia e-mail i Mailpit](#powiadomienia-e-mail-i-mailpit)
- [API - endpointy i przykłady](#api---endpointy-i-przykłady)
- [Obsługa błędów](#obsługa-błędów)
- [Założenia i interpretacja specyfikacji](#założenia-i-interpretacja-specyfikacji)
- [Testy](#testy)
- [Struktura projektu](#struktura-projektu)

## Technologie

- Java 21, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Mail)
- H2 - baza danych w pamięci
- springdoc-openapi - dokumentacja API (Swagger UI)
- JUnit 5, Mockito, MockMvc, AssertJ - testy
- Frontend: czysty HTML, CSS i JavaScript (bez frameworków i bez kroku budowania)
- Maven (z wrapperem `mvnw` - nie trzeba instalować Mavena)

## Wymagania

- **JDK 21** (lub nowszy). Sprawdzenie: `java -version`.
  - Ubuntu / WSL: `sudo apt install openjdk-21-jdk`
  - Windows / macOS: np. [Eclipse Temurin 21](https://adoptium.net/temurin/releases/?version=21)
- (opcjonalnie) **Docker** - tylko do podglądu wysyłanych maili w Mailpit.

Maven nie jest wymagany - wrapper `./mvnw` pobierze go automatycznie przy pierwszym uruchomieniu.

## Uruchomienie

```bash
./mvnw spring-boot:run
```

Na Windowsie (cmd/PowerShell): `mvnw.cmd spring-boot:run`.

Aplikacja startuje na porcie **8080** i ładuje dane przykładowe: 4 loty (w tym jeden, który już się odbył),
3 pasażerów i 4 rezerwacje. Daty lotów są liczone względem dnia uruchomienia.

Alternatywnie można zbudować plik JAR:

```bash
./mvnw clean package
java -jar target/flight-reservation-0.0.1-SNAPSHOT.jar
```

Baza danych działa w pamięci, więc po restarcie aplikacji wraca do stanu początkowego.

## Adresy

| Co                 | Adres                                         |
|--------------------|-----------------------------------------------|
| Frontend           | http://localhost:8080/                        |
| Swagger UI         | http://localhost:8080/swagger-ui.html         |
| Specyfikacja OpenAPI | http://localhost:8080/v3/api-docs           |
| Konsola H2         | http://localhost:8080/h2-console              |
| Mailpit (opcjonalnie) | http://localhost:8025                      |

Dane logowania do konsoli H2: JDBC URL `jdbc:h2:mem:flights`, użytkownik `sa`, hasło puste.

## Powiadomienia e-mail i Mailpit

Po utworzeniu rezerwacji pasażer dostaje e-mail z numerem rezerwacji, numerem lotu, trasą, datą wylotu
i numerem miejsca. E-mail jest wysyłany **po zatwierdzeniu transakcji** (`@TransactionalEventListener(AFTER_COMMIT)`)
i asynchronicznie. Jeśli zapis się nie uda, mail nie wyjdzie. Jeśli nie uda się wysłać maila, rezerwacja i tak zostaje,
a błąd trafia do logów.

Wysyłka jest ukryta za interfejsem `NotificationService`, który ma dwie implementacje:

| `app.mail.enabled`  | Implementacja                | Działanie                                      |
|---------------------|------------------------------|------------------------------------------------|
| `false` (domyślnie) | `LoggingNotificationService` | treść maila jest wypisywana w logach aplikacji |
| `true`              | `EmailNotificationService`   | wysyłka przez SMTP (`JavaMailSender`)          |

Podgląd prawdziwych maili lokalnie w [Mailpit](https://mailpit.axllent.org/):

```bash
docker compose up -d                                       # SMTP: localhost:1025, WWW: http://localhost:8025
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.mail.enabled=true
```

Teraz każda nowa rezerwacja (także te z danych przykładowych) pojawia się w skrzynce na http://localhost:8025.
Serwer SMTP konfiguruje się standardowymi właściwościami `spring.mail.*` w `application.properties`.

## API - endpointy i przykłady

Wszystkie endpointy przyjmują i zwracają JSON. Daty mają format ISO-8601 (`2027-01-15T08:30:00`).

### Loty - `/api/flights`

| Metoda | Ścieżka                            | Opis                                       |
|--------|------------------------------------|--------------------------------------------|
| GET    | `/api/flights`                     | lista lotów (posortowana po dacie wylotu)  |
| GET    | `/api/flights/{id}`                | szczegóły lotu                             |
| GET    | `/api/flights/{id}/available-seats`| numery wolnych miejsc                      |
| POST   | `/api/flights`                     | dodanie lotu (201 + nagłówek `Location`)   |
| PUT    | `/api/flights/{id}`                | modyfikacja lotu                           |
| DELETE | `/api/flights/{id}`                | usunięcie lotu **wraz z jego rezerwacjami** (204) |

```bash
# dodanie lotu
curl -i -X POST http://localhost:8080/api/flights \
  -H 'Content-Type: application/json' \
  -d '{"flightNumber":"LO333","departureAirport":"Gdańsk (GDN)","arrivalAirport":"Oslo (OSL)",
       "durationMinutes":95,"tripType":"ROUND_TRIP","departureTime":"2027-01-15T08:30:00","seatCount":40}'

# lista lotów i wolne miejsca
curl http://localhost:8080/api/flights
curl http://localhost:8080/api/flights/1/available-seats

# modyfikacja
curl -X PUT http://localhost:8080/api/flights/1 \
  -H 'Content-Type: application/json' \
  -d '{"flightNumber":"LO281","departureAirport":"Warszawa (WAW)","arrivalAirport":"Londyn (LHR)",
       "durationMinutes":160,"tripType":"ROUND_TRIP","departureTime":"2027-01-20T07:15:00","seatCount":40}'

# usunięcie
curl -i -X DELETE http://localhost:8080/api/flights/1
```

Przykładowa odpowiedź:

```json
{
  "id": 1,
  "flightNumber": "LO281",
  "departureAirport": "Warszawa (WAW)",
  "arrivalAirport": "Londyn (LHR)",
  "durationMinutes": 155,
  "tripType": "ROUND_TRIP",
  "departureTime": "2026-12-17T07:15:00",
  "seatCount": 30,
  "reservedSeats": [12],
  "availableSeatCount": 29,
  "departed": false
}
```

### Pasażerowie - `/api/passengers`

| Metoda | Ścieżka                | Opis                                             |
|--------|------------------------|--------------------------------------------------|
| GET    | `/api/passengers`      | lista pasażerów                                  |
| GET    | `/api/passengers/{id}` | dane pasażera                                    |
| POST   | `/api/passengers`      | dodanie pasażera                                 |
| PUT    | `/api/passengers/{id}` | modyfikacja danych pasażera                      |
| DELETE | `/api/passengers/{id}` | usunięcie pasażera **wraz z jego rezerwacjami**  |

```bash
curl -i -X POST http://localhost:8080/api/passengers \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Katarzyna","lastName":"Zielińska","email":"k.zielinska@example.com","phoneNumber":"+48 603 400 500"}'

curl http://localhost:8080/api/passengers/1

curl -X PUT http://localhost:8080/api/passengers/1 \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Jan","lastName":"Kowalski","email":"jan.kowalski@example.com","phoneNumber":"+48 600 999 888"}'

curl -i -X DELETE http://localhost:8080/api/passengers/3
```

### Rezerwacje - `/api/reservations`

| Metoda | Ścieżka                  | Opis                                                  |
|--------|--------------------------|-------------------------------------------------------|
| GET    | `/api/reservations`      | lista rezerwacji                                      |
| GET    | `/api/reservations/{id}` | szczegóły rezerwacji                                  |
| POST   | `/api/reservations`      | utworzenie rezerwacji + e-mail z potwierdzeniem       |
| PUT    | `/api/reservations/{id}` | zmiana lotu, pasażera lub miejsca                     |
| DELETE | `/api/reservations/{id}` | anulowanie (usunięcie) rezerwacji                     |

```bash
curl -i -X POST http://localhost:8080/api/reservations \
  -H 'Content-Type: application/json' \
  -d '{"flightId":2,"passengerId":3,"seatNumber":10}'

curl http://localhost:8080/api/reservations

curl -X PUT http://localhost:8080/api/reservations/1 \
  -H 'Content-Type: application/json' \
  -d '{"flightId":1,"passengerId":1,"seatNumber":14}'

curl -i -X DELETE http://localhost:8080/api/reservations/1
```

Przykładowa odpowiedź:

```json
{
  "id": 5,
  "reservationNumber": "PGL-7KQ2M9XA",
  "flightId": 2,
  "flightNumber": "LO26",
  "departureAirport": "Warszawa (WAW)",
  "arrivalAirport": "Nowy Jork (JFK)",
  "departureTime": "2026-12-24T16:05:00",
  "seatNumber": 10,
  "passengerId": 3,
  "passengerFullName": "Piotr Wiśniewski",
  "passengerEmail": "piotr.wisniewski@example.com",
  "passengerPhoneNumber": "+48 602 300 400",
  "createdAt": "2026-12-10T16:45:12.123",
  "departed": false
}
```

Reguły przy tworzeniu i zmianie rezerwacji:

| Sytuacja                                            | Odpowiedź |
|-----------------------------------------------------|-----------|
| lot lub pasażer nie istnieje                        | 404       |
| numer miejsca spoza zakresu `1..seatCount`          | 400       |
| miejsce jest już zarezerwowane                      | 409       |
| lot już się odbył                                   | 409       |
| zmiana rezerwacji na lot, który już się odbył       | 409       |

## Obsługa błędów

Błędy są zwracane w standardowym formacie [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`).
Błędy walidacji zawierają dodatkowo listę `errors` z nazwą pola i komunikatem:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Dane wejściowe są niepoprawne",
  "errors": [
    { "field": "email", "message": "Adres email jest niepoprawny" },
    { "field": "phoneNumber", "message": "Numer telefonu jest niepoprawny - dozwolone cyfry, spacje, myślniki i opcjonalny + na początku (9-18 znaków)" }
  ]
}
```

| Kod | Kiedy                                                                                    |
|-----|------------------------------------------------------------------------------------------|
| 400 | błędy walidacji, niepoprawny JSON lub wartość enuma, miejsce spoza zakresu               |
| 404 | lot, pasażer lub rezerwacja nie istnieje                                                 |
| 409 | zajęte miejsce, lot który się odbył, zduplikowany numer lotu lub e-mail pasażera, naruszenie ograniczeń bazy |

Walidacja danych wejściowych (Bean Validation):

- **numer lotu**: 2 znaki kodu linii + 1-4 cyfry, np. `LO123` (unikalny);
- **miejsce wylotu ≠ miejsce przylotu**: własna adnotacja `@DifferentAirports`, porównanie bez wielkości liter;
- **czas trwania**: 1-1440 minut; **liczba miejsc**: 1-1000;
- **imię i nazwisko**: litery (także polskie), spacje, apostrofy i myślniki;
- **email**: poprawny format, unikalny (bez rozróżniania wielkości liter, zapisywany małymi literami);
- **telefon**: 9-18 znaków, cyfry, spacje, myślniki i opcjonalny `+` na początku.

## Założenia i interpretacja specyfikacji

1. **„Numer miejsca przypisanego do rezerwacji” w klasie lotu.** Lot ma **liczbę miejsc** (`seatCount`), a numer
   miejsca jest przechowywany w rezerwacji. Odpowiedź lotu zawiera listę zajętych miejsc (`reservedSeats`), a osobny
   endpoint zwraca wolne miejsca. Miejsca są numerowane liczbami `1..seatCount`.
2. **Dane pasażera w rezerwacji.** Specyfikacja wymienia imię, nazwisko, email i telefon jako pola rezerwacji.
   Żeby uniknąć duplikacji, rezerwacja wskazuje pasażera relacją `@ManyToOne`, a odpowiedź API
   (`ReservationResponse`) zawiera wszystkie wymagane pola: imię i nazwisko, email, telefon.
3. **„Czy wylot już się odbył”** nie jest zapisywane w bazie, tylko **wyliczane** z daty wylotu i bieżącego czasu
   (wstrzykiwany `Clock`, dzięki czemu można to testować). Wartość nie zdezaktualizuje się, a lot nie
   wymaga ręcznego oznaczania. Pole `departed` występuje zarówno w locie, jak i w rezerwacji.
4. **Lot w jedną stronę / lot + powrót** - enum `TripType` (`ONE_WAY`, `ROUND_TRIP`). Specyfikacja wymaga
   tylko tej informacji, dlatego lot powrotny nie jest modelowany osobno (np. nie ma daty powrotu).
5. **Data wylotu** - specyfikacja jej nie wymienia, ale jest potrzebna do e-maila („data wylotu”) i do
   ustalenia, czy lot się odbył. Daty są przechowywane jako `LocalDateTime` w strefie czasowej serwera.
6. **Usunięcie lotu lub pasażera** usuwa także jego rezerwacje (anulowanie). Frontend pyta wcześniej o potwierdzenie
   i podaje liczbę rezerwacji, które znikną.
7. **Rezerwacje lotów, które się odbyły**: nie można ich tworzyć ani modyfikować, ale można je usunąć.
   Loty z przeszłości można dodawać i edytować (np. dane historyczne).
8. **Liczby miejsc nie można zmniejszyć** poniżej najwyższego zarezerwowanego numeru miejsca (409).
9. **Numer rezerwacji** generuje serwer w formacie `PGL-XXXXXXXX` (bez łatwych do pomylenia znaków `0/O`, `1/I`).
10. **Współbieżność**: oprócz sprawdzenia w serwisie para `(flight_id, seat_number)` ma ograniczenie unikalności
    w bazie. Jeśli dwa równoległe żądania zarezerwują to samo miejsce, drugie dostanie 409.
11. **Uwierzytelnianie** nie było wymagane, więc API jest otwarte.

## Testy

```bash
./mvnw test      # same testy
./mvnw verify    # pełne budowanie z testami
```

- **Testy jednostkowe** (JUnit 5 + Mockito, bez kontekstu Springa):
  - `ReservationServiceTest`: utworzenie rezerwacji i publikacja zdarzenia powiadomienia, zajęte miejsce,
    miejsce spoza zakresu, nieistniejący lot lub pasażer, lot, który się odbył, edycja z zachowaniem własnego miejsca,
    ponowne losowanie numeru rezerwacji przy kolizji;
  - `FlightServiceTest`: duplikat numeru lotu, wolne miejsca, zmniejszanie liczby miejsc, kaskadowe usuwanie;
  - `PassengerServiceTest`: normalizacja danych, duplikat e-maila, kaskadowe usuwanie;
  - `ReservationNotificationListenerTest`: wysłanie powiadomienia, błąd wysyłki nie przerywa działania, treść maila.
- **Testy integracyjne** (`FlightReservationApiIntegrationTest`, `@SpringBootTest` + MockMvc + H2): pełny przepływ
  przez API (z weryfikacją wysłania maila po commicie), kody 400/404/409, format błędów walidacji,
  kaskadowe usuwanie, modyfikacje.

Dane przykładowe nie są ładowane w testach (profil `test`).

## Struktura projektu

```
src/main/java/pl/pgl/flightreservation
├── common/          # wyjątki i globalny handler błędów (@RestControllerAdvice)
├── config/          # Clock, @EnableAsync, OpenAPI, dane startowe (DataInitializer)
├── flight/          # Flight, TripType, FlightRequest/Response, repozytorium, serwis, kontroler, @DifferentAirports
├── passenger/       # Passenger + DTO, repozytorium, serwis, kontroler
├── reservation/     # Reservation + DTO, ReservationCreatedEvent, generator numerów, repozytorium, serwis, kontroler
└── notification/    # NotificationService (log / SMTP), listener po commicie, treść maila
src/main/resources
├── application.properties
└── static/          # frontend: index.html, styles.css, app.js
docker-compose.yml   # Mailpit (lokalny serwer SMTP z podglądem maili)
```

Architektura warstwowa: **controller → service → repository**. Encje JPA nie wychodzą poza serwisy,
a API operuje wyłącznie na DTO (rekordy Javy) `*Request` / `*Response`.
