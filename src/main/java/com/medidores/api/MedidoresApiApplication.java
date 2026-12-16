package com.medidores.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MedidoresApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedidoresApiApplication.class, args);
    }
}
