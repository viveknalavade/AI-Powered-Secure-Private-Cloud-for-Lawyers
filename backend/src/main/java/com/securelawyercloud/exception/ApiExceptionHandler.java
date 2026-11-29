package com.securelawyercloud.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.access.AccessDeniedException;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private ResponseEntity<Map<String,Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(Map.of("success",false,"message",message));
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> api(ApiException exception) { return error(exception.getStatus(),exception.getMessage()); }
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class, ConstraintViolationException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        org.springframework.web.method.annotation.HandlerMethodValidationException.class})
    ResponseEntity<?> validation(Exception ignored) { return error(HttpStatus.BAD_REQUEST,"Please check the submitted fields and try again."); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(Exception ignored) { return error(HttpStatus.CONFLICT,"These details conflict with an existing record. Reload and check your changes."); }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<?> notFound(Exception ignored) { return error(HttpStatus.NOT_FOUND,"The requested resource was not found."); }
    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    ResponseEntity<?> multipart(Exception ignored) { return error(HttpStatus.BAD_REQUEST,"The upload could not be read. Select the files and try again."); }
    @ExceptionHandler(org.springframework.orm.ObjectOptimisticLockingFailureException.class)
    ResponseEntity<?> stale(Exception ignored) { return error(HttpStatus.CONFLICT,"This record changed. Reload it before saving."); }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ResponseEntity<?> large(Exception ignored) { return error(HttpStatus.PAYLOAD_TOO_LARGE,"The upload exceeds the allowed file or request size."); }
    @ExceptionHandler({org.springframework.web.bind.MissingServletRequestParameterException.class,org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    ResponseEntity<?> missingParameter(Exception ignored) { return error(HttpStatus.BAD_REQUEST,"A required field or file is missing."); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied(Exception ignored) { return error(HttpStatus.FORBIDDEN,"You do not have permission to access this resource."); }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<?> method(Exception ignored) { return error(HttpStatus.METHOD_NOT_ALLOWED,"This action is not supported."); }
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<?> media(Exception ignored) { return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"Use the supported request format."); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception ignored) { return error(HttpStatus.INTERNAL_SERVER_ERROR,"The request could not be completed. Please try again."); }
}
