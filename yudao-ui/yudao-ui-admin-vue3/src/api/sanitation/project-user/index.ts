import request from '@/config/axios'

export type Command = 'grant' | 'revoke'
export type ArchiveRow = Record<string, string | number | null | undefined> & {
  id: string | number
}
export type ArchiveFields = Record<string, string | number | undefined>
type ArchivePage = { list: ArchiveRow[]; total: number }

export interface ProjectUserSearchOption {
  id: string | number
  username: string
  nickname: string
}

const prefix = '/sanitation/project-user'

export const ArchiveApi = {
  page: (params: ArchiveFields) => request.get<ArchivePage>({ url: prefix + '/page', params }),
  userSearch: (projectId: string | number, keyword: string) =>
    request.get<ProjectUserSearchOption[]>({
      url: prefix + '/user-search',
      params: { projectId, keyword }
    }),
  save: (command: Command, data: ArchiveFields) =>
    command === ('update' as Command)
      ? request.put({ url: prefix + '/' + command, data })
      : request.post({ url: prefix + '/' + command, data })
}
