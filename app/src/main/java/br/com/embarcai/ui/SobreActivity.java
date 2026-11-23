package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import br.com.embarcai.R;
import com.google.android.material.appbar.MaterialToolbar;

public class SobreActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);
        MaterialToolbar barra = findViewById(R.id.barra);
        barra.setNavigationOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.kicker)).setText(R.string.sobre_kicker);
        ((TextView) findViewById(R.id.titulo)).setText(R.string.sobre_titulo);
        ((TextView) findViewById(R.id.intro)).setText(R.string.sobre_intro);
        TextView equipe = findViewById(R.id.equipe);
        equipe.setVisibility(View.VISIBLE);
        equipe.setText("Alessandra Feitosa · Arthur Allysson · Carlos Henrique · David Richard · Gabriel Alves · Mayara Beatriz");
        preencher(new String[][] {
            {"QR Code", "Escaneie e veja a linha na hora, sem precisar baixar aplicativo."},
            {"Status na hora", "Quem já está no trajeto avisa quem ainda espera."},
            {"Colaborativo", "A comunidade alimenta trânsito, alagamento, bloqueio e acidente."},
            {"Região Metropolitana", "Feito para o dia a dia de quem se desloca no Grande Recife."}
        });
        com.google.android.material.button.MaterialButton acao = findViewById(R.id.acao);
        acao.setText(R.string.consultar);
        acao.setOnClickListener(v -> {
            Rotas.abrir(this, "/");
            finish();
        });
    }

    private void preencher(String[][] itens) {
        LinearLayout lista = findViewById(R.id.lista);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String[] item : itens) {
            View view = inflater.inflate(R.layout.item_info, lista, false);
            ((TextView) view.findViewById(R.id.titulo)).setText(item[0]);
            ((TextView) view.findViewById(R.id.detalhe)).setText(item[1]);
            lista.addView(view);
        }
    }
}
