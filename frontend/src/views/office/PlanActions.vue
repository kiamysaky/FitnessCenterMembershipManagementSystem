<script setup lang="ts">
import { plansApi } from '@/api/cards'
import type { CardPlanVO } from '@/types/responses'
import { runAction } from '@/utils/forms'

const props = defineProps<{ plan: CardPlanVO }>()
const emit = defineEmits<{ edit: [plan: CardPlanVO]; changed: [] }>()

function toggleSale() {
  const { id, planCode, planName, cardType, price, durationDays, totalTimes, initialBalance, description, status } = props.plan
  const selling = status === 'ON_SALE'
  const verb = selling ? '下架' : '上架'
  void runAction(async () => {
    // DELETE 会永久删除未发卡套餐，单独上下架只更新销售状态。
    await plansApi.update(id, {
      planCode, planName, cardType, price, durationDays, totalTimes, initialBalance,
      description: description ?? '', status: selling ? 'OFF_SALE' : 'ON_SALE',
    })
    emit('changed')
  }, {
    confirm: '确认' + verb + '「' + planName + '」？' + (selling ? '下架后不可用于开卡或续费。' : ''),
    success: '套餐已' + verb,
  })
}

function remove() {
  const { id, planName } = props.plan
  void runAction(async () => {
    await plansApi.remove(id)
    emit('changed')
  }, {
    confirm: '确认删除「' + planName + '」？未发卡的套餐将永久删除，已发卡的套餐仅下架并保留记录。',
    success: '已处理删除请求，已发卡的套餐保留为下架状态',
  })
}
</script>

<template>
  <el-button type="primary" text @click="emit('edit', plan)">编辑</el-button>
  <el-button type="primary" text @click="toggleSale">{{ plan.status === 'ON_SALE' ? '下架' : '上架' }}</el-button>
  <el-button type="danger" text @click="remove">删除</el-button>
</template>
