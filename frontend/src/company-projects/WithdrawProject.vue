<script setup lang="ts">
import { nextTick, ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import { useSubmit } from '@/composables/useSubmit'

import { type OwnProject, withdrawProject } from './ownProjects'

const { id } = defineProps<{ id: string }>()
const emit = defineEmits<{ withdrawn: [project: OwnProject] }>()

const confirming = ref(false)
const actions = useTemplateRef<HTMLElement>('actions')

/** Le curseur arrive sur le choix sans conséquence. */
async function ask(open: boolean) {
  error.value = undefined
  confirming.value = open
  await nextTick()
  actions.value?.querySelector('button')?.focus()
}

const { loading, error, submit } = useSubmit(async () =>
  emit('withdrawn', await withdrawProject(id)),
)
</script>

<template>
  <div ref="actions" class="flex flex-col gap-3">
    <AppButton v-if="!confirming" variant="secondary" @click="ask(true)">
      Retirer le projet
    </AppButton>
    <template v-else>
      <p>
        <strong>Retirer ce projet ?</strong> C'est définitif : les investisseurs ne le verront
        plus, et vous ne pourrez plus accepter de demande. Les demandes déjà acceptées ne changent
        pas.
      </p>
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton variant="secondary" :disabled="loading" @click="ask(false)">Retour</AppButton>
      <AppButton :loading="loading" @click="submit">Oui, retirer</AppButton>
    </template>
  </div>
</template>
