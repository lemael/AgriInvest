import { useRouter } from 'vue-router'

import { useLoad } from '@/composables/useLoad'

import { readOwnProject } from './ownProjects'

/** Lit un brouillon. Un projet publié ne change plus : on retourne alors sur sa page. */
export function useDraft(id: string) {
  const router = useRouter()
  const draft = useLoad(async () => {
    const project = await readOwnProject(id)
    if (project.status !== 'DRAFT') {
      await router.replace({ name: 'company-project', params: { id } })
    }
    return project
  })
  void draft.load()
  return draft
}
