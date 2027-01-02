<script setup lang="ts">
import { computed, reactive, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useSubmit } from '@/composables/useSubmit'

import { type OwnProject, savePresentation } from './ownProjects'

/** Sans `project`, le formulaire crée un brouillon. */
const { project } = defineProps<{ project?: OwnProject }>()
const emit = defineEmits<{ saved: [project: OwnProject] }>()

const values = reactive({ title: project?.title ?? '', description: project?.description ?? '' })
const focusInvalidField = useInvalidFieldFocus(useTemplateRef<HTMLElement>('form'))

const { loading, error, submit } = useSubmit(async () =>
  emit('saved', await savePresentation({ ...values }, project?.id)),
)
const fields = computed(() => error.value?.fields ?? {})

async function save() {
  await submit()
  await focusInvalidField()
}
</script>

<template>
  <form ref="form" class="flex flex-col gap-4" @submit.prevent="save">
    <TextField
      v-model="values.title"
      label="Titre"
      autocomplete="off"
      required
      maxlength="150"
      hint="Par exemple : Agrandissement du poulailler."
      :error="fields.title"
    />
    <p>
      Expliquez ce que vous voulez faire, pourquoi, et comment vous comptez rembourser.
    </p>
    <TextAreaField
      v-model="values.description"
      label="Description"
      required
      maxlength="5000"
      :error="fields.description"
    />
    <AlertMessage v-if="error && !Object.keys(fields).length" variant="error">
      {{ error.message }}
    </AlertMessage>
    <AppButton type="submit" :loading="loading">Enregistrer</AppButton>
  </form>
</template>
