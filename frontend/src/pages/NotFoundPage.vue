<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Page introuvable</h1>
  <p>Cette adresse n'existe pas ou n'existe plus.</p>
  <RouterLink :to="{ name: 'projects' }" class="font-semibold text-leaf underline">
    Voir les projets à financer
  </RouterLink>
</template>
