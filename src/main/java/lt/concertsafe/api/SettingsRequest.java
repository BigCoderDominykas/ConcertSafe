package lt.concertsafe.api;

import jakarta.validation.constraints.NotNull;

/** JSON body of PUT /settings. */
public record SettingsRequest(@NotNull Integer maxSeatsPerReservation) {
}
