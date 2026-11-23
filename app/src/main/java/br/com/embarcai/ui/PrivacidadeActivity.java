package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import br.com.embarcai.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

public class PrivacidadeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);
        MaterialToolbar barra = findViewById(R.id.barra);
        barra.setNavigationOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.kicker)).setText(R.string.privacidade_kicker);
        ((TextView) findViewById(R.id.titulo)).setText(R.string.privacidade_titulo);
        ((TextView) findViewById(R.id.intro)).setText(R.string.privacidade_intro);
        LinearLayout lista = findViewById(R.id.lista);
        LayoutInflater inflater = LayoutInflater.from(this);
        String[][] itens = {
            {"Conta", "Nome, e-mail e senha. A senha fica gravada só como hash BCrypt, nunca em texto puro."},
            {"Alerta", "Tipo, mensagem e o nome de quem avisou. O alerta some da listagem ativa depois de 2 horas."},
            {"Localização", "Só entra se você permitir o GPS, para mostrar o ponto do alerta ou as linhas perto de você."},
            {"Consentimento", "A conta só é criada depois que você aceita este tratamento. A data fica registrada."},
            {"Seus direitos", "Em Meus dados você vê o que a conta guarda e pode apagá-la. O alerta continua na linha, sem o seu nome."},
            {"Acesso", "Relato e confirmação exigem login. Há limite de envios e a mesma ocorrência não se repete em 30 minutos."}
        };
        for (String[] item : itens) {
            View view = inflater.inflate(R.layout.item_info, lista, false);
            ((TextView) view.findViewById(R.id.titulo)).setText(item[0]);
            ((TextView) view.findViewById(R.id.detalhe)).setText(item[1]);
            lista.addView(view);
        }
        MaterialButton acao = findViewById(R.id.acao);
        acao.setText(R.string.meus_dados);
        acao.setOnClickListener(v -> Rotas.abrir(this, "/conta"));
    }
}
