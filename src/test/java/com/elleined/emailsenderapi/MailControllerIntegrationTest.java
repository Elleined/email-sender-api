package com.elleined.emailsenderapi;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MailControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("test", "test"))
            .withPerMethodLifecycle(false);

    @Test
    void send_HappyPath() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";

        // Act
        mockMvc.perform(post("/simple")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isAccepted());

        // Assert
        boolean mailReceived = greenMail.waitForIncomingEmail(20_000, 1);
        assertThat(mailReceived).isTrue();
    }

    @Test
    void sendAttachment_HappyPath() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        String message = "message";
        MockMultipartFile file = new MockMultipartFile("attachment", "test.txt", "text/plain", new byte[]{1, 2, 3});

        // Act
        mockMvc.perform(multipart("/attachment")
                        .file(file)
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("message", message))
                .andExpect(status().isAccepted());

        // Assert
        boolean mailReceived = greenMail.waitForIncomingEmail(10_000, 1);
        assertThat(mailReceived).isTrue();
    }

    @Test
    void send_InvalidEmail_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/simple")
                        .param("receiver", "not-an-email")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sendAttachment_BlankFilename_ReturnsBadRequest() throws Exception {
        // Arrange
        MockMultipartFile file = new MockMultipartFile("attachment", "   ", "text/plain", new byte[]{1, 2, 3});

        // Act & Assert
        mockMvc.perform(multipart("/attachment")
                        .file(file)
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void send_MissingReceiver_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/simple")
                        .param("subject", "subject")
                        .param("message", "message"))
                .andExpect(status().isBadRequest());
    }
}