function ProjetoCard({ nome, descricao, responsavelNome, status, totalTarefas, onEditar, onExcluir }) {
  return (
    <div className="col-md-4">
      <div className="card h-100">
        <div className="card-body d-flex flex-column">
          <h5 className="card-title">{nome}</h5>
          <p className="card-text">{descricao || <span className="text-muted">Sem descrição</span>}</p>
          <p className="small text-muted mb-2">
            <strong>Responsável:</strong> {responsavelNome}
            <br />
            <strong>Tarefas:</strong> {totalTarefas}
          </p>
          <div className="mb-2">
            <span className="badge bg-info">{status}</span>
          </div>
          <div className="mt-auto d-flex gap-2">
            <button className="btn btn-warning btn-sm" onClick={onEditar}>
              Editar
            </button>
            <button className="btn btn-danger btn-sm" onClick={onExcluir}>
              Excluir
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}

export default ProjetoCard
