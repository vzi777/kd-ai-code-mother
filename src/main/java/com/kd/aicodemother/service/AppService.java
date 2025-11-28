package com.kd.aicodemother.service;

import com.kd.aicodemother.model.dto.app.AppAddRequest;
import com.kd.aicodemother.model.dto.app.AppQueryRequest;
import com.kd.aicodemother.model.entity.App;
import com.kd.aicodemother.model.entity.User;
import com.kd.aicodemother.model.vo.AppVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 *  应用服务层
 *
 * @author kd
 */
public interface AppService extends IService<App> {

    /**
     * 创建应用
     * @param appAddRequest
     * @param loginUser
     * @return
     */
    Long createApp(AppAddRequest appAddRequest, User loginUser);

    /**
     * 将应用对象转为VO
     * @param app
     * @return
     */
    AppVO getAppVO(App app);

    /**
     * 构造查询包装器
     * @param appQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    /**
     * 给应用集合关联用户信息
     * @param appList
     * @return
     */
    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 聊天生成代码
     * @param appId 应用ID
     * @param message 用户消息
     * @param loginUser 当前登录用户
     * @return 流式输出
     */
    Flux<String> chatToGenCode(Long appId, String message, User loginUser);

    /**
     * 部署应用
     * @param appId 应用ID
     * @param loginUser 当前登录用户
     * @return 应用访问路径
     */
    String deployApp(Long appId, User loginUser);

    /**
     * 异步生成应用截图并更新封面
     *
     * @param appId  应用ID
     * @param appUrl 应用访问URL
     */
    void generateAppScreenshotAsync(Long appId, String appUrl);
}
