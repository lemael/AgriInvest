<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useSubmit } from '@/composables/useSubmit'
import { ApiError } from '@/services/api'
import { formatDay, formatMoney } from '@/texts/format'
import { paymentStatuses } from '@/texts/labels'

import type { Payment, PaymentKind } from './payments'

const { payment, kind, requestId } = defineProps<{
  payment: Payment
  kind: PaymentKind
  requestId: string
}>()
const emit = defineEmits<{ answered: [payment: Payment]; outdated: [reason: string] }>()

const mode = ref<'choice' | 'confirm' | 'dispute'>('choice')
const reason = ref(payment.disputeReason ?? '')
const actions = useTemplateRef<HTMLElement>('actions')
const focusInvalidField = useInvalidFieldFocus(actions)
const answerable = computed(
  () => payment.status === 'DECLARED' || payment.status === 'DISPUTED',
)

/** Le curseur arrive sur la saisie, ou sur le choix sans conséquence. */
async function show(next: typeof mode.value) {
  error.value = undefined
  mode.value = next
  await nextTick()
  actions.value?.querySelector<HTMLElement>('textarea, button')?.focus()
}

const { loading, error, submit } = useSubmit(async () => {
  try {
    const answered =
      mode.value === 'confirm'
        ? await kind.confirm(requestId, payment.id)
        : await kind.dispute(requestId, payment.id, reason.value)
    mode.value = 'choice'
    emit('answered', answered)
  } catch (failure) {
    if (!(failure instanceof ApiError) || failure.code !== kind.closedCode) throw failure
    emit('outdated', failure.message)
  }
})

async function dispute() {
  await submit()
  await focusInvalidField()
}
</script>

<template>
  <article class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <dl class="details">
      <div>
        <dt>Montant</dt>
        <dd>{{ formatMoney(payment.amount, payment.currency) }}</dd>
      </div>
      <div>
        <dt>Date</dt>
        <dd>{{ formatDay(payment.paidOn) }}</dd>
      </div>
      <div>
        <dt>État</dt>
        <dd>{{ paymentStatuses[payment.status] }}</dd>
      </div>
    </dl>
    <p v-if="payment.disputeReason" class="break-words whitespace-pre-line">
      <strong>Votre motif : </strong>{{ payment.disputeReason }}
    </p>

    <div v-if="answerable" ref="actions" class="flex flex-col gap-3">
      <template v-if="mode === 'choice'">
        <AppButton @click="show('confirm')">{{ kind.accept }}</AppButton>
        <AppButton variant="secondary" @click="show('dispute')">
          {{ payment.status === 'DISPUTED' ? 'Changer le motif' : 'Contester' }}
        </AppButton>
      </template>

      <template v-else-if="mode === 'confirm'">
        <p>
          <strong>{{ kind.accept }} : {{ formatMoney(payment.amount, payment.currency) }}.</strong>
          Vous ne pourrez plus changer cette réponse.
        </p>
        <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
        <AppButton variant="secondary" :disabled="loading" @click="show('choice')">
          Retour
        </AppButton>
        <AppButton :loading="loading" @click="submit">Oui, confirmer</AppButton>
      </template>

      <form v-else class="flex flex-col gap-3" @submit.prevent="dispute">
        <TextAreaField
          v-model="reason"
          label="Pourquoi contestez-vous ?"
          required
          maxlength="1000"
          :error="error?.fields.reason"
        />
        <AlertMessage v-if="error && !error.fields.reason" variant="error">
          {{ error.message }}
        </AlertMessage>
        <AppButton type="submit" :loading="loading">Envoyer la contestation</AppButton>
        <AppButton variant="secondary" :disabled="loading" @click="show('choice')">
          Retour
        </AppButton>
      </form>
    </div>
  </article>
</template>
