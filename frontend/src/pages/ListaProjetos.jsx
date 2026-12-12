import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BarraUsuario from '../components/BarraUsuario'
import ProjetoCard from '../components/ProjetoCard'
import { projetosApi, usuariosApi } from '../services/gestorApi'
import { STATUS_PROJETO, rotuloDe } from '../utils/rotulos'

const FORM_VAZIO = {
  nome: '',
  descricao: '',
  status: 'ATIVO',
  responsavelId: '',
}

function ListaProjetos() {
  const [projetos, setProjetos] = useState([])
  const [usuarios, setUsuarios] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  const [form, setForm] = useState(FORM_VAZIO)
  const [projetoEmEdicaoId, setProjetoEmEdicaoId] = useState(null)

  // ---------- READ ----------
  // Para recarregar depois de salvar ou excluir, basta mudar o "atualizacao".
  const [atualizacao, setAtualizacao] = useState(0)

  useEffect(() => {
    async function carregarTudo() {
      try {
        const [listaProjetos, listaUsuarios] = await Promise.all([
          projetosApi.listar(),
          usuariosApi.listar(),
        ])
        setProjetos(listaProjetos)
        setUsuarios(listaUsuarios)
        setErro('')
      } catch (err) {
        setErro(err.message)
      } finally {
        setCarregando(false)
      }
    }
    carregarTudo()
  }, [atualizacao])

  function atualizarCampo(campo, valor) {
    setForm((anterior) => ({ ...anterior, [campo]: valor }))
  }

  function limparFormulario() {
    setForm(FORM_VAZIO)
    setProjetoEmEdicaoId(null)
  }

  // ---------- CREATE / UPDATE ----------
  async function handleSalvar(e) {
    e.preventDefault()

    if (form.nome.trim() === '') {
      setErro('Informe o nome do projeto.')
      return
    }
    if (!form.responsavelId) {
      setErro('Escolha o responsável pelo projeto.')
      return
    }

    const dados = {
      nome: form.nome,
      descricao: form.descricao,
      status: form.status,
      responsavelId: Number(form.responsavelId),
    }

    try {
      if (projetoEmEdicaoId === null) {
        await projetosApi.criar(dados)
      } else {
        await projetosApi.atualizar(projetoEmEdicaoId, dados)
      }
      limparFormulario()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      setErro(err.message)
    }
  }

  function handleEditar(projeto) {
    setForm({
      nome: projeto.nome,
      descricao: projeto.descricao ?? '',
      status: projeto.status,
      responsavelId: String(projeto.responsavelId),
    })
    setProjetoEmEdicaoId(projeto.id)
    setErro('')
  }

  // ---------- DELETE ----------
  async function handleExcluir(projeto) {
    if (!window.confirm(`Excluir o projeto "${projeto.nome}"?`)) return

    try {
      await projetosApi.excluir(projeto.id)
      if (projeto.id === projetoEmEdicaoId) limparFormulario()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      // Ex.: "Este projeto ainda tem tarefas..." vem da API
      setErro(err.message)
    }
  }

  const emEdicao = projetoEmEdicaoId !== null
  const semUsuarios = !carregando && usuarios.length === 0

  function desenharCards() {
    if (carregando) {
      return <p className="text-muted">Carregando projetos...</p>
    }
    if (projetos.length === 0) {
      return <p className="text-muted">Nenhum projeto cadastrado ainda.</p>
    }
    return (
      <div className="row g-3">
        {projetos.map((projeto) => (
          <ProjetoCard
            key={projeto.id}
            nome={projeto.nome}
            descricao={projeto.descricao}
            responsavelNome={projeto.responsavelNome}
            status={rotuloDe(STATUS_PROJETO, projeto.status)}
            totalTarefas={projeto.totalTarefas}
            onEditar={() => handleEditar(projeto)}
            onExcluir={() => handleExcluir(projeto)}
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
        <h1 className="mb-4">Projetos</h1>

        {erro && <div className="alert alert-danger py-2">{erro}</div>}
        {semUsuarios && (
          <div className="alert alert-warning py-2">
            Cadastre um <Link to="/cadastro-usuario">usuário</Link> antes de criar projetos.
          </div>
        )}
        {emEdicao && (
          <div className="alert alert-warning py-2">
            Editando projeto — altere os campos e clique em &quot;Salvar&quot;.
          </div>
        )}

        <form onSubmit={handleSalvar} className="row g-2 mb-4">
          <div className="col-md-4">
            <input
              className="form-control"
              placeholder="Nome do projeto"
              value={form.nome}
              onChange={(e) => atualizarCampo('nome', e.target.value)}
            />
          </div>
          <div className="col-md-4">
            <input
              className="form-control"
              placeholder="Descrição"
              value={form.descricao}
              onChange={(e) => atualizarCampo('descricao', e.target.value)}
            />
          </div>
          <div className="col-md-4">
            <select
              className="form-select"
              value={form.status}
              onChange={(e) => atualizarCampo('status', e.target.value)}
            >
              {STATUS_PROJETO.map((s) => (
                <option key={s.valor} value={s.valor}>{s.rotulo}</option>
              ))}
            </select>
          </div>

          <div className="col-md-8">
            <select
              className="form-select"
              value={form.responsavelId}
              onChange={(e) => atualizarCampo('responsavelId', e.target.value)}
            >
              <option value="">Selecione o responsável</option>
              {usuarios.map((u) => (
                <option key={u.id} value={u.id}>{u.nome}</option>
              ))}
            </select>
          </div>
          <div className="col-md-4">
            <button className="btn btn-primary w-100" type="submit" disabled={semUsuarios}>
              {emEdicao ? 'Salvar' : '+ Novo Projeto'}
            </button>
          </div>

          {emEdicao && (
            <div className="col-12">
              <button type="button" className="btn btn-link btn-sm" onClick={limparFormulario}>
                Cancelar edição
              </button>
            </div>
          )}
        </form>

        {desenharCards()}
      </div>
    </div>
  )
}

export default ListaProjetos
