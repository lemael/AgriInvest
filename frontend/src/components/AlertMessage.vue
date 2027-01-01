<script setup lang="ts">
const { variant } = defineProps<{ variant: 'info' | 'success' | 'error' }>()

const variants = {
  info: 'border-outline bg-surface text-ink',
  success: 'border-leaf bg-leaf-soft text-leaf-dark',
  error: 'border-danger bg-danger-soft text-danger',
}
</script>

<template>
  <div
    :role="variant === 'error' ? 'alert' : 'status'"
    class="rounded-xl border px-4 py-3"
    :class="variants[variant]"
  >
    <strong v-if="variant === 'error'">Erreur : </strong><slot />
  </div>
</template>
