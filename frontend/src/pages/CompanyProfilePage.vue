<script setup lang="ts">
import { computed, ref, shallowRef, useTemplateRef, watch } from 'vue'
import { useRouter } from 'vue-router'

import { readCompanyProfile, saveCompanyProfile } from '@/company/companyProfile'
import { checkForm, toDetails, toForm } from '@/company/profileForm'
import AlertMessage from '@/components/AlertMessage.vue'
import AppButton from '@/components/AppButton.vue'
import LoadingState from '@/components/LoadingState.vue'
import SelectField from '@/components/SelectField.vue'
import TextField from '@/components/TextField.vue'
import { useInvalidFieldFocus } from '@/composables/useInvalidFieldFocus'
import { useLoad } from '@/composables/useLoad'
import { useSubmit } from '@/composables/useSubmit'
import { legalForms, regions, sectors } from '@/texts/labels'

const router = useRouter()
const focusInvalidField = useInvalidFieldFocus(useTemplateRef<HTMLElement>('form'))

const values = ref(toForm(null))
const { data: profile, error: loadError, load } = useLoad(readCompanyProfile)
watch(profile, (found) => {
  if (found) values.value = toForm(found)
})
void load()

const invalid = shallowRef<Record<string, string>>({})
const { loading, error, submit } = useSubmit(async () => {
  await saveCompanyProfile(toDetails(values.value), Boolean(profile.value))
  await router.replace({ name: 'my-company' })
})
const fields = computed(() => ({ ...error.value?.fields, ...invalid.value }))

async function save() {
  error.value = undefined
  invalid.value = checkForm(values.value)
  if (!Object.keys(invalid.value).length) await submit()
  await focusInvalidField()
}
</script>

<template>
  <h1 class="text-2xl font-extrabold tracking-tight">Profil de l'entreprise</h1>
  <LoadingState v-if="profile === undefined" :error="loadError" @retry="load" />
  <template v-else>
    <AlertMessage v-if="profile?.verificationStatus === 'VERIFIED'" variant="info">
      Si vous changez le nom, la forme juridique, un numéro officiel, le responsable ou le site
      web, votre entreprise sera vérifiée à nouveau. En attendant, les investisseurs ne la verront
      plus.
    </AlertMessage>
    <form ref="form" class="flex flex-col gap-4" @submit.prevent="save">
      <h2 class="text-lg font-bold">Visible par les investisseurs</h2>
      <TextField
        v-model="values.name"
        label="Nom de l'entreprise"
        autocomplete="organization"
        required
        maxlength="200"
        :error="fields.name"
      />
      <SelectField
        v-model="values.sector"
        label="Secteur"
        empty="Choisir"
        :options="sectors"
        :error="fields.sector"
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
        v-model="values.region"
        label="Région"
        empty="Choisir"
        :options="regions"
        :error="fields.region"
      />
      <p class="text-ink-soft">Les informations suivantes sont facultatives.</p>
      <TextField
        v-model="values.foundedOn"
        label="Date de création"
        type="date"
        :error="fields.foundedOn"
      />
      <TextField
        v-model="values.employeeCount"
        label="Nombre d'employés"
        inputmode="numeric"
        :error="fields.employeeCount"
      />
      <TextField
        v-model="values.totalAreaHa"
        label="Superficie (hectares)"
        inputmode="decimal"
        :error="fields.totalAreaHa"
      />
      <TextField
        v-model="values.website"
        label="Site web"
        inputmode="url"
        autocomplete="url"
        maxlength="500"
        hint="Par exemple https://www.exemple.com."
        :error="fields.website"
      />

      <h2 class="mt-4 text-lg font-bold">Privé</h2>
      <p>
        AgriInvest utilise ces informations pour vérifier votre entreprise. Les investisseurs ne
        les voient pas.
      </p>
      <SelectField
        v-model="values.legalForm"
        label="Forme juridique"
        empty="Choisir"
        :options="legalForms"
        :error="fields.legalForm"
      />
      <p class="text-ink-soft">
        Les informations suivantes sont facultatives, mais elles aident à la vérification.
      </p>
      <TextField
        v-model="values.subSector"
        label="Activité précise"
        maxlength="200"
        hint="Par exemple volaille, porcs ou maïs."
        :error="fields.subSector"
      />
      <TextField
        v-model="values.managerName"
        label="Nom du responsable"
        autocomplete="name"
        maxlength="200"
        :error="fields.managerName"
      />
      <TextField
        v-model="values.registrationNumber"
        label="Numéro d'enregistrement"
        maxlength="100"
        :error="fields.registrationNumber"
      />
      <TextField
        v-model="values.taxNumber"
        label="Numéro fiscal"
        maxlength="100"
        :error="fields.taxNumber"
      />
      <TextField
        v-model="values.phone"
        label="Téléphone"
        type="tel"
        autocomplete="tel"
        hint="Avec l'indicatif du pays, par exemple +237 690 00 00 00."
        :error="fields.phone"
      />
      <TextField
        v-model="values.email"
        label="Adresse e-mail"
        type="email"
        autocomplete="email"
        maxlength="254"
        :error="fields.email"
      />
      <AlertMessage v-if="error && !Object.keys(fields).length" variant="error">
        {{ error.message }}
      </AlertMessage>
      <AppButton type="submit" :loading="loading">Enregistrer</AppButton>
    </form>
  </template>
</template>
