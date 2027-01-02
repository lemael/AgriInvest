<script setup lang="ts">
import { ref } from 'vue'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import PasswordField from '@/components/PasswordField.vue'
import RadioField from '@/components/RadioField.vue'
import SelectField from '@/components/SelectField.vue'
import TextAreaField from '@/components/TextAreaField.vue'
import TextField from '@/components/TextField.vue'

/** Classes écrites en entier : Tailwind ne trouve pas un nom composé pendant l'exécution. */
const colors = [
  { name: 'ground', sample: 'bg-ground' },
  { name: 'surface', sample: 'bg-surface' },
  { name: 'line', sample: 'bg-line' },
  { name: 'outline', sample: 'bg-outline' },
  { name: 'ink-soft', sample: 'bg-ink-soft' },
  { name: 'ink', sample: 'bg-ink' },
  { name: 'leaf-soft', sample: 'bg-leaf-soft' },
  { name: 'leaf', sample: 'bg-leaf' },
  { name: 'leaf-dark', sample: 'bg-leaf-dark' },
  { name: 'maize', sample: 'bg-maize' },
  { name: 'danger-soft', sample: 'bg-danger-soft' },
  { name: 'danger', sample: 'bg-danger' },
]

const city = ref('Bafoussam')
const region = ref('')
const choice = ref('A')
const reason = ref('')
const phone = ref('690000000')
</script>

<template>
  <main class="mx-auto flex max-w-lg flex-col gap-10 px-5 py-8">
    <h1 class="text-3xl font-extrabold tracking-tight text-leaf-dark">Styles d'AgriInvest</h1>

    <section class="flex flex-col gap-4">
      <h2 class="text-xl font-bold">Couleurs</h2>
      <ul class="grid grid-cols-3 gap-3 text-sm">
        <li v-for="color in colors" :key="color.name">
          <div class="h-12 rounded-xl border border-line" :class="color.sample"></div>
          {{ color.name }}
        </li>
      </ul>
    </section>

    <section class="flex flex-col gap-4">
      <h2 class="text-xl font-bold">Boutons</h2>
      <div class="flex flex-wrap gap-3">
        <AppButton>Investir</AppButton>
        <AppButton variant="secondary">S'abonner</AppButton>
        <AppButton loading>Envoyer</AppButton>
        <AppButton disabled>Publier</AppButton>
      </div>
    </section>

    <section class="flex flex-col gap-4">
      <h2 class="text-xl font-bold">Champs</h2>
      <TextField v-model="city" label="Ville" />
      <TextField
        v-model="phone"
        label="Téléphone"
        type="tel"
        hint="Exemple : +237690000000"
        error="Le téléphone doit être au format international, sans espace."
      />
      <PasswordField model-value="un-mot-de-passe" hint="12 caractères au minimum." />
      <RadioField v-model="choice" legend="Vous êtes :" :options="{ A: 'Un particulier', B: 'Une organisation' }" />
      <SelectField v-model="region" label="Région" empty="Toutes" :options="{ WEST: 'Ouest' }" />
      <TextAreaField v-model="reason" label="Motif" error="Le motif est obligatoire." />
    </section>

    <section class="flex flex-col gap-4">
      <h2 class="text-xl font-bold">Messages</h2>
      <AlertMessage variant="info">Votre entreprise attend sa vérification.</AlertMessage>
      <AlertMessage variant="success">Votre demande est envoyée.</AlertMessage>
      <AlertMessage variant="error">Le montant dépasse le reste à financer.</AlertMessage>
    </section>
  </main>
</template>
