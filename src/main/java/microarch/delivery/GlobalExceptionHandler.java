package microarch.delivery;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import microarch.delivery.adapters.in.http.HttpErrorMapper;
import microarch.delivery.adapters.in.http.model.Error;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Error> handleValidation(MethodArgumentNotValidException ex) {
        return HttpErrorMapper.toResponse(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Error> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return HttpErrorMapper.toResponse(HttpStatus.BAD_REQUEST, "Некорректный формат параметра: " + ex.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Error> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        return HttpErrorMapper.toResponse(HttpStatus.BAD_REQUEST, "Отсутствует или некорректно тело запроса");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Error> handleHttpError(ResponseStatusException ex) {
        return HttpErrorMapper.toResponse(ex.getStatusCode(), ex.getReason());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Error> handleUnexpected(Exception ex) {
        return HttpErrorMapper.toResponse(HttpStatus.INTERNAL_SERVER_ERROR, null);
    }
}
