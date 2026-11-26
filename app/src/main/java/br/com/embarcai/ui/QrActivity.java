package br.com.embarcai.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import br.com.embarcai.R;
import br.com.embarcai.util.QrImagem;
import com.google.zxing.WriterException;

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
        String link = "embarcai://linha/" + Uri.encode(codigo);
        new Thread(() -> {
            try {
                android.graphics.Bitmap bitmap = QrImagem.criar(link, 640);
                runOnUiThread(() -> {
                    imagem.setImageBitmap(bitmap);
                    progresso.setVisibility(View.GONE);
                });
            } catch (WriterException e) {
                runOnUiThread(() -> {
                    progresso.setVisibility(View.GONE);
                    mostrarErro(erro, getString(R.string.qr_falhou));
                });
            }
        }).start();
    }
}
