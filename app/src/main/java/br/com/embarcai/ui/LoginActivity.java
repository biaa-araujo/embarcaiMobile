package br.com.embarcai.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends Tela {
    private TextInputEditText email;
    private TextInputEditText senha;
    private TextView erro;
    private MaterialButton entrar;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        voltar();
        email = findViewById(R.id.email);
        senha = findViewById(R.id.senha);
        erro = findViewById(R.id.erro);
        entrar = findViewById(R.id.entrar);
        entrar.setOnClickListener(v -> enviar());
        findViewById(R.id.criarConta).setOnClickListener(v -> {
            Intent intent = new Intent(this, CadastroActivity.class);
            intent.putExtra("next", getIntent().getStringExtra("next"));
            startActivity(intent);
        });
    }

    private void enviar() {
        if (enviando) return;
        String emailTexto = texto(email);
        String senhaTexto = texto(senha);
        if (emailTexto.isEmpty() || senhaTexto.isEmpty()) {
            mostrarErro(erro, "Informa e-mail e senha.");
            return;
        }
        enviando = true;
        entrar.setEnabled(false);
        entrar.setText(R.string.entrando);
        mostrarErro(erro, null);
        api.login(emailTexto, senhaTexto, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.SessaoAuth auth) {
                Sessao.salvar(LoginActivity.this, auth);
                String next = getIntent().getStringExtra("next");
                Rotas.abrir(LoginActivity.this, next == null || next.isEmpty() ? "/" : next);
                finish();
            }

            @Override
            public void onError(String mensagem) {
                enviando = false;
                entrar.setEnabled(true);
                entrar.setText(R.string.entrar);
                mostrarErro(erro, mensagem);
            }
        });
    }

    private static String texto(TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }
}
