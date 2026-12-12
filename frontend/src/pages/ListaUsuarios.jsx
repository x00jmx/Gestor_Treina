import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BarraUsuario from '../components/BarraUsuario'
import UsuarioCard from '../components/UsuarioCard'
import { usuariosApi } from '../services/gestorApi'
import { STATUS_USUARIO, rotuloDe } from '../utils/rotulos'

const FORM_VAZIO = { nome: '', email: '', status: 'ATIVO' }

// Criar usuário acontece na tela de cadastro (com senha).
// Aqui a tela só lista, edita e exclui.
function ListaUsuarios() {
  const [usuarios, setUsuarios] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  const [form, setForm] = useState(FORM_VAZIO)
  const [usuarioEmEdicaoId, setUsuarioEmEdicaoId] = useState(null)

  // ---------- READ ----------
  // Para recarregar depois de salvar ou excluir, basta mudar o "atualizacao".
  const [atualizacao, setAtualizacao] = useState(0)

  useEffect(() => {
    async function carregar() {
      try {
        setUsuarios(await usuariosApi.listar())
        setErro('')
      } catch (err) {
        setErro(err.message)
      } finally {
        setCarregando(false)
      }
    }
    carregar()
  }, [atualizacao])

  function atualizarCampo(campo, valor) {
    setForm((anterior) => ({ ...anterior, [campo]: valor }))
  }

  function cancelarEdicao() {
    setForm(FORM_VAZIO)
    setUsuarioEmEdicaoId(null)
  }

  // ---------- UPDATE ----------
  async function handleSalvar(e) {
    e.preventDefault()

    if (form.nome.trim() === '' || form.email.trim() === '') {
      setErro('Nome e e-mail são obrigatórios.')
      return
    }

    try {
      await usuariosApi.atualizar(usuarioEmEdicaoId, form)
      cancelarEdicao()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      setErro(err.message)
    }
  }

  function handleEditar(usuario) {
    setForm({ nome: usuario.nome, email: usuario.email, status: usuario.status })
    setUsuarioEmEdicaoId(usuario.id)
    setErro('')
  }

  // ---------- DELETE ----------
  async function handleExcluir(usuario) {
    if (!window.confirm(`Excluir o usuário "${usuario.nome}"?`)) return

    try {
      await usuariosApi.excluir(usuario.id)
      if (usuario.id === usuarioEmEdicaoId) cancelarEdicao()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      // Ex.: "Este usuário tem tarefas vinculadas..." vem da API
      setErro(err.message)
    }
  }

  const emEdicao = usuarioEmEdicaoId !== null

  function desenharCards() {
    if (carregando) {
      return <p className="text-muted">Carregando usuários...</p>
    }
    if (usuarios.length === 0) {
      return <p className="text-muted">Nenhum usuário cadastrado ainda.</p>
    }
    return (
      <div className="row g-3">
        {usuarios.map((usuario) => (
          <UsuarioCard
            key={usuario.id}
            nome={usuario.nome}
            email={usuario.email}
            status={rotuloDe(STATUS_USUARIO, usuario.status)}
            totalTarefas={usuario.totalTarefas}
            onEditar={() => handleEditar(usuario)}
            onExcluir={() => handleExcluir(usuario)}
          />
        ))}
      </div>
    )
  }

  return (
    <div>
      <Navbar />
      <BarraUsuario />

      <div className="container mt-4">
        <div className="d-flex justify-content-between align-items-center mb-4">
          <h1 className="mb-0">Usuários</h1>
          {!emEdicao && (
            <Link to="/cadastro-usuario" className="btn btn-primary">
              + Novo usuário
            </Link>
          )}
        </div>

        {erro && <div className="alert alert-danger py-2">{erro}</div>}

        {emEdicao && (
          <form onSubmit={handleSalvar} className="card card-body mb-4">
            <div className="alert alert-warning py-2">
              Editando usuário — altere os campos e clique em &quot;Salvar&quot;.
            </div>
            <div className="row g-2">
              <div className="col-md-4">
                <input
                  className="form-control"
                  placeholder="Nome"
                  value={form.nome}
                  onChange={(e) => atualizarCampo('nome', e.target.value)}
                />
              </div>
              <div className="col-md-4">
                <input
                  type="email"
                  className="form-control"
                  placeholder="E-mail"
                  value={form.email}
                  onChange={(e) => atualizarCampo('email', e.target.value)}
                />
              </div>
              <div className="col-md-2">
                <select
                  className="form-select"
                  value={form.status}
                  onChange={(e) => atualizarCampo('status', e.target.value)}
                >
                  {STATUS_USUARIO.map((s) => (
                    <option key={s.valor} value={s.valor}>{s.rotulo}</option>
                  ))}
                </select>
              </div>
              <div className="col-md-2">
                <button className="btn btn-primary w-100" type="submit">
                  Salvar
                </button>
              </div>
              <div className="col-12">
                <button type="button" className="btn btn-link btn-sm" onClick={cancelarEdicao}>
                  Cancelar edição
                </button>
              </div>
            </div>
          </form>
        )}

        {desenharCards()}
      </div>
    </div>
  )
}

export default ListaUsuarios
