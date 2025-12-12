package com.kd.aicodemother.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 项目文件下载服务
 *
 * @author kd
 */
public interface ProjectDownloadService {

    /**
     * 下载项目源代码压缩包
     *
     * @param projectPath      项目路径
     * @param downloadFileName 下载文件名称
     * @param response
     */
    void downloadProjectAsZip(String projectPath, String downloadFileName, HttpServletResponse response);
}
