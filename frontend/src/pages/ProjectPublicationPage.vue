<script setup lang="ts">
import { RouterLink, useRouter } from 'vue-router'

import OwnProjectContent from '@/company-projects/OwnProjectContent.vue'
import { publishProject } from '@/company-projects/ownProjects'
import { useDraft } from '@/company-projects/useDraft'
import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { useSubmit } from '@/composables/useSubmit'

const { id } = defineProps<{ id: string }>()

const router = useRouter()
const { data: project, error: loadError, load } = useDraft(id)

const { loading, error, submit } = useSubmit(async () => {
  await publishProject(id)
  await router.replace({ name: 'company-project', params: { id } })
})
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Vérifiez avant de publier</h1>
  <LoadingState v-if="!project" :error="loadError" @retry="load" />
  <template v-else>
    <p class="text-lg font-bold break-words">{{ project.title }}</p>
    <OwnProjectContent :project="project" />
    <AlertMessage variant="info">
      Après la publication, tous les investisseurs verront ce projet et vous ne pourrez plus le
      modifier. Pour changer quelque chose, il faudra le retirer et en créer un autre.
    </AlertMessage>
    <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
    <AppButton :loading="loading" @click="submit">Publier</AppButton>
  </template>
  <RouterLink
    :to="{ name: 'company-project', params: { id } }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Retour au projet</RouterLink
  >
</template>
