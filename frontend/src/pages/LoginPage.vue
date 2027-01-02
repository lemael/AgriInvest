<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import PasswordField from '@/components/PasswordField.vue'
import TextField from '@/components/TextField.vue'
import { useSubmit } from '@/composables/useSubmit'
import { returnPath } from '@/router/returnPath'
import { useSession } from '@/stores/session'

const session = useSession()
const route = useRoute()
const router = useRouter()

const email = ref('')
const password = ref('')

const { loading, error, submit } = useSubmit(async () => {
  await session.login(email.value, password.value)
  await router.replace(returnPath(route))
})
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Connexion</h1>
  <AlertMessage v-if="error" variant="error">{{ error.message }}</AlertMessage>
  <AlertMessage v-else-if="session.expired" variant="info">
    Votre session a expiré. Reconnectez-vous.
  </AlertMessage>
  <form class="flex flex-col gap-4" @submit.prevent="submit">
    <TextField
      v-model="email"
      label="Adresse e-mail"
      type="email"
      autocomplete="username"
      required
    />
    <PasswordField v-model="password" autocomplete="current-password" required />
    <AppButton type="submit" :loading="loading">Se connecter</AppButton>
  </form>
  <p>
    Pas encore de compte ?
    <RouterLink
      :to="{ name: 'registration', query: route.query }"
      class="inline-block py-3 font-semibold text-leaf underline"
      >Créer un compte</RouterLink
    >
  </p>
</template>
