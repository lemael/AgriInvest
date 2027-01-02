<script setup lang="ts">
import { ref, useTemplateRef } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import { usePagedList } from '@/composables/usePagedList'

import { readRequests } from './readRequests'
import RequestCard from './RequestCard.vue'

const { items, total, loading, error, hasMore, load, showMore, replace } = usePagedList(
  readRequests,
  ({ id }) => id,
  useTemplateRef<HTMLElement>('list'),
  5,
)
void load()

const notice = ref<string>()

/** L'entreprise a répondu entre-temps : ce qui est affiché n'est plus vrai. */
function reload(reason: string) {
  notice.value = reason
  void load()
}
</script>

<template>
  <section v-if="total !== 0" class="flex flex-col gap-4">
    <h2 class="text-lg font-bold">Mes demandes</h2>
    <AlertMessage v-if="notice" variant="error">{{ notice }}</AlertMessage>
    <LoadingState v-if="total === undefined" :error="error" @retry="load" />
    <ul ref="list" class="flex flex-col gap-4">
      <li v-for="request in items" :key="request.id" tabindex="-1" class="rounded-xl">
        <RequestCard :request="request" @cancelled="replace" @outdated="reload" />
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
