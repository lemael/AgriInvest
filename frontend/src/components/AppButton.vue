<script setup lang="ts">
const {
  variant = 'primary',
  type = 'button',
  loading = false,
  disabled = false,
} = defineProps<{
  variant?: 'primary' | 'secondary'
  type?: 'button' | 'submit'
  /** Bloque le bouton pendant un envoi, pour éviter de l'envoyer deux fois. */
  loading?: boolean
  disabled?: boolean
}>()

const variants = {
  primary: 'border-leaf bg-leaf text-surface enabled:hover:border-leaf-dark enabled:hover:bg-leaf-dark',
  secondary: 'border-leaf bg-surface text-leaf enabled:hover:bg-leaf-soft enabled:hover:text-leaf-dark',
}
</script>

<template>
  <button
    :type="type"
    :disabled="disabled || loading"
    :aria-busy="loading || undefined"
    class="inline-flex min-h-12 cursor-pointer items-center justify-center gap-2 rounded-xl border-2 px-5 py-2 text-base font-semibold transition-colors disabled:cursor-not-allowed"
    :class="[variants[variant], { 'opacity-50': disabled && !loading }]"
  >
    <span
      v-if="loading"
      aria-hidden="true"
      class="size-5 rounded-full border-2 border-current border-t-transparent motion-safe:animate-spin"
    ></span>
    <slot />
  </button>
</template>
