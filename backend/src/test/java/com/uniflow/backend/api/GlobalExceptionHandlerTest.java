package com.uniflow.backend.api;

import com.uniflow.shared.dto.ApiError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-27T18:00:00Z");
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

    @Test
    void handlesValidationErrorsWithFieldDetails() {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "email", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(mock(MethodParameter.class), binding);

        ResponseEntity<ApiError> response = handler.onMethodArgumentNotValid(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("VALIDATION_FAILED");
        assertThat(response.getBody().timestamp()).isEqualTo(FIXED_NOW);
        assertThat(response.getBody().details())
                .singleElement()
                .satisfies(detail -> {
                    assertThat(detail.field()).isEqualTo("email");
                    assertThat(detail.message()).isEqualTo("must not be blank");
                });
    }

    @Test
    void handlesConstraintViolations() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("size");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be <= 100");

        ResponseEntity<ApiError> response = handler.onConstraintViolation(new ConstraintViolationException(Set.of(violation)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("VALIDATION_FAILED");
        assertThat(response.getBody().details()).hasSize(1);
    }

    @Test
    void handlesMalformedJsonTypeMismatchAndMissingParam() {
        var unreadable = handler.onUnreadableMessage(
                new HttpMessageNotReadableException("bad", new MockHttpInputMessage(new byte[0])));
        var mismatch = handler.onTypeMismatch(
                new MethodArgumentTypeMismatchException("abc", UUID.class, "id", mock(MethodParameter.class), null));
        var missing = handler.onMissingParameter(
                new MissingServletRequestParameterException("page", "int"));

        assertThat(unreadable.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(unreadable.getBody().code()).isEqualTo("MALFORMED_REQUEST");
        assertThat(mismatch.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(mismatch.getBody().code()).isEqualTo("INVALID_PARAMETER");
        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missing.getBody().code()).isEqualTo("MISSING_PARAMETER");
    }

    @Test
    void handlesMethodNotAllowedConflictForbiddenNotFoundAndUnexpected() {
        var methodNotAllowed = handler.onMethodNotSupported(new HttpRequestMethodNotSupportedException("POST"));
        var conflict = handler.onOptimisticLock(new ObjectOptimisticLockingFailureException("Task", UUID.randomUUID()));
        var forbidden = handler.onAccessDenied(new AccessDeniedException("denied"));
        var notFound = handler.onNotFound(new NoResourceFoundException(HttpMethod.GET, "/api/v1/missing"));
        var unexpected = handler.onUnexpected(new RuntimeException("boom"));

        assertThat(methodNotAllowed.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(methodNotAllowed.getBody().code()).isEqualTo("METHOD_NOT_ALLOWED");
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(conflict.getBody().code()).isEqualTo("CONFLICT");
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forbidden.getBody().code()).isEqualTo("ACCESS_DENIED");
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFound.getBody().code()).isEqualTo("NOT_FOUND");
        assertThat(unexpected.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(unexpected.getBody().code()).isEqualTo("INTERNAL_ERROR");
    }
}
