// Categorias da associação: catálogo padrão (shared/catalog/categories.json)
// + leitura das categorias ativas no Firestore.

import catalog from '../../../shared/catalog/categories.json'

// Por enquanto o site e o app servem só a Farmers. No futuro multi-associação
// isso vem do slug da URL (/[orgSlug]).
export const ORG_ID = 'farmers'

// Todas as categorias padrão (faixa × gênero), na ordem de exibição
export function defaultCategories() {
  const list = []
  catalog.ageGroups.forEach((group, gi) => {
    catalog.genders.forEach((gender, gj) => {
      const id = `${group.id}-${gender.id}`
      list.push({
        id,
        name: `${group.name} ${gender.name}`,
        ageGroup: group.id,
        ageGroupName: group.name,
        gender: gender.id,
        genderName: gender.name,
        idade: group.idade,
        maxAge: group.maxAge,
        foco: group.foco,
        dias: 'A definir',
        local: 'A definir',
        active: catalog.initiallyActive.includes(id),
        order: gi * catalog.genders.length + gj,
      })
    })
  })
  return list
}

export function defaultActiveCategories() {
  return defaultCategories().filter((c) => c.active)
}

// Idade completa numa data ISO (AAAA-MM-DD)
export function ageFromISO(dateISO, today = new Date()) {
  if (!dateISO) return null
  const birth = new Date(dateISO + 'T00:00:00')
  let age = today.getFullYear() - birth.getFullYear()
  const m = today.getMonth() - birth.getMonth()
  if (m < 0 || (m === 0 && today.getDate() < birth.getDate())) age--
  return age
}
