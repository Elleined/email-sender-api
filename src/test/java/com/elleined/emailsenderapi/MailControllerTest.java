package com.elleined.emailsenderapi;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MailController.class)
class MailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MailService mailService;

    @Test
    void simpleMail_HappyPath() throws MessagingException {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";

        // Set up method

        // Stubbing methods
        doNothing().when(mailService).send(anyString(), anyString(), anyString());

        // Calling the method
        assertDoesNotThrow(() -> {
            mockMvc.perform(post("/simple")
                            .param("receiver", receiver)
                            .param("subject", subject)
                            .param("message", message))
                    .andExpect(status().isAccepted());
        }, "endpoint changed or doesn't exists anymore");

        // Behavior Verifications
        verify(mailService).send(anyString(), anyString(), anyString());

        // Assertions
    }


    @Test
    void simpleMail_ShouldReturnInternalServerError_ForMessagingException() throws Exception {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";

        // Set up method
        doThrow(MessagingException.class).when(mailService).send(anyString(), anyString(), anyString());

        // Stubbing methods

        // Calling the method
        mockMvc.perform(post("/simple")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isInternalServerError());

        // Behavior Verifications
        verify(mailService).send(anyString(), anyString(), anyString());

        // Assertions
    }

    @Test
    void attachmentMail_HappyPath() throws MessagingException {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";
        byte[] bytes = new byte[0];

        // Set up method

        // Stubbing methods
        doNothing().when(mailService).send(anyString(), anyString(), anyString(), anyString(), any());

        // Calling the method
        assertDoesNotThrow(() -> {
            mockMvc.perform(multipart("/attachment")
                            .file("attachment", bytes)
                            .param("receiver", receiver)
                            .param("subject", subject)
                            .param("message", message))
                    .andExpect(status().isAccepted());
        }, "endpoint changed or doesn't exists anymore");

        // Behavior Verifications
        verify(mailService).send(anyString(), anyString(), anyString(), anyString(), any());

        // Assertions
    }


    @Test
    void attachmentMail_ShouldReturnBadRequest_ForMissingFile() throws Exception {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";

        // Set up method

        // Stubbing methods

        // Calling the method
        mockMvc.perform(multipart("/attachment")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isBadRequest());

        // Behavior Verifications
        verifyNoInteractions(mailService);

        // Assertions
    }

    @Test
    void attachmentMail_ShouldReturnInternalServerError_ForMessagingException() throws Exception {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";
        byte[] bytes = new byte[0];

        // Set up method

        doThrow(MessagingException.class).when(mailService).send(anyString(), anyString(), anyString(), anyString(), any());

        // Stubbing methods

        // Calling the method
        mockMvc.perform(multipart("/attachment")
                        .file("attachment", bytes)
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isInternalServerError());

        // Behavior Verifications
        verify(mailService).send(anyString(), anyString(), anyString(), anyString(), any());

        // Assertions
    }

    private static Stream<Arguments> missingSimpleMailParams() {
        return Stream.of(
                Arguments.of(null, "subject", "message"),
                Arguments.of("test@gmail.com", null, "message"),
                Arguments.of("test@gmail.com", "subject", null)
        );
    }

    @ParameterizedTest
    @MethodSource("missingSimpleMailParams")
    void simpleMail_ShouldReturnBadRequest_WhenRequiredParamMissing(String receiver, String subject, String message) throws Exception {
        var requestBuilder = post("/simple");
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);
        if (message != null) requestBuilder.param("message", message);

        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @ParameterizedTest
    @MethodSource("missingSimpleMailParams")
    void attachmentMail_ShouldReturnBadRequest_WhenRequiredParamMissing(String receiver, String subject, String message) throws Exception {
        var requestBuilder = multipart("/attachment")
                .file("attachment", new byte[0]);
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);
        if (message != null) requestBuilder.param("message", message);

        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @Test
    void attachmentMail_ShouldReturnNotAcceptable_ForIOException() throws Exception {
        MockMultipartFile failingFile = new MockMultipartFile("attachment", "test.txt", "text/plain", new byte[]{1, 2, 3}) {
            @Override
            public byte[] getBytes() throws IOException {
                throw new IOException("Failed to read attachment");
            }
        };

        mockMvc.perform(multipart("/attachment")
                        .file(failingFile)
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().string(containsString("Cannot send email with attachment! Failed to read attachment")));

        verifyNoInteractions(mailService);
    }
}