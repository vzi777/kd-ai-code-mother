package com.kd.aicodemother.service;

/**
 * 截图服务层
 *
 * @author kd
 */
public interface ScreenshotService {

    /**
     * 生成截图并上传到cos对象存储
     * @param webUrl 截图网址
     * @return 截图的url
     */
    String generateAndUploadScreenshot(String webUrl);
}
