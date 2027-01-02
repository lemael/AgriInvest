<script setup lang="ts">
import { useId } from 'vue'

const { label, options, empty, error } = defineProps<{
  label: string
  /** Valeur envoyée et texte affiché. */
  options: Record<string, string>
  /** Texte d'un premier choix, qui ne sélectionne rien. */
  empty?: string
  error?: string
}>()

const model = defineModel<string>({ required: true })

const id = useId()
const errorId = `${id}-error`
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <label :for="id" class="font-semibold">{{ label }}</label>
    <select
      :id="id"
      v-model="model"
      :aria-describedby="error ? errorId : undefined"
      :aria-invalid="error ? true : undefined"
      class="min-h-12 w-full rounded-xl border bg-surface px-3 text-base"
      :class="error ? 'border-danger ring-1 ring-danger' : 'border-outline'"
    >
      <option v-if="empty" value="">{{ empty }}</option>
      <option v-for="(text, value) in options" :key="value" :value="value">{{ text }}</option>
    </select>
    <p v-if="error" :id="errorId" class="text-sm font-medium text-danger">{{ error }}</p>
  </div>
</template>
