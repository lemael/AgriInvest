<script setup lang="ts">
import { useRouter } from 'vue-router'

import FundingForm from '@/company-projects/FundingForm.vue'
import { useDraft } from '@/company-projects/useDraft'
import LoadingState from '@/components/LoadingState.vue'

const { id } = defineProps<{ id: string }>()

const router = useRouter()
const { data: project, error, load } = useDraft(id)
const back = () => router.replace({ name: 'company-project', params: { id } })
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Besoin de financement</h1>
  <LoadingState v-if="!project" :error="error" @retry="load" />
  <template v-else>
    <p class="font-semibold break-words">{{ project.title }}</p>
    <FundingForm :project="project" @saved="back" />
  </template>
</template>
