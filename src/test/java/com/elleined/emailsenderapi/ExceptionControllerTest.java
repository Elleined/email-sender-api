package com.elleined.emailsenderapi;

import jakarta.mail.MessagingException;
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
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new ObjectError("receiver", "must not be blank"));
        bindingResult.addError(new ObjectError("subject", "must not be empty"));
        BindException ex = new BindException(bindingResult);

        ResponseEntity<List<String>> response = exceptionController.handleBindException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsExactly("must not be blank", "must not be empty");
    }

    @Test
    void handleBindException_WhenNoErrors_ReturnsBadRequestWithEmptyList() {
        BindException ex = new BindException(new BeanPropertyBindingResult(new Object(), "target"));

        ResponseEntity<List<String>> response = exceptionController.handleBindException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleConstraintViolationException_ReturnsBadRequestWithFormattedViolations() {
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("send.receiver");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("must be a well-formed email address");

        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<List<String>> response = exceptionController.handleConstraintViolationException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsExactly("send.receiver: must be a well-formed email address");
    }

    @Test
    void handleConstraintViolationException_WhenEmpty_ReturnsBadRequestWithEmptyList() {
        ConstraintViolationException ex = new ConstraintViolationException(Set.of());

        ResponseEntity<List<String>> response = exceptionController.handleConstraintViolationException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isEmpty();
    }

    @Test
    void handleMessagingException_ReturnsInternalServerErrorWithMessage() {
        MessagingException ex = new MessagingException("SMTP connection refused");

        ResponseEntity<String> response = exceptionController.handleMessagingException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody())
                .isEqualTo("Cannot send email! Probably theres something wrong with the mail service! SMTP connection refused");
    }

    @Test
    void handleIOException_ReturnsNotAcceptableWithMessage() {
        IOException ex = new IOException("Stream closed");

        ResponseEntity<String> response = exceptionController.handleIOException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_ACCEPTABLE);
        assertThat(response.getBody())
                .isEqualTo("Cannot send email with attachment! Stream closed");
    }
}
