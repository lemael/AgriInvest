<script setup lang="ts">
import { useId } from 'vue'

const { legend, options } = defineProps<{
  legend: string
  /** Valeur envoyée et texte affiché. */
  options: Record<string, string>
}>()

const model = defineModel<string>({ required: true })

const name = useId()
</script>

<template>
  <fieldset class="flex flex-col gap-2">
    <legend class="mb-1.5 font-semibold">{{ legend }}</legend>
    <label
      v-for="(text, value) in options"
      :key="value"
      class="flex min-h-12 cursor-pointer items-center gap-3 rounded-xl border border-outline bg-surface px-4 has-checked:border-leaf has-checked:bg-leaf-soft has-checked:text-leaf-dark"
    >
      <input
        v-model="model"
        type="radio"
        :name="name"
        :value="value"
        required
        class="size-5 shrink-0 accent-leaf"
      />
      {{ text }}
    </label>
  </fieldset>
</template>
