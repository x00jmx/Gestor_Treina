import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import BarraUsuario from '../components/BarraUsuario'
import TarefaCard from '../components/TarefaCard'
import { tarefasApi, projetosApi, usuariosApi } from '../services/gestorApi'
import { PRIORIDADES, STATUS_TAREFA, rotuloDe } from '../utils/rotulos'

// Estado inicial do formulário (um objeto só, em vez de um useState por campo)
const FORM_VAZIO = {
  titulo: '',
  descricao: '',
  prioridade: 'MEDIA',
  status: 'PENDENTE',
  projetoId: '',
  usuarioId: '',
}

function ListaTarefas() {
  const [tarefas, setTarefas] = useState([])
  const [projetos, setProjetos] = useState([])
  const [usuarios, setUsuarios] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  const [form, setForm] = useState(FORM_VAZIO)
  const [tarefaEmEdicaoId, setTarefaEmEdicaoId] = useState(null)

  // ---------- READ ----------
  // Tarefa precisa de projeto e responsável, então buscamos as três listas juntas.
  // Para recarregar depois de salvar ou excluir, basta mudar o "atualizacao".
  const [atualizacao, setAtualizacao] = useState(0)

  useEffect(() => {
    async function carregarTudo() {
      try {
        const [listaTarefas, listaProjetos, listaUsuarios] = await Promise.all([
          tarefasApi.listar(),
          projetosApi.listar(),
          usuariosApi.listar(),
        ])
        setTarefas(listaTarefas)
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
    setTarefaEmEdicaoId(null)
  }

  // ---------- CREATE / UPDATE ----------
  async function handleSalvar(e) {
    e.preventDefault()

    if (form.titulo.trim() === '') {
      setErro('Informe o título da tarefa.')
      return
    }
    if (!form.projetoId || !form.usuarioId) {
      setErro('Escolha o projeto e o responsável da tarefa.')
      return
    }

    const dados = {
      titulo: form.titulo,
      descricao: form.descricao,
      prioridade: form.prioridade,
      status: form.status,
      projetoId: Number(form.projetoId),
      usuarioId: Number(form.usuarioId),
    }

    try {
      if (tarefaEmEdicaoId === null) {
        await tarefasApi.criar(dados)
      } else {
        await tarefasApi.atualizar(tarefaEmEdicaoId, dados)
      }
      limparFormulario()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      setErro(err.message)
    }
  }

  function handleEditar(tarefa) {
    setForm({
      titulo: tarefa.titulo,
      descricao: tarefa.descricao ?? '',
      prioridade: tarefa.prioridade,
      status: tarefa.status,
      projetoId: String(tarefa.projetoId),
      usuarioId: String(tarefa.usuarioId),
    })
    setTarefaEmEdicaoId(tarefa.id)
    setErro('')
  }

  // ---------- DELETE ----------
  async function handleExcluir(tarefa) {
    if (!window.confirm(`Excluir a tarefa "${tarefa.titulo}"?`)) return

    try {
      await tarefasApi.excluir(tarefa.id)
      if (tarefa.id === tarefaEmEdicaoId) limparFormulario()
      setAtualizacao((n) => n + 1)
    } catch (err) {
      setErro(err.message)
    }
  }

  const emEdicao = tarefaEmEdicaoId !== null
  const semProjetos = !carregando && projetos.length === 0
  const semUsuarios = !carregando && usuarios.length === 0
  const podeCadastrar = !carregando && !semProjetos && !semUsuarios

  function desenharCards() {
    if (carregando) {
      return <p className="text-muted">Carregando tarefas...</p>
    }
    if (tarefas.length === 0) {
      return <p className="text-muted">Nenhuma tarefa cadastrada ainda.</p>
    }
    return (
      <div className="row g-3">
        {tarefas.map((tarefa) => (
          <TarefaCard
            key={tarefa.id}
            titulo={tarefa.titulo}
            descricao={tarefa.descricao}
            prioridade={rotuloDe(PRIORIDADES, tarefa.prioridade)}
            status={rotuloDe(STATUS_TAREFA, tarefa.status)}
            projetoNome={tarefa.projetoNome}
            usuarioNome={tarefa.usuarioNome}
            onEditar={() => handleEditar(tarefa)}
            onExcluir={() => handleExcluir(tarefa)}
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
        <h1 className="mb-4">Tarefas</h1>

        {erro && <div className="alert alert-danger py-2">{erro}</div>}
        {semProjetos && (
          <div className="alert alert-warning py-2">
            Cadastre um <Link to="/projetos">projeto</Link> antes de criar tarefas.
          </div>
        )}
        {semUsuarios && (
          <div className="alert alert-warning py-2">
            Cadastre um <Link to="/cadastro-usuario">usuário</Link> antes de criar tarefas.
          </div>
        )}
        {emEdicao && (
          <div className="alert alert-warning py-2">
            Editando tarefa — altere os campos e clique em &quot;Salvar&quot;.
          </div>
        )}

        <form onSubmit={handleSalvar} className="row g-2 mb-4">
          <div className="col-md-4">
            <input
              className="form-control"
              placeholder="Título"
              value={form.titulo}
              onChange={(e) => atualizarCampo('titulo', e.target.value)}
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
          <div className="col-md-2">
            <select
              className="form-select"
              value={form.prioridade}
              onChange={(e) => atualizarCampo('prioridade', e.target.value)}
            >
              {PRIORIDADES.map((p) => (
                <option key={p.valor} value={p.valor}>{p.rotulo}</option>
              ))}
            </select>
          </div>
          <div className="col-md-2">
            <select
              className="form-select"
              value={form.status}
              onChange={(e) => atualizarCampo('status', e.target.value)}
            >
              {STATUS_TAREFA.map((s) => (
                <option key={s.valor} value={s.valor}>{s.rotulo}</option>
              ))}
            </select>
          </div>

          <div className="col-md-4">
            <select
              className="form-select"
              value={form.projetoId}
              onChange={(e) => atualizarCampo('projetoId', e.target.value)}
            >
              <option value="">Selecione o projeto</option>
              {projetos.map((p) => (
                <option key={p.id} value={p.id}>{p.nome}</option>
              ))}
            </select>
          </div>
          <div className="col-md-4">
            <select
              className="form-select"
              value={form.usuarioId}
              onChange={(e) => atualizarCampo('usuarioId', e.target.value)}
            >
              <option value="">Selecione o responsável</option>
              {usuarios.map((u) => (
                <option key={u.id} value={u.id}>{u.nome}</option>
              ))}
            </select>
          </div>
          <div className="col-md-4">
            <button className="btn btn-primary w-100" type="submit" disabled={!podeCadastrar}>
              {emEdicao ? 'Salvar' : '+ Nova Tarefa'}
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

export default ListaTarefas
