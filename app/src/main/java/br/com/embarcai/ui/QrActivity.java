package br.com.embarcai.ui;

import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import br.com.embarcai.R;

public class QrActivity extends Tela {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr);
        voltar();
        String codigo = getIntent().getStringExtra("codigo");
        if (codigo == null) codigo = "";
        ((TextView) findViewById(R.id.titulo)).setText(getString(R.string.linha) + " " + codigo);
        ImageView imagem = findViewById(R.id.imagem);
        ProgressBar progresso = findViewById(R.id.progresso);
        TextView erro = findViewById(R.id.erro);
        api.qrCode(codigo, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(byte[] png) {
                progresso.setVisibility(View.GONE);
                imagem.setImageBitmap(BitmapFactory.decodeByteArray(png, 0, png.length));
            }

            @Override
            public void onError(String mensagem) {
                progresso.setVisibility(View.GONE);
                mostrarErro(erro, mensagem);
            }
        });
    }
}
