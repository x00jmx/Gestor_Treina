import { useState, useEffect } from 'react'
import Navbar from '../components/Navbar'
import BarraUsuario from '../components/BarraUsuario'
import CardResumo from '../components/CardResumo'
import { projetosApi, tarefasApi } from '../services/gestorApi'

function AreaTrabalho() {
  const [indicadores, setIndicadores] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  useEffect(() => {
    async function carregarIndicadores() {
      try {
        const [projetos, tarefas] = await Promise.all([projetosApi.listar(), tarefasApi.listar()])

        setIndicadores([
          { id: 1, titulo: 'Projetos Ativos', valor: projetos.filter((p) => p.status === 'ATIVO').length, cor: 'warning' },
          { id: 2, titulo: 'Projetos Concluídos', valor: projetos.filter((p) => p.status === 'CONCLUIDO').length, cor: 'success' },
          { id: 3, titulo: 'Tarefas em Aberto', valor: tarefas.filter((t) => t.status !== 'CONCLUIDA').length, cor: 'warning' },
          { id: 4, titulo: 'Tarefas Concluídas', valor: tarefas.filter((t) => t.status === 'CONCLUIDA').length, cor: 'success' },
        ])
      } catch (err) {
        setErro(err.message)
      } finally {
        setCarregando(false)
      }
    }

    carregarIndicadores()
  }, [])

  return (
    <div>
      <Navbar />
      <BarraUsuario />

      <div className="container my-5">
        <h4 className="mb-4 text-center">Resumo da Área de Trabalho</h4>

        {erro && <div className="alert alert-danger">{erro}</div>}

        {carregando ? (
          <p className="text-center text-muted">Carregando indicadores...</p>
        ) : (
          <div className="row g-4 justify-content-center">
            {indicadores.map((indicador) => (
              <CardResumo key={indicador.id} {...indicador} />
            ))}
          </div>
        )}
      </div>
    </div>
  )
}

export default AreaTrabalho
