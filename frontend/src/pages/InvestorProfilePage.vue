<script setup lang="ts">
import { computed, reactive, useTemplateRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import RadioField from '@/components/RadioField.vue'
import SelectField from '@/components/SelectField.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useLoad } from '@/composables/useLoad'
import { useSubmit } from '@/composables/useSubmit'
import { returnPath } from '@/router/returnPath'
import { readInvestorProfile, saveInvestorProfile } from '@/services/investorProfile'
import { countries } from '@/texts/countries'

const route = useRoute()
const router = useRouter()
const focusInvalidField = useInvalidFieldFocus(useTemplateRef<HTMLElement>('form'))

const types = { INDIVIDUAL: 'Un particulier', ORGANIZATION: 'Une organisation' }
const values = reactive({
  type: '' as keyof typeof types | '',
  name: '',
  firstName: '',
  phone: '',
  city: '',
  country: 'CM',
})

const { data: profile, error: loadError, load } = useLoad(readInvestorProfile)
watch(profile, (found) => {
  if (!found) return
  const { type, name, firstName, phone, city, country } = found
  Object.assign(values, { type, name, firstName: firstName ?? '', phone, city, country })
})
void load()

const { loading, error, submit } = useSubmit(async () => {
  const { type, name, firstName, city, country } = values
  if (!type) return
  // On écrit souvent un numéro avec des espaces, des points ou des tirets.
  const phone = values.phone.replace(/[\s.()-]/g, '')
  const details = { type, name, phone, city, country }
  await saveInvestorProfile(
    { ...details, firstName: type === 'INDIVIDUAL' ? firstName : null },
    Boolean(profile.value),
  )
  await router.replace(returnPath(route, '/compte'))
})
const fields = computed(() => error.value?.fields ?? {})

async function save() {
  await submit()
  await focusInvalidField()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Profil d'investisseur</h1>
  <LoadingState v-if="profile === undefined" :error="loadError" @retry="load" />
  <template v-else>
    <p v-if="!profile">Remplissez ce profil avant votre première demande d'investissement.</p>
    <p>
      L'entreprise ne voit votre téléphone et votre adresse e-mail qu'après avoir accepté votre
      demande.
    </p>
    <form ref="form" class="flex flex-col gap-4" @submit.prevent="save">
      <RadioField v-model="values.type" legend="Vous êtes :" :options="types" />
      <TextField
        v-if="values.type !== 'ORGANIZATION'"
        v-model="values.firstName"
        label="Prénom"
        autocomplete="given-name"
        required
        maxlength="200"
        :error="fields.firstName"
      />
      <TextField
        v-model="values.name"
        :label="values.type === 'ORGANIZATION' ? 'Raison sociale' : 'Nom'"
        :autocomplete="values.type === 'ORGANIZATION' ? 'organization' : 'family-name'"
        required
        maxlength="200"
        :error="fields.name"
      />
      <TextField
        v-model="values.phone"
        label="Téléphone"
        type="tel"
        autocomplete="tel"
        required
        hint="Avec l'indicatif du pays, par exemple +237 690 00 00 00."
        :error="fields.phone"
      />
      <TextField
        v-model="values.city"
        label="Ville"
        autocomplete="address-level2"
        required
        maxlength="100"
        :error="fields.city"
      />
      <SelectField
        v-model="values.country"
        label="Pays"
        :options="countries"
        :error="fields.country"
      />
      <AlertMessage v-if="error && !Object.keys(fields).length" variant="error">
        {{ error.message }}
      </AlertMessage>
      <AppButton type="submit" :loading="loading">Enregistrer</AppButton>
    </form>
  </template>
</template>
