import request from '@/config/axios'

export type Command = 'create' | 'update'
export type ArchiveRow = Record<string, string | number | null | undefined> & {
  id: string | number
}
export type ArchiveFields = Record<string, string | number | undefined>
type ArchivePage = { list: ArchiveRow[]; total: number }

export interface ProducerSearchOption {
  id: string | number
  producerCode: string
  producerName: string
  projectId: string | number
  projectName: string
  status: number
}

const prefix = '/sanitation/producer'

export const ArchiveApi = {
  page: (params: ArchiveFields) => request.get<ArchivePage>({ url: prefix + '/page', params }),
  search: (keyword: string, projectId?: string) =>
    request.get<ProducerSearchOption[]>({
      url: prefix + '/search',
      params: { keyword, projectId: projectId || undefined }
    }),
  save: (command: Command, data: ArchiveFields) =>
    command === ('update' as Command)
      ? request.put({ url: prefix + '/' + command, data })
      : request.post({ url: prefix + '/' + command, data })
}
