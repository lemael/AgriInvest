<script setup lang="ts">
import { ref } from 'vue'

import TextField from './TextField.vue'

/** Les attributs (autocomplete, hint, error…) vont à `TextField`. */
defineOptions({ inheritAttrs: false })

const model = defineModel<string>({ required: true })
const visible = ref(false)
</script>

<template>
  <div class="flex flex-col">
    <TextField
      v-bind="$attrs"
      v-model="model"
      label="Mot de passe"
      :type="visible ? 'text' : 'password'"
      autocapitalize="none"
      spellcheck="false"
    />
    <label class="flex min-h-12 cursor-pointer items-center gap-3 self-start">
      <input v-model="visible" type="checkbox" class="size-5 accent-leaf" />
      Afficher le mot de passe
    </label>
  </div>
</template>
