import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { usuariosApi } from '../services/gestorApi'

// Verificação simples só para dar feedback rápido. A regra valendo é a do servidor.
const EMAIL_VALIDO = /^[^@\s]+@[^@\s]+\.[^@\s]+$/

const FORM_VAZIO = { nome: '', email: '', senha: '', confirmarSenha: '' }

function CadastroUsuario() {
  const navigate = useNavigate()

  const [form, setForm] = useState(FORM_VAZIO)
  const [erro, setErro] = useState('')
  const [carregando, setCarregando] = useState(false)

  function atualizarCampo(campo, valor) {
    setForm((anterior) => ({ ...anterior, [campo]: valor }))
  }

  async function handleSubmit(e) {
    e.preventDefault()

    const nome = form.nome.trim()
    const email = form.email.trim()

    if (!nome || !email || !form.senha || !form.confirmarSenha) {
      setErro('Preencha todos os campos.')
      return
    }
    if (!EMAIL_VALIDO.test(email)) {
      setErro('Informe um e-mail válido.')
      return
    }
    if (form.senha.length < 6) {
      setErro('A senha deve ter pelo menos 6 caracteres.')
      return
    }
    if (form.senha !== form.confirmarSenha) {
      setErro('As senhas não conferem.')
      return
    }

    setErro('')
    setCarregando(true)

    try {
      await usuariosApi.criar({ nome, email, senha: form.senha })
      navigate('/', { state: { mensagem: 'Cadastro realizado! Faça login para continuar.' } })
    } catch (err) {
      setErro(err.message)
    } finally {
      setCarregando(false)
    }
  }

  return (
    <div
      className="container d-flex justify-content-center align-items-center"
      style={{ minHeight: '100vh' }}
    >
      <div className="card shadow p-4" style={{ width: '100%', maxWidth: '400px' }}>
        <div className="card-body">
          <h3 className="text-center mb-1">Cadastrar usuário</h3>
          <p className="text-center text-muted mb-4">Crie sua conta para acessar o sistema</p>

          {erro && <div className="alert alert-danger">{erro}</div>}
          {carregando && <div className="alert alert-info">Cadastrando...</div>}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label htmlFor="nome" className="form-label">Nome</label>
              <input
                type="text"
                id="nome"
                className="form-control"
                placeholder="Seu nome completo"
                value={form.nome}
                onChange={(e) => atualizarCampo('nome', e.target.value)}
                disabled={carregando}
              />
            </div>

            <div className="mb-3">
              <label htmlFor="email" className="form-label">E-mail</label>
              <input
                type="email"
                id="email"
                className="form-control"
                placeholder="voce@exemplo.com"
                value={form.email}
                onChange={(e) => atualizarCampo('email', e.target.value)}
                disabled={carregando}
              />
            </div>

            <div className="mb-3">
              <label htmlFor="senha" className="form-label">Senha</label>
              <input
                type="password"
                id="senha"
                className="form-control"
                placeholder="Mínimo de 6 caracteres"
                value={form.senha}
                onChange={(e) => atualizarCampo('senha', e.target.value)}
                disabled={carregando}
              />
            </div>

            <div className="mb-4">
              <label htmlFor="confirmarSenha" className="form-label">Confirmar senha</label>
              <input
                type="password"
                id="confirmarSenha"
                className="form-control"
                placeholder="Digite a senha novamente"
                value={form.confirmarSenha}
                onChange={(e) => atualizarCampo('confirmarSenha', e.target.value)}
                disabled={carregando}
              />
            </div>

            <button type="submit" className="btn btn-primary w-100 mb-2" disabled={carregando}>
              Cadastrar
            </button>
          </form>

          <p className="text-center mt-3 mb-0">
            Já tem conta? <Link to="/">Voltar para o login</Link>
          </p>
        </div>
      </div>
    </div>
  )
}

export default CadastroUsuario
