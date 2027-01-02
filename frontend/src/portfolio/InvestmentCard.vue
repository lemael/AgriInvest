<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

import { formatDay, formatMoney } from '@/texts/format'
import { loanStatuses } from '@/texts/labels'
import type { components } from '@/types/api'

import PaymentsLink from './PaymentsLink.vue'

const { investment } = defineProps<{ investment: components['schemas']['Investment'] }>()

const project = computed(() => investment.project)
const loan = computed(() => investment.loan)
const next = computed(() => loan.value?.nextInstallment)
const money = (amount: number) => formatMoney(amount, investment.currency)
</script>

<template>
  <article class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <div>
      <h3 class="text-lg font-bold break-words">
        <RouterLink
          v-if="project.available"
          :to="{ name: 'project', params: { id: project.id } }"
          class="text-leaf-dark underline"
          >{{ project.title }}</RouterLink
        >
        <template v-else>{{ project.title }}</template>
      </h3>
      <p class="break-words text-ink-soft">{{ project.company.name }}</p>
      <p v-if="!project.company.verified" class="text-sm">Cette entreprise n'est plus vérifiée.</p>
      <p v-else-if="!project.available" class="text-sm">Ce projet n'est plus proposé.</p>
    </div>

    <p
      class="self-start rounded-full px-3 py-1 text-sm font-semibold"
      :class="loan?.status === 'LATE' ? 'bg-danger-soft text-danger' : 'bg-leaf-soft text-leaf-dark'"
    >
      <template v-if="!loan">Pas encore commencé</template>
      <template v-else>
        {{ loanStatuses[loan.status] }}
        <template v-if="loan.overdue > 0"> de {{ money(loan.overdue) }}</template>
      </template>
    </p>

    <dl class="details">
      <div>
        <dt>Prêté</dt>
        <dd>{{ money(investment.lent) }}</dd>
      </div>
      <template v-if="loan">
        <div>
          <dt>Remboursé</dt>
          <dd>{{ money(loan.repayments.confirmed) }} sur {{ money(loan.totalToRepay) }}</dd>
        </div>
        <div v-if="next">
          <dt>{{ next.late ? 'Échéance en retard' : 'Prochaine échéance' }}</dt>
          <dd>{{ money(next.amount - next.paid) }} le {{ formatDay(next.dueOn) }}</dd>
        </div>
        <div v-if="loan.gain > 0">
          <dt>Gain</dt>
          <dd>{{ money(loan.gain) }}</dd>
        </div>
      </template>
    </dl>
    <PaymentsLink
      :request-id="investment.requestId"
      :unconfirmed="loan?.repayments.unconfirmed ?? 0"
      :currency="investment.currency"
      kind="remboursements"
    />
  </article>
</template>
