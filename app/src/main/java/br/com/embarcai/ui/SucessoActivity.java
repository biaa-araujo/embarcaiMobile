package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.Locale;

public class SucessoActivity extends Tela {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sucesso);
        MaterialToolbar barra = findViewById(R.id.barra);
        barra.setNavigationOnClickListener(v -> voltarLinha());
        barra.setNavigationContentDescription(R.string.voltar);
        findViewById(R.id.voltarLinha).setOnClickListener(v -> voltarLinha());
        api.stats(new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Stats stats) {
                findViewById(R.id.stats).setVisibility(View.VISIBLE);
                ((TextView) findViewById(R.id.relatos)).setText(formatar(stats.relatosHoje));
                ((TextView) findViewById(R.id.usuarios)).setText(formatar(stats.usuariosAtivos));
                ((TextView) findViewById(R.id.precisao)).setText(stats.precisao + "%");
            }

            @Override
            public void onError(String mensagem) {
                findViewById(R.id.stats).setVisibility(View.GONE);
            }
        });
    }

    private void voltarLinha() {
        String codigo = getIntent().getStringExtra("codigo");
        Rotas.voltarParaLinha(this, codigo == null ? "" : codigo);
        finish();
    }

    private static String formatar(long n) {
        if (n < 1000) return Long.toString(n);
        String texto = String.format(Locale.US, "%.1f", n / 1000.0);
        if (texto.endsWith(".0")) texto = texto.substring(0, texto.length() - 2);
        return texto + "k";
    }
}
