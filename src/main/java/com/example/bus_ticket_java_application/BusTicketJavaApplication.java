package com.example.bus_ticket_java_application;

import com.example.bus_ticket_java_application.config.MomoProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(MomoProperties.class)
public class BusTicketJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(BusTicketJavaApplication.class, args);
    }

}
