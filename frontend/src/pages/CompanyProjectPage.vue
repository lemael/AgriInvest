<script setup lang="ts">
import { computed, nextTick, useTemplateRef, watch } from 'vue'
import { RouterLink } from 'vue-router'

import OwnProjectContent from '@/company-projects/OwnProjectContent.vue'
import { type OwnProject, readOwnProject } from '@/company-projects/ownProjects'
import ReceivedRequestList from '@/company-projects/ReceivedRequestList.vue'
import WithdrawProject from '@/company-projects/WithdrawProject.vue'
import LoadingState from '@/components/LoadingState.vue'
import { useLoad } from '@/composables/useLoad'
import { projectStatuses } from '@/texts/labels'

const { id } = defineProps<{ id: string }>()

const { data: project, error, load } = useLoad(() => readOwnProject(id))
const title = computed(() => project.value?.title ?? 'Projet')
const state = useTemplateRef<HTMLElement>('state')

watch(() => id, load, { immediate: true })
watch(title, (text) => (document.title = `${text} – AgriInvest`))

const explanations: Record<OwnProject['status'], string> = {
  DRAFT: 'Les investisseurs ne le voient pas encore.',
  PUBLISHED: 'Il ne peut plus être modifié.',
  WITHDRAWN: 'Les investisseurs ne le voient plus.',
}

/** Retire un montant accepté du reste à financer, sans recharger la page. */
function fund(amount: number) {
  const found = project.value
  if (!found?.fundingNeed) return
  const remainingAmount = found.fundingNeed.remainingAmount - amount
  project.value = { ...found, fundingNeed: { ...found.fundingNeed, remainingAmount } }
}

/** Montre le nouvel état et y place le lecteur d'écran. */
async function show(withdrawn: OwnProject) {
  project.value = withdrawn
  await nextTick()
  state.value?.focus()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight break-words">{{ title }}</h1>
  <LoadingState v-if="!project" :error="error" @retry="load" />
  <template v-else>
    <p ref="state" tabindex="-1">
      <strong>{{ projectStatuses[project.status] }}.</strong> {{ explanations[project.status] }}
    </p>
    <div v-if="project.status === 'DRAFT'" class="flex flex-col gap-1">
      <RouterLink
        v-if="project.fundingNeed"
        :to="{ name: 'project-publication', params: { id } }"
        class="mb-2 inline-flex min-h-12 items-center justify-center rounded-xl bg-leaf px-5 py-2 font-semibold text-surface hover:bg-leaf-dark"
        >Publier le projet</RouterLink
      >
      <RouterLink
        :to="{ name: 'project-funding', params: { id } }"
        class="self-start py-3 font-semibold text-leaf underline"
        >{{
          project.fundingNeed ? 'Modifier le financement' : 'Indiquer le financement'
        }}</RouterLink
      >
      <RouterLink
        :to="{ name: 'project-presentation', params: { id } }"
        class="self-start py-3 font-semibold text-leaf underline"
        >Modifier le titre et la description</RouterLink
      >
    </div>
    <ReceivedRequestList
      v-if="project.status !== 'DRAFT'"
      :key="id"
      :project-id="id"
      :acceptable="project.status === 'PUBLISHED'"
      @accepted="fund"
    />
    <OwnProjectContent :project="project" />
    <WithdrawProject v-if="project.status === 'PUBLISHED'" :id="id" @withdrawn="show" />
  </template>
  <RouterLink
    :to="{ name: 'company-projects' }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Mes projets</RouterLink
  >
</template>
