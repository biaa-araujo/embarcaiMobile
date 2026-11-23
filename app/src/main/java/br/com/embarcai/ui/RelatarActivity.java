package br.com.embarcai.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import br.com.embarcai.R;
import br.com.embarcai.data.Localizador;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RelatarActivity extends Tela {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String[]> pedidoLocal;

    private TextView subtitulo;
    private TextView erro;
    private TextView geo;
    private TextView sugestaoTexto;
    private android.view.View sugestaoBox;
    private MaterialButton usarSugestao;
    private MaterialButton enviar;
    private TextInputEditText mensagem;
    private MaterialButton[] tipos;
    private String tipo;
    private String sugestaoTipo;
    private Double lat;
    private Double lng;
    private String local;
    private boolean enviando;
    private Runnable classificarAgendado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pedidoLocal = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            resultado -> {
                if (Localizador.permitido(this)) capturarLocal();
                else geo.setText(R.string.gps_falhou);
            }
        );
        if (!Sessao.logado(this)) {
            Rotas.login(this, "/linha/" + codigo() + "/relatar");
            finish();
            return;
        }
        setContentView(R.layout.activity_relatar);
        voltar();
        subtitulo = findViewById(R.id.subtitulo);
        erro = findViewById(R.id.erro);
        geo = findViewById(R.id.geo);
        sugestaoTexto = findViewById(R.id.sugestaoTexto);
        sugestaoBox = findViewById(R.id.sugestaoBox);
        usarSugestao = findViewById(R.id.usarSugestao);
        enviar = findViewById(R.id.enviar);
        mensagem = findViewById(R.id.mensagem);
        tipos = new MaterialButton[] {
            findViewById(R.id.tipoTransito),
            findViewById(R.id.tipoAlagamento),
            findViewById(R.id.tipoBloqueio),
            findViewById(R.id.tipoAcidente)
        };
        String[] ids = {"transito", "alagamento", "bloqueio", "acidente"};
        for (int i = 0; i < tipos.length; i++) {
            String id = ids[i];
            tipos[i].setOnClickListener(v -> marcar(id));
        }
        subtitulo.setText(getString(R.string.linha) + " " + codigo());
        api.obterLinha(codigo(), new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Modelos.Linha linha) {
                subtitulo.setText(getString(R.string.linha) + " " + codigo() + " — " + linha.nome);
            }
            @Override public void onError(String mensagemErro) { mostrarErro(erro, mensagemErro); }
        });
        mensagem.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { agendarClassificacao(); }
        });
        usarSugestao.setOnClickListener(v -> {
            if (sugestaoTipo != null) marcar(sugestaoTipo);
        });
        enviar.setOnClickListener(v -> enviar());
        if (Localizador.permitido(this)) capturarLocal();
        else pedidoLocal.launch(new String[] {
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    @Override
    protected void onDestroy() {
        if (classificarAgendado != null) handler.removeCallbacks(classificarAgendado);
        super.onDestroy();
    }

    private String codigo() {
        String valor = getIntent().getStringExtra("codigo");
        return valor == null ? "" : valor;
    }

    private void marcar(String id) {
        tipo = id;
        String[] ids = {"transito", "alagamento", "bloqueio", "acidente"};
        for (int i = 0; i < tipos.length; i++) {
            boolean ligado = ids[i].equals(id);
            tipos[i].setChecked(ligado);
            tipos[i].setBackgroundTintList(ColorStateList.valueOf(getColor(ligado ? R.color.blue_wash : R.color.white)));
        }
        enviar.setEnabled(!enviando);
        atualizarSugestao();
    }

    private void agendarClassificacao() {
        if (classificarAgendado != null) handler.removeCallbacks(classificarAgendado);
        String texto = textoMensagem();
        if (texto.length() < 6) {
            sugestaoTipo = null;
            sugestaoBox.setVisibility(android.view.View.GONE);
            return;
        }
        classificarAgendado = () -> api.classificar(texto, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Classificacao classificacao) {
                if (!classificacao.confiavel) {
                    sugestaoBox.setVisibility(android.view.View.GONE);
                    return;
                }
                sugestaoTipo = classificacao.tipo;
                int pct = Math.min(99, (int) Math.round(classificacao.confianca * 100));
                sugestaoTexto.setText("A IA acha que é " + classificacao.rotulo + " (" + pct + "%)");
                atualizarSugestao();
                sugestaoBox.setVisibility(android.view.View.VISIBLE);
            }

            @Override
            public void onError(String mensagemErro) {
                sugestaoBox.setVisibility(android.view.View.GONE);
            }
        });
        handler.postDelayed(classificarAgendado, 350);
    }

    private void atualizarSugestao() {
        usarSugestao.setVisibility(sugestaoTipo != null && !sugestaoTipo.equals(tipo)
            ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private void capturarLocal() {
        geo.setText(R.string.obtendo_local);
        Localizador.posicao(this, new Localizador.Ponto() {
            @Override
            public void onPonto(double latitude, double longitude) {
                lat = latitude;
                lng = longitude;
                Localizador.nome(RelatarActivity.this, latitude, longitude, new br.com.embarcai.data.Api.Callback<>() {
                    @Override public void onSuccess(String nome) {
                        local = nome;
                        geo.setText("📍 " + nome);
                    }
                    @Override public void onError(String mensagemErro) {
                        local = getString(R.string.local_capturado);
                        geo.setText("📍 " + local);
                    }
                });
            }

            @Override
            public void onErro(String mensagemErro) {
                geo.setText(R.string.gps_falhou);
            }
        });
    }

    private void enviar() {
        if (tipo == null || enviando) {
            mostrarErro(erro, getString(R.string.escolha_tipo));
            return;
        }
        enviando = true;
        enviar.setEnabled(false);
        enviar.setText(R.string.enviando);
        mostrarErro(erro, null);
        api.criarRelato(codigo(), tipo, textoMensagem(), lat, lng, local, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Void dado) {
                startActivity(Rotas.intent(RelatarActivity.this, "/linha/" + codigo() + "/sucesso"));
                finish();
            }

            @Override
            public void onError(String mensagemErro) {
                enviando = false;
                enviar.setEnabled(true);
                enviar.setText(R.string.enviar);
                mostrarErro(erro, mensagemErro);
            }
        });
    }

    private String textoMensagem() {
        return mensagem.getText() == null ? "" : mensagem.getText().toString().trim();
    }
}
