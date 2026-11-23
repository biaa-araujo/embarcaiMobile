package br.com.embarcai.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminActivity extends Tela {
    private View bloqueado;
    private View painel;
    private TextView nomeAdmin;
    private TextView resumoPendentes;
    private TextView resumoLinhas;
    private TextView erro;
    private TextView pedidosVazio;
    private TextView linhasVazio;
    private LinearLayout pedidosLista;
    private LinearLayout linhasLista;
    private View secaoPedidos;
    private View secaoNova;
    private View secaoLinhas;
    private MaterialButtonToggleGroup abas;
    private MaterialButton cadastrar;
    private TextInputEditText codigo;
    private TextInputEditText nome;
    private TextInputEditText origem;
    private TextInputEditText destino;
    private TextInputEditText buscaLinhas;
    private List<Modelos.Linha> linhas = new ArrayList<>();
    private List<Modelos.Solicitacao> pedidos = new ArrayList<>();
    private boolean primeira = true;
    private boolean enviando;
    private Long analisando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        voltar();
        bloqueado = findViewById(R.id.bloqueado);
        painel = findViewById(R.id.painel);
        nomeAdmin = findViewById(R.id.nomeAdmin);
        resumoPendentes = findViewById(R.id.resumoPendentes);
        resumoLinhas = findViewById(R.id.resumoLinhas);
        erro = findViewById(R.id.erro);
        pedidosVazio = findViewById(R.id.pedidosVazio);
        linhasVazio = findViewById(R.id.linhasVazio);
        pedidosLista = findViewById(R.id.pedidosLista);
        linhasLista = findViewById(R.id.linhasLista);
        secaoPedidos = findViewById(R.id.secaoPedidos);
        secaoNova = findViewById(R.id.secaoNova);
        secaoLinhas = findViewById(R.id.secaoLinhas);
        abas = findViewById(R.id.abas);
        cadastrar = findViewById(R.id.cadastrar);
        codigo = findViewById(R.id.codigo);
        nome = findViewById(R.id.nome);
        origem = findViewById(R.id.origem);
        destino = findViewById(R.id.destino);
        buscaLinhas = findViewById(R.id.buscaLinhas);
        findViewById(R.id.entrarEquipe).setOnClickListener(v -> Rotas.login(this, "/admin"));
        findViewById(R.id.meusDados).setOnClickListener(v -> Rotas.abrir(this, "/conta"));
        findViewById(R.id.sair).setOnClickListener(v -> {
            Sessao.limpar(this);
            Rotas.abrir(this, "/");
            finish();
        });
        cadastrar.setOnClickListener(v -> criarLinha());
        abas.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) mostrar(id);
        });
        buscaLinhas.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { pintarLinhas(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Modelos.Usuario usuario = Sessao.usuario(this);
        if (usuario == null || !usuario.admin()) {
            bloqueado.setVisibility(View.VISIBLE);
            painel.setVisibility(View.GONE);
            return;
        }
        bloqueado.setVisibility(View.GONE);
        painel.setVisibility(View.VISIBLE);
        nomeAdmin.setText(usuario.primeiroNome());
        carregar();
    }

    private void carregar() {
        api.listarLinhas(null, null, null, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(List<Modelos.Linha> lista) {
                linhas = lista;
                api.listarSolicitacoes(new br.com.embarcai.data.Api.Callback<>() {
                    @Override
                    public void onSuccess(List<Modelos.Solicitacao> listaPedidos) {
                        pedidos = listaPedidos;
                        mostrarErro(erro, null);
                        resumoPendentes.setText(String.valueOf(pedidos.size()));
                        resumoLinhas.setText(String.valueOf(linhas.size()));
                        if (primeira) {
                            primeira = false;
                            abas.check(pedidos.isEmpty() ? R.id.abaLinhas : R.id.abaPedidos);
                        }
                        pintarPedidos();
                        pintarLinhas();
                        mostrar(abas.getCheckedButtonId());
                    }

                    @Override
                    public void onError(String mensagem) { mostrarErro(erro, mensagem); }
                });
            }

            @Override
            public void onError(String mensagem) { mostrarErro(erro, mensagem); }
        });
    }

    private void mostrar(int id) {
        secaoPedidos.setVisibility(id == R.id.abaPedidos ? View.VISIBLE : View.GONE);
        secaoNova.setVisibility(id == R.id.abaNova ? View.VISIBLE : View.GONE);
        secaoLinhas.setVisibility(id == R.id.abaLinhas ? View.VISIBLE : View.GONE);
    }

    private void pintarPedidos() {
        pedidosLista.removeAllViews();
        pedidosVazio.setVisibility(pedidos.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Modelos.Solicitacao pedido : pedidos) {
            View item = inflater.inflate(R.layout.item_pedido, pedidosLista, false);
            ((TextView) item.findViewById(R.id.badge)).setText(pedido.codigo);
            ((TextView) item.findViewById(R.id.nome)).setText(pedido.nome);
            ((TextView) item.findViewById(R.id.trajeto)).setText(getString(R.string.trajeto, pedido.origem, pedido.destino));
            ((TextView) item.findViewById(R.id.solicitante)).setText("Pedido por " + pedido.solicitante);
            item.findViewById(R.id.aprovar).setOnClickListener(v -> aprovar(pedido.id));
            item.findViewById(R.id.recusar).setOnClickListener(v -> recusar(pedido.id));
            item.findViewById(R.id.aprovar).setEnabled(analisando == null);
            item.findViewById(R.id.recusar).setEnabled(analisando == null);
            pedidosLista.addView(item);
        }
    }

    private void pintarLinhas() {
        String termo = buscaLinhas.getText() == null ? "" : buscaLinhas.getText().toString().trim().toLowerCase(Locale.ROOT);
        linhasLista.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        int visiveis = 0;
        for (Modelos.Linha linha : linhas) {
            String alvo = (linha.codigo + " " + linha.nome + " " + linha.origem + " " + linha.destino).toLowerCase(Locale.ROOT);
            if (!termo.isEmpty() && !alvo.contains(termo)) continue;
            visiveis++;
            View item = inflater.inflate(R.layout.item_linha, linhasLista, false);
            ((TextView) item.findViewById(R.id.badge)).setText(linha.codigo);
            ((TextView) item.findViewById(R.id.nome)).setText(linha.nome);
            ((TextView) item.findViewById(R.id.detalhe)).setText(getString(R.string.trajeto, linha.origem, linha.destino));
            item.setOnClickListener(v -> Rotas.abrir(this, "/linha/" + linha.codigo));
            linhasLista.addView(item);
        }
        linhasVazio.setVisibility(visiveis == 0 ? View.VISIBLE : View.GONE);
    }

    private void criarLinha() {
        if (enviando) return;
        enviando = true;
        cadastrar.setEnabled(false);
        cadastrar.setText(R.string.cadastrando);
        mostrarErro(erro, null);
        api.criarLinha(texto(codigo), texto(nome), texto(origem), texto(destino), new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Linha linha) {
                Rotas.abrir(AdminActivity.this, "/linha/" + linha.codigo + "/qr");
                enviando = false;
                cadastrar.setEnabled(true);
                cadastrar.setText(R.string.cadastrar_qr);
            }

            @Override
            public void onError(String mensagem) {
                enviando = false;
                cadastrar.setEnabled(true);
                cadastrar.setText(R.string.cadastrar_qr);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private void aprovar(long id) {
        if (analisando != null) return;
        analisando = id;
        pintarPedidos();
        api.aprovar(id, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Linha linha) {
                analisando = null;
                Rotas.abrir(AdminActivity.this, "/linha/" + linha.codigo + "/qr");
            }

            @Override
            public void onError(String mensagem) {
                analisando = null;
                mostrarErro(erro, mensagem);
                carregar();
            }
        });
    }

    private void recusar(long id) {
        if (analisando != null) return;
        analisando = id;
        api.recusar(id, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Void dado) {
                analisando = null;
                List<Modelos.Solicitacao> restantes = new ArrayList<>();
                for (Modelos.Solicitacao pedido : pedidos) {
                    if (pedido.id != id) restantes.add(pedido);
                }
                pedidos = restantes;
                resumoPendentes.setText(String.valueOf(pedidos.size()));
                pintarPedidos();
            }

            @Override
            public void onError(String mensagem) {
                analisando = null;
                mostrarErro(erro, mensagem);
                carregar();
            }
        });
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }
}
