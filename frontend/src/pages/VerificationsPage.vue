<script setup lang="ts">
import { computed, useTemplateRef, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import { listCompanies, readState, reviewStates } from '@/company/verifications'
import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import SelectField from '@/components/SelectField.vue'
import { usePagedList } from '@/composables/usePagedList'
import { formatInstant } from '@/texts/format'
import { regions, sectors } from '@/texts/labels'

const route = useRoute()
const router = useRouter()

const options = Object.fromEntries(
  Object.entries(reviewStates).map(([state, { label }]) => [state, label]),
)
const state = computed({
  get: () => readState(route.query.etat),
  set: (etat: string) => void router.push({ name: 'verifications', query: { etat } }),
})

const { items, total, loading, error, hasMore, load, showMore } = usePagedList(
  (page) => listCompanies(reviewStates[readState(state.value)].status, page),
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
)
watch(state, () => route.name === 'verifications' && load(), { immediate: true })
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Vérifications</h1>
  <p>Contrôlez chaque entreprise avant que les investisseurs puissent la voir.</p>
  <SelectField v-model="state" label="État des dossiers" :options="options" />

  <LoadingState v-if="total === undefined" :error="error" @retry="load" />
  <p v-else role="status">
    {{ total === 0 ? 'Aucun dossier dans cet état.' : `${total} dossier${total > 1 ? 's' : ''}` }}
  </p>
  <ul ref="list" class="flex flex-col gap-4">
    <li v-for="company in items" :key="company.id" tabindex="-1" class="rounded-xl">
      <article class="relative rounded-xl border border-line bg-surface p-4">
        <h2 class="text-lg font-bold break-words">
          <!-- Le lien couvre toute la carte : plus facile à toucher. -->
          <RouterLink
            :to="{ name: 'verification', params: { id: company.id } }"
            class="text-leaf-dark after:absolute after:inset-0 after:rounded-xl"
            >{{ company.name }}</RouterLink
          >
        </h2>
        <p class="break-words">
          {{ sectors[company.sector] }} · {{ company.city }}, {{ regions[company.region] }}
        </p>
        <p class="text-ink-soft">Modifié le {{ formatInstant(company.updatedAt) }}</p>
      </article>
    </li>
  </ul>
  <template v-if="total !== undefined">
    <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
    <AppButton v-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
      Voir plus
    </AppButton>
  </template>
</template>
