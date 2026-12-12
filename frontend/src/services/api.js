// Endereço base da API, vindo do arquivo .env (VITE_API_URL).
// Quando for usar a API oficial, só essa variável precisa mudar.
const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

export async function apiFetch(endpoint, options = {}) {
  const token = localStorage.getItem('token')

  let resposta
  try {
    resposta = await fetch(`${BASE_URL}${endpoint}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token && { Authorization: `Bearer ${token}` }),
        ...options.headers,
      },
    })
  } catch {
    // fetch só lança erro quando nem chega no servidor (API desligada, sem rede...)
    throw new Error('Não foi possível conectar à API. Verifique se o backend está rodando.')
  }

  // Token recusado (ex.: a API reiniciou e a sessão sumiu): volta para o login.
  // Não fazemos isso no próprio login, para a mensagem "senha inválida" aparecer.
  if (resposta.status === 401 && token && endpoint !== '/login') {
    localStorage.removeItem('token')
    localStorage.removeItem('usuario')
    window.location.href = '/'
    throw new Error('Sua sessão expirou. Faça login novamente.')
  }

  // 204 = deu certo e não tem conteúdo para devolver (ex.: exclusão)
  if (resposta.status === 204) {
    return null
  }

  const dados = await resposta.json().catch(() => null)

  if (!resposta.ok) {
    // A API manda a mensagem em { "erro": "..." }
    throw new Error(dados?.erro ?? `Erro na API (${resposta.status}).`)
  }

  return dados
}
