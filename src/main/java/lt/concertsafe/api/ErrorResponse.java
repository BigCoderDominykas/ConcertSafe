package lt.concertsafe.api;

/** JSON body for every error, e.g. {"status": "CONFLICT", "message": "Seat A1 is no longer available."}. */
public record ErrorResponse(String status, String message) {
}
