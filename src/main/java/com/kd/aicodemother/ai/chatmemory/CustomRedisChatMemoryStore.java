package com.kd.aicodemother.ai.chatmemory;

import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStoreException;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.internal.ValidationUtils;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import redis.clients.jedis.JedisPooled;

import java.util.ArrayList;
import java.util.List;

/**
 * 自定义 Redis 对话记忆存储（兼容 Redis <6.0 仅密码认证）
 *
 * @author kd
 */
public class CustomRedisChatMemoryStore implements ChatMemoryStore {

    private final JedisPooled client;
    private final String keyPrefix;
    private final Long ttl;

    // 新增：支持仅密码认证的构造逻辑
    public CustomRedisChatMemoryStore(String host, Integer port, String user, String password) {
        this(host, port, user, password, "", 0L);
    }

    public CustomRedisChatMemoryStore(String host, Integer port, String user, String password, String prefix, Long ttl) {
        String finalHost = ValidationUtils.ensureNotBlank(host, "host");
        int finalPort = ValidationUtils.ensureNotNull(port, "port");

        // 核心修改：区分「用户名+密码」和「仅密码」两种认证方式
        if (user != null && !user.trim().isEmpty()) {
            // 有用户名：Redis 6.0+ ACL 认证（双参数）
            String finalUser = ValidationUtils.ensureNotBlank(user, "user");
            String finalPassword = ValidationUtils.ensureNotBlank(password, "password");
            this.client = new JedisPooled(finalHost, finalPort, finalUser, finalPassword);
        } else if (password != null && !password.trim().isEmpty()) {
            // 无用户名但有密码：Redis <6.0 仅密码认证（单参数）
            String finalPassword = ValidationUtils.ensureNotBlank(password, "password");
            // JedisPooled 支持 "host+port+null+password" 构造（null 表示忽略用户名）
            this.client = new JedisPooled(finalHost, finalPort, null, finalPassword);
        } else {
            // 无认证
            this.client = new JedisPooled(finalHost, finalPort);
        }

        this.keyPrefix = ValidationUtils.ensureNotNull(prefix, "prefix");
        this.ttl = ValidationUtils.ensureNotNull(ttl, "ttl");
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String json = this.client.get(this.toRedisKey(memoryId));
        return json == null ? new ArrayList<>() : ChatMessageDeserializer.messagesFromJson(json);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String json = ChatMessageSerializer.messagesToJson(ValidationUtils.ensureNotEmpty(messages, "messages"));
        String key = this.toRedisKey(memoryId);
        String res;

        if (this.ttl > 0L) {
            res = this.client.setex(key, this.ttl, json);
        } else {
            res = this.client.set(key, json);
        }

        if (!"OK".equals(res)) {
            throw new RedisChatMemoryStoreException("Set memory error, msg=" + res);
        }
    }

    @Override
    public void deleteMessages(Object memoryId) {
        this.client.del(this.toRedisKey(memoryId));
    }

    private String toMemoryIdString(Object memoryId) {
        if (memoryId == null || memoryId.toString().trim().isEmpty()) {
            throw new IllegalArgumentException("memoryId cannot be null or empty");
        }
        return memoryId.toString();
    }

    private String toRedisKey(Object memoryId) {
        return this.keyPrefix + this.toMemoryIdString(memoryId);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String host;
        private Integer port;
        private String user; // 可选：Redis 6.0+ 用
        private String password; // 必填：Redis <6.0 用
        private Long ttl = 0L;
        private String prefix = "";

        public Builder() {
        }

        public Builder host(String host) {
            this.host = host;
            return this;
        }

        public Builder port(Integer port) {
            this.port = port;
            return this;
        }

        public Builder user(String user) {
            this.user = user;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder ttl(Long ttl) {
            this.ttl = ttl;
            return this;
        }

        public Builder prefix(String prefix) {
            this.prefix = prefix;
            return this;
        }

        public CustomRedisChatMemoryStore build() {
            return new CustomRedisChatMemoryStore(this.host, this.port, this.user, this.password, this.prefix, this.ttl);
        }
    }
}