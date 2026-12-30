package com.elleined.emailsenderapi;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExceptionControllerTest {

    private final ExceptionController exceptionController = new ExceptionController();

    @Test
    @SuppressWarnings("unchecked")
    void handleBindException_ReturnsBadRequestWithErrorMessages() {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new ObjectError("receiver", "must not be blank"));
        bindingResult.addError(new ObjectError("subject", "must not be empty"));
        BindException ex = new BindException(bindingResult);

        // Act
        ProblemDetail problem = exceptionController.handleBindException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Validation failed.");
        assertThat((List<String>) problem.getProperties().get("errors"))
                .containsExactly("must not be blank", "must not be empty");
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleBindException_WhenNoErrors_ReturnsBadRequestWithEmptyList() {
        // Arrange
        BindException ex = new BindException(new BeanPropertyBindingResult(new Object(), "target"));

        // Act
        ProblemDetail problem = exceptionController.handleBindException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat((List<String>) problem.getProperties().get("errors")).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleBindException_WhenDefaultMessageIsNull_SkipsNullMessage() {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new ObjectError("receiver", null, null, null));
        bindingResult.addError(new ObjectError("subject", "must not be blank"));
        BindException ex = new BindException(bindingResult);

        // Act
        ProblemDetail problem = exceptionController.handleBindException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat((List<String>) problem.getProperties().get("errors"))
                .containsExactly("must not be blank");
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleConstraintViolationException_ReturnsBadRequestWithFormattedViolations() {
        // Arrange
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("send.receiver");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be a well-formed email address");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        // Act
        ProblemDetail problem = exceptionController.handleConstraintViolationException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Validation failed.");
        assertThat((List<String>) problem.getProperties().get("errors"))
                .containsExactly("send.receiver: must be a well-formed email address");
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleConstraintViolationException_WhenEmpty_ReturnsBadRequestWithEmptyList() {
        // Arrange
        ConstraintViolationException ex = new ConstraintViolationException(Set.of());

        // Act
        ProblemDetail problem = exceptionController.handleConstraintViolationException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat((List<String>) problem.getProperties().get("errors")).isEmpty();
    }

    @Test
    void handleIllegalArgumentException_ReturnsBadRequestWithMessage() {
        // Arrange
        IllegalArgumentException ex = new IllegalArgumentException("Attachment filename must not be blank.");

        // Act
        ProblemDetail problem = exceptionController.handleIllegalArgumentException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Attachment filename must not be blank.");
    }

    @Test
    void handleIllegalArgumentException_WhenMessageIsNull_ReturnsDefaultMessage() {
        // Arrange
        IllegalArgumentException ex = new IllegalArgumentException();

        // Act
        ProblemDetail problem = exceptionController.handleIllegalArgumentException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getDetail()).isEqualTo("Invalid request.");
    }

    @Test
    void handleIOException_ReturnsInternalServerErrorWithoutLeakingDetails() {
        // Arrange
        IOException ex = new IOException("/var/secret/path: Stream closed");

        // Act
        ProblemDetail problem = exceptionController.handleIOException(ex);

        // Assert
        assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(problem.getDetail()).isEqualTo("Cannot send email with attachment.");
    }
}
