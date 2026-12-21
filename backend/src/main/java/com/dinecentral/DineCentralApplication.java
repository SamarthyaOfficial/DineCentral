package com.dinecentral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point. @SpringBootApplication = "scan this package and everything below it for
 * components (controllers, services, repositories), and auto-configure sensible defaults
 * based on the libraries on the classpath" (web server, DB connection, JSON, ...).
 */
@SpringBootApplication
public class DineCentralApplication {

    public static void main(String[] args) {
        SpringApplication.run(DineCentralApplication.class, args);
    }
}
