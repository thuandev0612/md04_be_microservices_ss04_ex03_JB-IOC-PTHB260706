package com.example.orderservice.exception;

import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.stream.Collectors;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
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

    @ExceptionHandler({OrderNotFoundException.class, ProductNotFoundException.class})
    public ResponseEntity<ApiResponseError> notFound(RuntimeException cause) {
        return error(HttpStatus.NOT_FOUND, cause.getMessage());
    }

    @ExceptionHandler(ProductServiceUnavailableException.class)
    public ResponseEntity<ApiResponseError> productUnavailable(ProductServiceUnavailableException cause,
                                                               HttpServletRequest request) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, cause.getMessage(), request.getRequestURI());
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, PersistenceException.class})
    public ResponseEntity<ApiResponseError> databaseFailure(HttpServletRequest request) {
        String message = "POST".equals(request.getMethod())
                ? "Không thể lưu đơn hàng vào cơ sở dữ liệu."
                : "Không thể đọc dữ liệu từ cơ sở dữ liệu.";
        return error(HttpStatus.INTERNAL_SERVER_ERROR, message);
    }

    private ResponseEntity<ApiResponseError> error(HttpStatus status, String message) {
        return error(status, message, null);
    }

    private ResponseEntity<ApiResponseError> error(HttpStatus status, String message, String path) {
        ApiResponseError body = new ApiResponseError(LocalDateTime.now(ERROR_ZONE), status.value(),
                status.getReasonPhrase(), message, path);
        return ResponseEntity.status(status).body(body);
    }
}
