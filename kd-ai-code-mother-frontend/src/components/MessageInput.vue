<script setup lang="ts">
import { ref, computed } from 'vue'
import { message } from 'ant-design-vue'
import {
  ArrowUpOutlined,
  SendOutlined,
  PaperClipOutlined,
  CloseOutlined,
} from '@ant-design/icons-vue'
import mammoth from 'mammoth'

// Props 定义
interface Props {
  modelValue?: string
  placeholder?: string
  disabled?: boolean
  loading?: boolean
  maxlength?: number
  minRows?: number
  showTooltip?: boolean
  tooltipTitle?: string
  buttonSize?: 'small' | 'middle' | 'large'
  // 按钮图标类型: 'arrow' 用于首页, 'send' 用于聊天页
  buttonIcon?: 'arrow' | 'send'
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  placeholder: '请输入内容',
  disabled: false,
  loading: false,
  maxlength: 1000,
  minRows: 4,
  showTooltip: false,
  tooltipTitle: '',
  buttonSize: 'middle',
  buttonIcon: 'send',
})

// Emits 定义
const emit = defineEmits<{
  (e: 'submit', content: string): void
  (e: 'update:modelValue', value: string): void
}>()

// 用户输入内容
const inputValue = computed({
  get: () => props.modelValue,
  set: (value: string) => emit('update:modelValue', value),
})

// 上传的文件信息
interface UploadedFile {
  name: string
  content: string
  type: string
}

const uploadedFile = ref<UploadedFile | null>(null)

// 是否正在解析文件
const parsing = ref(false)

// 文件输入框引用
const fileInputRef = ref<HTMLInputElement | null>(null)

// 支持的文件类型
const acceptedFileTypes = '.txt,.md,.docx'

// 是否可以提交
const canSubmit = computed(() => {
  return (inputValue.value.trim() || uploadedFile.value) && !props.disabled && !props.loading
})

// 触发文件选择
const triggerFileUpload = () => {
  fileInputRef.value?.click()
}

// 处理文件选择
const handleFileChange = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return

  // 验证文件类型
  const fileName = file.name.toLowerCase()
  const isValidType =
    fileName.endsWith('.txt') || fileName.endsWith('.md') || fileName.endsWith('.docx')

  if (!isValidType) {
    message.error('只支持上传 txt、md、docx 格式的文件')
    target.value = ''
    return
  }

  // 验证文件大小（限制 5MB）
  const maxSize = 5 * 1024 * 1024
  if (file.size > maxSize) {
    message.error('文件大小不能超过 5MB')
    target.value = ''
    return
  }

  parsing.value = true
  try {
    let content = ''

    if (fileName.endsWith('.docx')) {
      // 使用 mammoth 解析 docx 文件
      content = await parseDocx(file)
    } else {
      // txt 和 md 文件直接读取文本
      content = await readTextFile(file)
    }

    if (content.trim()) {
      uploadedFile.value = {
        name: file.name,
        content: content.trim(),
        type: fileName.endsWith('.docx') ? 'docx' : fileName.endsWith('.md') ? 'md' : 'txt',
      }
      message.success(`文件 "${file.name}" 上传成功`)
    } else {
      message.warning('文件内容为空')
    }
  } catch (error) {
    console.error('解析文件失败:', error)
    message.error('文件解析失败，请重试')
  } finally {
    parsing.value = false
    target.value = ''
  }
}

// 读取文本文件
const readTextFile = (file: File): Promise<string> => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = (e) => {
      resolve(e.target?.result as string)
    }
    reader.onerror = (e) => {
      reject(e)
    }
    reader.readAsText(file, 'UTF-8')
  })
}

// 解析 docx 文件
const parseDocx = async (file: File): Promise<string> => {
  const arrayBuffer = await file.arrayBuffer()
  const result = await mammoth.extractRawText({ arrayBuffer })
  return result.value
}

// 移除上传的文件
const removeFile = () => {
  uploadedFile.value = null
}

// 提交消息
const handleSubmit = () => {
  if (!canSubmit.value) return

  let finalContent = inputValue.value.trim()

  // 如果有上传的文件，将文件内容拼接到提示词中
  if (uploadedFile.value) {
    const fileInfo = `\n\n【附件内容 - ${uploadedFile.value.name}】\n${uploadedFile.value.content}`
    finalContent = finalContent ? finalContent + fileInfo : uploadedFile.value.content
  }

  if (finalContent) {
    emit('submit', finalContent)
    // 清空输入
    emit('update:modelValue', '')
    uploadedFile.value = null
  }
}

// 处理键盘事件（按 Enter 提交，Shift+Enter 换行）
const handleKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    handleSubmit()
  }
}
</script>

<template>
  <div class="message-input-container">
    <div class="input-wrapper">
      <!-- 隐藏的文件输入 -->
      <input
        ref="fileInputRef"
        type="file"
        :accept="acceptedFileTypes"
        style="display: none"
        @change="handleFileChange"
      />

      <!-- 文件上传预览 -->
      <div v-if="uploadedFile" class="file-preview">
        <div class="file-info">
          <PaperClipOutlined />
          <span class="file-name">{{ uploadedFile.name }}</span>
        </div>
        <a-button type="text" size="small" @click="removeFile" :disabled="loading">
          <template #icon>
            <CloseOutlined />
          </template>
        </a-button>
      </div>

      <!-- 输入框包装 -->
      <a-tooltip v-if="showTooltip" :title="tooltipTitle" placement="top">
        <a-textarea
          v-model:value="inputValue"
          :placeholder="placeholder"
          :autosize="{ minRows: minRows }"
          :maxlength="maxlength"
          :disabled="disabled || loading"
          @keydown="handleKeydown"
        />
      </a-tooltip>
      <a-textarea
        v-else
        v-model:value="inputValue"
        :placeholder="placeholder"
        :autosize="{ minRows: minRows }"
        :maxlength="maxlength"
        :disabled="disabled || loading"
        @keydown="handleKeydown"
      />

      <div class="buttons">
        <!-- 左侧文件上传按钮 -->
        <div class="input-actions-left">
          <a-tooltip title="上传文件（支持 txt、md、docx）">
            <a-button
              type="text"
              :loading="parsing"
              :disabled="disabled || loading"
              @click="triggerFileUpload"
              class="upload-btn"
            >
              <template #icon>
                <PaperClipOutlined />
              </template>
            </a-button>
          </a-tooltip>
        </div>

        <!-- 右侧发送按钮 -->
        <div class="input-actions-right">
          <a-button
            type="primary"
            :size="buttonSize"
            :loading="loading"
            :disabled="disabled || !canSubmit"
            @click="handleSubmit"
          >
            <template #icon>
              <ArrowUpOutlined v-if="buttonIcon === 'arrow'" />
              <SendOutlined v-else />
            </template>
          </a-button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.message-input-container {
  position: relative;
  border-radius: 25px;
  border: none;
  font-size: 16px;
  padding: 10px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px);
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.message-input-container:hover {
  background: rgba(255, 255, 255, 1);
  box-shadow: 0 15px 50px rgba(0, 0, 0, 0.3);
  transform: translateY(-1px);
}

.input-wrapper {
  position: relative;
}

.input-wrapper :deep(.ant-input) {
  border: none;
  font-size: 16px;
}

.input-wrapper :deep(.ant-input:focus) {
  border: none;
  box-shadow: none;
}

.file-preview {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  margin-bottom: 8px;
  background: #f5f7fa;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #606266;
  overflow: hidden;
}

.file-name {
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
}

.buttons {
  height: 55px;
  padding: 10px 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.input-actions-left {
}

.input-actions-right {
}

.upload-btn {
  color: #909399;
}

.upload-btn:hover {
  color: #1890ff;
}
</style>
