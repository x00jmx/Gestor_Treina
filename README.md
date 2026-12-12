# Sistema Gestor de Projetos — Projeto Final

Sistema para cadastrar **usuários**, **projetos** e **tarefas**, com login.

- **Backend:** Java (JDK 17+), API HTTP feita com o próprio JDK, sem bibliotecas externas.
- **Frontend:** React + Vite + Bootstrap + React Router.

Os dois se conectam por HTTP/JSON. O backend guarda os dados em um arquivo JSON, então nada se perde ao fechar o programa.

```
projeto-final/
├── backend/
│   ├── run.sh / run.bat        ← compila e sobe a API (porta 8080)
│   └── src/
│       ├── App.java            ← ponto de entrada
│       ├── api/                ← rotas HTTP (ServidorApi)
│       ├── controller/         ← regras de negócio (SistemaController)
│       ├── models/ enums/      ← Usuario, Projeto, Tarefa e os enums
│       ├── persistencia/       ← salva e carrega dados/dados.json
│       └── json/               ← conversor JSON (sem bibliotecas)
└── frontend/
    ├── .env                    ← endereço da API (VITE_API_URL)
    └── src/
        ├── pages/              ← Login, CadastroUsuario, Área, Tarefas, Projetos, Usuários
        ├── components/         ← cards, navbar, rota protegida
        ├── services/           ← toda comunicação com a API fica aqui
        └── context/            ← sessão do usuário logado
```

---

## 1. Pré-requisitos

| Ferramenta | Versão | Para quê |
|------------|--------|----------|
| JDK | 17 ou superior | rodar o backend (confira com `java -version`) |
| Node.js | 20.19+ ou 22.12+ | rodar o frontend (confira com `node -v`) |

---

## 2. Subindo o backend (API)

Abra um terminal na pasta `backend/`.

**Linux / macOS:**
```bash
cd backend
./run.sh
```

**Windows:**
```bat
cd backend
run.bat
```

Quando aparecer `API rodando em http://localhost:8080/api`, a API está pronta. Deixe esse terminal aberto.

Para usar outra porta: `./run.sh 9000` (e ajuste `VITE_API_URL` no frontend).

---

## 3. Subindo o frontend

Abra **outro** terminal na pasta `frontend/`:

```bash
cd frontend
npm install
npm run dev
```

Acesse **http://localhost:5173**.

---

## 4. Primeiro uso

1. Na tela de login, clique em **Cadastrar usuário** e crie uma conta.
2. Faça login com o e-mail e a senha que você cadastrou.
3. Em **Projetos**, crie um projeto e escolha um responsável.
4. Em **Tarefas**, crie uma tarefa escolhendo o projeto e o responsável.

A ordem importa, e isso é intencional: não existe projeto sem responsável, nem tarefa sem projeto.

---

## 5. Trocando pela API oficial

O endereço da API fica em **um único lugar**: o arquivo `frontend/.env`.

```env
VITE_API_URL=http://localhost:8080/api
```

Para usar a API oficial, troque essa linha pelo endereço dela e reinicie o `npm run dev`. Nenhum outro arquivo precisa mudar.

> A API oficial precisa seguir o mesmo formato de rotas e respostas descrito na seção 7. Se ela tiver diferenças, os arquivos em `frontend/src/services/` são o lugar para ajustar.

---

## 6. Dados salvos

Os dados ficam em `backend/dados/dados.json`, criado automaticamente na primeira vez que você cadastra algo.

Para **zerar tudo**, pare a API e apague essa pasta `dados/`.

Observação: as sessões de login ficam só na memória. Se você reiniciar a API, o sistema pedirá para entrar de novo.

---

## 7. Endpoints da API

Todas as rotas usam JSON. Exceto `POST /login` e `POST /usuarios`, todas exigem o header `Authorization: Bearer <token>`, que vem do login.

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/login` | recebe `{email, senha}` e devolve `{token, usuario}` |
| POST | `/api/usuarios` | cadastro público: `{nome, email, senha}` |
| GET | `/api/usuarios` | lista todos os usuários |
| GET / PUT / DELETE | `/api/usuarios/{id}` | consulta, altera (`nome`, `email`, `status`, `senha` opcional) ou exclui |
| GET / POST | `/api/projetos` | lista ou cria (`nome`, `descricao`, `status`, `responsavelId`) |
| GET / PUT / DELETE | `/api/projetos/{id}` | consulta, altera ou exclui |
| GET / POST | `/api/tarefas` | lista ou cria (`titulo`, `descricao`, `prioridade`, `status`, `projetoId`, `usuarioId`) |
| GET / PUT / DELETE | `/api/tarefas/{id}` | consulta, altera ou exclui |

Valores aceitos nos enums:

- `prioridade`: `BAIXA`, `MEDIA`, `ALTA`
- `status` da tarefa: `PENDENTE`, `FAZENDO`, `CONCLUIDA`
- `status` do projeto: `ATIVO`, `CONCLUIDO`, `CANCELADO`
- `status` do usuário: `ATIVO`, `INATIVO`, `BLOQUEADO`

### Códigos de resposta

| Código | Quando |
|--------|--------|
| 200 / 201 / 204 | deu certo (201 = criado, 204 = excluído, sem corpo) |
| 400 | dado inválido (campo vazio, e-mail inválido, senha curta, nome repetido...) |
| 401 | sem login, token inválido ou e-mail/senha errados |
| 403 | usuário inativo ou bloqueado tentando entrar |
| 404 | o item não existe |
| 409 | não pode excluir agora (ex.: projeto que ainda tem tarefas) |

Os erros vêm no formato `{"erro": "mensagem"}`.

---

## 8. Limitações conhecidas

Este projeto é para estudo. Antes de qualquer uso real, é preciso mudar:

- **Senha em texto puro** no arquivo `dados.json`. Uma API de verdade guarda apenas um *hash*.
- **Token sem expiração**, válido enquanto a API estiver rodando.
- **Sem paginação**: todas as listas vêm inteiras.
- **Sem controle de permissão**: qualquer usuário logado pode alterar qualquer registro.

---

## Problemas comuns

- **"Não foi possível conectar à API"**: o backend não está rodando, ou a porta não bate com `VITE_API_URL`.
- **Voltou para a tela de login sozinho**: a API foi reiniciada e a sessão antiga deixou de existir. Basta entrar de novo.
- **`javac: command not found`**: o JDK não está instalado (o JRE não basta). Instale o JDK 17+.
- **Mudei o `.env` e nada mudou**: reinicie o `npm run dev`. O Vite lê o `.env` só ao iniciar.
# Gestor_Treina
