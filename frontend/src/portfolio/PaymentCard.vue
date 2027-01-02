<script setup lang="ts">
import { computed, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import { useAnswer } from '@/composables/useAnswer'
import { formatDay, formatMoney } from '@/texts/format'
import { paymentStatuses } from '@/texts/labels'

import type { Payment, PaymentKind } from './payments'

const { payment, kind, requestId } = defineProps<{
  payment: Payment
  kind: PaymentKind
  requestId: string
}>()
const emit = defineEmits<{ answered: [payment: Payment]; outdated: [reason: string] }>()

const answerable = computed(
  () => payment.status === 'DECLARED' || payment.status === 'DISPUTED',
)
const { mode, reason, loading, error, show, send } = useAnswer(
  useTemplateRef<HTMLElement>('actions'),
  {
    accept: () => kind.confirm(requestId, payment.id),
    refuse: (text) => kind.dispute(requestId, payment.id, text),
    answered: (answered) => emit('answered', answered),
    outdatedCodes: [kind.closedCode],
    outdated: (message) => emit('outdated', message),
  },
  payment.disputeReason ?? '',
)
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
        <AppButton @click="show('accept')">{{ kind.accept }}</AppButton>
        <AppButton variant="secondary" @click="show('refuse')">
          {{ payment.status === 'DISPUTED' ? 'Changer le motif' : 'Contester' }}
        </AppButton>
      </template>

      <template v-else-if="mode === 'accept'">
        <p>
          <strong>{{ kind.accept }} : {{ formatMoney(payment.amount, payment.currency) }}.</strong>
          Vous ne pourrez plus changer cette réponse.
        </p>
        <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
        <AppButton variant="secondary" :disabled="loading" @click="show('choice')">
          Retour
        </AppButton>
        <AppButton :loading="loading" @click="send">Oui, confirmer</AppButton>
      </template>

      <form v-else class="flex flex-col gap-3" @submit.prevent="send">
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
