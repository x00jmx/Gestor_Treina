import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { authApi } from '../services/gestorApi'
import { useAuth } from '../context/AuthContext'

function Login() {
  const navigate = useNavigate()
  const location = useLocation()
  const { login } = useAuth()

  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  // Mensagem vinda da tela de cadastro (ex.: "Cadastro realizado!")
  const [sucesso, setSucesso] = useState(location.state?.mensagem ?? '')
  const [carregando, setCarregando] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()

    if (email.trim() === '' || senha === '') {
      setErro('Preencha e-mail e senha.')
      return
    }

    setErro('')
    setSucesso('')
    setCarregando(true)

    try {
      // A senha é conferida no servidor. O front nunca decide se o login é válido.
      const { token, usuario } = await authApi.login(email.trim(), senha)
      login(usuario, token)
      navigate('/area-trabalho')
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
          <h3 className="text-center mb-1">Sistema Gestor de Projetos</h3>
          <p className="text-center text-muted mb-4">Acesse sua conta</p>

          {sucesso && <div className="alert alert-success">{sucesso}</div>}
          {erro && <div className="alert alert-danger">{erro}</div>}
          {carregando && <div className="alert alert-info">Entrando...</div>}

          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label htmlFor="email" className="form-label">E-mail</label>
              <input
                type="email"
                id="email"
                className="form-control"
                placeholder="Digite seu e-mail"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                disabled={carregando}
              />
            </div>

            <div className="mb-3">
              <label htmlFor="senha" className="form-label">Senha</label>
              <input
                type="password"
                id="senha"
                className="form-control"
                placeholder="Digite sua senha"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                disabled={carregando}
              />
            </div>

            <button type="submit" className="btn btn-primary w-100 mb-2" disabled={carregando}>
              Entrar
            </button>
          </form>

          <p className="text-center mt-3 mb-0">
            Ainda não tem conta? <Link to="/cadastro-usuario">Cadastrar usuário</Link>
          </p>
        </div>
      </div>
    </div>
  )
}

export default Login
