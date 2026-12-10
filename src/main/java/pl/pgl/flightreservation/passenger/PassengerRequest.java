package pl.pgl.flightreservation.passenger;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PassengerRequest(
        @NotBlank(message = "Imię jest wymagane")
        @Size(max = 50, message = "Imię może mieć maksymalnie 50 znaków")
        @Pattern(regexp = "^(\\p{L}[\\p{L} '-]*)?$", message = "Imię może zawierać tylko litery, spacje, apostrofy i myślniki")
        String firstName,

        @NotBlank(message = "Nazwisko jest wymagane")
        @Size(max = 50, message = "Nazwisko może mieć maksymalnie 50 znaków")
        @Pattern(regexp = "^(\\p{L}[\\p{L} '-]*)?$", message = "Nazwisko może zawierać tylko litery, spacje, apostrofy i myślniki")
        String lastName,

        @NotBlank(message = "Adres email jest wymagany")
        @Size(max = 254, message = "Adres email może mieć maksymalnie 254 znaki")
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Adres email jest niepoprawny")
        String email,

        @NotBlank(message = "Numer telefonu jest wymagany")
        @Pattern(regexp = "^(\\+?[0-9][0-9 -]{7,16}[0-9])?$",
                message = "Numer telefonu jest niepoprawny - dozwolone cyfry, spacje, myślniki i opcjonalny + na początku (9-18 znaków)")
        String phoneNumber
) {
}
