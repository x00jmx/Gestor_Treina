package controller;

import enums.Prioridade;
import enums.StatusProjeto;
import enums.StatusTarefa;
import enums.StatusUsuario;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import models.Projeto;
import models.Tarefa;
import models.Usuario;

/*
 * ===================== CAMADA CONTROLLER =====================
 *
 * O CONTROLLER é o cérebro: valida as regras, cria e altera os objetos
 * e guarda as listas. Ele NÃO conhece HTTP nem tela: quem fala com o
 * navegador é a camada api/ (ServidorApi).
 *
 * Regras de ouro:
 *   - Validação acontece aqui. Erro de regra vira exceção:
 *       IllegalArgumentException -> dado inválido (400)
 *       IllegalStateException    -> não pode excluir agora (409)
 *       NoSuchElementException   -> não existe (404)
 */
public class SistemaController {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final List<Usuario> usuarios = new ArrayList<>();
    private final List<Projeto> projetos = new ArrayList<>();
    private final List<Tarefa> tarefas = new ArrayList<>();

    // "auto incremento" na mão: começa em 1 e sobe a cada cadastro
    private long proximoIdUsuario = 1;
    private long proximoIdProjeto = 1;
    private long proximoIdTarefa = 1;

    /* ======================= USUÁRIO ======================= */

    public Usuario cadastrarUsuario(String nome, String email, String senha, StatusUsuario status) {
        validarTexto(nome, "O nome do usuário é obrigatório.");
        validarEmail(email);
        validarSenha(senha);
        verificarNomeUsuarioUnico(nome, null);
        verificarEmailUnico(email, null);

        Usuario usuario = new Usuario(proximoIdUsuario, nome.trim(), "", email.trim(), senha,
                null, status != null ? status : StatusUsuario.ATIVO);
        proximoIdUsuario++;

        usuarios.add(usuario);
        return usuario;
    }

    public Usuario atualizarUsuario(Long id, String nome, String email, String senha, StatusUsuario status) {
        Usuario usuario = buscarUsuario(id);
        validarTexto(nome, "O nome do usuário é obrigatório.");
        validarEmail(email);
        verificarNomeUsuarioUnico(nome, id);
        verificarEmailUnico(email, id);

        usuario.setNome(nome.trim());
        usuario.setEmail(email.trim());
        if (senha != null && !senha.isBlank()) {
            validarSenha(senha);
            usuario.setSenha(senha);
        }
        if (status != null) {
            usuario.setStatus(status);
        }
        return usuario;
    }

    public void excluirUsuario(Long id) {
        Usuario usuario = buscarUsuario(id);

        if (!usuario.getTarefas().isEmpty()) {
            throw new IllegalStateException("Este usuário tem tarefas vinculadas. "
                    + "Exclua ou reatribua essas tarefas antes de excluí-lo.");
        }
        for (Projeto projeto : projetos) {
            if (projeto.getResponsavel() == usuario) {
                throw new IllegalStateException("Este usuário é responsável pelo projeto \""
                        + projeto.getNome() + "\". Troque o responsável antes de excluí-lo.");
            }
        }
        usuarios.remove(usuario);
    }

    /** Usado no login: devolve o usuário se e-mail e senha conferem. */
    public Optional<Usuario> autenticar(String email, String senha) {
        return usuarios.stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email.trim()) && Objects.equals(u.getSenha(), senha))
                .findFirst();
    }

    public Usuario buscarUsuario(Long id) {
        return usuarios.stream()
                .filter(u -> Objects.equals(u.getId(), id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Usuário não encontrado."));
    }

    /* ======================= PROJETO ======================= */

    public Projeto cadastrarProjeto(String nome, String descricao, StatusProjeto status, Usuario responsavel) {
        validarTexto(nome, "O nome do projeto é obrigatório.");
        if (responsavel == null) {
            throw new IllegalArgumentException("Escolha um responsável para o projeto.");
        }
        verificarNomeProjetoUnico(nome, null);

        Projeto projeto = new Projeto(proximoIdProjeto, nome.trim(), textoOuVazio(descricao),
                status != null ? status : StatusProjeto.ATIVO, responsavel);
        proximoIdProjeto++;

        projetos.add(projeto);
        return projeto;
    }

    public Projeto atualizarProjeto(Long id, String nome, String descricao, StatusProjeto status, Usuario responsavel) {
        Projeto projeto = buscarProjeto(id);
        validarTexto(nome, "O nome do projeto é obrigatório.");
        if (responsavel == null) {
            throw new IllegalArgumentException("Escolha um responsável para o projeto.");
        }
        verificarNomeProjetoUnico(nome, id);

        projeto.setNome(nome.trim());
        projeto.setDescricao(textoOuVazio(descricao));
        projeto.setResponsavel(responsavel);
        if (status != null) {
            projeto.setStatus(status);
        }
        // Regra simples de datas: concluir grava a data de conclusão; reabrir limpa.
        if (projeto.getStatus() == StatusProjeto.CONCLUIDO) {
            if (projeto.getDataConclusao() == null) {
                projeto.setDataConclusao(LocalDate.now());
            }
        } else {
            projeto.setDataConclusao(null);
        }
        return projeto;
    }

    public void excluirProjeto(Long id) {
        Projeto projeto = buscarProjeto(id);
        if (!projeto.getTarefas().isEmpty()) {
            throw new IllegalStateException("Este projeto ainda tem tarefas. "
                    + "Exclua as tarefas dele antes de excluí-lo.");
        }
        projetos.remove(projeto);
    }

    public Projeto buscarProjeto(Long id) {
        return projetos.stream()
                .filter(p -> Objects.equals(p.getId(), id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Projeto não encontrado."));
    }

    /* ======================= TAREFA ======================= */

    public Tarefa cadastrarTarefa(String titulo, String descricao, Prioridade prioridade,
            StatusTarefa status, Projeto projeto, Usuario responsavel) {
        validarTexto(titulo, "O título da tarefa é obrigatório.");
        if (projeto == null) {
            throw new IllegalArgumentException("Escolha um projeto para vincular a tarefa.");
        }
        if (responsavel == null) {
            throw new IllegalArgumentException("Escolha um responsável para a tarefa.");
        }

        // O construtor da Tarefa já se adiciona na lista do projeto e do usuário.
        Tarefa tarefa = new Tarefa(proximoIdTarefa, titulo.trim(), textoOuVazio(descricao),
                prioridade != null ? prioridade : Prioridade.MEDIA,
                status != null ? status : StatusTarefa.PENDENTE,
                responsavel, projeto);
        proximoIdTarefa++;

        tarefas.add(tarefa);
        return tarefa;
    }

    public Tarefa atualizarTarefa(Long id, String titulo, String descricao, Prioridade prioridade,
            StatusTarefa status, Projeto projeto, Usuario responsavel) {
        Tarefa tarefa = buscarTarefa(id);
        validarTexto(titulo, "O título da tarefa é obrigatório.");
        if (projeto == null) {
            throw new IllegalArgumentException("Escolha um projeto para vincular a tarefa.");
        }
        if (responsavel == null) {
            throw new IllegalArgumentException("Escolha um responsável para a tarefa.");
        }

        // Se mudou de projeto ou de responsável, a tarefa sai de uma lista e entra na outra.
        if (tarefa.getProjeto() != projeto) {
            tarefa.getProjeto().getTarefas().remove(tarefa);
            projeto.getTarefas().add(tarefa);
            tarefa.setProjeto(projeto);
        }
        if (tarefa.getUsuario() != responsavel) {
            tarefa.getUsuario().getTarefas().remove(tarefa);
            responsavel.getTarefas().add(tarefa);
            tarefa.setUsuario(responsavel);
        }

        tarefa.setTitulo(titulo.trim());
        tarefa.setDescricao(textoOuVazio(descricao));
        if (prioridade != null) {
            tarefa.setPrioridade(prioridade);
        }
        if (status != null) {
            tarefa.setStatus(status);
        }
        return tarefa;
    }

    public void excluirTarefa(Long id) {
        Tarefa tarefa = buscarTarefa(id);
        tarefa.getProjeto().getTarefas().remove(tarefa);
        tarefa.getUsuario().getTarefas().remove(tarefa);
        tarefas.remove(tarefa);
    }

    public Tarefa buscarTarefa(Long id) {
        return tarefas.stream()
                .filter(t -> Objects.equals(t.getId(), id))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Tarefa não encontrada."));
    }

    /* ======================= LISTAS E AJUDANTES ======================= */

    public List<Usuario> getUsuarios() {
        return usuarios;
    }

    public List<Projeto> getProjetos() {
        return projetos;
    }

    public List<Tarefa> getTarefas() {
        return tarefas;
    }

    /** Chamado depois de carregar do arquivo, para o próximo id não repetir um existente. */
    public void recalcularProximosIds() {
        proximoIdUsuario = usuarios.stream().mapToLong(Usuario::getId).max().orElse(0) + 1;
        proximoIdProjeto = projetos.stream().mapToLong(Projeto::getId).max().orElse(0) + 1;
        proximoIdTarefa = tarefas.stream().mapToLong(Tarefa::getId).max().orElse(0) + 1;
    }

    private void validarTexto(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    private void validarEmail(String email) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
    }

    private void validarSenha(String senha) {
        if (senha == null || senha.length() < 6) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 6 caracteres.");
        }
    }

    private void verificarNomeUsuarioUnico(String nome, Long idIgnorado) {
        for (Usuario u : usuarios) {
            if (!Objects.equals(u.getId(), idIgnorado) && u.getNome().equalsIgnoreCase(nome.trim())) {
                throw new IllegalArgumentException("Já existe um usuário chamado " + nome.trim() + ".");
            }
        }
    }

    private void verificarEmailUnico(String email, Long idIgnorado) {
        for (Usuario u : usuarios) {
            if (!Objects.equals(u.getId(), idIgnorado) && u.getEmail().equalsIgnoreCase(email.trim())) {
                throw new IllegalArgumentException("Já existe um usuário com o e-mail " + email.trim() + ".");
            }
        }
    }

    private void verificarNomeProjetoUnico(String nome, Long idIgnorado) {
        for (Projeto p : projetos) {
            if (!Objects.equals(p.getId(), idIgnorado) && p.getNome().equalsIgnoreCase(nome.trim())) {
                throw new IllegalArgumentException("Já existe um projeto chamado " + nome.trim() + ".");
            }
        }
    }

    private static String textoOuVazio(String s) {
        return s == null ? "" : s.trim();
    }
}
