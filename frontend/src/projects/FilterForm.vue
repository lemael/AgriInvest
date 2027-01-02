<script setup lang="ts">
import { reactive } from 'vue'

import AppButton from '@/components/AppButton.vue'
import SelectField from '@/components/SelectField.vue'
import TextField from '@/components/TextField.vue'
import { formatMonths } from '@/texts/format'
import { regions, repaymentModes, sectors } from '@/texts/labels'

import { durations, type Filters, readFilters } from './filters'

const { filters } = defineProps<{ filters: Filters }>()
const emit = defineEmits<{ apply: [filters: Filters] }>()

const empty = { secteur: '', region: '', min: '', max: '', duree: '', remboursement: '' }
const values = reactive({ ...empty, ...filters })
const durationTexts = Object.fromEntries(
  durations.map((months) => [months, `${formatMonths(Number(months))} au maximum`]),
)

function apply() {
  // On écrit souvent « 500 000 » avec des espaces.
  const [min, max] = [values.min, values.max].map((amount) => amount.replace(/\s/g, ''))
  emit('apply', readFilters({ ...values, min, max }))
}
</script>

<template>
  <form
    class="flex flex-col gap-4 rounded-xl border border-line bg-surface p-4"
    @submit.prevent="apply"
  >
    <SelectField v-model="values.secteur" label="Secteur" empty="Tous" :options="sectors" />
    <SelectField v-model="values.region" label="Région" empty="Toutes" :options="regions" />
    <TextField
      v-model="values.min"
      label="Montant recherché, au minimum (FCFA)"
      inputmode="numeric"
      pattern="[0-9\s]*"
      title="Un nombre sans virgule"
      autocomplete="off"
    />
    <TextField
      v-model="values.max"
      label="Montant recherché, au maximum (FCFA)"
      inputmode="numeric"
      pattern="[0-9\s]*"
      title="Un nombre sans virgule"
      autocomplete="off"
    />
    <SelectField v-model="values.duree" label="Durée" empty="Toutes" :options="durationTexts" />
    <SelectField
      v-model="values.remboursement"
      label="Remboursement"
      empty="Tous"
      :options="repaymentModes"
    />
    <AppButton type="submit">Afficher les projets</AppButton>
  </form>
</template>
