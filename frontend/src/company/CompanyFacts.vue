<script setup lang="ts">
import { computed } from 'vue'

import { formatArea, formatCount, formatDay } from '@/texts/format'
import { legalForms, regions, sectors } from '@/texts/labels'

import type { CompanyProfile } from './companyProfile'

/** Contient des données privées : seulement pour l'entreprise elle-même et les administrateurs. */
const { company } = defineProps<{ company: CompanyProfile }>()

/** Partage décidé dans ADR-0006. */
const groups = computed(() => [
  {
    title: 'Visible par les investisseurs',
    facts: [
      ['Nom', company.name],
      ['Secteur', sectors[company.sector]],
      ['Ville', company.city],
      ['Région', regions[company.region]],
      ['Date de création', company.foundedOn && formatDay(company.foundedOn)],
      ["Nombre d'employés", company.employeeCount !== null && formatCount(company.employeeCount)],
      ['Superficie', company.totalAreaHa !== null && formatArea(company.totalAreaHa)],
      ['Site web', company.website],
    ],
  },
  {
    title: 'Privé',
    facts: [
      ['Forme juridique', legalForms[company.legalForm]],
      ['Activité précise', company.subSector],
      ['Responsable', company.managerName],
      ["Numéro d'enregistrement", company.registrationNumber],
      ['Numéro fiscal', company.taxNumber],
      ['Téléphone', company.phone],
      ['Adresse e-mail', company.email],
    ],
  },
])
</script>

<template>
  <section
    v-for="group in groups"
    :key="group.title"
    class="flex flex-col gap-3 rounded-xl border border-line bg-surface p-4"
  >
    <h2 class="text-lg font-bold">{{ group.title }}</h2>
    <dl class="details">
      <div v-for="[name, text] in group.facts" :key="`${name}`">
        <dt>{{ name }}</dt>
        <dd class="min-w-0 wrap-anywhere">{{ text || 'Non renseigné' }}</dd>
      </div>
    </dl>
  </section>
</template>
