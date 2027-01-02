<script setup lang="ts">
import { nextTick, shallowRef, useTemplateRef } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import NavigationBar from '@/components/NavigationBar.vue'
import { ApiError } from '@/services/api'
import { useSession } from '@/stores/session'

const route = useRoute()
const router = useRouter()
const session = useSession()
const main = useTemplateRef('main')
/** Empêche d'ouvrir la première page. */
const startupError = shallowRef<ApiError>()

router.onError((error) => {
  if (error instanceof ApiError) startupError.value = error
})

/** Sans rechargement de la page, un lecteur d'écran ne remarque pas le changement : on l'y place. */
router.afterEach(async (to, from, failure) => {
  const firstOpening = from.matched.length === 0
  if (failure || firstOpening || to.path === from.path) return
  await nextTick()
  main.value?.focus({ preventScroll: true })
})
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
      <template v-if="startupError">
        <AlertMessage variant="error">{{ startupError.message }}</AlertMessage>
        <!-- Une adresse vide recharge la page. -->
        <a href="" class="self-start py-3 font-semibold text-leaf underline">Réessayer</a>
      </template>
      <p v-else-if="route.matched.length === 0" role="status">Chargement…</p>
      <RouterView v-else v-slot="{ Component }">
        <KeepAlive include="ProjectsPage">
          <component :is="Component" />
        </KeepAlive>
      </RouterView>
    </main>
    <NavigationBar
      v-if="session.account"
      :role="session.account.role"
      :section="route.meta.section"
    />
  </div>
</template>
