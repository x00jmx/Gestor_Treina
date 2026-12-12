package persistencia;

import controller.SistemaController;
import enums.Prioridade;
import enums.StatusProjeto;
import enums.StatusTarefa;
import enums.StatusUsuario;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import json.Json;
import models.Projeto;
import models.Tarefa;
import models.Usuario;

/*
 * Guarda os dados em um arquivo JSON para que nada se perca ao fechar a API.
 *
 * Como os objetos se referenciam uns aos outros (uma tarefa aponta para
 * o projeto e para o usuário), no arquivo gravamos IDs (ex.: "projetoId")
 * e, ao carregar, trocamos cada ID pelo objeto correspondente.
 *
 * Atenção: a senha é gravada em texto puro. Isso é aceitável para estudo,
 * mas uma API de verdade guarda apenas um hash da senha.
 */
public class Persistencia {

    private final Path arquivo;

    public Persistencia(Path arquivo) {
        this.arquivo = arquivo;
    }

    /* ----------------------------- SALVAR ----------------------------- */

    public void salvar(SistemaController controller) throws IOException {
        Map<String, Object> raiz = new LinkedHashMap<>();

        List<Object> usuarios = new ArrayList<>();
        for (Usuario u : controller.getUsuarios()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("nome", u.getNome());
            m.put("cpf", u.getCpf());
            m.put("email", u.getEmail());
            m.put("senha", u.getSenha());
            m.put("dataNascimento", dataTexto(u.getDataNascimento()));
            m.put("status", u.getStatus().name());
            usuarios.add(m);
        }

        List<Object> projetos = new ArrayList<>();
        for (Projeto p : controller.getProjetos()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("nome", p.getNome());
            m.put("descricao", p.getDescricao());
            m.put("dataInicio", dataTexto(p.getDataInicio()));
            m.put("dataConclusao", dataTexto(p.getDataConclusao()));
            m.put("status", p.getStatus().name());
            m.put("responsavelId", p.getResponsavel().getId());
            projetos.add(m);
        }

        List<Object> tarefas = new ArrayList<>();
        for (Tarefa t : controller.getTarefas()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("titulo", t.getTitulo());
            m.put("descricao", t.getDescricao());
            m.put("prioridade", t.getPrioridade().name());
            m.put("status", t.getStatus().name());
            m.put("projetoId", t.getProjeto().getId());
            m.put("usuarioId", t.getUsuario().getId());
            tarefas.add(m);
        }

        raiz.put("usuarios", usuarios);
        raiz.put("projetos", projetos);
        raiz.put("tarefas", tarefas);

        if (arquivo.getParent() != null) {
            Files.createDirectories(arquivo.getParent());
        }
        // Escreve num arquivo temporário e depois troca: se a gravação falhar
        // no meio, o arquivo bom continua intacto.
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        Files.writeString(temporario, Json.stringify(raiz), StandardCharsets.UTF_8);
        Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
    }

    /* ----------------------------- CARREGAR ----------------------------- */

    public void carregar(SistemaController controller) throws IOException {
        if (!Files.exists(arquivo)) {
            return; // primeira execução: nada a carregar
        }
        String texto = Files.readString(arquivo, StandardCharsets.UTF_8);
        if (texto.isBlank()) {
            return;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> raiz = (Map<String, Object>) Json.parse(texto);

        Map<Long, Usuario> usuariosPorId = new HashMap<>();
        for (Map<String, Object> m : lista(raiz, "usuarios")) {
            Usuario u = new Usuario(
                    longDe(m, "id"), texto(m, "nome"), texto(m, "cpf"), texto(m, "email"),
                    texto(m, "senha"), data(m, "dataNascimento"), StatusUsuario.valueOf(texto(m, "status")));
            controller.getUsuarios().add(u);
            usuariosPorId.put(u.getId(), u);
        }

        Map<Long, Projeto> projetosPorId = new HashMap<>();
        for (Map<String, Object> m : lista(raiz, "projetos")) {
            Projeto p = new Projeto(
                    longDe(m, "id"), texto(m, "nome"), texto(m, "descricao"),
                    data(m, "dataInicio"), data(m, "dataConclusao"),
                    StatusProjeto.valueOf(texto(m, "status")),
                    usuariosPorId.get(longDe(m, "responsavelId")));
            controller.getProjetos().add(p);
            projetosPorId.put(p.getId(), p);
        }

        for (Map<String, Object> m : lista(raiz, "tarefas")) {
            // O construtor da Tarefa já se adiciona nas listas do projeto e do usuário.
            Tarefa t = new Tarefa(
                    longDe(m, "id"), texto(m, "titulo"), texto(m, "descricao"),
                    Prioridade.valueOf(texto(m, "prioridade")),
                    StatusTarefa.valueOf(texto(m, "status")),
                    usuariosPorId.get(longDe(m, "usuarioId")),
                    projetosPorId.get(longDe(m, "projetoId")));
            controller.getTarefas().add(t);
        }

        controller.recalcularProximosIds();
    }

    /* ----------------------------- AJUDANTES ----------------------------- */

    private static String dataTexto(LocalDate d) {
        return d == null ? null : d.toString();
    }

    private static LocalDate data(Map<String, Object> m, String chave) {
        String s = texto(m, chave);
        return s == null ? null : LocalDate.parse(s);
    }

    private static String texto(Map<String, Object> m, String chave) {
        Object v = m.get(chave);
        return v == null ? null : v.toString();
    }

    private static Long longDe(Map<String, Object> m, String chave) {
        Object v = m.get(chave);
        return v == null ? null : ((Number) v).longValue();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lista(Map<String, Object> raiz, String chave) {
        return (List<Map<String, Object>>) raiz.getOrDefault(chave, List.of());
    }
}
