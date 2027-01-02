<script setup lang="ts">
import { computed, shallowRef, watch } from 'vue'
import { RouterLink } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import { api, ApiError, send } from '@/services/api'
import { formatMoney, formatMonths, formatPercent } from '@/texts/format'
import { regions, repaymentModes } from '@/texts/labels'
import type { components } from '@/types/api'

const { id } = defineProps<{ id: string }>()

const project = shallowRef<components['schemas']['CatalogProject']>()
const error = shallowRef<ApiError>()

/** Projet retiré ou adresse mal recopiée. */
const missing = computed(() => error.value?.status === 404 || error.value?.status === 400)
const title = computed(() =>
  missing.value ? 'Projet introuvable' : (project.value?.title ?? 'Projet'),
)
const need = computed(() => project.value?.fundingNeed)
/** Arrondi vers le bas : « 100 % » seulement quand il ne reste rien. */
const fundedPercent = computed(() =>
  need.value
    ? Math.floor(((need.value.amount - need.value.remainingAmount) / need.value.amount) * 100)
    : 0,
)

watch(() => id, load, { immediate: true })
watch(title, (text) => (document.title = `${text} – AgriInvest`))

async function load() {
  const requested = id
  project.value = undefined
  error.value = undefined
  try {
    const path = { id: requested }
    const found = await send(api.GET('/api/v1/projects/{id}', { params: { path } }))
    if (requested === id) project.value = found
  } catch (failure) {
    if (!(failure instanceof ApiError)) throw failure
    if (requested === id) error.value = failure
  }
}

const money = (amount: number) => formatMoney(amount, need.value!.currency)
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight break-words">{{ title }}</h1>

  <template v-if="missing">
    <p>Ce projet n'existe pas ou n'est plus proposé.</p>
    <RouterLink
      :to="{ name: 'projects' }"
      class="self-start py-3 font-semibold text-leaf underline"
    >
      Voir les projets à financer
    </RouterLink>
  </template>
  <template v-else-if="error">
    <AlertMessage variant="error">{{ error.message }}</AlertMessage>
    <AppButton @click="load">Réessayer</AppButton>
  </template>
  <p v-else-if="!project || !need" role="status">Chargement…</p>

  <template v-else>
    <p class="break-words">
      <RouterLink
        :to="{ name: 'company', params: { id: project.company.id } }"
        class="inline-block py-3 font-semibold text-leaf underline"
        >{{ project.company.name }}</RouterLink
      >
      · {{ project.company.city }}, {{ regions[project.company.region] }}
    </p>

    <section class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
      <h2 class="text-lg font-bold">Financement</h2>
      <p v-if="need.remainingAmount === 0" class="font-semibold text-leaf-dark">
        Ce projet est entièrement financé.
      </p>
      <label v-else class="flex flex-col gap-1.5 font-semibold">
        {{ formatPercent(fundedPercent) }} financé
        <progress
          :value="fundedPercent"
          max="100"
          class="h-3 w-full appearance-none overflow-hidden rounded-full bg-leaf-soft [&::-moz-progress-bar]:bg-leaf [&::-webkit-progress-bar]:bg-leaf-soft [&::-webkit-progress-value]:bg-leaf"
        ></progress>
      </label>
      <dl class="details">
        <div>
          <dt>Montant recherché</dt>
          <dd>{{ money(need.amount) }}</dd>
        </div>
        <div>
          <dt>Reste à financer</dt>
          <dd>{{ money(need.remainingAmount) }}</dd>
        </div>
        <div>
          <dt>Investissement minimum</dt>
          <dd>{{ money(need.minimumInvestment) }}</dd>
        </div>
      </dl>
    </section>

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

    <section class="flex flex-col gap-2">
      <h2 class="text-lg font-bold">Le projet</h2>
      <p class="break-words whitespace-pre-line">{{ project.description }}</p>
    </section>
  </template>
</template>

<style scoped>
.details {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.details > div {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  column-gap: 1rem;
}
.details dt {
  min-width: 0;
  overflow-wrap: anywhere;
  color: var(--color-ink-soft);
}
.details dd {
  margin-left: auto;
  font-weight: 600;
  text-align: right;
}
</style>
