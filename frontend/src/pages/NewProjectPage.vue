<script setup lang="ts">
import { useRouter } from 'vue-router'

import type { OwnProject } from '@/company-projects/ownProjects'
import PresentationForm from '@/company-projects/PresentationForm.vue'

const router = useRouter()

/** `replace` : le bouton « Retour » ne doit pas proposer de créer le projet une deuxième fois. */
const next = ({ id }: OwnProject) =>
  router.replace({ name: 'project-funding', params: { id } })
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Créer un projet</h1>
  <p>
    Vous indiquerez ensuite le financement. Rien n'est visible par les investisseurs avant la
    publication.
  </p>
  <PresentationForm @saved="next" />
</template>
