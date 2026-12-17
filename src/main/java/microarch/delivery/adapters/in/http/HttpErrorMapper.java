package microarch.delivery.adapters.in.http;

import microarch.delivery.adapters.in.http.model.Error;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

public final class HttpErrorMapper {
    private HttpErrorMapper() {
    }

    public static ResponseEntity<Error> toResponse(HttpStatusCode status, String message) {
        if (status.is5xxServerError()) {
            message = "Внутренняя ошибка сервиса";
        } else if (message == null || message.isBlank()) {
            message = HttpStatus.valueOf(status.value()).getReasonPhrase();
        }
        return ResponseEntity.status(status).body(new Error(status.value(), message));
    }
}
