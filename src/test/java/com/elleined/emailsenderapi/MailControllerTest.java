package com.elleined.emailsenderapi;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MailController.class)
class MailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MailService mailService;

    @Test
    void simpleMail_HappyPath() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";
        doNothing().when(mailService).send(anyString(), anyString(), anyString());

        // Act & Assert
        mockMvc.perform(post("/simple")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isAccepted());

        verify(mailService).send(eq(receiver), eq(subject), eq(message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "invalid-email", "@gmail.com", "test@"})
    void simpleMail_ShouldReturnBadRequest_ForInvalidReceiver(String invalidReceiver) throws Exception {
        // Act & Assert
        mockMvc.perform(post("/simple")
                        .param("receiver", invalidReceiver)
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @Test
    void attachmentMail_HappyPath() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";
        MockMultipartFile file = new MockMultipartFile("attachment", "test.txt", "text/plain", new byte[]{1, 2, 3});
        doNothing().when(mailService).send(anyString(), anyString(), anyString(), anyString(), any(byte[].class));

        // Act & Assert
        mockMvc.perform(multipart("/attachment")
                        .file(file)
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isAccepted());

        verify(mailService).send(eq(receiver), eq(subject), eq(message), eq("test.txt"), any(byte[].class));
    }

    @Test
    void attachmentMail_ShouldReturnBadRequest_ForMissingFile() throws Exception {
        // Act & Assert
        mockMvc.perform(multipart("/attachment")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void attachmentMail_ShouldReturnBadRequest_ForBlankFilename(String blankFilename) throws Exception {
        // Arrange
        MockMultipartFile file = new MockMultipartFile("attachment", blankFilename, "text/plain", new byte[]{1, 2, 3});

        // Act & Assert
        mockMvc.perform(multipart("/attachment")
                        .file(file)
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Attachment filename must not be blank."));

        verifyNoInteractions(mailService);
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
        // Arrange
        var requestBuilder = post("/simple");
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);
        if (message != null) requestBuilder.param("message", message);

        // Act & Assert
        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @ParameterizedTest
    @MethodSource("missingSimpleMailParams")
    void attachmentMail_ShouldReturnBadRequest_WhenRequiredParamMissing(String receiver, String subject, String message) throws Exception {
        // Arrange
        MockMultipartFile file = new MockMultipartFile("attachment", "test.txt", "text/plain", new byte[]{1});
        var requestBuilder = multipart("/attachment").file(file);
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);
        if (message != null) requestBuilder.param("message", message);

        // Act & Assert
        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mailService);
    }

    @Test
    void attachmentMail_ShouldReturnInternalServerError_ForIOException() throws Exception {
        // Arrange
        MockMultipartFile failingFile = new MockMultipartFile("attachment", "test.txt", "text/plain", new byte[]{1, 2, 3}) {
            @Override
            public byte[] getBytes() throws IOException {
                throw new IOException("Failed to read attachment");
            }
        };

        // Act & Assert
        mockMvc.perform(multipart("/attachment")
                        .file(failingFile)
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Cannot send email with attachment."));

        verifyNoInteractions(mailService);
    }
}