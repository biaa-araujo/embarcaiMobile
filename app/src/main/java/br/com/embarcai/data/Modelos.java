package br.com.embarcai.data;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public final class Modelos {
    private Modelos() {}

    public static final class Usuario {
        public final long id;
        public final String nome;
        public final String email;
        public final String role;

        public Usuario(long id, String nome, String email, String role) {
            this.id = id;
            this.nome = nome;
            this.email = email;
            this.role = role;
        }

        public String primeiroNome() {
            String limpo = nome == null ? "" : nome.trim();
            int espaco = limpo.indexOf(' ');
            return espaco < 0 ? limpo : limpo.substring(0, espaco);
        }

        public boolean admin() {
            return "ADMIN".equals(role);
        }

        public JSONObject json() throws JSONException {
            return new JSONObject()
                .put("id", id)
                .put("nome", nome)
                .put("email", email)
                .put("role", role);
        }

        public static Usuario de(JSONObject json) {
            return new Usuario(json.optLong("id"), texto(json, "nome"), texto(json, "email"), texto(json, "role"));
        }
    }

    public static final class SessaoAuth {
        public final String token;
        public final Usuario usuario;

        public SessaoAuth(String token, Usuario usuario) {
            this.token = token;
            this.usuario = usuario;
        }

        public static SessaoAuth de(JSONObject json) throws JSONException {
            return new SessaoAuth(texto(json, "token"), Usuario.de(json.getJSONObject("usuario")));
        }
    }

    public static final class Status {
        public final String tipo;
        public final String rotulo;

        public Status(String tipo, String rotulo) {
            this.tipo = tipo;
            this.rotulo = rotulo;
        }

        public static Status de(JSONObject json) {
            if (json == null) return new Status("ok", "Trajeto tranquilo");
            return new Status(texto(json, "tipo"), texto(json, "rotulo"));
        }
    }

    public static final class Relato {
        public final long id;
        public final String tipo;
        public final String mensagem;
        public final String rotulo;
        public final int confirmacoes;
        public final String createdAt;
        public final String confiabilidade;
        public final String confiabilidadeRotulo;
        public final String local;
        public final boolean temFoto;

        public Relato(
            long id,
            String tipo,
            String mensagem,
            String rotulo,
            int confirmacoes,
            String createdAt,
            String confiabilidade,
            String confiabilidadeRotulo,
            String local,
            boolean temFoto
        ) {
            this.id = id;
            this.tipo = tipo;
            this.mensagem = mensagem;
            this.rotulo = rotulo;
            this.confirmacoes = confirmacoes;
            this.createdAt = createdAt;
            this.confiabilidade = confiabilidade;
            this.confiabilidadeRotulo = confiabilidadeRotulo;
            this.local = local;
            this.temFoto = temFoto;
        }

        public static Relato de(JSONObject json) {
            return new Relato(
                json.optLong("id"),
                texto(json, "tipo"),
                texto(json, "mensagem"),
                texto(json, "rotulo"),
                json.optInt("confirmacoes"),
                texto(json, "created_at"),
                texto(json, "confiabilidade"),
                texto(json, "confiabilidade_rotulo"),
                texto(json, "local"),
                json.optBoolean("tem_foto")
            );
        }
    }

    public static final class Linha {
        public final String codigo;
        public final String nome;
        public final String origem;
        public final String destino;
        public final Status status;
        public final Double distanciaKm;
        public final Double latOrigem;
        public final Double lngOrigem;
        public final Double latDestino;
        public final Double lngDestino;
        public final List<Relato> relatos;

        public Linha(
            String codigo,
            String nome,
            String origem,
            String destino,
            Status status,
            Double distanciaKm,
            Double latOrigem,
            Double lngOrigem,
            Double latDestino,
            Double lngDestino,
            List<Relato> relatos
        ) {
            this.codigo = codigo;
            this.nome = nome;
            this.origem = origem;
            this.destino = destino;
            this.status = status;
            this.distanciaKm = distanciaKm;
            this.latOrigem = latOrigem;
            this.lngOrigem = lngOrigem;
            this.latDestino = latDestino;
            this.lngDestino = lngDestino;
            this.relatos = relatos;
        }

        public static Linha de(JSONObject json) throws JSONException {
            return new Linha(
                texto(json, "codigo"),
                texto(json, "nome"),
                texto(json, "origem"),
                texto(json, "destino"),
                Status.de(json.optJSONObject("status")),
                numero(json, "distancia_km"),
                numero(json, "lat_origem"),
                numero(json, "lng_origem"),
                numero(json, "lat_destino"),
                numero(json, "lng_destino"),
                relatos(json.optJSONArray("relatos"))
            );
        }

        public static List<Linha> lista(String corpo) throws JSONException {
            JSONArray array = new JSONArray(corpo);
            List<Linha> linhas = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) linhas.add(de(array.getJSONObject(i)));
            return linhas;
        }
    }

    public static final class Fator {
        public final String texto;
        public final String efeito;

        public Fator(String texto, String efeito) {
            this.texto = texto;
            this.efeito = efeito;
        }
    }

    public static final class Hora {
        public final int hora;
        public final int probabilidade;
        public final String nivel;

        public Hora(int hora, int probabilidade, String nivel) {
            this.hora = hora;
            this.probabilidade = probabilidade;
            this.nivel = nivel;
        }
    }

    public static final class Previsao {
        public final String nivel;
        public final String nivelRotulo;
        public final int probabilidade;
        public final String tipoProvavelRotulo;
        public final List<Fator> fatores;
        public final List<Hora> horas;
        public final int ocorrenciasAnalisadas;
        public final int alertasAtivos;

        public Previsao(
            String nivel,
            String nivelRotulo,
            int probabilidade,
            String tipoProvavelRotulo,
            List<Fator> fatores,
            List<Hora> horas,
            int ocorrenciasAnalisadas,
            int alertasAtivos
        ) {
            this.nivel = nivel;
            this.nivelRotulo = nivelRotulo;
            this.probabilidade = probabilidade;
            this.tipoProvavelRotulo = tipoProvavelRotulo;
            this.fatores = fatores;
            this.horas = horas;
            this.ocorrenciasAnalisadas = ocorrenciasAnalisadas;
            this.alertasAtivos = alertasAtivos;
        }

        public static Previsao de(JSONObject json) throws JSONException {
            List<Fator> fatores = new ArrayList<>();
            JSONArray fatoresJson = json.optJSONArray("fatores");
            if (fatoresJson != null) {
                for (int i = 0; i < fatoresJson.length(); i++) {
                    JSONObject item = fatoresJson.getJSONObject(i);
                    fatores.add(new Fator(texto(item, "texto"), texto(item, "efeito")));
                }
            }
            List<Hora> horas = new ArrayList<>();
            JSONArray horasJson = json.optJSONArray("proximas_horas");
            if (horasJson != null) {
                for (int i = 0; i < horasJson.length(); i++) {
                    JSONObject item = horasJson.getJSONObject(i);
                    horas.add(new Hora(item.optInt("hora"), item.optInt("probabilidade"), texto(item, "nivel")));
                }
            }
            return new Previsao(
                texto(json, "nivel"),
                texto(json, "nivel_rotulo"),
                json.optInt("probabilidade"),
                texto(json, "tipo_provavel_rotulo"),
                fatores,
                horas,
                json.optInt("ocorrencias_analisadas"),
                json.optInt("alertas_ativos")
            );
        }
    }

    public static final class Alternativa {
        public final String codigo;
        public final String nome;
        public final int probabilidade;
        public final String nivel;
        public final List<String> motivos;

        public Alternativa(String codigo, String nome, int probabilidade, String nivel, List<String> motivos) {
            this.codigo = codigo;
            this.nome = nome;
            this.probabilidade = probabilidade;
            this.nivel = nivel;
            this.motivos = motivos;
        }
    }

    public static final class Recomendacao {
        public final List<Alternativa> alternativas;

        public Recomendacao(List<Alternativa> alternativas) {
            this.alternativas = alternativas;
        }

        public static Recomendacao de(JSONObject json) throws JSONException {
            List<Alternativa> lista = new ArrayList<>();
            JSONArray array = json.optJSONArray("alternativas");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.getJSONObject(i);
                    List<String> motivos = new ArrayList<>();
                    JSONArray motivosJson = item.optJSONArray("motivos");
                    if (motivosJson != null) {
                        for (int j = 0; j < motivosJson.length(); j++) motivos.add(motivosJson.optString(j));
                    }
                    lista.add(new Alternativa(
                        texto(item, "codigo"),
                        texto(item, "nome"),
                        item.optInt("probabilidade"),
                        texto(item, "nivel"),
                        motivos
                    ));
                }
            }
            return new Recomendacao(lista);
        }
    }

    public static final class Acao {
        public final String rotulo;
        public final String rota;

        public Acao(String rotulo, String rota) {
            this.rotulo = rotulo;
            this.rota = rota;
        }
    }

    public static final class RespostaAssistente {
        public final String resposta;
        public final String linha;
        public final List<String> sugestoes;
        public final Acao acao;

        public RespostaAssistente(String resposta, String linha, List<String> sugestoes, Acao acao) {
            this.resposta = resposta;
            this.linha = linha;
            this.sugestoes = sugestoes;
            this.acao = acao;
        }

        public static RespostaAssistente de(JSONObject json) throws JSONException {
            List<String> sugestoes = new ArrayList<>();
            JSONArray array = json.optJSONArray("sugestoes");
            if (array != null) {
                for (int i = 0; i < array.length(); i++) sugestoes.add(array.optString(i));
            }
            Acao acao = null;
            JSONObject acaoJson = json.optJSONObject("acao");
            if (acaoJson != null) acao = new Acao(texto(acaoJson, "rotulo"), texto(acaoJson, "rota"));
            String linha = json.isNull("linha") ? "" : texto(json, "linha");
            return new RespostaAssistente(texto(json, "resposta"), linha, sugestoes, acao);
        }
    }

    public static final class Classificacao {
        public final String tipo;
        public final String rotulo;
        public final double confianca;
        public final boolean confiavel;

        public Classificacao(String tipo, String rotulo, double confianca, boolean confiavel) {
            this.tipo = tipo;
            this.rotulo = rotulo;
            this.confianca = confianca;
            this.confiavel = confiavel;
        }

        public static Classificacao de(JSONObject json) {
            return new Classificacao(
                texto(json, "tipo"),
                texto(json, "rotulo"),
                json.optDouble("confianca"),
                json.optBoolean("confiavel")
            );
        }
    }

    public static final class Solicitacao {
        public final long id;
        public final String codigo;
        public final String nome;
        public final String origem;
        public final String destino;
        public final String solicitante;

        public Solicitacao(long id, String codigo, String nome, String origem, String destino, String solicitante) {
            this.id = id;
            this.codigo = codigo;
            this.nome = nome;
            this.origem = origem;
            this.destino = destino;
            this.solicitante = solicitante;
        }

        public static List<Solicitacao> lista(String corpo) throws JSONException {
            JSONArray array = new JSONArray(corpo);
            List<Solicitacao> pedidos = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.getJSONObject(i);
                pedidos.add(new Solicitacao(
                    json.optLong("id"),
                    texto(json, "codigo"),
                    texto(json, "nome"),
                    texto(json, "origem"),
                    texto(json, "destino"),
                    texto(json, "solicitante")
                ));
            }
            return pedidos;
        }
    }

    public static final class Stats {
        public final long relatosHoje;
        public final long usuariosAtivos;
        public final int precisao;

        public Stats(long relatosHoje, long usuariosAtivos, int precisao) {
            this.relatosHoje = relatosHoje;
            this.usuariosAtivos = usuariosAtivos;
            this.precisao = precisao;
        }

        public static Stats de(JSONObject json) {
            return new Stats(json.optLong("relatos_hoje"), json.optLong("usuarios_ativos"), json.optInt("precisao"));
        }
    }

    private static List<Relato> relatos(JSONArray array) throws JSONException {
        List<Relato> lista = new ArrayList<>();
        if (array == null) return lista;
        for (int i = 0; i < array.length(); i++) lista.add(Relato.de(array.getJSONObject(i)));
        return lista;
    }

    static String texto(JSONObject json, String chave) {
        if (json == null || !json.has(chave) || json.isNull(chave)) return "";
        return json.optString(chave, "");
    }

    private static Double numero(JSONObject json, String chave) {
        if (!json.has(chave) || json.isNull(chave)) return null;
        return json.optDouble(chave);
    }
}
