package org.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;



@SpringBootApplication
@RestController
@EnableAsync //开启全局支持异步
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);

    }
    }


