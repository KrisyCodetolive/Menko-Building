package com.menko.building.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.menko.building")
@EntityScan(basePackages = "com.menko.building")
@EnableJpaRepositories(basePackages = "com.menko.building")
@EnableScheduling
public class MenkoBuildingApplication {

    public static void main(String[] args) {
        SpringApplication.run(MenkoBuildingApplication.class, args);
    }
}
