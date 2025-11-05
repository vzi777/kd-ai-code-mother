package com.kd.aicodemother;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(exposeProxy = true)
public class KdAiCodeMotherApplication {

    public static void main(String[] args) {
        SpringApplication.run(KdAiCodeMotherApplication.class, args);
    }

}
