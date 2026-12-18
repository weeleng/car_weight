import request from '@/config/axios'

export type Command = 'create' | 'update' | 'install' | 'uninstall'
export type ArchiveRow = Record<string, string | number | null | undefined> & {
  id: string | number
}
export type ArchiveFields = Record<string, string | number | undefined>
type ArchivePage = { list: ArchiveRow[]; total: number }

const prefix = '/sanitation/device'

export const ArchiveApi = {
  page: (params: ArchiveFields, history = false) =>
    request.get<ArchivePage>({
      url: history ? prefix + '/history-page' : prefix + '/page',
      params
    }),
  save: (command: Command, data: ArchiveFields) =>
    command === ('update' as Command)
      ? request.put({ url: prefix + '/' + command, data })
      : request.post({ url: prefix + '/' + command, data })
}
