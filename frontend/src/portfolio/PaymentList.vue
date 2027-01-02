<script setup lang="ts">
import { ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { usePagedList } from '@/composables/usePagedList'

import PaymentCard from './PaymentCard.vue'
import type { PaymentKind } from './payments'

const { kind, requestId } = defineProps<{ kind: PaymentKind; requestId: string }>()

const { items, total, loading, error, hasMore, load, showMore, replace } = usePagedList(
  (query) => kind.list(requestId, query),
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
)
void load()

const notice = ref<string>()

/** L'entreprise a changé ce paiement entre-temps : ce qui est affiché n'est plus vrai. */
function reload(reason: string) {
  notice.value = reason
  void load()
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <div>
      <h2 class="text-lg font-bold">{{ kind.title }}</h2>
      <p class="text-ink-soft">{{ kind.intro }}</p>
    </div>
    <AlertMessage v-if="notice" variant="error">{{ notice }}</AlertMessage>
    <LoadingState v-if="total === undefined" :error="error" @retry="load" />
    <p v-else-if="total === 0">{{ kind.none }}</p>
    <ul ref="list" class="flex flex-col gap-4">
      <li v-for="payment in items" :key="payment.id" tabindex="-1" class="rounded-xl">
        <PaymentCard
          :payment="payment"
          :kind="kind"
          :request-id="requestId"
          @answered="replace"
          @outdated="reload"
        />
      </li>
    </ul>
    <template v-if="total !== undefined">
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton v-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
        Voir plus
      </AppButton>
    </template>
  </section>
</template>
