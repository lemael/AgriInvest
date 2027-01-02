<script setup lang="ts">
import { useTemplateRef } from 'vue'
import { RouterLink } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { useLoad } from '@/composables/useLoad'
import { usePagedList } from '@/composables/usePagedList'
import InvestmentCard from '@/portfolio/InvestmentCard.vue'
import { readPortfolio } from '@/portfolio/readPortfolio'
import RequestList from '@/portfolio/RequestList.vue'
import { api, send } from '@/services/api'
import { formatMoney } from '@/texts/format'

const { data: totals, error: loadError, load: loadTotals } = useLoad(readPortfolio)
const {
  items: investments,
  total,
  loading,
  error,
  hasMore,
  load: loadInvestments,
  showMore,
} = usePagedList(
  (query) => send(api.GET('/api/v1/investors/me/investments', { params: { query } })),
  ({ requestId }) => requestId,
  useTemplateRef<HTMLElement>('list'),
)

async function load() {
  await loadTotals()
  if (totals.value) await loadInvestments()
}
void load()

const money = (amount: number) => formatMoney(amount, totals.value!.currency)
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Mon portefeuille</h1>
  <LoadingState v-if="totals === undefined" :error="loadError" @retry="load" />

  <template v-else>
    <dl v-if="totals" class="details rounded-xl border border-line bg-surface p-4">
      <div>
        <dt>Argent prêté</dt>
        <dd>{{ money(totals.lent) }}</dd>
      </div>
      <div v-if="totals.notStarted > 0">
        <dt>dont prêts pas encore commencés</dt>
        <dd>{{ money(totals.notStarted) }}</dd>
      </div>
      <div>
        <dt>Déjà remboursé</dt>
        <dd>{{ money(totals.repaid) }}</dd>
      </div>
      <div>
        <dt>Encore attendu, sans garantie</dt>
        <dd>{{ money(totals.remaining) }}</dd>
      </div>
      <div v-if="totals.overdue > 0">
        <dt>En retard</dt>
        <dd class="text-danger">{{ money(totals.overdue) }}</dd>
      </div>
      <div>
        <dt>Gain reçu</dt>
        <dd>{{ money(totals.gain) }}</dd>
      </div>
    </dl>

    <RequestList />

    <h2 class="text-lg font-bold">Mes investissements</h2>
    <template v-if="!totals">
      <p>
        Vous n'avez pas encore d'investissement. Une demande acceptée apparaît ici après votre premier
        versement confirmé.
      </p>
      <RouterLink
        :to="{ name: 'projects' }"
        class="self-start py-3 font-semibold text-leaf underline"
        >Voir les projets à financer</RouterLink
      >
    </template>
    <ul v-if="totals" ref="list" class="flex flex-col gap-4">
      <li
        v-for="investment in investments"
        :key="investment.requestId"
        tabindex="-1"
        class="rounded-xl"
      >
        <InvestmentCard :investment="investment" />
      </li>
    </ul>
    <LoadingState v-if="totals && total === undefined" :error="error" @retry="loadInvestments" />
    <template v-else>
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton v-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
        Voir plus
      </AppButton>
    </template>
  </template>
</template>
