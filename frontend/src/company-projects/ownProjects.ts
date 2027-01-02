import { api, send } from '@/services/api'
import type { components } from '@/types/api'

/** Projet vu par l'entreprise à qui il appartient. */
export type OwnProject = components['schemas']['ProjectSummary']
export type ProjectDetails = components['schemas']['ProjectDetails']
export type FundingNeedDetails = components['schemas']['FundingNeedDetails']

const byId = (id: string) => ({ params: { path: { id } } })

export function listOwnProjects(query: { page: number; size: number }) {
  return send(api.GET('/api/v1/companies/me/projects', { params: { query } }))
}

export function readOwnProject(id: string) {
  return send(api.GET('/api/v1/companies/me/projects/{id}', byId(id)))
}

/** Sans `id`, crée un brouillon. */
export function savePresentation(body: ProjectDetails, id?: string) {
  return id
    ? send(api.PUT('/api/v1/companies/me/projects/{id}', { ...byId(id), body }))
    : send(api.POST('/api/v1/companies/me/projects', { body }))
}

export function saveFundingNeed(id: string, body: FundingNeedDetails) {
  return send(api.PUT('/api/v1/companies/me/projects/{id}/funding-need', { ...byId(id), body }))
}

export function publishProject(id: string) {
  return send(api.POST('/api/v1/companies/me/projects/{id}/publish', byId(id)))
}

export function withdrawProject(id: string) {
  return send(api.POST('/api/v1/companies/me/projects/{id}/withdraw', byId(id)))
}
