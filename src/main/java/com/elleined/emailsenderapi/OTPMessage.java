package com.elleined.emailsenderapi;

import java.time.Instant;

/**
 * Response payload for {@code POST /otp}.
 * <p>
 * <strong>Security note:</strong> Because this service is stateless and does not persist OTPs,
 * the generated {@code otp} is returned so trusted server-to-server callers can store and verify it.
 * Do not expose this endpoint directly to untrusted browser clients.
 */
public record OTPMessage(
        String receiver,
        String subject,
        int otp,
        Instant expiration
) { }
