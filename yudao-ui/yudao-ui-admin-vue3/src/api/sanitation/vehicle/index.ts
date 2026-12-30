import request from '@/config/axios'

export type Command = 'create' | 'update' | 'assign'
export type ArchiveRow = Record<string, string | number | null | undefined> & {
  id: string | number
}
export type ArchiveFields = Record<string, string | number | undefined>
type ArchivePage = { list: ArchiveRow[]; total: number }

export interface VehicleSearchOption {
  id: string | number
  vehicleCode: string | null
  plateNumber: string | null
  projectId: string | number
  projectName: string | null
  wasteType: string | null
  status: number | null
}

const prefix = '/sanitation/vehicle'

export const ArchiveApi = {
  page: (params: ArchiveFields, history = false) =>
    request.get<ArchivePage>({
      url: history ? prefix + '/history-page' : prefix + '/page',
      params
    }),
  search: (keyword: string, projectId?: string) =>
    request.get<VehicleSearchOption[]>({
      url: prefix + '/search',
      params: { keyword, projectId: projectId || undefined }
    }),
  historySearch: (keyword: string, projectId?: string) =>
    request.get<VehicleSearchOption[]>({
      url: prefix + '/history-search',
      params: { keyword, projectId: projectId || undefined }
    }),
  save: (command: Command, data: ArchiveFields) =>
    command === ('update' as Command)
      ? request.put({ url: prefix + '/' + command, data })
      : request.post({ url: prefix + '/' + command, data })
}
