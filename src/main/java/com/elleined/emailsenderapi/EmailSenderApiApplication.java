package com.elleined.emailsenderapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class EmailSenderApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmailSenderApiApplication.class, args);
    }
}
