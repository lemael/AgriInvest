import { computed, nextTick, ref, type Ref, shallowRef } from 'vue'

import { ApiError } from '@/services/api'

interface Page<T> {
  items: T[]
  totalItems: number
}

/** Liste de l'API, chargée page par page. `key` identifie un élément, `list` les affiche. */
export function usePagedList<T>(
  readPage: (query: { page: number; size: number }) => Promise<Page<T>>,
  key: (item: T) => string,
  list: Readonly<Ref<HTMLElement | null>>,
  pageSize = 20,
) {
  const items = shallowRef<T[]>([])
  const total = ref<number>()
  const loading = ref(false)
  const error = shallowRef<ApiError>()
  const pages = ref(0)
  let lastRequest = 0

  const hasMore = computed(() => pages.value * pageSize < (total.value ?? 0))

  /** Recommence depuis la première page. */
  async function load(): Promise<void> {
    items.value = []
    total.value = undefined
    pages.value = 0
    await loadMore()
  }

  async function loadMore(): Promise<void> {
    const request = ++lastRequest
    loading.value = true
    error.value = undefined
    try {
      const page = await readPage({ page: pages.value, size: pageSize })
      // La liste a recommencé entre-temps : cette réponse ne correspond plus.
      if (request !== lastRequest) return
      // Un nouvel élément décale les pages : ne pas afficher deux fois le même.
      const known = new Set(items.value.map(key))
      items.value = [...items.value, ...page.items.filter((item) => !known.has(key(item)))]
      total.value = page.totalItems
      pages.value++
    } catch (failure) {
      if (!(failure instanceof ApiError)) throw failure
      if (request === lastRequest) error.value = failure
    } finally {
      if (request === lastRequest) loading.value = false
    }
  }

  /** Charge la suite et place le lecteur d'écran sur le premier élément ajouté. */
  async function showMore(): Promise<void> {
    const firstNew = items.value.length
    await loadMore()
    await nextTick()
    const item = list.value?.children[firstNew]
    if (item instanceof HTMLElement) item.focus({ preventScroll: true })
  }

  /** Met à jour un élément déjà affiché et y place le lecteur d'écran. */
  async function replace(changed: T): Promise<void> {
    const index = items.value.findIndex((item) => key(item) === key(changed))
    if (index < 0) return
    items.value = items.value.map((item, at) => (at === index ? changed : item))
    await nextTick()
    const item = list.value?.children[index]
    if (item instanceof HTMLElement) item.focus({ preventScroll: true })
  }

  return { items, total, loading, error, hasMore, load, loadMore, showMore, replace }
}
