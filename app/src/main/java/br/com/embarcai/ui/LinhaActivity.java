package br.com.embarcai.ui;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.WebView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import br.com.embarcai.util.Tempo;
import com.google.android.material.button.MaterialButton;
import java.util.Locale;

public class LinhaActivity extends Tela {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            carregar();
            handler.postDelayed(this, 30_000);
        }
    };

    private TextView erro;
    private TextView carregando;
    private View conteudo;
    private WebView mapa;
    private Modelos.Linha linha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_linha);
        voltar();
        erro = findViewById(R.id.erro);
        carregando = findViewById(R.id.carregando);
        conteudo = findViewById(R.id.conteudo);
        mapa = findViewById(R.id.mapa);
        mapa.getSettings().setJavaScriptEnabled(true);
        mapa.getSettings().setDomStorageEnabled(true);
        mapa.getSettings().setUserAgentString("EmbarcaiAndroid/1.0 (projeto academico Grande Recife)");
        findViewById(R.id.informar).setOnClickListener(v -> informar());
        findViewById(R.id.linkAssistente).setOnClickListener(v ->
            Rotas.abrir(this, "/assistente?linha=" + android.net.Uri.encode(codigo()))
        );
        findViewById(R.id.linkQr).setOnClickListener(v -> Rotas.abrir(this, "/linha/" + codigo() + "/qr"));
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        linha = null;
        conteudo.setVisibility(View.GONE);
        carregando.setVisibility(View.VISIBLE);
        mostrarErro(erro, null);
        android.widget.ScrollView rolagem = findViewById(R.id.rolagem);
        if (rolagem != null) rolagem.scrollTo(0, 0);
        carregar();
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.post(tick);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(tick);
        super.onStop();
    }

    private String codigo() {
        String valor = getIntent().getStringExtra("codigo");
        return valor == null ? "" : valor;
    }

    private void carregar() {
        String pedido = codigo();
        api.obterLinha(pedido, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Linha dado) {
                if (!pedido.equals(codigo())) return;
                linha = dado;
                mostrarErro(erro, null);
                pintar(dado);
                carregarIa(dado);
            }

            @Override
            public void onError(String mensagem) {
                if (!pedido.equals(codigo())) return;
                if (linha == null) {
                    carregando.setVisibility(View.GONE);
                    mostrarErro(erro, mensagem);
                } else {
                    mostrarErro(erro, mensagem);
                }
            }
        });
    }

    private void pintar(Modelos.Linha dado) {
        carregando.setVisibility(View.GONE);
        conteudo.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.codigo)).setText(dado.codigo);
        ((TextView) findViewById(R.id.nome)).setText(dado.nome);
        ((TextView) findViewById(R.id.origem)).setText(dado.origem);
        ((TextView) findViewById(R.id.destino)).setText(dado.destino);
        TextView status = findViewById(R.id.status);
        boolean atencao = "atencao".equals(dado.status.tipo);
        status.setText((atencao ? "⚠ " : "✓ ") + dado.status.rotulo);
        Drawable fundo = ContextCompat.getDrawable(this, R.drawable.bg_pill);
        if (fundo != null) {
            fundo = fundo.mutate();
            fundo.setTint(getColor(atencao ? R.color.warn_bg : R.color.ok_bg));
            status.setBackground(fundo);
        }
        status.setTextColor(getColor(atencao ? R.color.warn : R.color.ok));
        mostrarMapa(dado);
        pintarRelatos(dado.relatos);
    }

    private void mostrarMapa(Modelos.Linha dado) {
        if (dado.latOrigem == null || dado.lngOrigem == null) {
            mapa.setVisibility(View.GONE);
            return;
        }
        mapa.setVisibility(View.VISIBLE);
        double latFim = dado.latDestino == null ? dado.latOrigem : dado.latDestino;
        double lngFim = dado.lngDestino == null ? dado.lngOrigem : dado.lngDestino;
        double minLat = Math.min(dado.latOrigem, latFim) - 0.03;
        double maxLat = Math.max(dado.latOrigem, latFim) + 0.03;
        double minLng = Math.min(dado.lngOrigem, lngFim) - 0.03;
        double maxLng = Math.max(dado.lngOrigem, lngFim) + 0.03;
        String url = "https://www.openstreetmap.org/export/embed.html?bbox="
            + minLng + "%2C" + minLat + "%2C" + maxLng + "%2C" + maxLat
            + "&layer=mapnik&marker=" + dado.latOrigem + "%2C" + dado.lngOrigem;
        if (!url.equals(mapa.getUrl())) mapa.loadUrl(url);
    }

    private void carregarIa(Modelos.Linha dado) {
        api.previsao(dado.codigo, new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Modelos.Previsao previsao) { pintarPrevisao(previsao); }
            @Override public void onError(String mensagem) { findViewById(R.id.previsaoBox).setVisibility(View.GONE); }
        });
        api.alternativas(dado.codigo, new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Modelos.Recomendacao recomendacao) { pintarAlternativas(recomendacao); }
            @Override public void onError(String mensagem) { findViewById(R.id.alternativasBox).setVisibility(View.GONE); }
        });
    }

    private void pintarPrevisao(Modelos.Previsao previsao) {
        View box = findViewById(R.id.previsaoBox);
        box.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.previsaoTitulo)).setText(previsao.nivelRotulo + " · " + previsao.probabilidade + "%");
        boolean tranquilo = "baixo".equals(previsao.nivel) && previsao.alertasAtivos == 0;
        String detalhe = tranquilo
            ? "Trajeto deve seguir tranquilo"
            : "Problema mais provável: " + previsao.tipoProvavelRotulo.toLowerCase(Locale.ROOT);
        ((TextView) findViewById(R.id.previsaoDetalhe)).setText(detalhe);
        LinearLayout horas = findViewById(R.id.previsaoHoras);
        horas.removeAllViews();
        for (int i = 0; i < previsao.horas.size(); i++) {
            Modelos.Hora hora = previsao.horas.get(i);
            LinearLayout coluna = new LinearLayout(this);
            coluna.setOrientation(LinearLayout.VERTICAL);
            coluna.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            TextView pct = new TextView(this);
            pct.setText(hora.probabilidade + "%");
            pct.setTextSize(11);
            pct.setTextColor(getColor(R.color.muted));
            View barra = new View(this);
            barra.setBackgroundColor(getColor(corNivel(hora.nivel)));
            TextView rotulo = new TextView(this);
            rotulo.setText(i == 0 ? getString(R.string.agora) : hora.hora + "h");
            rotulo.setTextSize(11);
            rotulo.setTextColor(getColor(R.color.muted));
            coluna.addView(pct);
            coluna.addView(barra, new LinearLayout.LayoutParams(dp(14), dp(Math.max(8, (int) (hora.probabilidade * 0.7)))));
            coluna.addView(rotulo);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            horas.addView(coluna, params);
        }
        LinearLayout fatores = findViewById(R.id.previsaoFatores);
        fatores.removeAllViews();
        for (Modelos.Fator fator : previsao.fatores) {
            TextView texto = new TextView(this);
            texto.setText(("aumenta".equals(fator.efeito) ? "▲ " : "▼ ") + fator.texto);
            texto.setTextColor(getColor("aumenta".equals(fator.efeito) ? R.color.danger : R.color.ok));
            fatores.addView(texto);
        }
        ((TextView) findViewById(R.id.previsaoBase)).setText(
            "Com base em " + previsao.alertasAtivos + " alertas ativos e "
                + previsao.ocorrenciasAnalisadas + " ocorrências das últimas 4 semanas."
        );
    }

    private void pintarAlternativas(Modelos.Recomendacao recomendacao) {
        View box = findViewById(R.id.alternativasBox);
        LinearLayout lista = findViewById(R.id.alternativasLista);
        lista.removeAllViews();
        if (recomendacao.alternativas.isEmpty()) {
            box.setVisibility(View.GONE);
            return;
        }
        box.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Modelos.Alternativa alternativa : recomendacao.alternativas) {
            View item = inflater.inflate(R.layout.item_linha, lista, false);
            ((TextView) item.findViewById(R.id.badge)).setText(alternativa.codigo);
            ((TextView) item.findViewById(R.id.nome)).setText(alternativa.nome);
            ((TextView) item.findViewById(R.id.detalhe)).setText(
                alternativa.probabilidade + "% · " + String.join(" · ", alternativa.motivos)
            );
            item.setOnClickListener(v -> Rotas.abrir(this, "/linha/" + alternativa.codigo));
            lista.addView(item);
        }
    }

    private void pintarRelatos(java.util.List<Modelos.Relato> relatos) {
        LinearLayout lista = findViewById(R.id.relatosLista);
        LinearLayout fotos = findViewById(R.id.fotosLista);
        lista.removeAllViews();
        fotos.removeAllViews();
        ((TextView) findViewById(R.id.totalRelatos)).setText(String.valueOf(relatos.size()));
        findViewById(R.id.vazioRelatos).setVisibility(relatos.isEmpty() ? View.VISIBLE : View.GONE);
        boolean temFoto = false;
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Modelos.Relato relato : relatos) {
            View item = inflater.inflate(R.layout.item_relato, lista, false);
            ((TextView) item.findViewById(R.id.icone)).setText(icone(relato.tipo));
            ((TextView) item.findViewById(R.id.rotulo)).setText(relato.rotulo);
            String mensagem = relato.mensagem.trim().isEmpty() ? getString(R.string.sem_detalhe) : relato.mensagem;
            ((TextView) item.findViewById(R.id.mensagem)).setText(mensagem);
            String quando = "Registrada " + Tempo.atras(relato.createdAt);
            if (!relato.local.trim().isEmpty()) quando = quando + "\n📍 " + relato.local;
            ((TextView) item.findViewById(R.id.quando)).setText(quando);
            TextView selo = item.findViewById(R.id.selo);
            selo.setText(relato.confiabilidadeRotulo.trim().isEmpty() ? "Não confirmado" : relato.confiabilidadeRotulo);
            MaterialButton confirmar = item.findViewById(R.id.confirmar);
            confirmar.setText(relato.confirmacoes + " " + getString(R.string.confirmacoes));
            confirmar.setOnClickListener(v -> confirmarRelato(relato.id));
            if (relato.temFoto) {
                temFoto = true;
                mostrarFoto(item.findViewById(R.id.foto), relato.id, false);
                ImageView miniatura = new ImageView(this);
                miniatura.setScaleType(ImageView.ScaleType.CENTER_CROP);
                miniatura.setContentDescription(getString(R.string.foto_trajeto));
                miniatura.setBackgroundResource(R.drawable.bg_card);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(140), dp(140));
                params.setMarginEnd(dp(8));
                miniatura.setLayoutParams(params);
                fotos.addView(miniatura);
                mostrarFoto(miniatura, relato.id, true);
            }
            lista.addView(item);
        }
        findViewById(R.id.fotosBox).setVisibility(temFoto ? View.VISIBLE : View.GONE);
    }

    private void mostrarFoto(ImageView view, long id, boolean removerSeFalhar) {
        view.setOnClickListener(v -> abrirFoto(id));
        api.baixarFoto(id, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(byte[] jpeg) {
                android.graphics.Bitmap bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
                if (bitmap == null) {
                    esconderFoto(view, removerSeFalhar);
                    return;
                }
                view.setImageBitmap(bitmap);
                view.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String mensagem) {
                esconderFoto(view, removerSeFalhar);
            }
        });
    }

    private void esconderFoto(View view, boolean remover) {
        if (remover && view.getParent() instanceof android.view.ViewGroup grupo) {
            grupo.removeView(view);
            if (grupo.getChildCount() == 0) findViewById(R.id.fotosBox).setVisibility(View.GONE);
        } else {
            view.setVisibility(View.GONE);
        }
    }

    private void abrirFoto(long id) {
        Intent intent = new Intent(this, FotoActivity.class);
        intent.putExtra("id", id);
        startActivity(intent);
    }

    private void confirmarRelato(long id) {
        if (!Sessao.logado(this)) {
            Rotas.login(this, "/linha/" + codigo());
            return;
        }
        api.confirmar(id, new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Void dado) { carregar(); }
            @Override public void onError(String mensagem) { mostrarErro(erro, mensagem); }
        });
    }

    private void informar() {
        String destino = "/linha/" + codigo() + "/relatar";
        if (!Sessao.logado(this)) Rotas.login(this, destino);
        else Rotas.abrir(this, destino);
    }

    private int corNivel(String nivel) {
        if ("alto".equals(nivel)) return R.color.danger;
        if ("moderado".equals(nivel)) return R.color.warn;
        return R.color.ok;
    }

    private static String icone(String tipo) {
        return switch (tipo) {
            case "transito" -> "🚗";
            case "alagamento" -> "🌊";
            case "bloqueio" -> "🚧";
            case "acidente" -> "⚠️";
            default -> "•";
        };
    }
}
