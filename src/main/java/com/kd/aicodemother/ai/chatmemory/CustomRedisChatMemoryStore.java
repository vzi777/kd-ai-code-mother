package com.kd.aicodemother.ai.chatmemory;

import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStoreException;
import dev.langchain4j.community.store.memory.chat.redis.RedisOperations;
import dev.langchain4j.community.store.memory.chat.redis.RedisOperationsFactory;
import dev.langchain4j.community.store.memory.chat.redis.StoreType;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.UnifiedJedis;

import java.util.List;

import static dev.langchain4j.internal.ValidationUtils.*;

/**
 * 自定义 Redis 对话记忆存储（兼容 Redis <6.0 仅密码认证）
 *
 * @author kd
 */
public class CustomRedisChatMemoryStore implements ChatMemoryStore {

    /**
     * Redis client for database operations.
     */
    private final UnifiedJedis client;

    /**
     * Prefix to be added to all Redis keys.
     */
    private final String keyPrefix;

    /**
     * Time-to-live value for Redis keys in seconds.
     * Keys will automatically expire after this duration.
     * A value of 0 or less means keys will not expire.
     */
    private final Long ttl;

    /**
     * Decide which data structure to use for storage and load
     */
    private final RedisOperations redisOperations;

    /**
     * Constructs a new Redis chat memory store with default prefix and TTL.
     *
     * @param host     Redis server hostname
     * @param port     Redis server port
     * @param user     Redis user (can be null for non-authenticated connections)
     * @param password Redis password (required if user is provided)
     */
    public CustomRedisChatMemoryStore(String host, Integer port, String user, String password) {
        this(host, port, user, password, "", 0L, StoreType.JSON);
    }

    /**
     * Constructs a new Redis chat memory store with custom prefix and TTL and StoreType.
     *
     * @param host      Redis server hostname
     * @param port      Redis server port
     * @param user      Redis user (can be null for non-authenticated connections)
     * @param password  Redis password (required if user is provided)
     * @param prefix    Prefix for Redis keys (for namespacing)
     * @param ttl       Time-to-live value in seconds (≤0 means no expiration)
     * @param storeType Decide which type of RedisOperations to use(default use JSON)
     */
    public CustomRedisChatMemoryStore(
            String host, Integer port, String user, String password, String prefix, Long ttl, StoreType storeType) {
        String finalHost = ensureNotBlank(host, "host");
        int finalPort = ensureNotNull(port, "port");
        // 核心修改：区分「用户名+密码」和「仅密码」两种认证方式
        if (user != null && !user.trim().isEmpty()) {
            String finalUser = ensureNotBlank(user, "user");
            String finalPassword = ensureNotBlank(password, "password");
            JedisClientConfig jedisClientConfig = DefaultJedisClientConfig.builder()
                    .user(finalUser)
                    .password(finalPassword)
                    .build();
            this.client = new UnifiedJedis(new HostAndPort(finalHost, finalPort), jedisClientConfig);
        } else if (password != null && !password.trim().isEmpty()) {
            // 无用户名但有密码：Redis <6.0 仅密码认证（单参数）
            String finalPassword = ensureNotBlank(password, "password");
            JedisClientConfig jedisClientConfig = DefaultJedisClientConfig.builder()
                    .user(null)
                    .password(finalPassword)
                    .build();
            this.client = new UnifiedJedis(new HostAndPort(finalHost, finalPort), jedisClientConfig);
        } else {
            this.client = new UnifiedJedis(new HostAndPort(finalHost, finalPort));
        }
        this.keyPrefix = ensureNotNull(prefix, "prefix");
        this.ttl = ensureNotNull(ttl, "ttl");
        this.redisOperations =
                RedisOperationsFactory.createRedisOperations(ensureNotNull(storeType, "storeType"), client);
    }

    /**
     * Creates a new builder instance for constructing a CustomRedisChatMemoryStore.
     *
     * @return A new Builder instance
     */
    public static CustomRedisChatMemoryStore.Builder builder() {
        return new CustomRedisChatMemoryStore.Builder();
    }

    /**
     * Retrieves all chat messages associated with the given memory ID.
     *
     * @param memoryId The identifier for the memory to retrieve
     * @return List of chat messages or an empty list if no messages found
     */
    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return redisOperations.getMessages(toRedisKey(memoryId));
    }

    /**
     * Updates the messages associated with the given memory ID.
     * If TTL is set, the keys will automatically expire after the specified duration.
     *
     * @param memoryId The identifier for the memory to update
     * @param messages The list of messages to store
     * @throws RedisChatMemoryStoreException If the Redis operation fails
     */
    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String json = ChatMessageSerializer.messagesToJson(ensureNotEmpty(messages, "messages"));
        redisOperations.updateMessages(toRedisKey(memoryId), json, ttl);
    }

    /**
     * Deletes all messages associated with the given memory ID.
     *
     * @param memoryId The identifier for the memory to delete
     */
    @Override
    public void deleteMessages(Object memoryId) {
        redisOperations.deleteMessages(toRedisKey(memoryId));
    }

    /**
     * Converts a memory ID object to a string representation.
     *
     * @param memoryId The memory ID to convert
     * @return String representation of the memory ID
     * @throws IllegalArgumentException If memoryId is null or empty
     */
    private String toMemoryIdString(Object memoryId) {
        boolean isNullOrEmpty = memoryId == null || memoryId.toString().trim().isEmpty();
        if (isNullOrEmpty) {
            throw new IllegalArgumentException("memoryId cannot be null or empty");
        }
        return memoryId.toString();
    }

    /**
     * Generates a Redis key for the given memory ID by applying the configured prefix.
     *
     * @param memoryId The memory ID to generate a key for
     * @return The Redis key string
     */
    private String toRedisKey(Object memoryId) {
        return keyPrefix + toMemoryIdString(memoryId);
    }

    /**
     * Builder for creating CustomRedisChatMemoryStore instances with fluent API.
     */
    public static class Builder {

        private String host;
        private Integer port;
        private String user;
        private String password;
        private Long ttl = 0L;
        private String prefix = "";
        private StoreType storeType = StoreType.JSON;

        /**
         * Sets the Redis host.
         *
         * @param host The Redis server hostname or IP address
         * @return This builder for method chaining
         */
        public CustomRedisChatMemoryStore.Builder host(String host) {
            this.host = host;
            return this;
        }

        /**
         * Sets the Redis port.
         *
         * @param port The Redis server port
         * @return This builder for method chaining
         */
        public CustomRedisChatMemoryStore.Builder port(Integer port) {
            this.port = port;
            return this;
        }

        /**
         * Sets the Redis user for authentication.
         *
         * @param user The Redis username
         * @return This builder for method chaining
         */
        public CustomRedisChatMemoryStore.Builder user(String user) {
            this.user = user;
            return this;
        }

        /**
         * Sets the Redis password for authentication.
         *
         * @param password The Redis password
         * @return This builder for method chaining
         */
        public CustomRedisChatMemoryStore.Builder password(String password) {
            this.password = password;
            return this;
        }

        /**
         * Sets the Time-To-Live (TTL) value for the Redis keys.
         * This value determines how long the keys will persist in Redis before being automatically deleted.
         *
         * @param ttl The TTL value in seconds. A value of 0 or less means the keys will not expire.
         * @return The Builder instance for method chaining.
         */
        public CustomRedisChatMemoryStore.Builder ttl(Long ttl) {
            this.ttl = ttl;
            return this;
        }

        /**
         * Sets the prefix to be used for Redis keys.
         * This prefix is prepended to all keys stored in Redis, allowing for better organization or namespacing.
         * Usually would end with a colon. ex "chat:"
         *
         * @param prefix The prefix string to be added to Redis keys.
         * @return The Builder instance for method chaining.
         */
        public CustomRedisChatMemoryStore.Builder prefix(String prefix) {
            this.prefix = prefix;
            return this;
        }

        /**
         * Sets the type of data you want to save.
         * This parameter is used to configure the data structure in which the message is saved to redis, and the RedisJson type is used by default.
         * It can also be set to the redis native String type.
         *
         * <p><b>NOTE: default to RedisJson</b></p>
         *
         * @param storeType The data structure used to save the data.
         * @return The Builder instance for method chaining.
         */
        public CustomRedisChatMemoryStore.Builder storeType(StoreType storeType) {
            this.storeType = storeType;
            return this;
        }

        /**
         * Builds a new CustomRedisChatMemoryStore instance with the configured parameters.
         *
         * @return A new CustomRedisChatMemoryStore instance
         */
        public CustomRedisChatMemoryStore build() {
            return new CustomRedisChatMemoryStore(host, port, user, password, prefix, ttl, storeType);
        }
    }
}