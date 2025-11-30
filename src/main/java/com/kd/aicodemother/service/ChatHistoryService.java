package com.kd.aicodemother.service;

import com.kd.aicodemother.model.dto.chatHistory.ChatHistoryQueryRequest;
import com.kd.aicodemother.model.entity.User;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.kd.aicodemother.model.entity.ChatHistory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 *  对话历史消息服务层
 *
 * @author kd
 */
public interface ChatHistoryService extends IService<ChatHistory> {

    /**
     * 添加聊天消息
     *
     * @param appId 应用ID
     * @param message 消息内容
     * @param messageType 消息类型
     * @param userId 用户ID
     * @return 是否添加成功
     */
    boolean addChatMessage(Long appId, String message, String messageType, Long userId);

    /**
     * 添加工具调用请求消息
     *
     * @param appId 应用ID
     * @param message 消息内容
     * @param userId 用户ID
     * @return 是否添加成功
     */
    boolean addToolExecutionRequestMessage(Long appId, String message, Long userId);

    /**
     * 添加工具执行结果消息
     * @param appId
     * @param message
     * @param toolCallId
     * @param toolName
     * @param userId
     * @return
     */
    boolean addToolExecutionResultMessage(Long appId, String message, String toolCallId, String toolName, Long userId);

    /**
     * 删除应用的所有聊天消息
     *
     * @param appId 应用ID
     * @return 是否删除成功
     */
    boolean deleteByAppId(Long appId);

    /**
     * 构造查询包装类
     * @param chatHistoryQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    /**
     * 分页查询应用的历史消息
     *
     * @param appId 应用ID
     * @param pageSize 页大小
     * @param lastCreateTime 最后创建时间
     * @param loginUser 当前登录用户
     * @return 历史消息分页结果
     */
    Page<ChatHistory> listAppChatHistoryByPage(Long appId, int pageSize, LocalDateTime lastCreateTime,
                                               User loginUser);

    /**
     * 加载历史对话消息到内存中
     * @param appId
     * @param chatMemory
     * @param maxCount
     * @return
     */
    int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory chatMemory, int maxCount);
}
