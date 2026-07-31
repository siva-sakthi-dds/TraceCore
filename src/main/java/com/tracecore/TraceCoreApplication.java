package com.tracecore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TraceCoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(TraceCoreApplication.class, args);
    }
}
