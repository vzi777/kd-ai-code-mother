package com.kd.aicodeuser;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@MapperScan("com.kd.aicodeuser.mapper")
@ComponentScan("com.kd")
@EnableDubbo
public class KdAiCodeUserApplication {
    public static void main(String[] args) {
        SpringApplication.run(KdAiCodeUserApplication.class, args);
    }
}
