<template>
  <Codemirror
    v-model="codeContent"
    :style="{ height: '100%' }"
    :autofocus="true"
    :tab-size="2"
    :disabled="readOnly"
    :extensions="cmExtensions"
  />
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Codemirror } from 'vue-codemirror'
import { html } from '@codemirror/lang-html'
import { css } from '@codemirror/lang-css'
import { javascript } from '@codemirror/lang-javascript'
import { vue } from '@codemirror/lang-vue'
import { json } from '@codemirror/lang-json'
import { oneDark } from '@codemirror/theme-one-dark'
import { basicSetup } from 'codemirror'
import type { LanguageSupport } from '@codemirror/language'

// 使用 defineProps 接收 props
const props = defineProps({
  codeContent: {
    type: String,
    default: '',
  },
  language: {
    type: String,
    default: 'javascript',
  },
  readOnly: {
    type: Boolean,
    default: true,
  },
  lineNumbers: {
    type: Boolean,
    default: true,
  },
})

// 响应式数据
const codeContent = ref(props.codeContent)

// 语言扩展映射
const languageExtensions: Record<string, () => LanguageSupport> = {
  html: () => html(),
  css: () => css(),
  javascript: () => javascript(),
  vue: () => vue(),
  json: () => json(),
  ts: () => javascript(),
  typescript: () => javascript(),
  tsx: () => javascript(),
}

// 获取当前语言扩展
const currentLanguageExtension = computed(() => {
  let getExtension = languageExtensions[props.language] || (() => javascript())
  return getExtension()
})

const cmExtensions = computed(() => {
  return [basicSetup, currentLanguageExtension.value, oneDark]
})

// 监听 props 变化
watch(
  () => props.codeContent,
  (newVal) => {
    if (newVal !== codeContent.value) {
      codeContent.value = newVal
    }
  },
  { immediate: true },
)
</script>

<style scoped>
:deep(.cm-editor) {
  padding: 10px;
}
</style>
