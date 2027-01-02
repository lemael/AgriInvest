import { api, send } from '@/services/api'
import type { components } from '@/types/api'

export type ReceivedRequest = components['schemas']['ReceivedRequest']

const LIST = '/api/v1/companies/me/projects/{projectId}/investment-requests'

export function listReceivedRequests(projectId: string, query: { page: number; size: number }) {
  return send(api.GET(LIST, { params: { path: { projectId }, query } }))
}

export function acceptRequest(projectId: string, id: string) {
  return send(api.POST(`${LIST}/{id}/accept`, { params: { path: { projectId, id } } }))
}

export function rejectRequest(projectId: string, id: string, reason: string) {
  return send(
    api.POST(`${LIST}/{id}/reject`, { params: { path: { projectId, id } }, body: { reason } }),
  )
}
