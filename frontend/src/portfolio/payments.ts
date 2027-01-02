import { api, send } from '@/services/api'
import type { components } from '@/types/api'

type Disbursement = components['schemas']['DisbursementSummary']
type Repayment = components['schemas']['RepaymentSummary']
type Query = { page: number; size: number }

/** Argent déclaré par l'entreprise. `paidOn` est le jour où l'argent a changé de mains. */
export type Payment = Omit<Disbursement, 'receivedOn'> & { paidOn: string }

const fromDisbursement = ({ receivedOn, ...payment }: Disbursement) => ({
  ...payment,
  paidOn: receivedOn,
})
const fromRepayment = ({ repaidOn, ...payment }: Repayment) => ({ ...payment, paidOn: repaidOn })

/** Versements : de l'investisseur à l'entreprise. */
export const disbursements = {
  title: 'Vos versements',
  intro: "Argent que l'entreprise dit avoir reçu de vous.",
  none: "L'entreprise n'a encore déclaré aucun versement.",
  accept: "J'ai bien versé cette somme",
  closedCode: 'disbursement-closed',
  async list(requestId: string, query: Query) {
    const page = await send(
      api.GET('/api/v1/investment-requests/{requestId}/disbursements', {
        params: { path: { requestId }, query },
      }),
    )
    return { ...page, items: page.items.map(fromDisbursement) }
  },
  async confirm(requestId: string, id: string) {
    const path = { requestId, id }
    return fromDisbursement(
      await send(
        api.POST('/api/v1/investment-requests/{requestId}/disbursements/{id}/confirm', {
          params: { path },
        }),
      ),
    )
  },
  async dispute(requestId: string, id: string, reason: string) {
    const path = { requestId, id }
    return fromDisbursement(
      await send(
        api.POST('/api/v1/investment-requests/{requestId}/disbursements/{id}/dispute', {
          params: { path },
          body: { reason },
        }),
      ),
    )
  },
}

export type PaymentKind = typeof disbursements

/** Remboursements : de l'entreprise à l'investisseur. */
export const repayments: PaymentKind = {
  title: 'Remboursements reçus',
  intro: "Argent que l'entreprise dit vous avoir rendu.",
  none: "L'entreprise n'a encore déclaré aucun remboursement.",
  accept: "J'ai bien reçu cette somme",
  closedCode: 'repayment-closed',
  async list(requestId, query) {
    const page = await send(
      api.GET('/api/v1/investment-requests/{requestId}/repayments', {
        params: { path: { requestId }, query },
      }),
    )
    return { ...page, items: page.items.map(fromRepayment) }
  },
  async confirm(requestId, id) {
    const path = { requestId, id }
    return fromRepayment(
      await send(
        api.POST('/api/v1/investment-requests/{requestId}/repayments/{id}/confirm', {
          params: { path },
        }),
      ),
    )
  },
  async dispute(requestId, id, reason) {
    const path = { requestId, id }
    return fromRepayment(
      await send(
        api.POST('/api/v1/investment-requests/{requestId}/repayments/{id}/dispute', {
          params: { path },
          body: { reason },
        }),
      ),
    )
  },
}
