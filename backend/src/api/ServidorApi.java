package api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import controller.SistemaController;
import enums.Prioridade;
import enums.StatusProjeto;
import enums.StatusTarefa;
import enums.StatusUsuario;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import json.Json;
import models.Projeto;
import models.Tarefa;
import models.Usuario;
import persistencia.Persistencia;

/*
 * ===================== CAMADA API (HTTP) =====================
 *
 * Esta é a ponte entre o navegador (React) e o SistemaController.
 *
 *   React  --HTTP/JSON-->  ServidorApi  -->  SistemaController  -->  Persistencia (arquivo)
 *
 * Rotas:
 *   POST   /api/login                  e-mail + senha -> token
 *   GET    /api/usuarios               (público: POST para cadastrar)
 *   GET|PUT|DELETE /api/usuarios/{id}
 *   GET    /api/projetos  | POST /api/projetos
 *   GET|PUT|DELETE /api/projetos/{id}
 *   GET    /api/tarefas   | POST /api/tarefas
 *   GET|PUT|DELETE /api/tarefas/{id}
 *
 * Todas as rotas, exceto o login e o cadastro de usuário, exigem o header:
 *   Authorization: Bearer <token>
 */
public class ServidorApi {

    private final SistemaController controller;
    private final Persistencia persistencia;

    // token -> id do usuário logado. Fica só na memória: se a API reiniciar, é preciso logar de novo.
    private final Map<String, Long> sessoes = new ConcurrentHashMap<>();

    public ServidorApi(SistemaController controller, Persistencia persistencia) {
        this.controller = controller;
        this.persistencia = persistencia;
    }

    public void iniciar(int porta) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        servidor.createContext("/api", this::tratar);
        servidor.start();
        System.out.println("API rodando em http://localhost:" + porta + "/api");
    }

    /* ----------------------------- ENTRADA DAS REQUISIÇÕES ----------------------------- */

    private void tratar(HttpExchange ex) throws IOException {
        // CORS: permite que o React (porta 5173) converse com esta API (porta 8080).
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");

        try {
            String metodo = ex.getRequestMethod();
            if (metodo.equals("OPTIONS")) {
                enviar(ex, 204, null); // resposta ao "pré-voo" do navegador
                return;
            }

            String caminho = ex.getRequestURI().getPath();
            if (caminho.length() > 1 && caminho.endsWith("/")) {
                caminho = caminho.substring(0, caminho.length() - 1);
            }
            String corpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String autorizacao = ex.getRequestHeaders().getFirst("Authorization");

            Resposta resposta = rotear(metodo, caminho, corpo, autorizacao);

            // Só grava no arquivo quando algo mudou (qualquer escrita que deu certo).
            if (!metodo.equals("GET") && !caminho.equals("/api/login")) {
                persistencia.salvar(controller);
            }
            enviar(ex, resposta.status(), resposta.corpo());

        } catch (ErroHttp e) {
            enviar(ex, e.status, Map.of("erro", e.getMessage()));
        } catch (NoSuchElementException e) {
            enviar(ex, 404, erroJson(e.getMessage()));
        } catch (IllegalArgumentException e) {
            enviar(ex, 400, erroJson(e.getMessage()));
        } catch (IllegalStateException e) {
            enviar(ex, 409, erroJson(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            enviar(ex, 500, erroJson("Erro interno no servidor."));
        }
    }

    private Resposta rotear(String metodo, String caminho, String corpo, String autorizacao) {
        String[] partes = caminho.split("/"); // ["", "api", "recurso", "id"?]
        if (partes.length < 3 || !partes[1].equals("api")) {
            throw new ErroHttp(404, "Rota não encontrada.");
        }
        String recurso = partes[2];
        Long id = partes.length > 3 ? converterId(partes[3]) : null;
        Map<String, Object> dados = lerCorpo(corpo);

        if (recurso.equals("login")) {
            if (!metodo.equals("POST")) {
                throw new ErroHttp(405, "Método não permitido.");
            }
            return login(dados);
        }

        // Cadastro de usuário é público (é assim que alguém ganha conta).
        boolean publico = recurso.equals("usuarios") && id == null && metodo.equals("POST");
        if (!publico) {
            exigirLogin(autorizacao);
        }

        return switch (recurso) {
            case "usuarios" -> crudUsuarios(metodo, id, dados);
            case "projetos" -> crudProjetos(metodo, id, dados);
            case "tarefas" -> crudTarefas(metodo, id, dados);
            default -> throw new ErroHttp(404, "Rota não encontrada.");
        };
    }

    /* ----------------------------- LOGIN ----------------------------- */

    private Resposta login(Map<String, Object> dados) {
        String email = texto(dados, "email");
        String senha = texto(dados, "senha");
        if (email == null || senha == null || email.isBlank() || senha.isBlank()) {
            throw new ErroHttp(400, "Informe e-mail e senha.");
        }

        Usuario usuario = controller.autenticar(email, senha)
                .orElseThrow(() -> new ErroHttp(401, "E-mail ou senha inválidos."));

        if (usuario.getStatus() != StatusUsuario.ATIVO) {
            throw new ErroHttp(403, "Este usuário está " + usuario.getStatus().name().toLowerCase()
                    + " e não pode entrar no sistema.");
        }

        String token = UUID.randomUUID().toString();
        sessoes.put(token, usuario.getId());

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("token", token);
        resposta.put("usuario", usuarioJson(usuario));
        return ok(resposta);
    }

    private void exigirLogin(String autorizacao) {
        if (autorizacao == null || !autorizacao.startsWith("Bearer ")) {
            throw new ErroHttp(401, "Faça login para continuar.");
        }
        String token = autorizacao.substring(7).trim();
        if (!sessoes.containsKey(token)) {
            throw new ErroHttp(401, "Sessão inválida ou expirada. Faça login novamente.");
        }
    }

    /* ----------------------------- USUÁRIOS ----------------------------- */

    private Resposta crudUsuarios(String metodo, Long id, Map<String, Object> d) {
        if (id == null) {
            if (metodo.equals("GET")) {
                return ok(mapear(controller.getUsuarios(), this::usuarioJson));
            }
            if (metodo.equals("POST")) {
                Usuario u = controller.cadastrarUsuario(
                        texto(d, "nome"), texto(d, "email"), texto(d, "senha"),
                        enumDe(StatusUsuario.class, d, "status"));
                return new Resposta(201, usuarioJson(u));
            }
        } else {
            if (metodo.equals("GET")) {
                return ok(usuarioJson(controller.buscarUsuario(id)));
            }
            if (metodo.equals("PUT")) {
                Usuario u = controller.atualizarUsuario(id,
                        texto(d, "nome"), texto(d, "email"), texto(d, "senha"),
                        enumDe(StatusUsuario.class, d, "status"));
                return ok(usuarioJson(u));
            }
            if (metodo.equals("DELETE")) {
                controller.excluirUsuario(id);
                return new Resposta(204, null);
            }
        }
        throw new ErroHttp(405, "Método não permitido.");
    }

    /* ----------------------------- PROJETOS ----------------------------- */

    private Resposta crudProjetos(String metodo, Long id, Map<String, Object> d) {
        if (id == null) {
            if (metodo.equals("GET")) {
                return ok(mapear(controller.getProjetos(), this::projetoJson));
            }
            if (metodo.equals("POST")) {
                Projeto p = controller.cadastrarProjeto(
                        texto(d, "nome"), texto(d, "descricao"),
                        enumDe(StatusProjeto.class, d, "status"),
                        usuarioReferencia(d, "responsavelId"));
                return new Resposta(201, projetoJson(p));
            }
        } else {
            if (metodo.equals("GET")) {
                return ok(projetoJson(controller.buscarProjeto(id)));
            }
            if (metodo.equals("PUT")) {
                Projeto p = controller.atualizarProjeto(id,
                        texto(d, "nome"), texto(d, "descricao"),
                        enumDe(StatusProjeto.class, d, "status"),
                        usuarioReferencia(d, "responsavelId"));
                return ok(projetoJson(p));
            }
            if (metodo.equals("DELETE")) {
                controller.excluirProjeto(id);
                return new Resposta(204, null);
            }
        }
        throw new ErroHttp(405, "Método não permitido.");
    }

    /* ----------------------------- TAREFAS ----------------------------- */

    private Resposta crudTarefas(String metodo, Long id, Map<String, Object> d) {
        if (id == null) {
            if (metodo.equals("GET")) {
                return ok(mapear(controller.getTarefas(), this::tarefaJson));
            }
            if (metodo.equals("POST")) {
                Tarefa t = controller.cadastrarTarefa(
                        texto(d, "titulo"), texto(d, "descricao"),
                        enumDe(Prioridade.class, d, "prioridade"),
                        enumDe(StatusTarefa.class, d, "status"),
                        projetoReferencia(d),
                        usuarioReferencia(d, "usuarioId"));
                return new Resposta(201, tarefaJson(t));
            }
        } else {
            if (metodo.equals("GET")) {
                return ok(tarefaJson(controller.buscarTarefa(id)));
            }
            if (metodo.equals("PUT")) {
                Tarefa t = controller.atualizarTarefa(id,
                        texto(d, "titulo"), texto(d, "descricao"),
                        enumDe(Prioridade.class, d, "prioridade"),
                        enumDe(StatusTarefa.class, d, "status"),
                        projetoReferencia(d),
                        usuarioReferencia(d, "usuarioId"));
                return ok(tarefaJson(t));
            }
            if (metodo.equals("DELETE")) {
                controller.excluirTarefa(id);
                return new Resposta(204, null);
            }
        }
        throw new ErroHttp(405, "Método não permitido.");
    }

    /* ----------------------------- REFERÊNCIAS (ID -> OBJETO) ----------------------------- */

    private Projeto projetoReferencia(Map<String, Object> d) {
        Long id = longo(d, "projetoId");
        if (id == null) {
            return null; // o controller avisa "Escolha um projeto"
        }
        try {
            return controller.buscarProjeto(id);
        } catch (NoSuchElementException e) {
            throw new IllegalArgumentException("Projeto selecionado não existe.");
        }
    }

    private Usuario usuarioReferencia(Map<String, Object> d, String campo) {
        Long id = longo(d, campo);
        if (id == null) {
            return null;
        }
        try {
            return controller.buscarUsuario(id);
        } catch (NoSuchElementException e) {
            throw new IllegalArgumentException("Responsável selecionado não existe.");
        }
    }

    /* ----------------------------- REPRESENTAÇÃO JSON (sem senha!) ----------------------------- */

    private Map<String, Object> usuarioJson(Usuario u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("nome", u.getNome());
        m.put("email", u.getEmail());
        m.put("cpf", u.getCpf());
        m.put("status", u.getStatus().name());
        m.put("totalTarefas", u.getTarefas().size());
        return m;
    }

    private Map<String, Object> projetoJson(Projeto p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("nome", p.getNome());
        m.put("descricao", p.getDescricao());
        m.put("dataInicio", dataTexto(p.getDataInicio()));
        m.put("dataConclusao", dataTexto(p.getDataConclusao()));
        m.put("status", p.getStatus().name());
        m.put("responsavelId", p.getResponsavel().getId());
        m.put("responsavelNome", p.getResponsavel().getNome());
        m.put("totalTarefas", p.getTarefas().size());
        return m;
    }

    private Map<String, Object> tarefaJson(Tarefa t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("titulo", t.getTitulo());
        m.put("descricao", t.getDescricao());
        m.put("prioridade", t.getPrioridade().name());
        m.put("status", t.getStatus().name());
        m.put("projetoId", t.getProjeto().getId());
        m.put("projetoNome", t.getProjeto().getNome());
        m.put("usuarioId", t.getUsuario().getId());
        m.put("usuarioNome", t.getUsuario().getNome());
        return m;
    }

    /* ----------------------------- AJUDANTES ----------------------------- */

    private void enviar(HttpExchange ex, int status, Object corpo) throws IOException {
        if (corpo == null) {
            ex.sendResponseHeaders(status, -1); // sem corpo (204, por exemplo)
            ex.close();
            return;
        }
        byte[] bytes = Json.stringify(corpo).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream saida = ex.getResponseBody()) {
            saida.write(bytes);
        }
    }

    private static Map<String, Object> erroJson(String mensagem) {
        return Map.of("erro", mensagem == null ? "Erro." : mensagem);
    }

    private static Resposta ok(Object corpo) {
        return new Resposta(200, corpo);
    }

    private static <T> List<Object> mapear(List<T> itens, Function<T, Map<String, Object>> conversor) {
        List<Object> resultado = new ArrayList<>();
        for (T item : itens) {
            resultado.add(conversor.apply(item));
        }
        return resultado;
    }

    private static Map<String, Object> lerCorpo(String corpo) {
        if (corpo == null || corpo.isBlank()) {
            return new LinkedHashMap<>();
        }
        Object valor = Json.parse(corpo);
        if (!(valor instanceof Map<?, ?> mapa)) {
            throw new IllegalArgumentException("O corpo da requisição deve ser um objeto JSON.");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> resultado = (Map<String, Object>) mapa;
        return resultado;
    }

    private static Long converterId(String texto) {
        try {
            return Long.parseLong(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID inválido.");
        }
    }

    private static String texto(Map<String, Object> d, String campo) {
        Object v = d.get(campo);
        return v == null ? null : v.toString();
    }

    private static Long longo(Map<String, Object> d, String campo) {
        Object v = d.get(campo);
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        return converterId(v.toString());
    }

    private static <E extends Enum<E>> E enumDe(Class<E> tipo, Map<String, Object> d, String campo) {
        String valor = texto(d, campo);
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Valor inválido para " + campo + ": " + valor);
        }
    }

    private static String dataTexto(LocalDate d) {
        return d == null ? null : d.toString();
    }

    /** Erro com código HTTP próprio (401, 403, 405...). */
    private static final class ErroHttp extends RuntimeException {

        private static final long serialVersionUID = 1L;

        final int status;

        ErroHttp(int status, String mensagem) {
            super(mensagem);
            this.status = status;
        }
    }

    private record Resposta(int status, Object corpo) {
    }
}
