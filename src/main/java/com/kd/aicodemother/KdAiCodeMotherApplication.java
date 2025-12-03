package com.kd.aicodemother;

import dev.langchain4j.community.store.embedding.redis.spring.RedisEmbeddingStoreAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * 主启动类
 *
 * @author kd
 */
@EnableCaching
@SpringBootApplication(exclude = {RedisEmbeddingStoreAutoConfiguration.class})
@EnableAspectJAutoProxy(exposeProxy = true)
@MapperScan("com.kd.aicodemother.mapper")
public class KdAiCodeMotherApplication {

    public static void main(String[] args) {
        SpringApplication.run(KdAiCodeMotherApplication.class, args);
        System.out.println("项目启动成功，swagger文档地址：http://localhost:8123/api/doc.html");
    }

}
