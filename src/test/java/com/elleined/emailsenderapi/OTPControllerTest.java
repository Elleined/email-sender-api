package com.elleined.emailsenderapi;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
    void OTPMail_HappyPath() throws MessagingException {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "receiver";
        String subject = "subject";
        int otp = 1;
        int plusExpirationSeconds = 60;

        // Set up method

        // Stubbing methods
        doNothing().when(mailService).send(anyString(), anyString(), anyString());
        when(secureRandom.nextInt(anyInt(), anyInt())).thenReturn(otp);

        // Calling the method
        assertDoesNotThrow(() -> {
            mockMvc.perform(post("/otp")
                            .param("receiver", receiver)
                            .param("subject", subject)
                            .param("plusExpirationSeconds", String.valueOf(plusExpirationSeconds)))
                    .andExpect(status().isAccepted())
                    .andExpect(jsonPath("$.receiver", is(receiver)))
                    .andExpect(jsonPath("$.subject", is(subject)))
                    .andExpect(jsonPath("$.otp", notNullValue()))
                    .andExpect(jsonPath("$.expiration", notNullValue()));
        }, "endpoint changed or doesn't exists anymore");

        // Behavior Verifications
        verify(secureRandom).nextInt(anyInt(), anyInt());
        verify(mailService).send(anyString(), anyString(), anyString());

        // Assertions
    }

    @Test
    void OTPMail_ShouldUse60Seconds_DefaultPlusExpirationSeconds_WhenNotProvided() throws Exception {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";

        // Set up method

        // Stubbing methods
        doNothing().when(mailService).send(anyString(), anyString(), anyString());
        when(secureRandom.nextInt(anyInt(), anyInt())).thenReturn(1);

        // Calling the method
        MvcResult mvcResult = assertDoesNotThrow(() -> mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject))
                .andExpect(status().isAccepted())
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.receiver", is(receiver)))
                .andExpect(jsonPath("$.subject", is(subject)))
                .andExpect(jsonPath("$.otp", notNullValue()))
                .andExpect(jsonPath("$.expiration", notNullValue()))
                .andReturn());

        OTPMessage otpMessage = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), OTPMessage.class);
        long difference = Duration.between(Instant.now(), otpMessage.expiration()).toSeconds();

        // Behavior Verifications
        verify(secureRandom).nextInt(anyInt(), anyInt());
        verify(mailService).send(anyString(), anyString(), anyString());

        // Assertions
        assertThat(difference).isBetween(59L, 61L);
    }

    @Test
    void OTPMail_ShouldReturnInternalServerError_ForMessagingException() throws Exception {
        // Pre defined values

        // Expected Value

        // Mock data
        String receiver = "test@gmail.com";
        String subject = "subject";

        // Set up method

        // Stubbing methods
        doThrow(MessagingException.class).when(mailService).send(anyString(), anyString(), anyString());
        when(secureRandom.nextInt(anyInt(), anyInt())).thenReturn(1);

        // Calling the method
        mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("plusExpirationSeconds", String.valueOf(120)))
                .andExpect(status().isInternalServerError());

        // Behavior Verifications
        verify(secureRandom).nextInt(anyInt(), anyInt());
        verify(mailService).send(anyString(), anyString(), anyString());

        // Assertions
    }

    @Test
    void OTPMail_HappyPath_IncludesGeneratedOtpAndAppNameInEmailBody() throws Exception {
        String receiver = "test@gmail.com";
        String subject = "Verification Code";
        int otp = 123456;

        doNothing().when(mailService).send(anyString(), anyString(), anyString());
        when(secureRandom.nextInt(100_000, 999_999)).thenReturn(otp);

        mockMvc.perform(post("/otp")
                        .param("receiver", receiver)
                        .param("subject", subject)
                        .param("plusExpirationSeconds", "120"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.otp", is(otp)));

        verify(secureRandom).nextInt(100_000, 999_999);
        verify(mailService).send(eq(receiver), eq(subject), argThat(body ->
                body.contains("123456") && body.contains("verification code")
        ));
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
        var requestBuilder = post("/otp");
        if (receiver != null) requestBuilder.param("receiver", receiver);
        if (subject != null) requestBuilder.param("subject", subject);

        mockMvc.perform(requestBuilder)
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }

    @Test
    void OTPMail_ShouldReturnBadRequest_WhenPlusExpirationSecondsIsInvalid() throws Exception {
        mockMvc.perform(post("/otp")
                        .param("receiver", "test@gmail.com")
                        .param("subject", "subject")
                        .param("plusExpirationSeconds", "not-a-number"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(secureRandom, mailService);
    }
}