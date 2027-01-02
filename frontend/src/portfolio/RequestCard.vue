<script setup lang="ts">
import { nextTick, ref, useTemplateRef } from 'vue'
import { RouterLink } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import { useSubmit } from '@/composables/useSubmit'
import { api, ApiError, send } from '@/services/api'
import { formatInstant, formatMoney } from '@/texts/format'
import { requestStatuses } from '@/texts/labels'
import type { components } from '@/types/api'

import PaymentsLink from './PaymentsLink.vue'

type Request = components['schemas']['InvestmentRequestSummary']

const { request } = defineProps<{ request: Request }>()
const emit = defineEmits<{ cancelled: [request: Request]; outdated: [reason: string] }>()

const confirming = ref(false)
const actions = useTemplateRef<HTMLElement>('actions')

/** Le curseur arrive sur le choix sans conséquence. */
async function ask(open: boolean) {
  error.value = undefined
  confirming.value = open
  await nextTick()
  actions.value?.querySelector('button')?.focus()
}

const { loading, error, submit } = useSubmit(async () => {
  const path = { id: request.id }
  try {
    const cancelled = await send(
      api.POST('/api/v1/investment-requests/{id}/cancel', { params: { path } }),
    )
    confirming.value = false
    emit('cancelled', cancelled)
  } catch (failure) {
    if (!(failure instanceof ApiError) || failure.code !== 'investment-request-not-pending') {
      throw failure
    }
    emit('outdated', failure.message)
  }
})
</script>

<template>
  <article class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <div>
      <h3 class="text-lg font-bold break-words">
        <RouterLink
          v-if="request.project.available"
          :to="{ name: 'project', params: { id: request.project.id } }"
          class="text-leaf-dark underline"
          >{{ request.project.title }}</RouterLink
        >
        <template v-else>{{ request.project.title }}</template>
      </h3>
      <p v-if="!request.project.available" class="text-sm">Ce projet n'est plus proposé.</p>
    </div>

    <dl class="details">
      <div>
        <dt>Montant</dt>
        <dd>{{ formatMoney(request.amount, request.currency) }}</dd>
      </div>
      <div>
        <dt>Envoyée le</dt>
        <dd>{{ formatInstant(request.createdAt) }}</dd>
      </div>
      <div>
        <dt>État</dt>
        <dd>{{ requestStatuses[request.status] }}</dd>
      </div>
    </dl>
    <p v-if="request.rejectionReason" class="break-words whitespace-pre-line">
      <strong>Motif : </strong>{{ request.rejectionReason }}
    </p>

    <PaymentsLink
      v-if="request.status === 'ACCEPTED'"
      :request-id="request.id"
      :unconfirmed="request.disbursements.unconfirmed"
      :currency="request.currency"
      kind="versements"
    />
    <div v-if="request.status === 'PENDING'" ref="actions" class="flex flex-col gap-3">
      <AppButton v-if="!confirming" variant="secondary" @click="ask(true)">
        Annuler la demande
      </AppButton>
      <template v-else>
        <p class="font-semibold">Annuler cette demande ?</p>
        <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
        <AppButton variant="secondary" :disabled="loading" @click="ask(false)">
          Non, la garder
        </AppButton>
        <AppButton :loading="loading" @click="submit">Oui, annuler</AppButton>
      </template>
    </div>
  </article>
</template>
