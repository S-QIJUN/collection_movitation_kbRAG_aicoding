package com.liuyin.kb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CollectionMotivationApplication {

    public static void main(String[] args) {
        SpringApplication.run(CollectionMotivationApplication.class, args);
    }
}
