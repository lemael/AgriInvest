import { computed, ref, shallowRef } from 'vue'

import { api, ApiError, send } from '@/services/api'
import type { components } from '@/types/api'

import { type Filters, toApiQuery } from './filters'

type Project = components['schemas']['CatalogProject']

const PAGE_SIZE = 20

/** Liste des projets, chargée page par page. */
export function useProjectList() {
  const projects = ref<Project[]>([])
  const total = ref<number>()
  const loading = ref(false)
  const error = shallowRef<ApiError>()
  const pages = ref(0)
  let filters: Filters = {}
  let loadedAt = 0
  let lastRequest = 0

  const hasMore = computed(() => pages.value * PAGE_SIZE < (total.value ?? 0))

  /** Recommence la liste avec ces filtres. */
  async function load(newFilters: Filters): Promise<void> {
    filters = newFilters
    projects.value = []
    total.value = undefined
    pages.value = 0
    loadedAt = Date.now()
    await loadMore()
  }

  async function loadMore(): Promise<void> {
    const request = ++lastRequest
    loading.value = true
    error.value = undefined
    try {
      const query = { ...toApiQuery(filters), page: pages.value, size: PAGE_SIZE }
      const page = await send(api.GET('/api/v1/projects', { params: { query } }))
      // Les filtres ont changé entre-temps : cette réponse ne correspond plus.
      if (request !== lastRequest) return
      // Un projet publié pendant la lecture décale les pages : ne pas afficher deux fois le même.
      const known = new Set(projects.value.map(({ id }) => id))
      projects.value.push(...page.items.filter(({ id }) => !known.has(id)))
      total.value = page.totalItems
      pages.value++
    } catch (failure) {
      if (!(failure instanceof ApiError)) throw failure
      if (request === lastRequest) error.value = failure
    } finally {
      if (request === lastRequest) loading.value = false
    }
  }

  const isOlderThan = (milliseconds: number) => Date.now() - loadedAt > milliseconds

  return { projects, total, loading, error, hasMore, load, loadMore, isOlderThan }
}
