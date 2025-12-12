package com.kd.aicodemother.model.enums;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

/**
 * 应用对话状态枚举
 *
 * @author kd
 */
@Getter
public enum AppChatStatusEnum {

    GENERATING("生成中", "generating"),
    IDLE("空闲", "idle");

    private final String text;
    private final String value;

    AppChatStatusEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value 枚举值的value
     * @return 枚举值
     */
    public static AppChatStatusEnum getEnumByValue(String value) {
        if (ObjUtil.isEmpty(value)) {
            return null;
        }
        for (AppChatStatusEnum anEnum : AppChatStatusEnum.values()) {
            if (anEnum.value.equals(value)) {
                return anEnum;
            }
        }
        return null;
    }
}
