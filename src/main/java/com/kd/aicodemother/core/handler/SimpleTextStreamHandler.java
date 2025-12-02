package com.kd.aicodemother.core.handler;

import com.kd.aicodemother.manager.StreamCacheManager;
import com.kd.aicodemother.model.entity.App;
import com.kd.aicodemother.model.entity.User;
import com.kd.aicodemother.model.enums.AppChatStatusEnum;
import com.kd.aicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.kd.aicodemother.service.AppService;
import com.kd.aicodemother.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * 简单文本流处理器
 * 处理 HTML 和 MULTI_FILE 类型的流式响应
 *
 * @author kd
 */
@Slf4j
@Component
public class SimpleTextStreamHandler {

    @Resource
    private StreamCacheManager streamCacheManager;

    /**
     * 处理传统流（HTML, MULTI_FILE）
     * 直接收集完整的文本响应
     *
     * @param originFlux         原始流
     * @param appService         应用服务
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originFlux, AppService appService, ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        StringBuilder aiResponseBuilder = new StringBuilder();
        return originFlux
                .map(chunk -> {
                    // 收集AI响应内容
                    aiResponseBuilder.append(chunk);
                    // 写入 Redis 流缓存
                    streamCacheManager.appendChunk(appId, chunk);
                    return chunk;
                })
                .doOnComplete(() -> {
                    // 流式响应完成后，添加AI消息到对话历史
                    String aiResponse = aiResponseBuilder.toString();
                    chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    // 设置流状态为完成
                    streamCacheManager.setStatus(appId, "completed");
                    // 更新应用对话状态为空闲
                    App updateApp = new App();
                    updateApp.setId(appId);
                    updateApp.setChatStatus(AppChatStatusEnum.IDLE.getValue());
                    appService.updateById(updateApp);
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    // 设置流状态为错误
                    streamCacheManager.setStatus(appId, "error");
                    // 更新应用对话状态为空闲
                    App updateApp = new App();
                    updateApp.setId(appId);
                    updateApp.setChatStatus(AppChatStatusEnum.IDLE.getValue());
                    appService.updateById(updateApp);
                });
    }
}
