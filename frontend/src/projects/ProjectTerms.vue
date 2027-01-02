<script setup lang="ts">
import { formatMoney, formatMonths, formatPercent } from '@/texts/format'
import { repaymentModes } from '@/texts/labels'
import type { components } from '@/types/api'

/** Conditions du prêt et utilisation des fonds, vues par l'investisseur et par l'entreprise. */
const { need } = defineProps<{ need: components['schemas']['FundingNeedSummary'] }>()

const money = (amount: number) => formatMoney(amount, need.currency)
</script>

<template>
  <section class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <h2 class="text-lg font-bold">Conditions</h2>
    <dl class="details">
      <div>
        <dt>Intérêt total</dt>
        <dd>{{ formatPercent(need.interestRatePercent) }}</dd>
      </div>
      <div>
        <dt>Durée</dt>
        <dd>{{ formatMonths(need.durationMonths) }}</dd>
      </div>
      <div>
        <dt>Remboursement</dt>
        <dd>{{ repaymentModes[need.repaymentMode] }}</dd>
      </div>
      <div>
        <dt>Total à rembourser par l'entreprise</dt>
        <dd>{{ money(need.totalToRepay) }}</dd>
      </div>
    </dl>
  </section>

  <section class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <h2 class="text-lg font-bold">Utilisation des fonds</h2>
    <dl class="details">
      <div v-for="(expense, index) in need.expenses" :key="index">
        <dt>{{ expense.label }}</dt>
        <dd>{{ money(expense.amount) }}</dd>
      </div>
    </dl>
  </section>
</template>
