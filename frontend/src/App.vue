<script setup lang="ts">
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import ActionDialog from '@/components/ActionDialog.vue'
import { onBeforeUnmount } from 'vue'

// 仅触控主输入设备启用移动端热区，桌面窄窗仍保留全部工具。
const mobile = window.matchMedia('(pointer: coarse) and (hover: none)')
function syncPlatform() {
  document.documentElement.classList.toggle('platform-mobile', mobile.matches)
}
syncPlatform()
mobile.addEventListener('change', syncPlatform)
onBeforeUnmount(() => mobile.removeEventListener('change', syncPlatform))
</script>

<template>
  <el-config-provider :locale="zhCn">
    <RouterView />
    <ActionDialog />
  </el-config-provider>
</template>
