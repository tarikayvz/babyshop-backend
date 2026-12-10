package babyshop.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.multipart
.MaxUploadSizeExceededException;

import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;



@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class);

    // Uygulama hataları

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(
            ApiException ex,
            HttpServletRequest request) {

        return buildResponse(
                ex.getStatus(),
                ex.getCode(),
                ex.getMessage(),
                request,
                Map.of()
        );
    }

    // Validation hataları

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors =
                new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                    errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                    )
                );

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Gönderilen bilgiler geçersiz.",
                request,
                errors
        );
    }

    // Geçersiz JSON

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidJson(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST",
                "İstek formatı geçersiz.",
                request,
                Map.of()
        );
    }

    // Veritabanı kısıtlama hataları

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "DATA_CONFLICT",
                "İşlem mevcut kayıtlarla çakışıyor.",
                request,
                Map.of()
        );
    }

    // Kimlik doğrulama hataları

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED",
                "Kimlik doğrulaması başarısız.",
                request,
                Map.of()
        );
    }

    // Yetki hataları

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "ACCESS_DENIED",
                "Bu işlem için yetkiniz bulunmuyor.",
                request,
                Map.of()
        );
    }

    // Bulunamayan kaynaklar

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(
            NoResourceFoundException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "NOT_FOUND",
                "İstenen kaynak bulunamadı.",
                request,
                Map.of()
        );
    }

    // Beklenmeyen sistem hataları

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(
            Exception ex,
            HttpServletRequest request) {

        logger.error(
                "Unexpected error at {}",
                request.getRequestURI(),
                ex
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_SERVER_ERROR",
                "Beklenmeyen bir hata oluştu.",
                request,
                Map.of()
        );
    }

    // Ortak hata cevabı

    private ResponseEntity<ApiError> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors) {

        ApiError error = new ApiError(
                status.value(),
                code,
                message,
                request.getRequestURI(),
                Instant.now(),
                fieldErrors
        );

        return ResponseEntity
                .status(status)
                .body(error);
    }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleMaxUploadSize(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {

        ApiError error = new ApiError(
                413,
                "FILE_TOO_LARGE",
                "Dosya boyutu en fazla 5 MB olabilir.",
                request.getRequestURI(),
                java.time.Instant.now(),
                null
        );

        return ResponseEntity
                .status(413)
                .body(error);
    }
    
 // ==========================================
 // MISSING REQUEST HEADER
 // ==========================================

 @ExceptionHandler(MissingRequestHeaderException.class)
 public ResponseEntity<ApiError> handleMissingRequestHeader(

         MissingRequestHeaderException exception,

         HttpServletRequest request) {

     ApiError error = new ApiError(

         400,

         "MISSING_REQUEST_HEADER",

         "Zorunlu header eksik: "
             + exception.getHeaderName(),

         request.getRequestURI(),

         Instant.now(),

         null
     );

     return ResponseEntity.badRequest().body(error);
 }

 // ==========================================
 // INVALID PARAMETER TYPE
 // ==========================================

 @ExceptionHandler(MethodArgumentTypeMismatchException.class)
 public ResponseEntity<ApiError> handleTypeMismatch(

         MethodArgumentTypeMismatchException exception,

         HttpServletRequest request) {

     ApiError error = new ApiError(

         400,

         "INVALID_REQUEST_PARAMETER",

         "Gecersiz parametre: "
             + exception.getName(),

         request.getRequestURI(),

         Instant.now(),

         null
     );

     return ResponseEntity.badRequest().body(error);
 }
}