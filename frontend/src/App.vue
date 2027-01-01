<script setup lang="ts">
import { nextTick, useTemplateRef, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'

import NavigationBar from '@/components/NavigationBar.vue'

const route = useRoute()
const main = useTemplateRef('main')

/** Sans rechargement de la page, un lecteur d'écran ne remarque pas le changement : on l'y place. */
watch(
  () => route.path,
  async () => {
    await nextTick()
    main.value?.focus({ preventScroll: true })
  },
)
</script>

<template>
  <div class="flex min-h-dvh flex-col">
    <header class="border-b border-line bg-surface">
      <p class="mx-auto max-w-lg px-5 py-3 text-lg font-extrabold tracking-tight text-leaf-dark">
        AgriInvest
      </p>
    </header>
    <main
      ref="main"
      tabindex="-1"
      class="mx-auto flex w-full max-w-lg grow flex-col gap-4 px-5 py-6 outline-none"
    >
      <RouterView />
    </main>
    <NavigationBar :section="route.meta.section" />
  </div>
</template>
