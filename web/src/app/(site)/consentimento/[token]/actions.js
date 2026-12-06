'use server'

import { FieldValue } from 'firebase-admin/firestore'
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'
import { TERMO_VERSAO } from './termo'

const limpar = (v, max) => String(v ?? '').trim().slice(0, max)

/**
 * Confirma a autorização do responsável: grava o aceite, guarda o contato em
 * members/{uid}/private/responsavel, libera o atleta e invalida o link.
 * Tudo numa transação, para o mesmo link não valer duas vezes.
 */
export async function confirmarConsentimento(token, _prev, formData) {
  const nome = limpar(formData.get('nome'), 120)
  const parentesco = limpar(formData.get('parentesco'), 40)
  const telefone = limpar(formData.get('telefone'), 30)
  const aceite = formData.get('aceite') === 'on'
  const imagem = formData.get('imagem') === 'on'

  if (nome.length < 3) return { erro: 'Informe o nome completo do responsável.' }
  if (!parentesco) return { erro: 'Informe o parentesco.' }
  if (telefone.replace(/\D/g, '').length < 10) return { erro: 'Informe um telefone com DDD.' }
  if (!aceite) return { erro: 'Para liberar o atleta é preciso marcar a autorização.' }

  try {
    const db = adminDb()
    const consentRef = db.doc(`organizations/${ORG_ID}/consents/${token}`)
    return await db.runTransaction(async (tx) => {
      const snap = await tx.get(consentRef)
      if (!snap.exists) return { erro: 'Link inválido.' }
      const c = snap.data()
      if (c.status !== 'pendente') return { erro: 'Esta autorização já foi confirmada.' }
      if (c.expiresAt?.toDate() < new Date()) return { erro: 'Este link expirou. Peça um novo à associação.' }

      const memberRef = db.doc(`organizations/${ORG_ID}/members/${c.memberUid}`)
      const member = await tx.get(memberRef)
      if (!member.exists) return { erro: 'Cadastro do atleta não encontrado.' }

      const agora = FieldValue.serverTimestamp()
      tx.update(memberRef, {
        status: 'ativo',
        consent: { aceitoEm: agora, versao: TERMO_VERSAO, usoDeImagem: imagem, token },
      })
      tx.set(memberRef.collection('private').doc('responsavel'), {
        nome,
        parentesco,
        telefone,
        aceitoEm: agora,
        versao: TERMO_VERSAO,
        usoDeImagem: imagem,
      })
      tx.update(consentRef, { status: 'aceito', usedAt: agora })
      return { ok: true, atleta: c.athleteName }
    })
  } catch (error) {
    console.error('[consentimento]', error)
    return { erro: 'Não foi possível confirmar agora. Tente de novo em instantes.' }
  }
}
