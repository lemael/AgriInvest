<script setup lang="ts">
import { formatMoney, formatMonths, formatPercent } from '@/texts/format'
import { regions } from '@/texts/labels'
import type { components } from '@/types/api'

const { project } = defineProps<{ project: components['schemas']['CatalogProject'] }>()
</script>

<template>
  <article class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <div>
      <h2 class="text-lg font-bold break-words">{{ project.title }}</h2>
      <p class="break-words text-ink-soft">
        {{ project.company.name }} · {{ project.company.city }},
        {{ regions[project.company.region] }}
      </p>
    </div>
    <dl class="flex flex-wrap gap-x-6 gap-y-2">
      <div class="w-full">
        <dt class="text-sm text-ink-soft">Reste à financer</dt>
        <dd class="text-xl font-extrabold text-leaf-dark">
          {{ formatMoney(project.fundingNeed.remainingAmount, project.fundingNeed.currency) }}
        </dd>
      </div>
      <div>
        <dt class="text-sm text-ink-soft">Intérêt total</dt>
        <dd class="font-semibold">{{ formatPercent(project.fundingNeed.interestRatePercent) }}</dd>
      </div>
      <div>
        <dt class="text-sm text-ink-soft">Durée</dt>
        <dd class="font-semibold">{{ formatMonths(project.fundingNeed.durationMonths) }}</dd>
      </div>
    </dl>
  </article>
</template>
