<script setup lang="ts">
import { useId } from 'vue'

const { label, options, empty } = defineProps<{
  label: string
  /** Valeur envoyée et texte affiché. */
  options: Record<string, string>
  /** Texte du premier choix, qui ne sélectionne rien. */
  empty: string
}>()

const model = defineModel<string>({ required: true })

const id = useId()
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <label :for="id" class="font-semibold">{{ label }}</label>
    <select
      :id="id"
      v-model="model"
      class="min-h-12 w-full rounded-xl border border-outline bg-surface px-3 text-base"
    >
      <option value="">{{ empty }}</option>
      <option v-for="(text, value) in options" :key="value" :value="value">{{ text }}</option>
    </select>
  </div>
</template>
