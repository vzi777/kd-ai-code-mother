/**
 * 对话历史消息类型枚举
 */
export enum ChatHistoryMessageTypeEnum {
  USER = 'user',
  AI = 'ai',
  TOOL_EXECUTION_REQUEST = 'toolExecutionRequest',
  TOOL_EXECUTION_RESULT = 'toolExecutionResult',
}

/**
 * 对话历史消息类型配置
 */
export const CHAT_HISTORY_MESSAGE_TYPE_CONFIG = {
  [ChatHistoryMessageTypeEnum.USER]: {
    label: '用户',
    value: ChatHistoryMessageTypeEnum.USER,
  },
  [ChatHistoryMessageTypeEnum.AI]: {
    label: 'AI',
    value: ChatHistoryMessageTypeEnum.AI,
  },
  [ChatHistoryMessageTypeEnum.TOOL_EXECUTION_REQUEST]: {
    label: '工具调用请求',
    value: ChatHistoryMessageTypeEnum.TOOL_EXECUTION_REQUEST,
  },
  [ChatHistoryMessageTypeEnum.TOOL_EXECUTION_RESULT]: {
    label: '工具调用结果',
    value: ChatHistoryMessageTypeEnum.TOOL_EXECUTION_RESULT,
  },
}

/**
 * 对话历史消息类型选项（用于下拉选择）
 */
export const CHAT_HISTORY_MESSAGE_TYPE_OPTIONS = Object.values(
  CHAT_HISTORY_MESSAGE_TYPE_CONFIG,
).map((config) => ({
  label: config.label,
  value: config.value,
}))

/**
 * 格式化对话历史消息类型
 * @param type 对话历史消息类型
 * @returns 格式化后的类型描述
 */
export const formatCodeGenType = (type: string | undefined): string => {
  if (!type) return '未知类型'

  const config = CHAT_HISTORY_MESSAGE_TYPE_CONFIG[type as ChatHistoryMessageTypeEnum]
  return config ? config.label : type
}

/**
 * 获取所有对话历史消息类型
 */
export const getAllCodeGenTypes = () => {
  return Object.values(ChatHistoryMessageTypeEnum)
}

/**
 * 检查是否为有效的对话历史消息类型
 * @param type 待检查的类型
 */
export const isValidCodeGenType = (type: string): type is ChatHistoryMessageTypeEnum => {
  return Object.values(ChatHistoryMessageTypeEnum).includes(type as ChatHistoryMessageTypeEnum)
}
