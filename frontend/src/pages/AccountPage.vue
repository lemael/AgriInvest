<script setup lang="ts">
import { RouterLink, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import { useSubmit } from '@/composables/useSubmit'
import { useSession } from '@/stores/session'

const session = useSession()
const router = useRouter()

const roles = { INVESTOR: 'Investisseur', COMPANY: 'Entreprise', ADMIN: 'Administrateur' }

const { loading, error, submit } = useSubmit(async () => {
  await session.logout()
  await router.replace({ name: 'login' })
})
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Mon compte</h1>
  <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
  <dl v-if="session.account" class="flex flex-col gap-3">
    <div>
      <dt class="text-sm text-ink-soft">Adresse e-mail</dt>
      <dd class="font-semibold break-words">{{ session.account.email }}</dd>
    </div>
    <div>
      <dt class="text-sm text-ink-soft">Type de compte</dt>
      <dd class="font-semibold">{{ roles[session.account.role] }}</dd>
    </div>
  </dl>
  <RouterLink
    v-if="session.account?.role === 'INVESTOR'"
    :to="{ name: 'investor-profile' }"
    class="self-start py-3 font-semibold text-leaf underline"
    >Mon profil d'investisseur</RouterLink
  >
  <AppButton variant="secondary" :loading="loading" @click="submit">Se déconnecter</AppButton>
</template>
