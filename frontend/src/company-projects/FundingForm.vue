<script setup lang="ts">
import { computed, nextTick, reactive, shallowRef, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import SelectField from '@/components/SelectField.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useSubmit } from '@/composables/useSubmit'
import { expectedInterest } from '@/projects/checkAmount'
import { formatMoney } from '@/texts/format'
import { repaymentModes } from '@/texts/labels'

import {
  checkFunding,
  MAX_EXPENSES,
  newExpense,
  parseRate,
  toFundingForm,
  toFundingNeed,
  totalExpenses,
} from './fundingForm'
import { type OwnProject, saveFundingNeed } from './ownProjects'

const { project } = defineProps<{ project: OwnProject }>()
const emit = defineEmits<{ saved: [] }>()

const values = reactive(toFundingForm(project.fundingNeed))
const invalid = shallowRef<Record<string, string>>({})
const form = useTemplateRef<HTMLElement>('form')
const focusInvalidField = useInvalidFieldFocus(form)

const money = (amount: number) => formatMoney(amount, project.fundingNeed?.currency ?? 'XAF')
const total = computed(() => totalExpenses(values))
const interest = computed(() =>
  expectedInterest(total.value, parseRate(values.interestRatePercent) ?? 0),
)

const { loading, error, submit } = useSubmit(async () => {
  await saveFundingNeed(project.id, toFundingNeed(values))
  emit('saved')
})

async function save() {
  error.value = undefined
  invalid.value = checkFunding(values)
  if (!Object.keys(invalid.value).length) await submit()
  await focusInvalidField()
}

/** Les erreurs des dépenses suivent leur numéro : après un ajout ou une suppression, elles seraient fausses. */
async function add() {
  invalid.value = {}
  values.expenses.push(newExpense())
  await nextTick()
  form.value?.querySelector<HTMLElement>('fieldset:last-of-type input')?.focus()
}

async function remove(index: number) {
  invalid.value = {}
  values.expenses.splice(index, 1)
  await nextTick()
  form.value?.querySelector<HTMLElement>('[data-add] button')?.focus()
}
</script>

<template>
  <form ref="form" novalidate class="flex flex-col gap-4" @submit.prevent="save">
    <h2 class="text-lg font-bold">Utilisation des fonds</h2>
    <p>Notez chaque dépense. Leur total est le montant que vous recherchez.</p>
    <fieldset
      v-for="(expense, index) in values.expenses"
      :key="expense.key"
      class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4"
    >
      <legend class="sr-only">Dépense {{ index + 1 }}</legend>
      <TextField
        v-model="expense.label"
        label="Dépense"
        autocomplete="off"
        maxlength="200"
        hint="Par exemple : Bâtiment, poussins, aliments."
        :error="invalid[`expenses.${index}.label`]"
      />
      <TextField
        v-model="expense.amount"
        label="Montant (FCFA)"
        inputmode="numeric"
        autocomplete="off"
        :error="invalid[`expenses.${index}.amount`]"
      />
      <AppButton v-if="values.expenses.length > 1" variant="secondary" @click="remove(index)">
        Supprimer la dépense {{ index + 1 }}
      </AppButton>
    </fieldset>
    <div data-add class="flex flex-col">
      <AppButton v-if="values.expenses.length < MAX_EXPENSES" variant="secondary" @click="add">
        Ajouter une dépense
      </AppButton>
    </div>

    <h2 class="mt-4 text-lg font-bold">Conditions du prêt</h2>
    <TextField
      v-model="values.minimumInvestment"
      label="Montant minimum par investisseur (FCFA)"
      inputmode="numeric"
      autocomplete="off"
      :error="invalid.minimumInvestment"
    />
    <TextField
      v-model="values.interestRatePercent"
      label="Intérêt total (%)"
      inputmode="decimal"
      autocomplete="off"
      hint="C'est l'intérêt sur toute la durée du prêt, pas par an."
      :error="invalid.interestRatePercent"
    />
    <TextField
      v-model="values.durationMonths"
      label="Durée (mois)"
      inputmode="numeric"
      autocomplete="off"
      :error="invalid.durationMonths"
    />
    <SelectField
      v-model="values.repaymentMode"
      label="Remboursement"
      empty="Choisir"
      :options="repaymentModes"
      :error="invalid.repaymentMode"
    />

    <dl class="details rounded-xl border border-line bg-surface p-4">
      <div>
        <dt>Montant recherché</dt>
        <dd>{{ money(total) }}</dd>
      </div>
      <div>
        <dt>Intérêt</dt>
        <dd>{{ money(interest) }}</dd>
      </div>
      <div>
        <dt>Total à rembourser</dt>
        <dd>{{ money(total + interest) }}</dd>
      </div>
    </dl>
    <AlertMessage v-if="invalid.amount" variant="error">{{ invalid.amount }}</AlertMessage>
    <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
    <AppButton type="submit" :loading="loading">Enregistrer</AppButton>
  </form>
</template>
