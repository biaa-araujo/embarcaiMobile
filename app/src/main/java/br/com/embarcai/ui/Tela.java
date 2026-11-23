package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import br.com.embarcai.R;
import br.com.embarcai.data.Api;
import com.google.android.material.appbar.MaterialToolbar;

public abstract class Tela extends AppCompatActivity {
    protected Api api;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new Api(this);
    }

    @Override
    protected void onDestroy() {
        if (api != null) api.encerrar();
        super.onDestroy();
    }

    protected void voltar() {
        MaterialToolbar barra = findViewById(R.id.barra);
        if (barra == null) return;
        barra.setNavigationOnClickListener(v -> finish());
        barra.setNavigationContentDescription(R.string.voltar);
    }

    protected void mostrarErro(TextView view, String mensagem) {
        if (view == null) return;
        if (mensagem == null || mensagem.trim().isEmpty()) {
            view.setVisibility(View.GONE);
            return;
        }
        view.setText(mensagem);
        view.setVisibility(View.VISIBLE);
    }

    protected int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }
}
