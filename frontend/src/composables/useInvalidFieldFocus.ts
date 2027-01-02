import { nextTick, type Ref } from 'vue'

/** Place le curseur sur le premier champ refusé de ce formulaire. */
export function useInvalidFieldFocus(form: Readonly<Ref<HTMLElement | null>>) {
  return async () => {
    await nextTick()
    form.value?.querySelector<HTMLElement>('[aria-invalid=true]')?.focus()
  }
}
