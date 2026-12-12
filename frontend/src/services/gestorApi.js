import { apiFetch } from './api'

// Cada bloco abaixo corresponde a um recurso da API (ver README).
const enviar = (metodo, dados) => ({
  method: metodo,
  body: dados === undefined ? undefined : JSON.stringify(dados),
})

export const authApi = {
  login: (email, senha) => apiFetch('/login', enviar('POST', { email, senha })),
}

export const usuariosApi = {
  listar: () => apiFetch('/usuarios'),
  criar: (dados) => apiFetch('/usuarios', enviar('POST', dados)),
  atualizar: (id, dados) => apiFetch(`/usuarios/${id}`, enviar('PUT', dados)),
  excluir: (id) => apiFetch(`/usuarios/${id}`, enviar('DELETE')),
}

export const projetosApi = {
  listar: () => apiFetch('/projetos'),
  criar: (dados) => apiFetch('/projetos', enviar('POST', dados)),
  atualizar: (id, dados) => apiFetch(`/projetos/${id}`, enviar('PUT', dados)),
  excluir: (id) => apiFetch(`/projetos/${id}`, enviar('DELETE')),
}

export const tarefasApi = {
  listar: () => apiFetch('/tarefas'),
  criar: (dados) => apiFetch('/tarefas', enviar('POST', dados)),
  atualizar: (id, dados) => apiFetch(`/tarefas/${id}`, enviar('PUT', dados)),
  excluir: (id) => apiFetch(`/tarefas/${id}`, enviar('DELETE')),
}
