package pl.pgl.flightreservation.flight;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** Miejsce wylotu musi być różne od miejsca przylotu (porównanie bez wielkości liter i białych znaków). */
@Documented
@Constraint(validatedBy = DifferentAirports.Validator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DifferentAirports {

    String message() default "Miejsce przylotu musi być inne niż miejsce wylotu";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<DifferentAirports, FlightRequest> {

        @Override
        public boolean isValid(FlightRequest request, ConstraintValidatorContext context) {
            if (request == null || request.departureAirport() == null || request.arrivalAirport() == null) {
                return true;
            }
            if (!request.departureAirport().trim().equalsIgnoreCase(request.arrivalAirport().trim())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("arrivalAirport")
                    .addConstraintViolation();
            return false;
        }
    }
}
