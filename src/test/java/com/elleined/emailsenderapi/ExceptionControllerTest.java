package com.elleined.emailsenderapi;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    void handleBindException_ReturnsBadRequestWithErrorMessages() {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new ObjectError("receiver", "must not be blank"));
        bindingResult.addError(new ObjectError("subject", "must not be empty"));
        BindException ex = new BindException(bindingResult);

        // Act
        ResponseEntity<List<String>> response = exceptionController.handleBindException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsExactly("must not be blank", "must not be empty");
    }

    @Test
    void handleBindException_WhenNoErrors_ReturnsBadRequestWithEmptyList() {
        // Arrange
        BindException ex = new BindException(new BeanPropertyBindingResult(new Object(), "target"));

        // Act
        ResponseEntity<List<String>> response = exceptionController.handleBindException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void handleBindException_WhenDefaultMessageIsNull_SkipsNullMessage() {
        // Arrange
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new ObjectError("receiver", null, null, null));
        bindingResult.addError(new ObjectError("subject", "must not be blank"));
        BindException ex = new BindException(bindingResult);

        // Act
        ResponseEntity<List<String>> response = exceptionController.handleBindException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsExactly("must not be blank");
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
        ResponseEntity<List<String>> response = exceptionController.handleConstraintViolationException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsExactly("send.receiver: must be a well-formed email address");
    }

    @Test
    void handleConstraintViolationException_WhenEmpty_ReturnsBadRequestWithEmptyList() {
        // Arrange
        ConstraintViolationException ex = new ConstraintViolationException(Set.of());

        // Act
        ResponseEntity<List<String>> response = exceptionController.handleConstraintViolationException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void handleIllegalArgumentException_ReturnsBadRequestWithMessage() {
        // Arrange
        IllegalArgumentException ex = new IllegalArgumentException("Attachment filename must not be blank.");

        // Act
        ResponseEntity<String> response = exceptionController.handleIllegalArgumentException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo("Attachment filename must not be blank.");
    }

    @Test
    void handleIllegalArgumentException_WhenMessageIsNull_ReturnsDefaultMessage() {
        // Arrange
        IllegalArgumentException ex = new IllegalArgumentException();

        // Act
        ResponseEntity<String> response = exceptionController.handleIllegalArgumentException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEqualTo("Invalid request.");
    }

    @Test
    void handleIOException_ReturnsInternalServerErrorWithoutLeakingDetails() {
        // Arrange
        IOException ex = new IOException("/var/secret/path: Stream closed");

        // Act
        ResponseEntity<String> response = exceptionController.handleIOException(ex);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isEqualTo("Cannot send email with attachment.");
    }
}
