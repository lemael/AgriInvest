<script setup lang="ts">
import { useTemplateRef } from 'vue'
import { RouterLink } from 'vue-router'

import { listOwnProjects } from '@/company-projects/ownProjects'
import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { usePagedList } from '@/composables/usePagedList'
import { formatMoney } from '@/texts/format'
import { projectStatuses } from '@/texts/labels'

const { items, total, loading, error, hasMore, load, showMore } = usePagedList(
  listOwnProjects,
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
)
void load()
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Mes projets</h1>
  <LoadingState v-if="total === undefined" :error="error" @retry="load" />
  <template v-else>
    <p v-if="total === 0">
      Vous n'avez pas encore de projet. Décrivez ce que vous voulez financer : rien n'est visible
      par les investisseurs avant la publication.
    </p>
    <RouterLink
      :to="{ name: 'new-project' }"
      class="inline-flex min-h-12 items-center justify-center rounded-xl bg-leaf px-5 py-2 font-semibold text-surface hover:bg-leaf-dark"
      >Créer un projet</RouterLink
    >
  </template>
  <ul ref="list" class="flex flex-col gap-4">
    <li v-for="project in items" :key="project.id" tabindex="-1" class="rounded-xl">
      <article
        class="relative flex flex-col gap-3 rounded-xl border border-line bg-surface p-4"
      >
        <h2 class="text-lg font-bold break-words">
          <!-- Le lien couvre toute la carte : plus facile à toucher. -->
          <RouterLink
            :to="{ name: 'company-project', params: { id: project.id } }"
            class="text-leaf-dark after:absolute after:inset-0 after:rounded-xl"
            >{{ project.title }}</RouterLink
          >
        </h2>
        <dl class="details">
          <div>
            <dt>État</dt>
            <dd>{{ projectStatuses[project.status] }}</dd>
          </div>
          <template v-if="project.fundingNeed">
            <div>
              <dt>Montant recherché</dt>
              <dd>{{ formatMoney(project.fundingNeed.amount, project.fundingNeed.currency) }}</dd>
            </div>
            <div v-if="project.status === 'PUBLISHED'">
              <dt>Reste à financer</dt>
              <dd>
                {{ formatMoney(project.fundingNeed.remainingAmount, project.fundingNeed.currency) }}
              </dd>
            </div>
          </template>
        </dl>
      </article>
    </li>
  </ul>
  <template v-if="total !== undefined">
    <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
    <AppButton v-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
      Voir plus
    </AppButton>
  </template>
  <RouterLink
    :to="{ name: 'my-company' }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Mon entreprise</RouterLink
  >
</template>
