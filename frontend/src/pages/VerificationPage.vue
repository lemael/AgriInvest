<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef, watch } from 'vue'
import { RouterLink } from 'vue-router'

import CompanyDecision from '@/company/CompanyDecision.vue'
import CompanyFacts from '@/company/CompanyFacts.vue'
import { type CompanyReview, readCompany } from '@/company/verifications'
import AlertMessage from '@/components/AlertMessage.vue'
import LoadingState from '@/components/LoadingState.vue'
import { useLoad } from '@/composables/useLoad'

const { id } = defineProps<{ id: string }>()

const { data: company, error, load } = useLoad(() => readCompany(id))
const notice = ref<string>()
const state = useTemplateRef<HTMLElement>('state')
const title = computed(() => company.value?.name ?? "Dossier d'une entreprise")

watch(
  () => id,
  () => {
    notice.value = undefined
    void load()
  },
  { immediate: true },
)
watch(title, (text) => (document.title = `${text} – AgriInvest`))

/** Montre la décision et y place le lecteur d'écran. */
async function show(decided: CompanyReview) {
  notice.value = undefined
  company.value = decided
  await nextTick()
  state.value?.focus()
}

/** Le dossier affiché n'est plus le bon : le relire avant de décider. */
function reload(reason: string) {
  notice.value = reason
  void load()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight break-words">{{ title }}</h1>
  <AlertMessage v-if="notice" variant="error">{{ notice }}</AlertMessage>
  <LoadingState v-if="!company" :error="error" @retry="load" />
  <template v-else>
    <div ref="state" tabindex="-1" class="rounded-xl">
      <AlertMessage v-if="company.verificationStatus === 'PENDING'" variant="info">
        Ce dossier attend votre décision.
      </AlertMessage>
      <AlertMessage v-else-if="company.verificationStatus === 'VERIFIED'" variant="success">
        Cette entreprise est vérifiée. Les investisseurs peuvent la voir.
      </AlertMessage>
      <AlertMessage v-else variant="info">
        <p class="font-semibold">Cette entreprise est refusée.</p>
        <p class="wrap-anywhere whitespace-pre-line">
          <strong>Motif : </strong>{{ company.rejectionReason }}
        </p>
      </AlertMessage>
    </div>
    <CompanyFacts :company="company" />
    <CompanyDecision :company="company" @decided="show" @outdated="reload" />
  </template>
  <RouterLink
    :to="{ name: 'verifications' }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Retour aux dossiers</RouterLink
  >
</template>
