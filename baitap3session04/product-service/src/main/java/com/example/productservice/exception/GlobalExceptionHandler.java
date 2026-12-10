package com.example.productservice.exception;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final ZoneId ERROR_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponseError> validationError(MethodArgumentNotValidException cause) {
        String message = cause.getBindingResult().getAllErrors().stream()
                .map(this::validationMessage)
                .sorted()
                .collect(Collectors.joining(" "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    private String validationMessage(ObjectError error) {
        String detail = error.getDefaultMessage();
        if (detail == null) {
            detail = "Giá trị không hợp lệ.";
        }
        if (error instanceof FieldError field) {
            return field.getField() + ": " + (field.isBindingFailure() ? "Sai kiểu dữ liệu." : detail);
        }
        return detail;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponseError> badRequest() {
        return error(HttpStatus.BAD_REQUEST, "Dữ liệu yêu cầu không hợp lệ.");
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ApiResponseError> notFound(ProductNotFoundException cause) {
        return error(HttpStatus.NOT_FOUND, cause.getMessage());
    }

    private ResponseEntity<ApiResponseError> error(HttpStatus status, String message) {
        ApiResponseError body = new ApiResponseError(LocalDateTime.now(ERROR_ZONE), status.value(),
                status.getReasonPhrase(), message);
        return ResponseEntity.status(status).body(body);
    }
}
