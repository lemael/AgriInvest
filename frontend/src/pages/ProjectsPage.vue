<script setup lang="ts">
import { computed, nextTick, onActivated, ref, useTemplateRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import { usePagedList } from '@/composables/usePagedList'
import FilterForm from '@/projects/FilterForm.vue'
import { type Filters, readFilters, toApiQuery } from '@/projects/filters'
import ProjectCard from '@/projects/ProjectCard.vue'
import { api, send } from '@/services/api'

/** App.vue garde cette page en mémoire, pour retrouver la liste en revenant d'un projet. */
defineOptions({ name: 'ProjectsPage' })

const MAX_AGE = 5 * 60_000

const route = useRoute()
const router = useRouter()

const filters = ref<Filters>({})
const {
  items: projects,
  total,
  loading,
  error,
  hasMore,
  load,
  loadMore,
  showMore,
} = usePagedList(
  (page) =>
    send(api.GET('/api/v1/projects', { params: { query: { ...toApiQuery(filters.value), ...page } } })),
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
)
let loadedAt = 0
const count = computed(() => Object.keys(filters.value).length)
const open = ref(false)
const toolbar = useTemplateRef('toolbar')

watch(
  () => route.query,
  (query) => {
    // Gardée en mémoire, la page voit aussi les adresses des autres.
    if (route.name !== 'projects') return
    const next = readFilters(query)
    const unchanged = JSON.stringify(next) === JSON.stringify(filters.value)
    if (unchanged && total.value !== undefined) return
    filters.value = next
    open.value = false
    void reload()
  },
  { immediate: true },
)

onActivated(() => {
  if (!loading.value && Date.now() - loadedAt > MAX_AGE) void reload()
})

function reload() {
  loadedAt = Date.now()
  return load()
}

async function show(query: Filters) {
  await router.push({ name: 'projects', query })
  open.value = false
  await nextTick()
  toolbar.value?.querySelector('button')?.focus()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Projets à financer</h1>
  <p>Découvrez et financez des entreprises agricoles et d'élevage.</p>

  <div ref="toolbar" class="flex flex-wrap gap-3">
    <AppButton variant="secondary" :aria-expanded="open" @click="open = !open">
      {{ count ? `Filtrer (${count})` : 'Filtrer' }}
    </AppButton>
    <AppButton v-if="count" variant="secondary" @click="show({})">Effacer les filtres</AppButton>
  </div>
  <FilterForm v-if="open" :filters="filters" @apply="show" />

  <p role="status" :class="{ 'sr-only': total === 0 }">
    <template v-if="total !== undefined">{{ total }} projet{{ total > 1 ? 's' : '' }}</template>
    <template v-else-if="loading">Chargement…</template>
  </p>
  <p v-if="total === 0">
    {{
      count
        ? 'Aucun projet ne correspond à ces filtres.'
        : 'Aucun projet à financer pour le moment. Revenez bientôt.'
    }}
  </p>

  <ul ref="list" class="flex flex-col gap-4">
    <li v-for="project in projects" :key="project.id" tabindex="-1" class="rounded-xl">
      <ProjectCard :project="project" />
    </li>
  </ul>

  <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
  <AppButton v-if="error && total === undefined" @click="loadMore">Réessayer</AppButton>
  <AppButton v-else-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
    Voir plus
  </AppButton>
</template>
