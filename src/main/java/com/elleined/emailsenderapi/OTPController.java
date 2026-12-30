package com.elleined.emailsenderapi;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Validated
@RestController
@RequestMapping("/otp")
public class OTPController {
    private static final DateTimeFormatter EXPIRATION_FORMATTER = DateTimeFormatter
            .ofPattern("MMMM d yyyy 'at' h:mm:ss a", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault());

    private final MailService mailService;
    private final SecureRandom secureRandom;
    private final String appName;

    public OTPController(MailService mailService, SecureRandom secureRandom, @Value("${app-name}") String appName) {
        this.mailService = mailService;
        this.secureRandom = secureRandom;
        this.appName = appName;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public OTPMessage send(@RequestParam("receiver") @NotBlank @Email String receiver,
                           @RequestParam("subject") @NotBlank String subject,
                           @RequestParam(value = "plusExpirationSeconds", defaultValue = "60")
                           @Positive @Max(86_400) int plusExpirationSeconds) {

        Instant expiration = Instant.now().plusSeconds(plusExpirationSeconds);
        String formattedExpiration = EXPIRATION_FORMATTER.format(expiration);

        int otp = secureRandom.nextInt(100_000, 1_000_000);
        String message = String.format("""
                To verify your account, please enter the following
                verification code on %s
                
                %d
                
                The verification code expires on %s. If you did not
                request this code, please ignore this message.
                """, appName, otp, formattedExpiration);

        mailService.send(receiver, subject, message, null, null);
        return new OTPMessage(receiver, subject, otp, expiration);
    }
}
