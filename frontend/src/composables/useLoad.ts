import { shallowRef } from 'vue'

import { ApiError } from '@/services/api'

/** Lit une donnée de l'API. Si `load` est rappelé avant la fin, seule la dernière réponse compte. */
export function useLoad<T>(read: () => Promise<T>) {
  const data = shallowRef<T>()
  const error = shallowRef<ApiError>()
  let lastRequest = 0

  async function load(): Promise<void> {
    const request = ++lastRequest
    data.value = undefined
    error.value = undefined
    try {
      const found = await read()
      if (request === lastRequest) data.value = found
    } catch (failure) {
      if (!(failure instanceof ApiError)) throw failure
      if (request === lastRequest) error.value = failure
    }
  }

  return { data, error, load }
}
