package br.com.embarcai.data;

import android.content.Context;
import br.com.embarcai.BuildConfig;
import br.com.embarcai.R;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONException;
import org.json.JSONObject;

public final class Api {
    private static final String RENDER_URL = "https://embarcai-api.onrender.com";

    public interface Callback<T> {
        void onSuccess(T dado);
        void onError(String mensagem);
    }

    private final Context app;
    private final String base;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    private volatile boolean ativo = true;

    public Api(Context context) {
        this.app = context.getApplicationContext();
        String url = BuildConfig.API_BASE_URL == null ? "" : BuildConfig.API_BASE_URL.trim();
        if (url.isEmpty() || url.contains("10.0.2.2") || url.contains("localhost")) {
            url = RENDER_URL;
        }
        if (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        this.base = url;
    }

    public String baseUrl() {
        return base;
    }

    public void encerrar() {
        ativo = false;
        pool.shutdownNow();
    }

    public void listarLinhas(String q, Double lat, Double lng, Callback<java.util.List<Modelos.Linha>> cb) {
        StringBuilder caminho = new StringBuilder("/api/linhas");
        StringBuilder query = new StringBuilder();
        if (q != null && !q.trim().isEmpty()) query.append("q=").append(enc(q));
        if (lat != null && lng != null) {
            if (query.length() > 0) query.append('&');
            query.append("lat=").append(lat).append("&lng=").append(lng);
        }
        if (query.length() > 0) caminho.append('?').append(query);
        enviar("GET", caminho.toString(), null, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Linha.lista(corpo)); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void obterLinha(String codigo, Callback<Modelos.Linha> cb) {
        enviar("GET", "/api/linhas/" + enc(codigo), null, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Linha.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void login(String email, String senha, Callback<Modelos.SessaoAuth> cb) {
        JSONObject body = json("email", email, "senha", senha);
        enviar("POST", "/api/login", body, false, auth(cb));
    }

    public void cadastrar(String nome, String email, String senha, boolean consentimento, Callback<Modelos.SessaoAuth> cb) {
        JSONObject body = json("nome", nome, "email", email, "senha", senha);
        try {
            body.put("consentimento", consentimento);
        } catch (JSONException e) {
            cb.onError(app.getString(R.string.pedido_falhou));
            return;
        }
        enviar("POST", "/api/cadastrar", body, false, auth(cb));
    }

    public void me(Callback<Modelos.Usuario> cb) {
        enviar("GET", "/api/me", null, true, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Usuario.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void excluirConta(Callback<Void> cb) {
        enviar("DELETE", "/api/me", null, true, new Leitor() {
            @Override public void ok(String corpo) { cb.onSuccess(null); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void criarRelato(String codigo, String tipo, String mensagem, Double lat, Double lng, String local, Callback<Long> cb) {
        JSONObject body = json("tipo", tipo, "mensagem", mensagem == null ? "" : mensagem);
        try {
            if (lat != null) body.put("latitude", lat);
            if (lng != null) body.put("longitude", lng);
            if (local != null && !local.trim().isEmpty()) body.put("local", local);
        } catch (JSONException e) {
            cb.onError(app.getString(R.string.pedido_falhou));
            return;
        }
        enviar("POST", "/api/linhas/" + enc(codigo) + "/relatos", body, true, new Leitor() {
            @Override
            public void ok(String corpo) throws JSONException {
                long id = new JSONObject(corpo).optLong("id");
                if (id <= 0) cb.onError(app.getString(R.string.resposta_inesperada));
                else cb.onSuccess(id);
            }

            @Override
            public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void enviarFoto(long id, byte[] jpeg, Callback<Void> cb) {
        pool.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                String boundary = "----Embarcai" + System.currentTimeMillis();
                conexao = abrir("POST", "/api/relatos/" + id + "/foto");
                String token = Sessao.token(app);
                if (!token.isEmpty()) conexao.setRequestProperty("Authorization", "Bearer " + token);
                conexao.setDoOutput(true);
                conexao.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                ByteArrayOutputStream corpo = new ByteArrayOutputStream();
                corpo.write(("--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"foto\"; filename=\"trajeto.jpg\"\r\n"
                        + "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                corpo.write(jpeg);
                corpo.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                byte[] bytes = corpo.toByteArray();
                conexao.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream out = conexao.getOutputStream()) {
                    out.write(bytes);
                }
                int status = conexao.getResponseCode();
                if (status >= 400) {
                    String mensagem = extrairErro(lerTexto(conexao.getErrorStream()), status);
                    postarErro(cb, mensagem);
                    return;
                }
                if (!ativo) return;
                main.post(() -> {
                    if (ativo) cb.onSuccess(null);
                });
            } catch (IOException e) {
                postarErro(cb, app.getString(R.string.api_fora));
            } finally {
                if (conexao != null) conexao.disconnect();
            }
        });
    }

    public void baixarFoto(long id, Callback<byte[]> cb) {
        pool.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                conexao = abrir("GET", "/api/relatos/" + id + "/foto");
                conexao.setRequestProperty("Accept", "image/jpeg, image/png");
                int status = conexao.getResponseCode();
                if (status >= 400) {
                    postarErro(cb, extrairErro(lerTexto(conexao.getErrorStream()), status));
                    return;
                }
                byte[] imagem = lerBytes(conexao.getInputStream());
                if (!ativo) return;
                main.post(() -> {
                    if (ativo) cb.onSuccess(imagem);
                });
            } catch (IOException e) {
                postarErro(cb, app.getString(R.string.foto_falhou));
            } finally {
                if (conexao != null) conexao.disconnect();
            }
        });
    }

    public void confirmar(long id, Callback<Void> cb) {
        enviar("POST", "/api/relatos/" + id + "/confirmar", new JSONObject(), true, vazio(cb));
    }

    public void classificar(String texto, Callback<Modelos.Classificacao> cb) {
        enviar("POST", "/api/ia/classificar", json("texto", texto), false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Classificacao.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void previsao(String codigo, Callback<Modelos.Previsao> cb) {
        enviar("GET", "/api/ia/linhas/" + enc(codigo) + "/previsao", null, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Previsao.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void alternativas(String codigo, Callback<Modelos.Recomendacao> cb) {
        enviar("GET", "/api/ia/linhas/" + enc(codigo) + "/alternativas", null, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Recomendacao.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void assistente(String mensagem, String linha, Callback<Modelos.RespostaAssistente> cb) {
        JSONObject body = json("mensagem", mensagem);
        try {
            if (linha != null && !linha.trim().isEmpty()) body.put("linha", linha);
        } catch (JSONException e) {
            cb.onError(app.getString(R.string.pedido_falhou));
            return;
        }
        enviar("POST", "/api/ia/assistente", body, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.RespostaAssistente.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void stats(Callback<Modelos.Stats> cb) {
        enviar("GET", "/api/stats", null, false, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Stats.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void solicitarLinha(String codigo, String nome, String origem, String destino, Callback<Void> cb) {
        enviar("POST", "/api/solicitacoes-linha", json("codigo", codigo, "nome", nome, "origem", origem, "destino", destino), true, vazio(cb));
    }

    public void listarSolicitacoes(Callback<java.util.List<Modelos.Solicitacao>> cb) {
        enviar("GET", "/api/solicitacoes-linha", null, true, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Solicitacao.lista(corpo)); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void aprovar(long id, Callback<Modelos.Linha> cb) {
        enviar("POST", "/api/solicitacoes-linha/" + id + "/aprovar", new JSONObject(), true, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Linha.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void recusar(long id, Callback<Void> cb) {
        enviar("POST", "/api/solicitacoes-linha/" + id + "/recusar", new JSONObject(), true, vazio(cb));
    }

    public void criarLinha(String codigo, String nome, String origem, String destino, Callback<Modelos.Linha> cb) {
        enviar("POST", "/api/linhas", json("codigo", codigo, "nome", nome, "origem", origem, "destino", destino), true, new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.Linha.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        });
    }

    public void qrCode(String codigo, Callback<byte[]> cb) {
        pool.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                conexao = abrir("GET", "/api/linhas/" + enc(codigo) + "/qrcode");
                conexao.setRequestProperty("Accept", "image/png");
                int status = conexao.getResponseCode();
                if (status >= 400) {
                    String mensagem = extrairErro(lerTexto(conexao.getErrorStream()), status);
                    postarErro(cb, mensagem);
                    return;
                }
                byte[] png = lerBytes(conexao.getInputStream());
                if (!ativo) return;
                main.post(() -> {
                    if (ativo) cb.onSuccess(png);
                });
            } catch (IOException e) {
                postarErro(cb, app.getString(R.string.qr_falhou));
            } finally {
                if (conexao != null) conexao.disconnect();
            }
        });
    }

    private Leitor auth(Callback<Modelos.SessaoAuth> cb) {
        return new Leitor() {
            @Override public void ok(String corpo) throws JSONException { cb.onSuccess(Modelos.SessaoAuth.de(new JSONObject(corpo))); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        };
    }

    private Leitor vazio(Callback<Void> cb) {
        return new Leitor() {
            @Override public void ok(String corpo) { cb.onSuccess(null); }
            @Override public void erro(String mensagem) { cb.onError(mensagem); }
        };
    }

    private void enviar(String metodo, String caminho, JSONObject corpo, boolean autenticar, Leitor leitor) {
        pool.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                conexao = abrir(metodo, caminho);
                if (autenticar) {
                    String token = Sessao.token(app);
                    if (!token.isEmpty()) conexao.setRequestProperty("Authorization", "Bearer " + token);
                }
                if ("POST".equals(metodo)) {
                    byte[] bytes = (corpo == null ? "{}" : corpo.toString()).getBytes(StandardCharsets.UTF_8);
                    conexao.setDoOutput(true);
                    conexao.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    conexao.setFixedLengthStreamingMode(bytes.length);
                    try (OutputStream out = conexao.getOutputStream()) {
                        out.write(bytes);
                    }
                }
                int status = conexao.getResponseCode();
                String texto = lerTexto(status >= 400 ? conexao.getErrorStream() : conexao.getInputStream());
                if (!ativo) return;
                if (status >= 400) {
                    String mensagem = extrairErro(texto, status);
                    main.post(() -> {
                        if (ativo) leitor.erro(mensagem);
                    });
                    return;
                }
                main.post(() -> {
                    if (!ativo) return;
                    try {
                        leitor.ok(texto);
                    } catch (JSONException e) {
                        leitor.erro(app.getString(R.string.resposta_inesperada));
                    }
                });
            } catch (IOException e) {
                if (!ativo) return;
                main.post(() -> {
                    if (ativo) leitor.erro(app.getString(R.string.api_fora));
                });
            } finally {
                if (conexao != null) conexao.disconnect();
            }
        });
    }

    private <T> void postarErro(Callback<T> cb, String mensagem) {
        if (!ativo) return;
        main.post(() -> {
            if (ativo) cb.onError(mensagem);
        });
    }

    private HttpURLConnection abrir(String metodo, String caminho) throws IOException {
        HttpURLConnection conexao = (HttpURLConnection) new URL(base + caminho).openConnection();
        conexao.setConnectTimeout(60000);
        conexao.setReadTimeout(60000);
        conexao.setRequestMethod(metodo);
        conexao.setRequestProperty("Accept", "application/json");
        return conexao;
    }

    private String extrairErro(String texto, int status) {
        try {
            if (texto != null && texto.trim().startsWith("{")) {
                String erro = new JSONObject(texto).optString("erro", "");
                if (!erro.isEmpty()) return erro;
            }
        } catch (JSONException ignored) {
            // cai no texto genérico
        }
        if (status == 401) return "Faça login para continuar.";
        return app.getString(R.string.pedido_falhou);
    }

    private static JSONObject json(String... pares) {
        JSONObject json = new JSONObject();
        try {
            for (int i = 0; i < pares.length; i += 2) json.put(pares[i], pares[i + 1]);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json;
    }

    private static String enc(String valor) {
        try {
            return URLEncoder.encode(valor == null ? "" : valor, "UTF-8").replace("+", "%20");
        } catch (java.io.UnsupportedEncodingException e) {
            return valor == null ? "" : valor;
        }
    }

    private static String lerTexto(InputStream in) throws IOException {
        return new String(lerBytes(in), StandardCharsets.UTF_8);
    }

    private static byte[] lerBytes(InputStream in) throws IOException {
        if (in == null) return new byte[0];
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = stream.read(buf)) >= 0) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private interface Leitor {
        void ok(String corpo) throws JSONException;
        void erro(String mensagem);
    }
}