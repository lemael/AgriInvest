<script setup lang="ts">
import type { ApiError } from '@/services/api'

import AlertMessage from './AlertMessage.vue'
import AppButton from './AppButton.vue'

/** À afficher tant qu'une donnée manque : chargement, ou erreur avec un nouvel essai. */
const { error } = defineProps<{ error?: ApiError }>()
const emit = defineEmits<{ retry: [] }>()
</script>

<template>
  <div v-if="error" class="flex flex-col gap-4">
    <AlertMessage variant="error">{{ error.message }}</AlertMessage>
    <AppButton @click="emit('retry')">Réessayer</AppButton>
  </div>
  <p v-else role="status">Chargement…</p>
</template>
