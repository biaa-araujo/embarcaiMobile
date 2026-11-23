package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;

public class ContaActivity extends Tela {
    private View bloqueado;
    private View painel;
    private LinearLayout dados;
    private TextView erro;
    private MaterialButton apagar;
    private boolean apagando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conta);
        voltar();
        bloqueado = findViewById(R.id.bloqueado);
        painel = findViewById(R.id.painel);
        dados = findViewById(R.id.dados);
        erro = findViewById(R.id.erro);
        apagar = findViewById(R.id.apagar);
        findViewById(R.id.entrar).setOnClickListener(v -> Rotas.login(this, "/conta"));
        findViewById(R.id.privacidade).setOnClickListener(v -> Rotas.abrir(this, "/privacidade"));
        apagar.setOnClickListener(v -> confirmar());
    }

    @Override
    protected void onResume() {
        super.onResume();
        Modelos.Usuario usuario = Sessao.usuario(this);
        if (usuario == null) {
            bloqueado.setVisibility(View.VISIBLE);
            painel.setVisibility(View.GONE);
            return;
        }
        bloqueado.setVisibility(View.GONE);
        painel.setVisibility(View.VISIBLE);
        pintar(usuario);
        api.me(new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Modelos.Usuario atual) { pintar(atual); }
            @Override public void onError(String mensagem) { mostrarErro(erro, mensagem); }
        });
    }

    private void pintar(Modelos.Usuario usuario) {
        dados.removeAllViews();
        adicionar(getString(R.string.nome), usuario.nome);
        adicionar(getString(R.string.email), usuario.email);
        adicionar(getString(R.string.papel), usuario.role);
    }

    private void adicionar(String titulo, String valor) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_info, dados, false);
        ((TextView) item.findViewById(R.id.titulo)).setText(titulo);
        ((TextView) item.findViewById(R.id.detalhe)).setText(valor);
        dados.addView(item);
    }

    private void confirmar() {
        new AlertDialog.Builder(this)
            .setMessage(R.string.confirmar_apagar)
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton(R.string.apagar, (dialog, which) -> apagar())
            .show();
    }

    private void apagar() {
        if (apagando) return;
        apagando = true;
        apagar.setEnabled(false);
        apagar.setText(R.string.apagando);
        api.excluirConta(new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Void dado) {
                Sessao.limpar(ContaActivity.this);
                Rotas.abrir(ContaActivity.this, "/");
                finish();
            }

            @Override
            public void onError(String mensagem) {
                apagando = false;
                apagar.setEnabled(true);
                apagar.setText(R.string.apagar_conta);
                mostrarErro(erro, mensagem);
            }
        });
    }
}
