import { Routes, Route } from 'react-router-dom'
import Login from './pages/Login'
import CadastroUsuario from './pages/CadastroUsuario'
import AreaTrabalho from './pages/AreaTrabalho'
import ListaTarefas from './pages/ListaTarefas'
import ListaProjetos from './pages/ListaProjetos'
import ListaUsuarios from './pages/ListaUsuarios'
import NotFound from './pages/NotFound'
import RotaProtegida from './components/RotaProtegida'

function App() {
  return (
    <Routes>
      {/* Rotas públicas */}
      <Route path="/" element={<Login />} />
      <Route path="/cadastro-usuario" element={<CadastroUsuario />} />

      {/* Rotas que exigem login */}
      <Route
        path="/area-trabalho"
        element={
          <RotaProtegida>
            <AreaTrabalho />
          </RotaProtegida>
        }
      />
      <Route
        path="/tarefas"
        element={
          <RotaProtegida>
            <ListaTarefas />
          </RotaProtegida>
        }
      />
      <Route
        path="/projetos"
        element={
          <RotaProtegida>
            <ListaProjetos />
          </RotaProtegida>
        }
      />
      <Route
        path="/usuarios"
        element={
          <RotaProtegida>
            <ListaUsuarios />
          </RotaProtegida>
        }
      />

      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}

export default App
