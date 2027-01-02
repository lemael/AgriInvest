import { api, send } from '@/services/api'

export function readProject(id: string) {
  return send(api.GET('/api/v1/projects/{id}', { params: { path: { id } } }))
}
