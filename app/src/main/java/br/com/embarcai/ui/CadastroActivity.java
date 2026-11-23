package br.com.embarcai.ui;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class CadastroActivity extends Tela {
    private TextInputEditText nome;
    private TextInputEditText email;
    private TextInputEditText senha;
    private CheckBox consentimento;
    private TextView erro;
    private MaterialButton cadastrar;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cadastro);
        voltar();
        nome = findViewById(R.id.nome);
        email = findViewById(R.id.email);
        senha = findViewById(R.id.senha);
        consentimento = findViewById(R.id.consentimento);
        erro = findViewById(R.id.erro);
        cadastrar = findViewById(R.id.cadastrar);
        consentimento.setOnCheckedChangeListener((botao, marcado) -> cadastrar.setEnabled(marcado && !enviando));
        cadastrar.setOnClickListener(v -> enviar());
        findViewById(R.id.jaTenho).setOnClickListener(v -> finish());
    }

    private void enviar() {
        if (enviando || !consentimento.isChecked()) return;
        String nomeTexto = texto(nome);
        String emailTexto = texto(email);
        String senhaTexto = texto(senha);
        if (nomeTexto.isEmpty()) {
            mostrarErro(erro, "Informa o seu nome.");
            return;
        }
        if (!emailTexto.contains("@") || emailTexto.length() < 5) {
            mostrarErro(erro, "Informa um e-mail válido.");
            return;
        }
        if (senhaTexto.length() < 6) {
            mostrarErro(erro, "A senha precisa ter pelo menos 6 caracteres.");
            return;
        }
        enviando = true;
        cadastrar.setEnabled(false);
        cadastrar.setText(R.string.criando);
        mostrarErro(erro, null);
        api.cadastrar(nomeTexto, emailTexto, senhaTexto, true, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.SessaoAuth auth) {
                Sessao.salvar(CadastroActivity.this, auth);
                String next = getIntent().getStringExtra("next");
                Rotas.abrir(CadastroActivity.this, next == null || next.isEmpty() ? "/" : next);
                finish();
            }

            @Override
            public void onError(String mensagem) {
                enviando = false;
                cadastrar.setEnabled(consentimento.isChecked());
                cadastrar.setText(R.string.cadastrar);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }
}
