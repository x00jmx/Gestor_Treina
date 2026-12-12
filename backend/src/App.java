import api.ServidorApi;
import controller.SistemaController;
import java.nio.file.Path;
import persistencia.Persistencia;

/*
 * ===================== PONTO DE PARTIDA =====================
 *
 * Liga as peças e sobe a API:
 *
 *   1. cria o controller (as regras e as listas)
 *   2. carrega os dados salvos em dados/dados.json (se existirem)
 *   3. sobe o servidor HTTP na porta 8080 (ou na porta passada por argumento)
 */
public class App {

    public static void main(String[] args) throws Exception {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : 8080;

        SistemaController controller = new SistemaController();
        Persistencia persistencia = new Persistencia(Path.of("dados", "dados.json"));
        persistencia.carregar(controller);

        new ServidorApi(controller, persistencia).iniciar(porta);
    }
}
