package com.kd.aicodemother.ratelimiter.enums;

/**
 * 限流类型枚举类
 *
 * @author kd
 */
public enum RateLimitType {

    /**
     * 接口级别限流
     */
    API,

    /**
     * 用户级别限流
     */
    USER,

    /**
     * IP级别限流
     */
    IP
}