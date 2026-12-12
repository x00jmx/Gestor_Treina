// Os valores (coluna "valor") são exatamente os nomes dos enums do Java.
// Os rótulos (coluna "rotulo") são o que aparece na tela.

export const PRIORIDADES = [
  { valor: 'BAIXA', rotulo: 'Baixa' },
  { valor: 'MEDIA', rotulo: 'Média' },
  { valor: 'ALTA', rotulo: 'Alta' },
]

export const STATUS_TAREFA = [
  { valor: 'PENDENTE', rotulo: 'Pendente' },
  { valor: 'FAZENDO', rotulo: 'Em andamento' },
  { valor: 'CONCLUIDA', rotulo: 'Concluída' },
]

export const STATUS_PROJETO = [
  { valor: 'ATIVO', rotulo: 'Ativo' },
  { valor: 'CONCLUIDO', rotulo: 'Concluído' },
  { valor: 'CANCELADO', rotulo: 'Cancelado' },
]

export const STATUS_USUARIO = [
  { valor: 'ATIVO', rotulo: 'Ativo' },
  { valor: 'INATIVO', rotulo: 'Inativo' },
  { valor: 'BLOQUEADO', rotulo: 'Bloqueado' },
]

export function rotuloDe(lista, valor) {
  return lista.find((item) => item.valor === valor)?.rotulo ?? valor
}
