package com.mrtabito.mipaguitov1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MiPaguitoV1Application {

    public static void main(String[] args) {
        SpringApplication.run(MiPaguitoV1Application.class, args);
    }

}
