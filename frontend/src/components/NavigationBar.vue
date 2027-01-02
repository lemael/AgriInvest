<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'

import type { Section } from '@/router'
import type { Account } from '@/stores/session'

const { role, section } = defineProps<{ role: Account['role']; section?: Section }>()

const allEntries: { section: Section; label: string; icon: string; role?: Account['role'] }[] = [
  {
    section: 'projects',
    label: 'Projets',
    role: 'INVESTOR',
    // Jeune plante
    icon: 'M12 21v-9m0 0c0-4 2.5-7 8-7 0 5-3 7-8 7Zm0 3c0-3.5-2.5-6-7.5-6 0 4.5 3 6 7.5 6Z',
  },
  {
    section: 'portfolio',
    label: 'Portefeuille',
    role: 'INVESTOR',
    // Portefeuille fermé
    icon: 'M4 7.500A2.5 2.5 0 0 1 6.5 5H17v3M4 7.500V17a2 2 0 0 0 2 2h14V8H4.500M16 13.500h.01',
  },
  {
    section: 'my-company',
    label: 'Entreprise',
    role: 'COMPANY',
    // Grange
    icon: 'M4 20V10l8-6 8 6v10H4Zm5 0v-6h6v6',
  },
  {
    section: 'verifications',
    label: 'Vérifications',
    role: 'ADMIN',
    // Liste cochée
    icon: 'm4 7 2 2 3-4M4 17l2 2 3-4M13 7h7M13 17h7',
  },
  {
    section: 'account',
    label: 'Compte',
    // Personne
    icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Zm-7.5 8c.700-3.5 3.7-5 7.5-5s6.8 1.5 7.5 5',
  },
]
const entries = computed(() => allEntries.filter((entry) => !entry.role || entry.role === role))
</script>

<template>
  <nav
    aria-label="Navigation principale"
    class="sticky bottom-0 border-t border-line bg-surface pb-[env(safe-area-inset-bottom)]"
  >
    <ul class="mx-auto flex max-w-lg">
      <li v-for="entry in entries" :key="entry.section" class="flex-1">
        <!-- « page » pour la page elle-même, « true » pour une page de la même rubrique. -->
        <RouterLink v-slot="{ href, navigate, isExactActive }" :to="{ name: entry.section }" custom>
          <a
            :href="href"
            :aria-current="isExactActive ? 'page' : entry.section === section ? 'true' : undefined"
            class="flex min-h-14 flex-col items-center justify-center gap-0.5 py-1.5 text-sm font-semibold text-ink-soft -outline-offset-3 hover:text-leaf-dark aria-[current]:text-leaf"
            @click="navigate"
          >
            <span
              class="rounded-full px-4 py-0.5"
              :class="{ 'bg-leaf-soft': entry.section === section }"
            >
              <svg
                aria-hidden="true"
                viewBox="0 0 24 24"
                class="size-6 fill-none stroke-current stroke-2"
                stroke-linecap="round"
                stroke-linejoin="round"
              >
                <path :d="entry.icon" />
              </svg>
            </span>
            {{ entry.label }}
          </a>
        </RouterLink>
      </li>
    </ul>
  </nav>
</template>
