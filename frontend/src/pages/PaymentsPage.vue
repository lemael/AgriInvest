<script setup lang="ts">
import { RouterLink } from 'vue-router'

import { useLoad } from '@/composables/useLoad'
import PaymentList from '@/portfolio/PaymentList.vue'
import { disbursements, repayments } from '@/portfolio/payments'
import { readRequests } from '@/portfolio/readRequests'

const { requestId } = defineProps<{ requestId: string }>()

/** L'API ne lit pas une demande seule : on la cherche parmi les cent dernières. Sans elle, seul le nom manque. */
const { data: request, load } = useLoad(async () => {
  const { items } = await readRequests({ page: 0, size: 100 })
  return items.find(({ id }) => id === requestId)
})
void load()
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Versements et remboursements</h1>
  <p v-if="request" class="font-semibold break-words">{{ request.project.title }}</p>
  <p>
    L'argent passe directement entre l'entreprise et vous. Répondez à chaque déclaration pour que
    vos comptes restent justes.
  </p>
  <PaymentList :kind="disbursements" :request-id="requestId" />
  <PaymentList :kind="repayments" :request-id="requestId" />
  <RouterLink
    :to="{ name: 'portfolio' }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Retour au portefeuille</RouterLink
  >
</template>
