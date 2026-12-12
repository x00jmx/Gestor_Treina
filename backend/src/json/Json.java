package json;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * Conversor JSON mínimo, escrito à mão para o projeto não depender de
 * nenhuma biblioteca externa. Entende: objetos (Map), listas, textos,
 * números, true/false e null.
 */
public final class Json {

    private Json() {
    }

    /* ----------------------- ESCRITA: objeto Java -> texto JSON ----------------------- */

    public static String stringify(Object valor) {
        StringBuilder sb = new StringBuilder();
        escrever(valor, sb);
        return sb.toString();
    }

    private static void escrever(Object v, StringBuilder sb) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof String s) {
            escreverTexto(s, sb);
        } else if (v instanceof Number || v instanceof Boolean) {
            sb.append(v);
        } else if (v instanceof Enum<?> e) {
            escreverTexto(e.name(), sb);
        } else if (v instanceof Map<?, ?> mapa) {
            sb.append('{');
            boolean primeiro = true;
            for (Map.Entry<?, ?> entrada : mapa.entrySet()) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                escreverTexto(String.valueOf(entrada.getKey()), sb);
                sb.append(':');
                escrever(entrada.getValue(), sb);
            }
            sb.append('}');
        } else if (v instanceof Collection<?> colecao) {
            sb.append('[');
            boolean primeiro = true;
            for (Object item : colecao) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                escrever(item, sb);
            }
            sb.append(']');
        } else {
            escreverTexto(v.toString(), sb);
        }
    }

    private static void escreverTexto(String s, StringBuilder sb) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    /* ----------------------- LEITURA: texto JSON -> objeto Java ----------------------- */

    /** Objetos viram Map, listas viram List, inteiros viram Long e decimais viram Double. */
    public static Object parse(String texto) {
        Leitor leitor = new Leitor(texto);
        Object valor = leitor.valor();
        leitor.espacos();
        if (!leitor.fim()) {
            throw leitor.erro();
        }
        return valor;
    }

    private static final class Leitor {

        private final String t;
        private int pos = 0;

        Leitor(String t) {
            this.t = t;
        }

        boolean fim() {
            return pos >= t.length();
        }

        char atual() {
            return fim() ? '\0' : t.charAt(pos);
        }

        void espacos() {
            while (!fim() && Character.isWhitespace(t.charAt(pos))) {
                pos++;
            }
        }

        IllegalArgumentException erro() {
            return new IllegalArgumentException("JSON inválido na posição " + pos + ".");
        }

        void esperar(char c) {
            espacos();
            if (atual() != c) {
                throw erro();
            }
            pos++;
        }

        Object valor() {
            espacos();
            if (fim()) {
                throw erro();
            }
            char c = atual();
            if (c == '{') {
                return objeto();
            }
            if (c == '[') {
                return lista();
            }
            if (c == '"') {
                return texto();
            }
            if (c == 't') {
                return literal("true", Boolean.TRUE);
            }
            if (c == 'f') {
                return literal("false", Boolean.FALSE);
            }
            if (c == 'n') {
                return literal("null", null);
            }
            return numero();
        }

        Map<String, Object> objeto() {
            esperar('{');
            Map<String, Object> mapa = new LinkedHashMap<>();
            espacos();
            if (atual() == '}') {
                pos++;
                return mapa;
            }
            while (true) {
                String chave = texto();
                esperar(':');
                mapa.put(chave, valor());
                espacos();
                if (atual() == ',') {
                    pos++;
                    continue;
                }
                esperar('}');
                return mapa;
            }
        }

        List<Object> lista() {
            esperar('[');
            List<Object> itens = new ArrayList<>();
            espacos();
            if (atual() == ']') {
                pos++;
                return itens;
            }
            while (true) {
                itens.add(valor());
                espacos();
                if (atual() == ',') {
                    pos++;
                    continue;
                }
                esperar(']');
                return itens;
            }
        }

        String texto() {
            espacos();
            if (atual() != '"') {
                throw erro();
            }
            pos++;
            StringBuilder sb = new StringBuilder();
            while (true) {
                if (fim()) {
                    throw erro();
                }
                char c = t.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c != '\\') {
                    sb.append(c);
                    continue;
                }
                if (fim()) {
                    throw erro();
                }
                char e = t.charAt(pos++);
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'u' -> {
                        if (pos + 4 > t.length()) {
                            throw erro();
                        }
                        sb.append((char) Integer.parseInt(t.substring(pos, pos + 4), 16));
                        pos += 4;
                    }
                    default -> throw erro();
                }
            }
        }

        Object numero() {
            int inicio = pos;
            boolean decimal = false;
            while (!fim() && "+-0123456789.eE".indexOf(t.charAt(pos)) >= 0) {
                char c = t.charAt(pos);
                if (c == '.' || c == 'e' || c == 'E') {
                    decimal = true;
                }
                pos++;
            }
            String s = t.substring(inicio, pos);
            if (s.isEmpty()) {
                throw erro();
            }
            try {
                return decimal ? (Object) Double.valueOf(s) : (Object) Long.valueOf(s);
            } catch (NumberFormatException e) {
                throw erro();
            }
        }

        Object literal(String palavra, Object valor) {
            if (!t.startsWith(palavra, pos)) {
                throw erro();
            }
            pos += palavra.length();
            return valor;
        }
    }
}
