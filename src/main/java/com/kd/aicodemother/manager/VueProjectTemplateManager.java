package com.kd.aicodemother.manager;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.kd.aicodemother.constant.AppConstant;
import com.kd.aicodemother.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Vue 工程项目示例模板代码管理器
 *
 * @author kuangdi
 */
@Slf4j
@Component
public class VueProjectTemplateManager {

    /**
     * Vue 工程项目模板代码拼接
     */
    private StringBuilder vueProjectTemplateCode = new StringBuilder();

    /**
     * Vue 工程项目模板代码所在类目录
     */
    private static final String VUE_PROJECT_TEMPLATE_ROOT_PATH = "classpath:template/vue_project_demo";

    /**
     * Vue 工程项目模板代码所在类路径
     */
    private static final String VUE_PROJECT_TEMPLATE_CODE_PATH = VUE_PROJECT_TEMPLATE_ROOT_PATH + "/**";

    @PostConstruct
    public void init() {
        vueProjectTemplateCode.append(readVueProjectTemplateCode());
    }

    /**
     * 获取 Vue 工程项目示例模板代码，若为空则重新读取模板文件并缓存内容
     *
     * @return
     */
    public String getVueProjectTemplateCode() {
        // 模板代码不会动态改变，所有只用读取拼接一次，就可缓存起来不用再重新拼接了
        if (StrUtil.isBlank(vueProjectTemplateCode)) {
            vueProjectTemplateCode = new StringBuilder().append(readVueProjectTemplateCode());
            return vueProjectTemplateCode.toString();
        }
        return vueProjectTemplateCode.toString();
    }

    /**
     * 读取 Vue 工程项目示例模板代码
     *
     * @return
     */
    private String readVueProjectTemplateCode() {
        StringBuilder templateCode = new StringBuilder();
        try {
            ResourcePatternResolver resourcePatternResolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resourcePatternResolver.getResources(VUE_PROJECT_TEMPLATE_CODE_PATH);
            for (Resource resource : resources) {
                if (resource.isFile() && resource.isReadable()) {
                    String filename = resource.getFilename();
                    String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    templateCode.append("\n\n").append(filename).append("：\n");
                    templateCode.append(content);
                    log.info("加载模板文件代码: {}", resource.getFilename());
                }
            }
        } catch (IOException e) {
            log.error("加载 Vue 工程项目模板代码异常", e);
        }
        return templateCode.toString();
    }

    /**
     * 复制 Vue 工程项目模板代码到指定目录
     *
     * @param appId 应用ID
     * @return 新的项目根目录
     */
    public String copyTemplateCode(Long appId) {
        try {
            // 获取模板代码所在根目录
            File templateCodeRoot = FileUtil.file(VUE_PROJECT_TEMPLATE_ROOT_PATH);
            // 获取新项目需要生成的位置根目录
            String projectDirName = "vue_project_" + appId;
            File projectRoot = FileUtil.file(AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + projectDirName);
            // 判断项目生成代码是否已存在，如存在则不重复执行复制
            if (projectRoot.exists()) {
                return projectRoot.getPath();
            }
            // 复制所有模板代码
            FileUtil.copyContent(templateCodeRoot, projectRoot, true);
            log.info("复制 Vue 工程项目模板代码到指定目录成功，appId：{}", appId);
            return projectRoot.getPath();
        } catch (Exception e) {
            log.error("复制 Vue 工程项目模板代码到指定目录异常，appId：{}", appId, e);
            throw new BusinessException(e);
        }
    }
}
