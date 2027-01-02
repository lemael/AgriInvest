import type { components } from '@/types/api'

import { json } from './open'

type Project = components['schemas']['CatalogProject']

export function project(id: string, changes: Partial<Project> = {}): Project {
  return {
    id,
    title: `Projet ${id}`,
    description: 'Construire un poulailler.\nAcheter les poussins.',
    publishedAt: '2027-01-01T10:00:00Z',
    company: {
      id: '7',
      name: 'AgroPlus',
      sector: 'LIVESTOCK',
      city: 'Bafoussam',
      region: 'WEST',
      foundedOn: null,
      employeeCount: null,
      totalAreaHa: null,
      website: null,
    },
    fundingNeed: {
      amount: 2000000,
      remainingAmount: 1500000,
      minimumInvestment: 50000,
      totalToRepay: 2240000,
      currency: 'XAF',
      interestRatePercent: 12,
      durationMonths: 18,
      repaymentMode: 'MONTHLY',
      expenses: [
        { label: 'Bâtiment', amount: 1200000 },
        { label: 'Poussins', amount: 800000 },
      ],
    },
    ...changes,
  }
}

/** Découpe ces projets en pages, comme le backend. */
export function catalog(projects: Project[]) {
  return (_body: unknown, query: URLSearchParams) => {
    const page = Number(query.get('page') ?? 0)
    const size = Number(query.get('size') ?? 20)
    const items = projects.slice(page * size, (page + 1) * size)
    return json({ items, page, size, totalItems: projects.length })
  }
}
