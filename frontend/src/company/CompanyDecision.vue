<script setup lang="ts">
import { nextTick, ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useSubmit } from '@/composables/useSubmit'
import { ApiError } from '@/services/api'

import { approveCompany, type CompanyReview, rejectCompany } from './verifications'

const { company } = defineProps<{ company: CompanyReview }>()
const emit = defineEmits<{ decided: [company: CompanyReview]; outdated: [reason: string] }>()

const OUTDATED = ['company-changed', 'decision-already-taken']

const mode = ref<'choice' | 'approve' | 'reject'>('choice')
const reason = ref('')
const actions = useTemplateRef<HTMLElement>('actions')
const focusInvalidField = useInvalidFieldFocus(actions)

/** Le curseur arrive sur la saisie, ou sur le choix sans conséquence. */
async function show(next: typeof mode.value) {
  error.value = undefined
  mode.value = next
  await nextTick()
  actions.value?.querySelector<HTMLElement>('textarea, button')?.focus()
}

const { loading, error, submit } = useSubmit(async () => {
  try {
    const decided =
      mode.value === 'approve'
        ? await approveCompany(company)
        : await rejectCompany(company, reason.value)
    mode.value = 'choice'
    reason.value = ''
    emit('decided', decided)
  } catch (failure) {
    if (!(failure instanceof ApiError) || !OUTDATED.includes(failure.code)) throw failure
    emit('outdated', failure.message)
  }
})

async function reject() {
  await submit()
  await focusInvalidField()
}
</script>

<template>
  <div ref="actions" class="flex flex-col gap-3">
    <template v-if="mode === 'choice'">
      <AppButton v-if="company.verificationStatus !== 'VERIFIED'" @click="show('approve')">
        Accepter l'entreprise
      </AppButton>
      <AppButton
        v-if="company.verificationStatus !== 'REJECTED'"
        variant="secondary"
        @click="show('reject')"
      >
        {{
          company.verificationStatus === 'VERIFIED'
            ? 'Retirer la vérification'
            : "Refuser l'entreprise"
        }}
      </AppButton>
    </template>

    <template v-else-if="mode === 'approve'">
      <p>
        <strong>Accepter cette entreprise ?</strong> Les investisseurs pourront la voir, et elle
        pourra publier ses projets.
      </p>
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton variant="secondary" :disabled="loading" @click="show('choice')">Retour</AppButton>
      <AppButton :loading="loading" @click="submit">Oui, accepter</AppButton>
    </template>

    <form v-else class="flex flex-col gap-3" @submit.prevent="reject">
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
