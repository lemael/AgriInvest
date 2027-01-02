import { ref, shallowRef } from 'vue'

import { ApiError } from '@/services/api'

/** Suit un envoi à l'API : en cours, puis réussi ou refusé. Un second envoi attend la fin du premier. */
export function useSubmit(action: () => Promise<void>) {
  const loading = ref(false)
  const error = shallowRef<ApiError>()

  async function submit(): Promise<void> {
    if (loading.value) return
    loading.value = true
    error.value = undefined
    try {
      await action()
    } catch (failure) {
      if (!(failure instanceof ApiError)) throw failure
      error.value = failure
    } finally {
      loading.value = false
    }
  }

  return { loading, error, submit }
}
