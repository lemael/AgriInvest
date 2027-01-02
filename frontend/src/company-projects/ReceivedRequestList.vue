<script setup lang="ts">
import { ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { usePagedList } from '@/composables/usePagedList'

import ReceivedRequestCard from './ReceivedRequestCard.vue'
import { listReceivedRequests, type ReceivedRequest } from './receivedRequests'

const { projectId, acceptable } = defineProps<{ projectId: string; acceptable: boolean }>()
const emit = defineEmits<{ accepted: [amount: number] }>()

const { items, total, loading, error, hasMore, load, showMore, replace } = usePagedList(
  (page) => listReceivedRequests(projectId, page),
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
)
void load()

const notice = ref<string>()

function show(answered: ReceivedRequest) {
  notice.value = undefined
  void replace(answered)
  if (answered.status === 'ACCEPTED') emit('accepted', answered.amount)
}

/** L'investisseur a annulé entre-temps : ce qui est affiché n'est plus vrai. */
function reload(reason: string) {
  notice.value = reason
  void load()
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <h2 class="text-lg font-bold">Demandes reçues</h2>
    <AlertMessage v-if="notice" variant="error">{{ notice }}</AlertMessage>
    <LoadingState v-if="total === undefined" :error="error" @retry="load" />
    <p v-else-if="total === 0">Aucune demande pour le moment.</p>
    <ul ref="list" class="flex flex-col gap-4">
      <li v-for="request in items" :key="request.id" tabindex="-1" class="rounded-xl">
        <ReceivedRequestCard
          :request="request"
          :project-id="projectId"
          :acceptable="acceptable"
          @answered="show"
          @outdated="reload"
        />
      </li>
    </ul>
    <template v-if="total !== undefined">
      <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
      <AppButton v-if="hasMore" variant="secondary" :loading="loading" @click="showMore">
        Voir plus de demandes
      </AppButton>
    </template>
  </section>
</template>
