package com.elleined.emailsenderapi;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OTPControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("test", "test"))
            .withPerMethodLifecycle(false);

    @Test
    void send_HappyPath() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        int plusExpirationSeconds = 120;

        // Act
        MvcResult mvcResult = mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("plusExpirationSeconds", String.valueOf(plusExpirationSeconds)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.receiver", is(receiver)))
                .andExpect(jsonPath("$.subject", is(subject)))
                .andExpect(jsonPath("$.otp", notNullValue()))
                .andExpect(jsonPath("$.expiration", notNullValue()))
                .andReturn();

        OTPMessage otpMessage = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), OTPMessage.class);
        long difference = Duration.between(Instant.now(), otpMessage.expiration()).toSeconds();
        boolean mailReceived = greenMail.waitForIncomingEmail(10_000, 1);

        // Assert
        assertThat(mailReceived).isTrue();
        assertThat(difference).isBetween(119L, 121L);
    }

    @Test
    void OTPMail_DefaultExpiration_ReturnsAcceptedWith60Seconds() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";

        // Act
        MvcResult mvcResult = mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.receiver", is(receiver)))
                .andExpect(jsonPath("$.subject", is(subject)))
                .andExpect(jsonPath("$.otp", notNullValue()))
                .andExpect(jsonPath("$.expiration", notNullValue()))
                .andReturn();

        OTPMessage otpMessage = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), OTPMessage.class);
        long difference = Duration.between(Instant.now(), otpMessage.expiration()).toSeconds();
        boolean mailReceived = greenMail.waitForIncomingEmail(10_000, 1);

        // Assert
        assertThat(mailReceived).isTrue();
        assertThat(difference).isBetween(59L, 61L);
    }

    @Test
    void send_InvalidEmail_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", "not-an-email")
                        .param("subject", "subject"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void send_NegativePlusExpirationSeconds_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("plusExpirationSeconds", "-60"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void send_InvalidPlusExpirationSeconds_ReturnsBadRequest() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("plusExpirationSeconds", "not-a-number"))
                .andExpect(status().isBadRequest());
    }
}