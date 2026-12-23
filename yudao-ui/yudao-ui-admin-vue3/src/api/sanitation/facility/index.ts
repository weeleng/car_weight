import request from '@/config/axios'
export interface Facility {
  id: string
  projectId: string
  facilityCode: string
  facilityName: string
  facilityType: number
  operatorName: string
  wasteMask: number
  address: string
  contactName?: string
  contactPhone?: string
  receivingHours?: string
  longitude?: string
  latitude?: string
  remark?: string
  status: number
  version: number
}
export interface FacilityInput {
  id?: string
  projectId: string
  expectedVersion?: number
  code: string
  name: string
  type: number
  operator: string
  mask: number
  address: string
  contactName?: string
  contactPhone?: string
  receivingHours?: string
  longitude?: string
  latitude?: string
  remark?: string
  status: number
}
const prefix = '/sanitation/facility'
type FacilityPage = { list: Facility[]; total: number }
export const FacilityApi = {
  page: (params: {
    pageNo: number
    pageSize: number
    projectId?: string
    status?: number
    name?: string
  }) => request.get<FacilityPage>({ url: prefix + '/page', params }),
  options: (projectId: string) =>
    request.get<FacilityPage>({
      url: prefix + '/options',
      params: { projectId, pageNo: 1, pageSize: 100 }
    }),
  save: (data: FacilityInput) =>
    request.post<string>({ url: prefix + (data.id ? '/update' : '/create'), data })
}
