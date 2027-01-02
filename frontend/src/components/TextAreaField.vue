<script setup lang="ts">
import { useId } from 'vue'

/** Les autres attributs (rows, maxlength, required…) vont à la zone de saisie. */
defineOptions({ inheritAttrs: false })

const { label, error } = defineProps<{ label: string; error?: string }>()

const model = defineModel<string>({ required: true })

const id = useId()
const errorId = `${id}-error`
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <label :for="id" class="font-semibold">{{ label }}</label>
    <textarea
      v-bind="$attrs"
      :id="id"
      v-model="model"
      rows="4"
      :aria-describedby="error ? errorId : undefined"
      :aria-invalid="error ? true : undefined"
      class="w-full rounded-xl border bg-surface px-4 py-3 text-base"
      :class="error ? 'border-danger ring-1 ring-danger' : 'border-outline'"
    ></textarea>
    <p v-if="error" :id="errorId" class="text-sm font-medium text-danger">{{ error }}</p>
  </div>
</template>
