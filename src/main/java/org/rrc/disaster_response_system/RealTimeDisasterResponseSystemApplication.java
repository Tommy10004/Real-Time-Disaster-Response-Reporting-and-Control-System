package org.rrc.disaster_response_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RealTimeDisasterResponseSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(RealTimeDisasterResponseSystemApplication.class, args);
    }
}
