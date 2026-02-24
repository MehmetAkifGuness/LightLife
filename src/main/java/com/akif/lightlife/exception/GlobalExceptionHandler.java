package com.akif.lightlife.exception;

import com.akif.lightlife.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            NotFoundException ex,
            HttpServletRequest request
    ) {
        log.warn("Kayıt bulunamadı: {} - Path: {}", ex.getMessage(), request.getRequestURI());
        
        ErrorResponse body = ErrorResponse.builder()
                .zaman(LocalDateTime.now())
                .mesaj(ex.getMessage())
                .kod("NOT_FOUND")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(AlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleAlreadyExists(
            AlreadyExistsException ex,
            HttpServletRequest request
    ) {
        log.warn("Çakışma (Zaten var): {} - Path: {}", ex.getMessage(), request.getRequestURI());
        
        ErrorResponse body = ErrorResponse.builder()
                .zaman(LocalDateTime.now())
                .mesaj(ex.getMessage())
                .kod("ALREADY_EXISTS")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(
            BadRequestException ex,
            HttpServletRequest request
    ) {
        log.warn("Hatalı İstek: {} - Path: {}", ex.getMessage(), request.getRequestURI());
        
        ErrorResponse body = ErrorResponse.builder()
                .zaman(LocalDateTime.now())
                .mesaj(ex.getMessage())
                .kod("BAD_REQUEST")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        String msg = ex.getBindingResult()
                       .getFieldErrors()
                       .stream()
                       .findFirst()
                       .map(e -> e.getField() + " " + e.getDefaultMessage())
                       .orElse("Geçersiz istek");

        log.warn("Validasyon Hatası: {} - Path: {}", msg, request.getRequestURI());

        ErrorResponse body = ErrorResponse.builder()
                .zaman(LocalDateTime.now())
                .mesaj(msg)
                .kod("VALIDATION_ERROR")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneral(
            Exception ex,
            HttpServletRequest request
    ) {
        // Canlı ortamda hatanın tüm detayını konsola yazdırıp (stacktrace) takip etmemizi sağlar
        log.error("Sunucu tarafında beklenmeyen hata oluştu. Path: {}", request.getRequestURI(), ex);

        ErrorResponse body = ErrorResponse.builder()
                .zaman(LocalDateTime.now())
                .mesaj("Sunucu tarafında beklenmeyen bir hata oluştu. Lütfen daha sonra tekrar deneyin.")
                .kod("INTERNAL_SERVER_ERROR")
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}