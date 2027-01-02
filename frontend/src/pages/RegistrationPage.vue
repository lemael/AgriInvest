<script setup lang="ts">
import { computed, ref, useTemplateRef } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import PasswordField from '@/components/PasswordField.vue'
import RadioField from '@/components/RadioField.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useSubmit } from '@/composables/useSubmit'
import { ApiError } from '@/services/api'
import { returnPath } from '@/router/returnPath'
import { useSession } from '@/stores/session'

const session = useSession()
const route = useRoute()
const router = useRouter()
const focusInvalidField = useInvalidFieldFocus(useTemplateRef<HTMLElement>('form'))

const choices = { INVESTOR: 'Je veux investir', COMPANY: 'Je cherche un financement' }
const role = ref<keyof typeof choices | ''>('')
const email = ref('')
const password = ref('')

const { loading, error, submit } = useSubmit(async () => {
  if (!role.value) return
  await session.register(email.value, password.value, role.value)
  try {
    await session.login(email.value, password.value)
  } catch (failure) {
    if (!(failure instanceof ApiError)) throw failure
    // Le compte existe déjà : recommencer l'inscription serait refusé.
    await router.replace({ name: 'login', query: route.query })
    return
  }
  await router.replace(returnPath(route))
})

const fields = computed<Record<string, string>>(() =>
  error.value?.code === 'email-already-used'
    ? { email: error.value.message }
    : (error.value?.fields ?? {}),
)

async function submitThenShowErrors() {
  await submit()
  await focusInvalidField()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Créer un compte</h1>
  <AlertMessage v-if="error && !fields.email && !fields.password" variant="error">
    {{ error.message }}
  </AlertMessage>
  <form ref="form" class="flex flex-col gap-4" @submit.prevent="submitThenShowErrors">
    <RadioField v-model="role" legend="Que voulez-vous faire ?" :options="choices" />
    <TextField
      v-model="email"
      label="Adresse e-mail"
      type="email"
      autocomplete="username"
      required
      :error="fields.email"
    />
    <PasswordField
      v-model="password"
      autocomplete="new-password"
      required
      minlength="12"
      hint="12 caractères au minimum."
      :error="fields.password"
    />
    <AppButton type="submit" :loading="loading">Créer mon compte</AppButton>
  </form>
  <p>
    Déjà un compte ?
    <RouterLink
      :to="{ name: 'login', query: route.query }"
      class="inline-block py-3 font-semibold text-leaf underline"
      >Se connecter</RouterLink
    >
  </p>
</template>
