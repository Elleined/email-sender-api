package com.elleined.emailsenderapi;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OTPController.class)
class OTPControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MailService mailService;

    @MockitoBean
    private SecureRandom secureRandom;

    @Test
    void OTPMail_HappyPath() throws Exception {
        // Arrange
        String receiver = "receiver@gmail.com";
        String subject = "subject";
        int otp = 123_456;
        int plusExpirationSeconds = 60;
        doNothing().when(mailService).send(anyString(), anyString(), anyString(), isNull(), isNull());
        when(secureRandom.nextInt(anyInt(), anyInt())).thenReturn(otp);

        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("plusExpirationSeconds", String.valueOf(plusExpirationSeconds)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.receiver", is(receiver)))
                .andExpect(jsonPath("$.subject", is(subject)))
                .andExpect(jsonPath("$.otp", is(otp)))
                .andExpect(jsonPath("$.expiration", notNullValue()));

        verify(secureRandom).nextInt(100_000, 1_000_000);
        verify(mailService).send(eq(receiver), eq(subject), anyString(), isNull(), isNull());
    }

    @Test
    void OTPMail_ShouldUse60Seconds_DefaultPlusExpirationSeconds_WhenNotProvided() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "subject";
        doNothing().when(mailService).send(anyString(), anyString(), anyString(), isNull(), isNull());
        when(secureRandom.nextInt(anyInt(), anyInt())).thenReturn(654_321);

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

        // Assert
        verify(secureRandom).nextInt(100_000, 1_000_000);
        verify(mailService).send(eq(receiver), eq(subject), anyString(), isNull(), isNull());
        assertThat(difference).isBetween(59L, 61L);
    }

    @Test
    void OTPMail_HappyPath_IncludesGeneratedOtpAndFixedCopyInEmailBody() throws Exception {
        // Arrange
        String receiver = "test@gmail.com";
        String subject = "Verification Code";
        int otp = 999_999;
        doNothing().when(mailService).send(anyString(), anyString(), anyString(), isNull(), isNull());
        when(secureRandom.nextInt(100_000, 1_000_000)).thenReturn(otp);

        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("plusExpirationSeconds", "120"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.otp", is(otp)));

        verify(secureRandom).nextInt(100_000, 1_000_000);
        verify(mailService).send(eq(receiver), eq(subject), argThat(body ->
                body.contains("999999")
                        && body.contains("expires on")
                        && body.contains("ignore this message.")
        ), isNull(), isNull());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "invalid-email", "@gmail.com", "test@"})
    void OTPMail_ShouldReturnBadRequest_ForInvalidReceiver(String invalidReceiver) throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", invalidReceiver)
                        .param("subject", "subject"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-60", "86401"})
    void OTPMail_ShouldReturnBadRequest_ForOutOfRangePlusExpirationSeconds(String invalidSeconds) throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("plusExpirationSeconds", invalidSeconds))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }

    private static Stream<Arguments> missingOtpParams() {
        return Stream.of(
                Arguments.of(null, "subject"),
                Arguments.of("test@gmail.com", null)
        );
    }

    @ParameterizedTest
    @MethodSource("missingOtpParams")
    void OTPMail_ShouldReturnBadRequest_WhenRequiredParamMissing(String receiver, String subject) throws Exception {
        // Arrange
        var requestBuilder = post("/otp");
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);

        // Act & Assert
        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }

    @Test
    void OTPMail_ShouldReturnBadRequest_WhenPlusExpirationSecondsIsInvalid() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/otp")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("plusExpirationSeconds", "not-a-number"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }
}