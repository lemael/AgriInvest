<script setup lang="ts">
import { useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import { useAnswer } from '@/composables/useAnswer'

import { approveCompany, type CompanyReview, rejectCompany } from './verifications'

const { company } = defineProps<{ company: CompanyReview }>()
const emit = defineEmits<{ decided: [company: CompanyReview]; outdated: [reason: string] }>()

const { mode, reason, loading, error, show, send } = useAnswer(
  useTemplateRef<HTMLElement>('actions'),
  {
    accept: () => approveCompany(company),
    refuse: (text) => rejectCompany(company, text),
    answered(decided) {
      reason.value = ''
      emit('decided', decided)
    },
    outdatedCodes: ['company-changed', 'decision-already-taken'],
    outdated: (message) => emit('outdated', message),
  },
)
</script>

<template>
  <div ref="actions" class="flex flex-col gap-3">
    <template v-if="mode === 'choice'">
      <AppButton v-if="company.verificationStatus !== 'VERIFIED'" @click="show('accept')">
        Accepter l'entreprise
      </AppButton>
      <AppButton
        v-if="company.verificationStatus !== 'REJECTED'"
        variant="secondary"
        @click="show('refuse')"
      >
        {{
          company.verificationStatus === 'VERIFIED'
            ? 'Retirer la vérification'
            : "Refuser l'entreprise"
        }}
      </AppButton>
    </template>

    <template v-else-if="mode === 'accept'">
      <p>
        <strong>Accepter cette entreprise ?</strong> Les investisseurs pourront la voir, et elle
        pourra publier ses projets.
      </p>
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton variant="secondary" :disabled="loading" @click="show('choice')">Retour</AppButton>
      <AppButton :loading="loading" @click="send">Oui, accepter</AppButton>
    </template>

    <form v-else class="flex flex-col gap-3" @submit.prevent="send">
      <p>
        L'entreprise lira ce motif : expliquez-lui ce qu'elle doit corriger.
        <template v-if="company.verificationStatus === 'VERIFIED'">
          Les investisseurs ne verront plus cette entreprise ni ses projets.
        </template>
      </p>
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
</template>
