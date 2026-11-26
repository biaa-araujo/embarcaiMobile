package br.com.embarcai.ui;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import br.com.embarcai.R;

public class FotoActivity extends Tela {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_foto);
        voltar();
        ImageView imagem = findViewById(R.id.imagem);
        ProgressBar progresso = findViewById(R.id.progresso);
        TextView erro = findViewById(R.id.erro);
        long id = getIntent().getLongExtra("id", 0);
        api.baixarFoto(id, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(byte[] jpeg) {
                progresso.setVisibility(View.GONE);
                imagem.setImageBitmap(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length));
            }

            @Override
            public void onError(String mensagem) {
                progresso.setVisibility(View.GONE);
                mostrarErro(erro, mensagem);
            }
        });
    }
}
