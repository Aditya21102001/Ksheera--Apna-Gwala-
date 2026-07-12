package com.ksheera;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync        // async notification fan-out
@EnableScheduling   // subscription generation, forecasting triggers
public class KsheeraApplication {
    public static void main(String[] args) {
        SpringApplication.run(KsheeraApplication.class, args);
    }
}
