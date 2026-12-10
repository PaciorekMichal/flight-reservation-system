# System rezerwacji lotów

Prosta aplikacja do rezerwacji lotów - CRUD dla lotów, pasażerów i rezerwacji (REST API + prosty frontend).

Stack: Java 21, Spring Boot 4, Spring Data JPA, H2 (baza w pamięci), springdoc (Swagger), JUnit 5 + Mockito.

## Uruchomienie

Wymagane jest JDK 21 (na Ubuntu: `sudo apt install openjdk-21-jdk`). Maven nie jest potrzebny, projekt ma wrapper.

```bash
./mvnw spring-boot:run
```

Na Windowsie: `mvnw.cmd spring-boot:run`.

Po starcie:

- frontend: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- konsola H2: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:flights`, user `sa`, bez hasła)

Przy starcie ładuje się kilka przykładowych lotów, pasażerów i rezerwacji. Baza jest w pamięci, więc po restarcie
wszystko wraca do stanu początkowego.

## Testy

```bash
./mvnw test
```

Są testy jednostkowe serwisów (Mockito) i testy integracyjne API (MockMvc na H2).

## E-mail z potwierdzeniem

Po utworzeniu rezerwacji pasażer dostaje maila z numerem rezerwacji, numerem lotu i datą wylotu.
Mail jest wysyłany dopiero po zapisaniu rezerwacji w bazie i nie blokuje odpowiedzi API.

Domyślnie (`app.mail.enabled=false`) treść maila jest tylko wypisywana w logach. Żeby zobaczyć prawdziwe maile,
można uruchomić lokalnie Mailpit:

```bash
docker compose up -d
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.mail.enabled=true
```

Maile będą widoczne na http://localhost:8025.

## API

| Metoda | Ścieżka | Opis |
|--------|---------|------|
| GET, POST | `/api/flights` | lista lotów, dodanie lotu |
| GET, PUT, DELETE | `/api/flights/{id}` | odczyt, modyfikacja, usunięcie lotu |
| GET | `/api/flights/{id}/available-seats` | wolne miejsca w locie |
| GET, POST | `/api/passengers` | lista pasażerów, dodanie pasażera |
| GET, PUT, DELETE | `/api/passengers/{id}` | odczyt, modyfikacja, usunięcie pasażera |
| GET, POST | `/api/reservations` | lista rezerwacji, nowa rezerwacja |
| GET, PUT, DELETE | `/api/reservations/{id}` | odczyt, zmiana, anulowanie rezerwacji |

Przykłady:

```bash
# nowy lot
curl -X POST localhost:8080/api/flights -H 'Content-Type: application/json' -d '{
  "flightNumber": "LO333", "departureAirport": "Gdańsk (GDN)", "arrivalAirport": "Oslo (OSL)",
  "durationMinutes": 95, "tripType": "ROUND_TRIP", "departureTime": "2027-01-15T08:30:00", "seatCount": 40}'

# nowy pasażer
curl -X POST localhost:8080/api/passengers -H 'Content-Type: application/json' -d '{
  "firstName": "Katarzyna", "lastName": "Zielińska", "email": "k.zielinska@example.com", "phoneNumber": "+48 603 400 500"}'

# rezerwacja
curl -X POST localhost:8080/api/reservations -H 'Content-Type: application/json' -d '{
  "flightId": 2, "passengerId": 3, "seatNumber": 10}'

# wolne miejsca, lista rezerwacji, anulowanie
curl localhost:8080/api/flights/2/available-seats
curl localhost:8080/api/reservations
curl -X DELETE localhost:8080/api/reservations/1
```

Błędy zwracane są jako JSON (format `ProblemDetail`), np.:

```json
{
  "title": "Conflict",
  "status": 409,
  "detail": "Miejsce 10 w locie LO26 jest już zarezerwowane"
}
```

- 400 - niepoprawne dane (przy błędach walidacji dodatkowo lista `errors` z polami), miejsce spoza zakresu
- 404 - nie ma lotu / pasażera / rezerwacji
- 409 - miejsce zajęte, lot już się odbył, numer lotu lub email pasażera już istnieje

## Założenia

- Lot ma liczbę miejsc (`seatCount`), miejsca są numerowane od 1. Numer miejsca jest zapisany w rezerwacji,
  a w odpowiedzi lotu jest lista zajętych miejsc (`reservedSeats`).
- Rezerwacja wskazuje na pasażera (relacja), a nie kopiuje jego danych. Imię i nazwisko, email i telefon
  pasażera są zwracane w odpowiedzi rezerwacji.
- To, czy wylot się odbył (`departed`), jest wyliczane z daty wylotu, a nie zapisywane w bazie.
- Lot w jedną stronę / z powrotem to pole `tripType` (`ONE_WAY` / `ROUND_TRIP`).
- Dodałem datę wylotu do lotu - jest potrzebna do maila i do sprawdzania, czy lot się odbył.
- Nie można zarezerwować miejsca ani zmienić rezerwacji na lot, który już się odbył.
- Usunięcie lotu albo pasażera usuwa też jego rezerwacje.
- Nie można zmniejszyć liczby miejsc w locie, jeśli wyższe miejsce jest już zarezerwowane.
- Numer rezerwacji jest generowany automatycznie (`PGL-XXXXXXXX`).
