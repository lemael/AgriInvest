import { nextTick, type Ref, ref } from 'vue'

import { ApiError } from '@/services/api'

import { useInvalidFieldFocus } from './useInvalidFieldFocus'
import { useSubmit } from './useSubmit'

/**
 * Réponse à une demande : accepter après confirmation, ou refuser avec un motif.
 * `actions` contient les boutons et le formulaire.
 */
export function useAnswer<T>(
  actions: Readonly<Ref<HTMLElement | null>>,
  {
    accept,
    refuse,
    answered,
    outdatedCodes,
    outdated,
  }: {
    accept: () => Promise<T>
    refuse: (reason: string) => Promise<T>
    answered: (result: T) => void
    /** Erreurs qui montrent que l'élément affiché n'est plus à jour. */
    outdatedCodes: string[]
    outdated: (message: string) => void
  },
  initialReason = '',
) {
  const mode = ref<'choice' | 'accept' | 'refuse'>('choice')
  const reason = ref(initialReason)
  const focusInvalidField = useInvalidFieldFocus(actions)

  const { loading, error, submit } = useSubmit(async () => {
    try {
      const result = await (mode.value === 'accept' ? accept() : refuse(reason.value))
      mode.value = 'choice'
      answered(result)
    } catch (failure) {
      if (!(failure instanceof ApiError) || !outdatedCodes.includes(failure.code)) throw failure
      outdated(failure.message)
    }
  })

  /** Le curseur arrive sur la saisie, ou sur le choix sans conséquence. */
  async function show(next: typeof mode.value): Promise<void> {
    error.value = undefined
    mode.value = next
    await nextTick()
    actions.value?.querySelector<HTMLElement>('textarea, button')?.focus()
  }

  async function send(): Promise<void> {
    await submit()
    await focusInvalidField()
  }

  return { mode, reason, loading, error, show, send }
}
