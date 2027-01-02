import { defineStore } from 'pinia'
import { ref } from 'vue'

import { api, ApiError, send } from '@/services/api'
import type { components } from '@/types/api'

export type Account = components['schemas']['AccountSummary']

/** Compte connecté. Le backend contrôle les droits : ici, on choisit seulement quoi afficher. */
export const useSession = defineStore('session', () => {
  /** `undefined` tant que le serveur n'a pas répondu, `null` si personne n'est connecté. */
  const account = ref<Account | null>()
  const expired = ref(false)

  /** Demande le compte au serveur, une seule fois. */
  async function load(): Promise<void> {
    if (account.value !== undefined) return
    try {
      account.value = await send(api.GET('/api/v1/auth/me'))
    } catch (error) {
      if (!(error instanceof ApiError && error.code === 'not-authenticated')) throw error
      account.value = null
    }
  }

  async function login(email: string, password: string): Promise<void> {
    account.value = await send(api.POST('/api/v1/auth/login', { body: { email, password } }))
    expired.value = false
  }

  /** Crée le compte sans le connecter. */
  async function register(email: string, password: string, role: Account['role']): Promise<void> {
    await send(api.POST('/api/v1/auth/register', { body: { email, password, role } }))
  }

  async function logout(): Promise<void> {
    await send(api.POST('/api/v1/auth/logout'))
    account.value = null
  }

  function expire(): void {
    account.value = null
    expired.value = true
  }

  return { account, expired, load, login, register, logout, expire }
})
