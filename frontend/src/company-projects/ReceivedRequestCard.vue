<script setup lang="ts">
import { computed, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import { useAnswer } from '@/composables/useAnswer'
import { countries } from '@/texts/countries'
import { formatInstant, formatMoney } from '@/texts/format'
import { investorTypes, requestStatuses } from '@/texts/labels'

import { acceptRequest, type ReceivedRequest, rejectRequest } from './receivedRequests'

const { request, projectId, acceptable } = defineProps<{
  request: ReceivedRequest
  projectId: string
  /** Faux si le projet est retiré : il ne reste que le refus. */
  acceptable: boolean
}>()
const emit = defineEmits<{ answered: [request: ReceivedRequest]; outdated: [reason: string] }>()

const investor = computed(() => request.investor)
const name = computed(() =>
  [investor.value.firstName, investor.value.name].filter(Boolean).join(' '),
)
const money = computed(() => formatMoney(request.amount, request.currency))

const { mode, reason, loading, error, show, send } = useAnswer(
  useTemplateRef<HTMLElement>('actions'),
  {
    accept: () => acceptRequest(projectId, request.id),
    refuse: (text) => rejectRequest(projectId, request.id, text),
    answered: (answered) => emit('answered', answered),
    outdatedCodes: ['investment-request-not-pending'],
    outdated: (message) => emit('outdated', message),
  },
)
</script>

<template>
  <article class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4">
    <div>
      <h3 class="text-lg font-bold break-words">{{ name }}</h3>
      <p class="break-words text-ink-soft">
        {{ investorTypes[investor.type] }} · {{ investor.city }},
        {{ countries[investor.country] ?? investor.country }}
      </p>
    </div>
    <dl class="details">
      <div>
        <dt>Montant</dt>
        <dd>{{ money }}</dd>
      </div>
      <div>
        <dt>Reçue le</dt>
        <dd>{{ formatInstant(request.createdAt) }}</dd>
      </div>
      <div>
        <dt>État</dt>
        <dd>{{ requestStatuses[request.status] }}</dd>
      </div>
    </dl>
    <p v-if="investor.phone || investor.email" class="flex flex-col">
      <a
        v-if="investor.phone"
        :href="`tel:${investor.phone}`"
        class="self-start py-3 font-semibold text-leaf underline"
        >{{ investor.phone }}</a
      >
      <a
        v-if="investor.email"
        :href="`mailto:${investor.email}`"
        class="self-start py-3 font-semibold wrap-anywhere text-leaf underline"
        >{{ investor.email }}</a
      >
    </p>
    <p v-if="request.rejectionReason" class="break-words whitespace-pre-line">
      <strong>Motif : </strong>{{ request.rejectionReason }}
    </p>

    <div v-if="request.status === 'PENDING'" ref="actions" class="flex flex-col gap-3">
      <template v-if="mode === 'choice'">
        <p v-if="acceptable">Vous verrez son téléphone et son adresse e-mail après votre accord.</p>
        <AppButton v-if="acceptable" @click="show('accept')">Accepter</AppButton>
        <AppButton variant="secondary" @click="show('refuse')">Refuser</AppButton>
      </template>

      <template v-else-if="mode === 'accept'">
        <p>
          <strong>Accepter {{ money }} de {{ name }} ?</strong> Cette réponse est définitive.
          L'investisseur vous versera l'argent directement, sans passer par AgriInvest.
        </p>
        <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
        <AppButton variant="secondary" :disabled="loading" @click="show('choice')">Retour</AppButton>
        <AppButton :loading="loading" @click="send">Oui, accepter</AppButton>
      </template>

      <form v-else class="flex flex-col gap-3" @submit.prevent="send">
        <p>L'investisseur lira ce motif. Votre refus est définitif.</p>
        <TextAreaField
          v-model="reason"
          label="Motif"
          required
          maxlength="1000"
          :error="error?.fields.reason"
        />
        <AlertMessage v-if="error && !error.fields.reason" variant="error">
          {{ error.message }}
        </AlertMessage>
        <AppButton type="submit" :loading="loading">Envoyer le refus</AppButton>
        <AppButton variant="secondary" :disabled="loading" @click="show('choice')">Retour</AppButton>
      </form>
    </div>
  </article>
</template>
