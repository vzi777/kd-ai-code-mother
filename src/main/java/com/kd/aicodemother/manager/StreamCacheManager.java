package com.kd.aicodemother.manager;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 流式输出缓存管理器
 * 专门用于管理 SSE 流式输出的 Redis 缓存
 *
 * @author kd
 */
@Slf4j
@Component
public class StreamCacheManager {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 缓存过期时间（1小时）
     */
    private static final long CACHE_TTL = 3600;

    /**
     * 流内容块的 Redis Key 前缀
     */
    private static final String STREAM_CHUNKS_PREFIX = "sse:stream:";

    /**
     * 流状态的 Redis Key 前缀
     */
    private static final String STREAM_STATUS_PREFIX = "sse:status:";

    /**
     * 追加流内容块到 Redis List
     *
     * @param appId 应用ID
     * @param chunk 内容块
     */
    public void appendChunk(Long appId, String chunk) {
        String key = STREAM_CHUNKS_PREFIX + appId;
        stringRedisTemplate.opsForList().rightPush(key, chunk);
        // 设置过期时间
        stringRedisTemplate.expire(key, CACHE_TTL, TimeUnit.SECONDS);
    }

    /**
     * 读取流内容块（区间读取）
     *
     * @param appId 应用ID
     * @param start 起始索引（包含）
     * @param end   结束索引（包含，-1 表示到末尾）
     * @return 内容块列表
     */
    public List<String> readChunks(Long appId, long start, long end) {
        String key = STREAM_CHUNKS_PREFIX + appId;
        return stringRedisTemplate.opsForList().range(key, start, end);
    }

    /**
     * 获取流内容块数量
     *
     * @param appId 应用ID
     * @return 内容块数量
     */
    public long getChunkCount(Long appId) {
        String key = STREAM_CHUNKS_PREFIX + appId;
        Long size = stringRedisTemplate.opsForList().size(key);
        return size != null ? size : 0L;
    }

    /**
     * 设置流状态
     *
     * @param appId  应用ID
     * @param status 状态（running/completed/error）
     */
    public void setStatus(Long appId, String status) {
        String key = STREAM_STATUS_PREFIX + appId;
        stringRedisTemplate.opsForValue().set(key, status, CACHE_TTL, TimeUnit.SECONDS);
    }

    /**
     * 获取流状态
     *
     * @param appId 应用ID
     * @return 状态字符串
     */
    public String getStatus(Long appId) {
        String key = STREAM_STATUS_PREFIX + appId;
        return stringRedisTemplate.opsForValue().get(key);
    }

    /**
     * 清除应用的流缓存
     *
     * @param appId 应用ID
     */
    public void clearCache(Long appId) {
        String chunksKey = STREAM_CHUNKS_PREFIX + appId;
        String statusKey = STREAM_STATUS_PREFIX + appId;
        stringRedisTemplate.delete(chunksKey);
        stringRedisTemplate.delete(statusKey);
    }
}
