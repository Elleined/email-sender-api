package com.elleined.emailsenderapi;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Validated
@RestController
@RequestMapping
public class MailController {
    private final MailService mailService;

    public MailController(MailService mailService) {
        this.mailService = mailService;
    }

    @PostMapping("/attachment")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void send(@RequestParam("receiver") @NotBlank @Email String receiver,
                     @RequestParam("subject") @NotBlank String subject,
                     @RequestParam("message") @NotBlank String message,
                     @RequestPart("attachment") MultipartFile attachment) throws IOException {

        String fileName = attachment.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Attachment filename must not be blank.");
        }
        mailService.send(receiver, subject, message, fileName, attachment.getBytes());
    }

    @PostMapping("/simple")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void send(@RequestParam("receiver") @NotBlank @Email String receiver,
                     @RequestParam("subject") @NotBlank String subject,
                     @RequestParam("message") @NotBlank String message) {

        mailService.send(receiver, subject, message);
    }
}
