<script setup lang="ts">
import { RouterLink } from 'vue-router'

import CompanyFacts from '@/company/CompanyFacts.vue'
import { readCompanyProfile } from '@/company/companyProfile'
import AlertMessage from '@/components/AlertMessage.vue'
import LoadingState from '@/components/LoadingState.vue'
import { useLoad } from '@/composables/useLoad'

const { data: company, error, load } = useLoad(readCompanyProfile)
void load()
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Mon entreprise</h1>
  <LoadingState v-if="company === undefined" :error="error" @retry="load" />
  <template v-else>
    <p v-if="!company">
      Présentez votre entreprise. Après sa vérification par AgriInvest, vous pourrez publier un
      projet et recevoir des demandes d'investissement.
    </p>
    <AlertMessage v-else-if="company.verificationStatus === 'PENDING'" variant="info">
      Votre entreprise attend sa vérification. Les investisseurs ne la voient pas encore.
    </AlertMessage>
    <AlertMessage v-else-if="company.verificationStatus === 'VERIFIED'" variant="success">
      Votre entreprise est vérifiée. Les investisseurs peuvent la voir.
    </AlertMessage>
    <AlertMessage v-else variant="info">
      <p class="font-semibold">Votre entreprise n'a pas été acceptée.</p>
      <p class="wrap-anywhere whitespace-pre-line">
        <strong>Motif : </strong>{{ company.rejectionReason }}
      </p>
      <p>Corrigez votre profil et enregistrez-le : il sera vérifié à nouveau.</p>
    </AlertMessage>
    <RouterLink
      :to="{ name: 'company-profile' }"
      class="self-start py-3 font-semibold text-leaf underline"
      >{{ company ? 'Modifier le profil' : 'Remplir le profil' }}</RouterLink
    >
    <RouterLink
      v-if="company"
      :to="{ name: 'company-projects' }"
      class="inline-flex min-h-12 items-center justify-center rounded-xl bg-leaf px-5 py-2 font-semibold text-surface hover:bg-leaf-dark"
      >Mes projets</RouterLink
    >
    <CompanyFacts v-if="company" :company="company" />
  </template>
</template>
