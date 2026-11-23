package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SolicitarLinhaActivity extends Tela {
    private View formulario;
    private View sucessoBox;
    private TextView avisoLogin;
    private TextView erro;
    private TextView sucessoTexto;
    private MaterialButton enviar;
    private TextInputEditText codigo;
    private TextInputEditText nome;
    private TextInputEditText origem;
    private TextInputEditText destino;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_solicitar);
        voltar();
        formulario = findViewById(R.id.formulario);
        sucessoBox = findViewById(R.id.sucessoBox);
        avisoLogin = findViewById(R.id.avisoLogin);
        erro = findViewById(R.id.erro);
        sucessoTexto = findViewById(R.id.sucessoTexto);
        enviar = findViewById(R.id.enviar);
        codigo = findViewById(R.id.codigo);
        nome = findViewById(R.id.nome);
        origem = findViewById(R.id.origem);
        destino = findViewById(R.id.destino);
        String inicial = getIntent().getStringExtra("codigo");
        if (inicial != null) codigo.setText(inicial);
        enviar.setOnClickListener(v -> enviar());
        findViewById(R.id.voltarInicio).setOnClickListener(v -> {
            Rotas.abrir(this, "/");
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean logado = Sessao.logado(this);
        avisoLogin.setVisibility(logado ? View.GONE : View.VISIBLE);
        enviar.setText(logado ? R.string.enviar_pedido : R.string.entrar_enviar);
    }

    private void enviar() {
        if (!Sessao.logado(this)) {
            Rotas.login(this, "/solicitar-linha?codigo=" + android.net.Uri.encode(texto(codigo)));
            return;
        }
        if (enviando) return;
        if (texto(codigo).isEmpty() || texto(nome).isEmpty() || texto(origem).isEmpty() || texto(destino).isEmpty()) {
            mostrarErro(erro, "Preenche código, nome, origem e destino.");
            return;
        }
        enviando = true;
        enviar.setEnabled(false);
        enviar.setText(R.string.enviando);
        mostrarErro(erro, null);
        api.solicitarLinha(texto(codigo), texto(nome), texto(origem), texto(destino), new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Void dado) {
                formulario.setVisibility(View.GONE);
                sucessoBox.setVisibility(View.VISIBLE);
                sucessoTexto.setText("A equipe vai analisar o cadastro da linha "
                    + texto(codigo).toUpperCase(java.util.Locale.ROOT)
                    + ". Quando aprovar, ela aparece na busca.");
            }

            @Override
            public void onError(String mensagem) {
                enviando = false;
                enviar.setEnabled(true);
                enviar.setText(R.string.enviar_pedido);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }
}
