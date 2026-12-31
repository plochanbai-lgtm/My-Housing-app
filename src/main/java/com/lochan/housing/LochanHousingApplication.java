package com.lochan.housing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LochanHousingApplication {
    public static void main(String[] args) {
        SpringApplication.run(LochanHousingApplication.class, args);
    }
}
