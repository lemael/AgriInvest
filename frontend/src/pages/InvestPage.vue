<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useLoad } from '@/composables/useLoad'
import { useSubmit } from '@/composables/useSubmit'
import { amountLimits, expectedInterest, parseAmount, refuseAmount } from '@/projects/checkAmount'
import { readProject } from '@/projects/readProject'
import { api, send } from '@/services/api'
import { readInvestorProfile } from '@/services/investorProfile'
import { formatMoney, formatMonths, formatPercent } from '@/texts/format'
import { repaymentModes } from '@/texts/labels'

const { id } = defineProps<{ id: string }>()

const route = useRoute()
const router = useRouter()

const {
  data: project,
  error: loadError,
  load,
} = useLoad(async () => {
  const [found, profile] = await Promise.all([readProject(id), readInvestorProfile()])
  if (!profile) {
    await router.replace({ name: 'investor-profile', query: { retour: route.fullPath } })
  }
  return found
})
void load()

const need = computed(() => project.value?.fundingNeed)
const money = (amount: number) => formatMoney(amount, need.value!.currency)
const limits = computed(() => {
  if (!need.value) return ''
  const { min, max } = amountLimits(need.value)
  return min === max
    ? `Il reste ${money(max)} à financer : seul ce montant est possible.`
    : `Entre ${money(min)} et ${money(max)}.`
})

const step = ref<'amount' | 'summary' | 'sent'>('amount')
const text = ref('')
const refusal = ref<string>()
const amount = computed(() => parseAmount(text.value) ?? 0)
const interest = computed(() =>
  need.value ? expectedInterest(amount.value, need.value.interestRatePercent) : 0,
)

const form = useTemplateRef<HTMLElement>('form')
const summary = useTemplateRef<HTMLElement>('summary')
const focusInvalidField = useInvalidFieldFocus(form)

async function check() {
  refusal.value = refuseAmount(text.value, need.value!)
  if (refusal.value) return focusInvalidField()
  step.value = 'summary'
  await nextTick()
  summary.value?.focus()
}

async function edit() {
  error.value = undefined
  step.value = 'amount'
  await nextTick()
  form.value?.querySelector('input')?.focus()
}

const { loading, error, submit } = useSubmit(async () => {
  await send(
    api.POST('/api/v1/projects/{projectId}/investment-requests', {
      params: { path: { projectId: id } },
      body: { amount: amount.value },
    }),
  )
  step.value = 'sent'
})
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Investir</h1>
  <LoadingState v-if="!project || !need" :error="loadError" @retry="load" />
  <template v-else>
    <p class="break-words">
      <RouterLink
        :to="{ name: 'project', params: { id } }"
        class="inline-block py-3 font-semibold text-leaf underline"
        >{{ project.title }}</RouterLink
      >
      · {{ project.company.name }}
    </p>

    <AlertMessage v-if="step === 'sent'" variant="success">
      Votre demande est envoyée. {{ project.company.name }} peut maintenant l'accepter ou la
      refuser. Si elle l'accepte, elle verra votre téléphone et votre adresse e-mail pour organiser
      le versement avec vous.
    </AlertMessage>
    <RouterLink
      v-if="step === 'sent'"
      :to="{ name: 'portfolio' }"
      class="self-start py-3 font-semibold text-leaf underline"
      >Suivre ma demande</RouterLink
    >

    <p v-if="step !== 'sent' && need.remainingAmount === 0">Ce projet est entièrement financé.</p>

    <form
      v-else-if="step === 'amount'"
      ref="form"
      novalidate
      class="flex flex-col gap-4"
      @submit.prevent="check"
    >
      <TextField
        v-model="text"
        label="Montant (FCFA)"
        inputmode="numeric"
        autocomplete="off"
        required
        :hint="limits"
        :error="refusal"
      />
      <AppButton type="submit">Continuer</AppButton>
    </form>

    <section v-else-if="step === 'summary'" class="flex flex-col gap-4">
      <h2 ref="summary" tabindex="-1" class="text-lg font-bold">Vérifiez votre demande</h2>
      <dl class="details rounded-xl border border-line bg-surface p-4">
        <div>
          <dt>Vous prêtez</dt>
          <dd>{{ money(amount) }}</dd>
        </div>
        <div>
          <dt>Intérêt prévu ({{ formatPercent(need.interestRatePercent) }})</dt>
          <dd>{{ money(interest) }}</dd>
        </div>
        <div>
          <dt>Total attendu</dt>
          <dd>{{ money(amount + interest) }}</dd>
        </div>
        <div>
          <dt>Durée</dt>
          <dd>{{ formatMonths(need.durationMonths) }}</dd>
        </div>
        <div>
          <dt>Remboursement</dt>
          <dd>{{ repaymentModes[need.repaymentMode] }}</dd>
        </div>
      </dl>
      <AlertMessage variant="info">
        AgriInvest ne prélève pas d'argent : vous versez la somme directement à l'entreprise, après
        son accord. Le remboursement n'est pas garanti : vous pouvez perdre tout ou partie de la
        somme prêtée.
      </AlertMessage>
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton :loading="loading" @click="submit">Envoyer la demande</AppButton>
      <AppButton variant="secondary" :disabled="loading" @click="edit">
        Modifier le montant
      </AppButton>
    </section>
  </template>
</template>
