import type { EquipmentFilter, EquipmentStatusRequest } from '@/types/requests'
import type { EquipmentVO, StoreEquipmentOverviewVO, StoreVO } from '@/types/responses'
import { get, patch } from '@/utils/request'

export const storesApi = {
  list: () => get<StoreVO[]>('/stores'),
  equipments: (storeId: number, query?: EquipmentFilter) => {
    const params: EquipmentFilter = {}
    const zoneName = query?.zoneName?.trim()
    if (zoneName) params.zoneName = zoneName
    if (query?.status) params.status = query.status
    return get<StoreEquipmentOverviewVO>(`/stores/${storeId}/equipments`, params)
  },
  updateEquipmentStatus: (equipmentId: number, body: EquipmentStatusRequest) =>
    patch<EquipmentVO>(`/equipments/${equipmentId}/status`, body),
}
