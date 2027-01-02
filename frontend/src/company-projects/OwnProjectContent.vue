<script setup lang="ts">
import ProjectTerms from '@/projects/ProjectTerms.vue'
import { formatMoney } from '@/texts/format'

import type { OwnProject } from './ownProjects'

/** Ce que les investisseurs lisent, ou liront, sur ce projet. */
const { project } = defineProps<{ project: OwnProject }>()
</script>

<template>
  <template v-if="project.fundingNeed">
    <section class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
      <h2 class="text-lg font-bold">Financement</h2>
      <dl class="details">
        <div>
          <dt>Montant recherché</dt>
          <dd>{{ formatMoney(project.fundingNeed.amount, project.fundingNeed.currency) }}</dd>
        </div>
        <div v-if="project.status !== 'DRAFT'">
          <dt>Reste à financer</dt>
          <dd>
            {{ formatMoney(project.fundingNeed.remainingAmount, project.fundingNeed.currency) }}
          </dd>
        </div>
        <div>
          <dt>Investissement minimum</dt>
          <dd>
            {{ formatMoney(project.fundingNeed.minimumInvestment, project.fundingNeed.currency) }}
          </dd>
        </div>
      </dl>
    </section>
    <ProjectTerms :need="project.fundingNeed" />
  </template>
  <section class="flex flex-col gap-2">
    <h2 class="text-lg font-bold">Le projet</h2>
    <p class="break-words whitespace-pre-line">{{ project.description }}</p>
  </section>
</template>
