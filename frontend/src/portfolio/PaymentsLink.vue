<script setup lang="ts">
import { RouterLink } from 'vue-router'

import { formatMoney } from '@/texts/format'

/** `unconfirmed` attend une réponse, ou reste contesté. */
const { requestId, unconfirmed, currency, kind } = defineProps<{
  requestId: string
  unconfirmed: number
  currency: string
  kind: 'versements' | 'remboursements'
}>()
</script>

<template>
  <div>
    <p v-if="unconfirmed > 0" class="self-start rounded-xl bg-maize px-3 py-2 font-semibold">
      {{ formatMoney(unconfirmed, currency) }} de {{ kind }} à confirmer
    </p>
    <RouterLink
      :to="{ name: 'payments', params: { requestId } }"
      class="inline-block py-3 font-semibold text-leaf underline"
      >Versements et remboursements</RouterLink
    >
  </div>
</template>
