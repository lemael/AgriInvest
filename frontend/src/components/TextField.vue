<script setup lang="ts">
import { computed, useId } from 'vue'

/** Les autres attributs (type, autocomplete, required…) vont à la zone de saisie. */
defineOptions({ inheritAttrs: false })

const { label, hint, error } = defineProps<{
  label: string
  hint?: string
  error?: string
}>()

const model = defineModel<string>({ required: true })

const id = useId()
const errorId = `${id}-error`
const hintId = `${id}-hint`
const describedBy = computed(
  () => [error && errorId, hint && hintId].filter(Boolean).join(' ') || undefined,
)
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <label :for="id" class="font-semibold">{{ label }}</label>
    <!-- Texte de 16 px au minimum : en dessous, l'iPhone agrandit la page pendant la saisie. -->
    <input
      v-bind="$attrs"
      :id="id"
      v-model="model"
      :aria-describedby="describedBy"
      :aria-invalid="error ? true : undefined"
      class="min-h-12 w-full rounded-xl border bg-surface px-4 text-base"
      :class="error ? 'border-danger ring-1 ring-danger' : 'border-outline'"
    />
    <p v-if="error" :id="errorId" class="text-sm font-medium text-danger">{{ error }}</p>
    <p v-if="hint" :id="hintId" class="text-sm text-ink-soft">{{ hint }}</p>
  </div>
</template>
