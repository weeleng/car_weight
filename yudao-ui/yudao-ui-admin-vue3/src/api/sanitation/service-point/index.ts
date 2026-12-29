import request from '@/config/axios'

export type Command = 'create' | 'update'
export type ArchiveRow = Record<string, string | number | null | undefined> & {
  id: string | number
}
export type ArchiveFields = Record<string, string | number | undefined>
type ArchivePage = { list: ArchiveRow[]; total: number }

export interface ServicePointSearchOption {
  id: string | number
  pointCode: string
  pointName: string
  projectId: string | number
  projectName: string
  producerId: string | number
  producerName: string
  status: number
}

const prefix = '/sanitation/service-point'

export const ArchiveApi = {
  page: (params: ArchiveFields) => request.get<ArchivePage>({ url: prefix + '/page', params }),
  search: (keyword: string, projectId?: string, producerId?: string) =>
    request.get<ServicePointSearchOption[]>({
      url: prefix + '/search',
      params: {
        keyword,
        projectId: projectId || undefined,
        producerId: producerId || undefined
      }
    }),
  save: (command: Command, data: ArchiveFields) =>
    command === ('update' as Command)
      ? request.put({ url: prefix + '/' + command, data })
      : request.post({ url: prefix + '/' + command, data })
}
