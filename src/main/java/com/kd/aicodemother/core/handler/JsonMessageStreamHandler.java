package com.kd.aicodemother.core.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.kd.aicodemother.ai.model.message.*;
import com.kd.aicodemother.ai.tools.BaseTool;
import com.kd.aicodemother.ai.tools.ToolManager;
import com.kd.aicodemother.constant.AppConstant;
import com.kd.aicodemother.core.builder.VueProjectBuilder;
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

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JSON 消息流处理器
 * 处理 VUE_PROJECT 类型的复杂流式响应，包含工具调用信息
 *
 * @author kd
 */
@Slf4j
@Component
public class JsonMessageStreamHandler {

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ToolManager toolManager;

    @Resource
    private StreamCacheManager streamCacheManager;

    /**
     * 存储后端保底订阅，用于确保核心逻辑持续执行
     * key: appId, value: 订阅的 Disposable
     */
    private final Map<Long, Disposable> backendSubscriptions = new ConcurrentHashMap<>();

    /**
     * 处理 TokenStream（VUE_PROJECT）
     * 解析 JSON 消息并重组为完整的响应格式
     * <p>
     * 核心设计：使用 share() 创建热流，后端独立订阅保证核心逻辑不受前端连接影响
     *
     * @param originFlux         原始流
     * @param appService         应用服务
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流（供前端订阅）
     */
    public Flux<String> handle(Flux<String> originFlux, AppService appService, ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        // 收集数据用于生成后端记忆格式
        StringBuilder chatHistoryStringBuilder = new StringBuilder();
        // 收集工具调用请求信息，用于保存到数据库；并跟踪已经见过的工具ID，判断是否是第一次调用
        Map<String, ToolRequestMessage> toolRequestMessageMap = new HashMap<>();
        // 收集工具执行信息，用于保存到数据库
        Map<String, ToolExecutedMessage> toolExecutedMessageMap = new HashMap<>();

        // 创建核心处理流并使用 share() 转换为热流
        // share() 确保多个订阅者共享同一个上游流，且上游流只执行一次
        Flux<String> sharedFlux = originFlux
                .mapNotNull(chunk -> {
                    // 解析每个 JSON 消息块
                    String out = handleJsonMessageChunk(
                            chunk, chatHistoryStringBuilder, toolRequestMessageMap, toolExecutedMessageMap
                    );
                    // 将非空内容写入 Redis 流缓存
                    if (StrUtil.isNotEmpty(out)) {
                        streamCacheManager.appendChunk(appId, out);
                    }
                    return out;
                })
                .filter(StrUtil::isNotEmpty) // 过滤空字串
                .doOnComplete(() -> {
                    // 流式响应完成后，添加 AI 消息到对话历史
                    String aiResponse = chatHistoryStringBuilder.toString();
                    chatHistoryService.addChatMessage(
                            appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());

                    // 保存所有工具请求和执行消息到对话历史
                    for (ToolRequestMessage toolRequestMessage : toolRequestMessageMap.values()) {
                        String toolCallId = toolRequestMessage.getId();
                        try {
                            chatHistoryService.addToolExecutionRequestMessage(
                                    appId, JSONUtil.toJsonStr(toolRequestMessage), loginUser.getId());
                        } catch (Exception e) {
                            log.error("保存工具调用请求消息失败, toolCallId: {}", toolCallId, e);
                        }
                        // 找到工具执行请求对应的那条执行结果
                        ToolExecutedMessage toolExecutedMessage = toolExecutedMessageMap.get(toolCallId);
                        if (toolExecutedMessage != null) {
                            try {
                                chatHistoryService.addToolExecutionResultMessage(appId, toolExecutedMessage.getResult(),
                                        toolCallId, toolExecutedMessage.getName(), loginUser.getId());
                            } catch (Exception e) {
                                log.error("保存工具执行结果消息失败, toolCallId: {}", toolCallId, e);
                            }
                        }
                    }

                    // 设置流状态为完成
                    streamCacheManager.setStatus(appId, "completed");
                    // 流式对话输出结束，清空 redis 内的消息缓存
                    streamCacheManager.clearCache(appId);

                    // 异步构建 Vue 项目
                    String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
                    vueProjectBuilder.buildProjectAsync(projectPath);
                })
                .doOnCancel(() -> {
                    log.warn("流式输出被中断取消了，appId：{}", appId);
                })
                .doOnError(error -> {
                    // 如果AI回复失败，也要记录错误消息
                    String errorMessage = "AI回复失败: " + error.getMessage();
                    chatHistoryService.addChatMessage(
                            appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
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

    /**
     * 取消指定应用的后端订阅（可选，用于主动停止生成）
     *
     * @param appId 应用ID
     */
    public void cancelBackendSubscription(long appId) {
        Disposable subscription = backendSubscriptions.remove(appId);
        if (subscription != null && !subscription.isDisposed()) {
            subscription.dispose();
            log.info("已取消后端订阅, appId: {}", appId);
        }
    }

    /**
     * 解析并收集 TokenStream 数据
     */
    private String handleJsonMessageChunk(String chunk, StringBuilder chatHistoryStringBuilder,
                                          Map<String, ToolRequestMessage> toolRequestMessageMap,
                                          Map<String, ToolExecutedMessage> toolExecutedMessageMap) {
        // 解析 JSON
        StreamMessage streamMessage = JSONUtil.toBean(chunk, StreamMessage.class);
        StreamMessageTypeEnum typeEnum = StreamMessageTypeEnum.getEnumByValue(streamMessage.getType());
        if (typeEnum == null) {
            return "";
        }
        switch (typeEnum) {
            case AI_RESPONSE -> {
                AiResponseMessage aiMessage = JSONUtil.toBean(chunk, AiResponseMessage.class);
                String data = aiMessage.getData();
                // 直接拼接响应
                chatHistoryStringBuilder.append(data);
                return data;
            }
            case TOOL_REQUEST -> {
                ToolRequestMessage toolRequestMessage = JSONUtil.toBean(chunk, ToolRequestMessage.class);
                String toolId = toolRequestMessage.getId();
                String name = toolRequestMessage.getName();
                // 检查是否是第一次看到这个工具 ID
                if (toolId != null && !toolRequestMessageMap.containsKey(toolId)) {
                    // 第一次调用这个工具，记录 ID 并完整返回工具信息，并收集工具调用请求消息
                    toolRequestMessageMap.put(toolId, toolRequestMessage);
                    // 根据工具名称获取工具实例
                    BaseTool tool = toolManager.getTool(name);
                    // 返回格式化的工具调用信息
                    return tool.generateToolRequestResponse();
                } else {
                    // 追加工具调用请求参数
                    ToolRequestMessage existedToolRequestMessage = toolRequestMessageMap.get(toolId);
                    String newArguments = existedToolRequestMessage.getArguments() + toolRequestMessage.getArguments();
                    existedToolRequestMessage.setArguments(newArguments);
                    // 不是第一次调用这个工具，直接返回空
                    return "";
                }
            }
            case TOOL_EXECUTED -> {
                ToolExecutedMessage toolExecutedMessage = JSONUtil.toBean(chunk, ToolExecutedMessage.class);
                // 收集工具执行消息，用于后续保存到数据库
                toolExecutedMessageMap.put(toolExecutedMessage.getId(), toolExecutedMessage);
                String toolName = toolExecutedMessage.getName();
                JSONObject jsonObject = JSONUtil.parseObj(toolExecutedMessage.getArguments());
                // 根据工具名称获取工具实例并生成相应的结果格式
                BaseTool tool = toolManager.getTool(toolName);
                String result = tool.generateToolExecutedResult(jsonObject);
                // 输出前端和要持久化的内容
                String output = String.format("\n\n%s\n\n", result);
                chatHistoryStringBuilder.append(output);
                return output;
            }
            default -> {
                log.error("不支持的消息类型: {}", typeEnum);
                return "";
            }
        }
    }
}
