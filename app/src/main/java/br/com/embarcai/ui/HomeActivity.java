package br.com.embarcai.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import br.com.embarcai.R;
import br.com.embarcai.data.Localizador;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends Tela {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String[]> pedidoLocal;

    private TextInputEditText busca;
    private LinearLayout sugestoes;
    private TextView erro;
    private TextView servidor;
    private MaterialButton solicitar;
    private MaterialButton perto;
    private MaterialButton entrar;
    private MaterialButton meusDados;
    private ProgressBar progresso;
    private List<Modelos.Linha> linhas = Collections.emptyList();
    private Double lat;
    private Double lng;
    private boolean localizando;
    private int geracao;
    private Runnable buscaAgendada;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pedidoLocal = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            resultado -> {
                if (Localizador.permitido(this)) buscarPerto();
                else mostrarErro(erro, getString(R.string.permita_local));
            }
        );
        setContentView(R.layout.activity_home);
        busca = findViewById(R.id.busca);
        sugestoes = findViewById(R.id.sugestoes);
        erro = findViewById(R.id.erro);
        servidor = findViewById(R.id.servidor);
        solicitar = findViewById(R.id.solicitar);
        perto = findViewById(R.id.perto);
        entrar = findViewById(R.id.entrar);
        meusDados = findViewById(R.id.meusDados);
        progresso = findViewById(R.id.progresso);
        servidor.setText(getString(R.string.servidor, api.baseUrl()));

        busca.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { agendar(); }
        });
        findViewById(R.id.consultar).setOnClickListener(v -> consultar());
        perto.setOnClickListener(v -> pedirLocal());
        solicitar.setOnClickListener(v -> Rotas.abrir(this, "/solicitar-linha?codigo=" + android.net.Uri.encode(textoBusca())));
        findViewById(R.id.assistente).setOnClickListener(v -> Rotas.abrir(this, "/assistente"));
        findViewById(R.id.sobre).setOnClickListener(v -> Rotas.abrir(this, "/sobre"));
        findViewById(R.id.privacidade).setOnClickListener(v -> Rotas.abrir(this, "/privacidade"));
        findViewById(R.id.admin).setOnClickListener(v -> Rotas.abrir(this, "/admin"));
        meusDados.setOnClickListener(v -> Rotas.abrir(this, "/conta"));
        tratarLink(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tratarLink(intent);
    }

    private void tratarLink(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri data = intent.getData();
        if (!"embarcai".equals(data.getScheme()) || !"linha".equals(data.getHost())) return;
        String codigo = data.getLastPathSegment();
        if (codigo == null || codigo.trim().isEmpty()) return;
        intent.setData(null);
        setIntent(intent);
        Rotas.abrir(this, "/linha/" + Uri.encode(codigo));
    }

    @Override
    protected void onResume() {
        super.onResume();
        atualizarConta();
        buscar();
    }

    @Override
    protected void onDestroy() {
        if (buscaAgendada != null) handler.removeCallbacks(buscaAgendada);
        super.onDestroy();
    }

    private void atualizarConta() {
        Modelos.Usuario usuario = Sessao.usuario(this);
        if (usuario == null) {
            entrar.setText(R.string.entrar);
            entrar.setOnClickListener(v -> Rotas.abrir(this, "/login"));
            meusDados.setVisibility(View.GONE);
            return;
        }
        entrar.setText(getString(R.string.sair) + " (" + usuario.primeiroNome() + ")");
        entrar.setOnClickListener(v -> {
            Sessao.limpar(this);
            atualizarConta();
        });
        meusDados.setVisibility(View.VISIBLE);
    }

    private void agendar() {
        if (buscaAgendada != null) handler.removeCallbacks(buscaAgendada);
        buscaAgendada = this::buscar;
        handler.postDelayed(buscaAgendada, 180);
    }

    private void pedirLocal() {
        if (Localizador.permitido(this)) {
            buscarPerto();
            return;
        }
        pedidoLocal.launch(new String[] {
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private void buscarPerto() {
        localizando = true;
        perto.setEnabled(false);
        perto.setText(R.string.atualizando_local);
        mostrarErro(erro, null);
        Localizador.posicao(this, new Localizador.Ponto() {
            @Override
            public void onPonto(double latitude, double longitude) {
                lat = latitude;
                lng = longitude;
                localizando = false;
                perto.setEnabled(true);
                perto.setText(R.string.atualizar_local);
                buscar();
            }

            @Override
            public void onErro(String mensagem) {
                localizando = false;
                perto.setEnabled(true);
                perto.setText(lat == null ? R.string.linhas_perto : R.string.atualizar_local);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private void buscar() {
        int atual = ++geracao;
        String q = textoBusca();
        progresso.setVisibility(View.VISIBLE);
        api.listarLinhas(q, lat, lng, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(List<Modelos.Linha> lista) {
                if (atual != geracao) return;
                progresso.setVisibility(View.GONE);
                linhas = lista;
                mostrarErro(erro, null);
                pintar();
            }

            @Override
            public void onError(String mensagem) {
                if (atual != geracao) return;
                progresso.setVisibility(View.GONE);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private void pintar() {
        String q = textoBusca();
        List<Modelos.Linha> visiveis = visiveis(q);
        boolean semResultado = !q.isEmpty() && linhas.isEmpty();
        solicitar.setVisibility(semResultado ? View.VISIBLE : View.GONE);
        if (semResultado) mostrarErro(erro, getString(R.string.sem_linha));
        sugestoes.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Modelos.Linha linha : visiveis) {
            View item = inflater.inflate(R.layout.item_linha, sugestoes, false);
            ((TextView) item.findViewById(R.id.badge)).setText(linha.codigo);
            ((TextView) item.findViewById(R.id.nome)).setText(linha.nome);
            String detalhe = linha.distanciaKm == null
                ? getString(R.string.trajeto, linha.origem, linha.destino)
                : String.format(Locale.forLanguageTag("pt-BR"), getString(R.string.km_de_voce), linha.distanciaKm);
            ((TextView) item.findViewById(R.id.detalhe)).setText(detalhe);
            item.setOnClickListener(v -> Rotas.abrir(this, "/linha/" + linha.codigo));
            sugestoes.addView(item);
        }
    }

    private List<Modelos.Linha> visiveis(String q) {
        if (!q.isEmpty() || lat != null) {
            return new ArrayList<>(linhas.subList(0, Math.min(6, linhas.size())));
        }
        for (Modelos.Linha linha : linhas) {
            if ("020".equalsIgnoreCase(linha.codigo)) return Collections.singletonList(linha);
        }
        if (linhas.isEmpty()) return Collections.emptyList();
        return Collections.singletonList(linhas.get(0));
    }

    private void consultar() {
        List<Modelos.Linha> visiveis = visiveis(textoBusca());
        if (visiveis.isEmpty()) {
            mostrarErro(erro, getString(R.string.digite_linha));
            return;
        }
        Rotas.abrir(this, "/linha/" + visiveis.get(0).codigo);
    }

    private String textoBusca() {
        return busca.getText() == null ? "" : busca.getText().toString().trim();
    }
}
