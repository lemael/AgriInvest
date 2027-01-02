<script setup lang="ts">
import { computed, nextTick, ref, useTemplateRef } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import PasswordField from '@/components/PasswordField.vue'
import TextField from '@/components/TextField.vue'
import { useSubmit } from '@/composables/useSubmit'
import { ApiError } from '@/services/api'
import { returnPath } from '@/router/returnPath'
import { type Account, useSession } from '@/stores/session'

const session = useSession()
const route = useRoute()
const router = useRouter()
const form = useTemplateRef('form')

const choices: { role: Account['role']; label: string }[] = [
  { role: 'INVESTOR', label: 'Je veux investir' },
  { role: 'COMPANY', label: 'Je cherche un financement' },
]
const role = ref<Account['role']>()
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
  await nextTick()
  form.value?.querySelector<HTMLElement>('[aria-invalid=true]')?.focus()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Créer un compte</h1>
  <AlertMessage v-if="error && !fields.email && !fields.password" variant="error">
    {{ error.message }}
  </AlertMessage>
  <form ref="form" class="flex flex-col gap-4" @submit.prevent="submitThenShowErrors">
    <fieldset class="flex flex-col gap-2">
      <legend class="mb-1.5 font-semibold">Que voulez-vous faire ?</legend>
      <label
        v-for="choice in choices"
        :key="choice.role"
        class="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-outline bg-surface px-4 has-checked:border-leaf has-checked:bg-leaf-soft has-checked:text-leaf-dark"
      >
        <input
          v-model="role"
          type="radio"
          name="role"
          :value="choice.role"
          required
          class="size-5 accent-leaf"
        />
        {{ choice.label }}
      </label>
    </fieldset>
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
