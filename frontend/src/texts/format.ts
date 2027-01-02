const percent = new Intl.NumberFormat('fr-FR', { style: 'percent', maximumFractionDigits: 2 })

/** Par exemple « 1 500 000 FCFA ». */
export function formatMoney(amount: number, currency: string): string {
  return new Intl.NumberFormat('fr-FR', { style: 'currency', currency }).format(amount)
}

/** Le backend envoie 12 pour 12 %. */
export function formatPercent(rate: number): string {
  return percent.format(rate / 100)
}

export function formatMonths(count: number): string {
  return `${count} mois`
}
