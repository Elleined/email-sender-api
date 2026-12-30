package com.elleined.emailsenderapi;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final String sender;

    public MailService(JavaMailSender mailSender, @Value("${spring.mail.username}") String sender) {
        this.mailSender = mailSender;
        this.sender = sender;
    }

    @Async
    public void send(String receiver, String subject, String message) {
        sendMimeMessage(receiver, subject, message, null, null);
    }

    @Async
    public void send(String receiver, String subject, String message, String fileName, byte[] bytes) {
        sendMimeMessage(receiver, subject, message, fileName, bytes);
    }

    private void sendMimeMessage(String receiver,
                                 String subject,
                                 String message,
                                 @Nullable String fileName,
                                 byte @Nullable [] bytes) {

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper messageHelper = new MimeMessageHelper(mimeMessage, fileName != null && bytes != null);

            messageHelper.setFrom(sender);
            messageHelper.setTo(receiver);
            messageHelper.setSubject(subject);
            messageHelper.setText(message);

            if (fileName != null && bytes != null) {
                messageHelper.addAttachment(fileName, new ByteArrayResource(bytes));
            }

            mailSender.send(mimeMessage);
        } catch (MessagingException | MailException ex) {
            log.error("Failed to send email (multipart={})", fileName != null && bytes != null, ex);
        }
    }
}
