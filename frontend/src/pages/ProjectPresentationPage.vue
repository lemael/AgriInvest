<script setup lang="ts">
import { useRouter } from 'vue-router'

import PresentationForm from '@/company-projects/PresentationForm.vue'
import { useDraft } from '@/company-projects/useDraft'
import LoadingState from '@/components/LoadingState.vue'

const { id } = defineProps<{ id: string }>()

const router = useRouter()
const { data: project, error, load } = useDraft(id)
const back = () => router.replace({ name: 'company-project', params: { id } })
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Titre et description</h1>
  <LoadingState v-if="!project" :error="error" @retry="load" />
  <PresentationForm v-else :project="project" @saved="back" />
</template>
