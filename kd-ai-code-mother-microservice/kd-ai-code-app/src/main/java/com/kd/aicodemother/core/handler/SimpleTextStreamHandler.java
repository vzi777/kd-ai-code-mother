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
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
     * 存储后端保底订阅，用于确保核心逻辑持续执行
     * key: appId, value: 订阅的 Disposable
     */
    private final Map<Long, Disposable> backendSubscriptions = new ConcurrentHashMap<>();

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
        // 创建共享流
        Flux<String> sharedFlux = originFlux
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
                    // 流式对话输出结束，清空 redis 内的消息缓存
                    streamCacheManager.clearCache(appId);
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                    // 设置流状态为错误
                    streamCacheManager.setStatus(appId, "error");
                })
                .doFinally(signalType -> {
                    // 无论流如何结束，都需要重置应用对话状态
                    log.info("核心流结束, appId: {}, signalType: {}", appId, signalType);
                    App updateApp = new App();
                    updateApp.setId(appId);
                    updateApp.setChatStatus(AppChatStatusEnum.IDLE.getValue());
                    appService.updateById(updateApp);
                    // 清理后端订阅记录
                    backendSubscriptions.remove(appId);
                })
                .share(); // 转换为热流，多个订阅者共享

        // 后端保底订阅：确保核心逻辑持续执行，不受前端连接影响
        Disposable backendSubscription = sharedFlux
                .subscribe(
                        chunk -> { /* 数据已在上游处理，这里不需要额外操作 */ },
                        error -> log.error("后端保底订阅发生错误, appId: {}", appId, error),
                        () -> log.info("后端保底订阅完成, appId: {}", appId)
                );
        backendSubscriptions.put(appId, backendSubscription);

        // 返回共享流供前端订阅
        return sharedFlux;
    }
}
