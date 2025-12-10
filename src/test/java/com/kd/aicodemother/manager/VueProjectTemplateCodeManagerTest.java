package com.kd.aicodemother.manager;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class VueProjectTemplateCodeManagerTest {

    @Resource
    private VueProjectTemplateManager vueProjectTemplateManager;

    @Test
    void getVueProjectTemplateCode() {
        String vueProjectTemplateCode = vueProjectTemplateManager.getVueProjectTemplateCode();
        Assertions.assertNotNull(vueProjectTemplateCode);
    }

    @Test
    void copyTemplateCode() {
        String projectRoot = vueProjectTemplateManager.copyTemplateCode(123456L);
        Assertions.assertNotNull(projectRoot);
    }
}