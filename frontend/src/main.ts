import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  ElAlert, ElBadge, ElButton, ElCheckbox, ElConfigProvider, ElDialog, ElDrawer, ElDropdown,
  ElDropdownItem, ElDropdownMenu, ElEmpty, ElForm, ElFormItem, ElInput, ElInputNumber,
  ElLoading, ElOption, ElPagination, ElRate, ElSelect, ElSwitch, ElTabPane,
  ElTable, ElTableColumn, ElTabs, ElTag,
} from 'element-plus'
import 'element-plus/dist/index.css'
import '@/assets/styles.css'
import App from './App.vue'
import { createAppRouter } from '@/router'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(ElLoading)
for (const component of [
  ElAlert, ElBadge, ElButton, ElCheckbox, ElConfigProvider, ElDialog, ElDrawer, ElDropdown,
  ElDropdownItem, ElDropdownMenu, ElEmpty, ElForm, ElFormItem, ElInput, ElInputNumber,
  ElOption, ElPagination, ElRate, ElSelect, ElSwitch, ElTabPane, ElTable, ElTableColumn, ElTabs, ElTag,
]) app.component(component.name!, component)

app.use(createAppRouter(pinia))
app.mount('#app')
