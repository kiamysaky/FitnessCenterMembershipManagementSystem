<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Clock, Location, OfficeBuilding, Phone, Refresh } from '@element-plus/icons-vue'
import { storesApi } from '@/api/stores'
import M3ConnectedGroup from '@/components/m3/M3ConnectedGroup.vue'
import M3ShapeBadge from '@/components/m3/M3ShapeBadge.vue'
import M3WavyProgress from '@/components/m3/M3WavyProgress.vue'
import PageHeading from '@/components/PageHeading.vue'
import PagePager from '@/components/PagePager.vue'
import { equipmentStatuses, storeStatuses, type EquipmentStatus } from '@/types/enums'
import type { EquipmentStatusRequest } from '@/types/requests'
import type { EquipmentVO } from '@/types/responses'
import { timestamp } from '@/utils/format'
import { choices, openForm, runAction } from '@/utils/forms'
import { useLocalPage, useQuery } from '@/utils/query'
import OfficeRecords from './OfficeRecords.vue'
import { statusOptions } from './filters'

const { data: stores, loading: storesLoading, failed: storesFailed, reload: reloadStores } = useQuery(storesApi.list)
const storeId = ref<number>()
const currentStore = computed(() => stores.value?.find(store => store.id === storeId.value))
const zones = ref<string[]>([])
const zoneName = ref('')
const status = ref<EquipmentStatus | ''>('')
const statuses = statusOptions(equipmentStatuses)
const tagTypes = { AVAILABLE: 'success', IN_USE: 'warning', MAINTENANCE: 'danger' } as const
const savingId = ref<number>()

const { data: overview, loading, failed, reload } = useQuery(async () => {
  if (storeId.value == null) return
  return storesApi.equipments(storeId.value, { zoneName: zoneName.value, status: status.value || undefined })
}, false)
const rows = computed(() => overview.value?.equipments ?? [])
const { page, pageSize, visible } = useLocalPage(rows, 12)

function selectStore(id?: number) {
  if (storeId.value === id) return
  storeId.value = id
  zones.value = []
  zoneName.value = ''
  status.value = ''
}

watch(stores, list => {
  if (!currentStore.value) selectStore(list?.[0]?.id)
})
watch([storeId, zoneName, status], () => {
  page.value = 1
  void reload()
})
// 仅用当前门店全量明细更新分区，避免筛选结果覆盖其他分区。
watch(overview, result => {
  if (result && result.store.id === storeId.value && !zoneName.value && !status.value) {
    zones.value = [...new Set(result.equipments.map(row => row.zoneName))]
  }
})

function refresh() {
  return Promise.all([reloadStores(), reload()])
}

async function save(row: EquipmentVO, body: EquipmentStatusRequest) {
  savingId.value = row.id
  try {
    await storesApi.updateEquipmentStatus(row.id, body)
    await refresh()
  } finally {
    savingId.value = undefined
  }
}

function toggle(row: EquipmentVO) {
  const next = row.status === 'AVAILABLE' ? 'IN_USE' : 'AVAILABLE'
  // 快捷切换只提交状态，保留已有备注。
  void runAction(() => save(row, { status: next }), { success: row.equipmentName + '已设为' + equipmentStatuses[next] })
}

function edit(row: EquipmentVO) {
  const remark = row.remark ?? ''
  openForm<EquipmentStatusRequest>({
    title: '编辑状态与备注 · ' + row.equipmentName + '（' + row.equipmentCode + '）',
    initial: { status: row.status, remark },
    fields: [
      { name: 'status', label: '设备状态', type: 'select', required: true, options: choices(equipmentStatuses), span: true },
      { name: 'remark', label: '备注', type: 'textarea', maxLength: 200, placeholder: '可填写维护原因或使用说明' },
    ],
    validate: body => body.status === row.status && body.remark === remark ? '请先修改状态或备注' : undefined,
    submit: body => save(row, body.remark === remark ? { status: body.status } : body),
    success: '设备信息已更新',
  })
}
</script>

<template>
  <PageHeading title="门店与设备" eyebrow="Stores &amp; equipment" description="查看各门店实时在场与器械占用率，一键切换设备空闲、使用中或维护状态">
    <template #actions>
      <el-button :icon="Refresh" :loading="storesLoading || loading" :disabled="savingId != null" @click="refresh">刷新</el-button>
    </template>
  </PageHeading>
  <OfficeRecords :loading="storesLoading && !stores?.length" :failed="storesFailed" :empty="!stores?.length" empty-text="暂无门店" @retry="refresh">
    <div class="card-grid stores" role="group" aria-label="选择门店">
      <button v-for="store in stores" :key="store.id" type="button" class="office-tile store"
        :aria-pressed="store.id === storeId" @click="selectStore(store.id)">
        <span class="split">
          <span class="office-label">
            <M3ShapeBadge :shape="store.id === storeId ? 'Cookie6Sided' : 'Squircle'"
              :variant="store.id === storeId ? 'primary' : 'tonal'" aria-hidden="true"><OfficeBuilding /></M3ShapeBadge>
            <span><strong>{{ store.storeName }}</strong><small>{{ store.storeCode }}</small></span>
          </span>
          <el-tag :type="store.status === 'OPEN' ? 'success' : 'info'">{{ storeStatuses[store.status] }}</el-tag>
        </span>
        <span class="contact muted">
          <span class="office-label"><Location />{{ store.address }}</span>
          <span class="page-actions">
            <span class="office-label"><Clock />{{ store.businessHours }}</span>
            <span class="office-label"><Phone />{{ store.phone || '暂无电话' }}</span>
          </span>
        </span>
        <span class="split occupancy">
          <span>实时在场 <strong>{{ store.currentInGymCount }}</strong> / {{ store.maxCapacity }} 人</span>
          <span>设备占用率 <strong>{{ store.occupancyRate }}%</strong></span>
        </span>
        <M3WavyProgress :value="store.occupancyRate" :aria-label="store.storeName + '设备占用率'" />
        <span class="counts">
          <span><small>设备总数</small><strong>{{ store.totalEquipments }}</strong></span>
          <span><small>空闲</small><strong>{{ store.availableEquipments }}</strong></span>
          <span><small>使用中</small><strong>{{ store.inUseEquipments }}</strong></span>
          <span><small>维护中</small><strong>{{ store.maintenanceEquipments }}</strong></span>
        </span>
      </button>
    </div>
    <section v-if="currentStore" class="section-card office-panel stack-gap">
      <div class="toolbar split">
        <h2 class="section-title">{{ currentStore.storeName }} · 设备明细</h2>
        <div v-if="zones.length" class="page-actions filters">
          <el-select v-model="zoneName" aria-label="设备分区" class="compact" :empty-values="[null, undefined]">
            <el-option value="" label="全部分区" />
            <el-option v-for="zone in zones" :key="zone" :value="zone" :label="zone" />
          </el-select>
          <M3ConnectedGroup v-model="status" :options="statuses" aria-label="设备状态" />
        </div>
      </div>
      <OfficeRecords :loading="loading" :failed="failed" :empty="!rows.length"
        :empty-text="zoneName || status ? '暂无匹配设备' : '该门店暂无设备'" @retry="reload">
        <div class="office-grid">
          <article v-for="row in visible" :key="row.id" class="office-tile equipment">
            <header class="split">
              <h3>{{ row.equipmentName }}</h3>
              <el-tag :type="tagTypes[row.status]">{{ equipmentStatuses[row.status] }}</el-tag>
            </header>
            <div class="office-label"><span class="zone">{{ row.zoneName }}</span><span class="muted">{{ row.equipmentCode }}</span></div>
            <p>{{ row.remark || '暂无备注' }}</p>
            <small>最近更新 <time :datetime="row.updatedAt">{{ timestamp(row.updatedAt) }}</time></small>
            <footer class="page-actions">
              <el-button :loading="savingId === row.id" :disabled="savingId != null" @click="toggle(row)">
                {{ row.status === 'AVAILABLE' ? '设为使用中' : '恢复空闲' }}
              </el-button>
              <el-button text type="primary" :disabled="savingId != null" @click="edit(row)">编辑状态与备注</el-button>
            </footer>
          </article>
        </div>
      </OfficeRecords>
      <PagePager v-if="!failed && !loading" v-model="page" :total="rows.length" :page-size="pageSize" />
    </section>
  </OfficeRecords>
</template>

<style scoped>
.stores { grid-template-columns: repeat(auto-fit, minmax(min(336px, 100%), 1fr)) }
.store {
  border: 2px solid transparent;
  background: var(--panel);
  padding: clamp(16px, 1.7vw, 26px);
  color: var(--ink);
  text-align: start;
  cursor: pointer;
  font-variant-numeric: tabular-nums;
  transition: background-color var(--effects-fast), border-color var(--effects-fast), transform var(--spatial-fast);
}
.store:hover { background-color: var(--md-sys-color-surface-container-low) }
.store:active { transform: scale(.99) }
.store[aria-pressed="true"] {
  border-color: var(--md-sys-color-primary);
  background-color: color-mix(in srgb, var(--md-sys-color-primary-container) 36%, var(--panel));
}
.store strong, .equipment h3 { font: var(--md-sys-typescale-title-medium-emphasized) }
.contact { display: grid; gap: 6px }
.contact svg { width: 16px; height: 16px; flex: none }
.occupancy { margin-top: auto; margin-bottom: -8px }
.occupancy strong { color: var(--md-sys-color-primary); font: var(--md-sys-typescale-title-large-emphasized) }
.counts { display: grid; grid-template-columns: repeat(4, 1fr); text-align: center }
.counts > span + span { border-inline-start: 1px solid var(--line) }
.filters { justify-content: flex-end }
.equipment { gap: 10px }
.equipment p { flex-grow: 1 }
.zone { color: var(--md-sys-color-primary); font: var(--md-sys-typescale-label-large-emphasized) }
@container (width < 520px) {
  .filters .connected { width: 100% }
  .filters :deep(.connected button) { padding-inline: 6px }
}
</style>
