package com.elleined.emailsenderapi;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Validated
@RestController
@RequestMapping("/send")
public class MailController {
    private final MailService mailService;

    public MailController(MailService mailService) {
        this.mailService = mailService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void send(@RequestParam("receiver") @NotBlank @Email String receiver,
                     @RequestParam("subject") @NotBlank String subject,
                     @RequestParam("message") @NotBlank String message,
                     @RequestPart(value = "attachment", required = false) @Nullable MultipartFile attachment) throws IOException {

        if (attachment == null) {
            mailService.send(receiver, subject, message, null, null);
            return;
        }

        String fileName = attachment.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Attachment filename must not be blank.");
        }
        mailService.send(receiver, subject, message, fileName, attachment.getBytes());
    }
}
