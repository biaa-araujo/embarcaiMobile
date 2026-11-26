package br.com.embarcai.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import br.com.embarcai.util.Fotos;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import br.com.embarcai.R;
import br.com.embarcai.data.Localizador;
import br.com.embarcai.data.Modelos;
import br.com.embarcai.data.Sessao;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RelatarActivity extends Tela {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ActivityResultLauncher<String[]> pedidoLocal;
    private final ActivityResultLauncher<Void> camera = registerForActivityResult(
        new ActivityResultContracts.TakePicturePreview(),
        bitmap -> {
            if (bitmap != null) aplicarFoto(bitmap);
        }
    );
    private final ActivityResultLauncher<String> galeria = registerForActivityResult(
        new ActivityResultContracts.GetContent(),
        uri -> {
            if (uri != null) carregarUri(uri);
        }
    );
    private ActivityResultLauncher<String> pedidoCamera;

    private TextView subtitulo;
    private TextView erro;
    private TextView geo;
    private TextView sugestaoTexto;
    private android.view.View sugestaoBox;
    private MaterialButton usarSugestao;
    private MaterialButton enviar;
    private TextInputEditText mensagem;
    private MaterialButton[] tipos;
    private String tipo;
    private String sugestaoTipo;
    private Double lat;
    private Double lng;
    private String local;
    private boolean enviando;
    private Runnable classificarAgendado;
    private ImageView preview;
    private MaterialButton removerFoto;
    private byte[] fotoJpeg;
    private Long relatoCriado;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pedidoLocal = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            resultado -> {
                if (Localizador.permitido(this)) capturarLocal();
                else geo.setText(R.string.gps_falhou);
            }
        );
        pedidoCamera = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            permitido -> {
                if (Boolean.TRUE.equals(permitido)) camera.launch(null);
                else mostrarErro(erro, getString(R.string.permita_camera));
            }
        );
        if (!Sessao.logado(this)) {
            Rotas.login(this, "/linha/" + codigo() + "/relatar");
            finish();
            return;
        }
        setContentView(R.layout.activity_relatar);
        voltar();
        subtitulo = findViewById(R.id.subtitulo);
        erro = findViewById(R.id.erro);
        geo = findViewById(R.id.geo);
        sugestaoTexto = findViewById(R.id.sugestaoTexto);
        sugestaoBox = findViewById(R.id.sugestaoBox);
        usarSugestao = findViewById(R.id.usarSugestao);
        enviar = findViewById(R.id.enviar);
        mensagem = findViewById(R.id.mensagem);
        tipos = new MaterialButton[] {
            findViewById(R.id.tipoTransito),
            findViewById(R.id.tipoAlagamento),
            findViewById(R.id.tipoBloqueio),
            findViewById(R.id.tipoAcidente)
        };
        String[] ids = {"transito", "alagamento", "bloqueio", "acidente"};
        for (int i = 0; i < tipos.length; i++) {
            String id = ids[i];
            tipos[i].setOnClickListener(v -> marcar(id));
        }
        subtitulo.setText(getString(R.string.linha) + " " + codigo());
        api.obterLinha(codigo(), new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Modelos.Linha linha) {
                subtitulo.setText(getString(R.string.linha) + " " + codigo() + " — " + linha.nome);
            }
            @Override public void onError(String mensagemErro) { mostrarErro(erro, mensagemErro); }
        });
        mensagem.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { agendarClassificacao(); }
        });
        usarSugestao.setOnClickListener(v -> {
            if (sugestaoTipo != null) marcar(sugestaoTipo);
        });
        enviar.setOnClickListener(v -> enviar());
        preview = findViewById(R.id.preview);
        removerFoto = findViewById(R.id.removerFoto);
        findViewById(R.id.tirarFoto).setOnClickListener(v -> pedirCamera());
        findViewById(R.id.escolherFoto).setOnClickListener(v -> {
            if (!enviando) galeria.launch("image/*");
        });
        removerFoto.setOnClickListener(v -> limparFoto());
        geo.setOnClickListener(v -> pedirLocal());
        if (Localizador.permitido(this)) capturarLocal();
        else pedidoLocal.launch(new String[] {
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    @Override
    protected void onDestroy() {
        if (classificarAgendado != null) handler.removeCallbacks(classificarAgendado);
        Localizador.parar();
        super.onDestroy();
    }

    private String codigo() {
        String valor = getIntent().getStringExtra("codigo");
        return valor == null ? "" : valor;
    }

    private void marcar(String id) {
        tipo = id;
        String[] ids = {"transito", "alagamento", "bloqueio", "acidente"};
        for (int i = 0; i < tipos.length; i++) {
            boolean ligado = ids[i].equals(id);
            tipos[i].setChecked(ligado);
            tipos[i].setBackgroundTintList(ColorStateList.valueOf(getColor(ligado ? R.color.blue_wash : R.color.white)));
        }
        enviar.setEnabled(!enviando);
        atualizarSugestao();
    }

    private void agendarClassificacao() {
        if (classificarAgendado != null) handler.removeCallbacks(classificarAgendado);
        String texto = textoMensagem();
        if (texto.length() < 6) {
            sugestaoTipo = null;
            sugestaoBox.setVisibility(android.view.View.GONE);
            return;
        }
        classificarAgendado = () -> api.classificar(texto, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.Classificacao classificacao) {
                if (!classificacao.confiavel) {
                    sugestaoBox.setVisibility(android.view.View.GONE);
                    return;
                }
                sugestaoTipo = classificacao.tipo;
                int pct = Math.min(99, (int) Math.round(classificacao.confianca * 100));
                sugestaoTexto.setText("A IA acha que é " + classificacao.rotulo + " (" + pct + "%)");
                atualizarSugestao();
                sugestaoBox.setVisibility(android.view.View.VISIBLE);
            }

            @Override
            public void onError(String mensagemErro) {
                sugestaoBox.setVisibility(android.view.View.GONE);
            }
        });
        handler.postDelayed(classificarAgendado, 350);
    }

    private void atualizarSugestao() {
        usarSugestao.setVisibility(sugestaoTipo != null && !sugestaoTipo.equals(tipo)
            ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private void pedirLocal() {
        if (Localizador.permitido(this)) capturarLocal();
        else pedidoLocal.launch(new String[] {
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private void capturarLocal() {
        geo.setText(R.string.obtendo_local);
        Localizador.posicao(this, new Localizador.Ponto() {
            @Override
            public void onPonto(double latitude, double longitude) {
                if (isDestroyed()) return;
                lat = latitude;
                lng = longitude;
                local = Localizador.rotulo(RelatarActivity.this, latitude, longitude);
                geo.setText("📍 " + local);
                Localizador.nome(RelatarActivity.this, latitude, longitude, new br.com.embarcai.data.Api.Callback<>() {
                    @Override public void onSuccess(String nome) {
                        if (isDestroyed() || lat == null || lng == null) return;
                        if (Math.abs(lat - latitude) > 0.00001 || Math.abs(lng - longitude) > 0.00001) return;
                        local = nome;
                        geo.setText("📍 " + nome);
                    }
                    @Override public void onError(String mensagemErro) {}
                });
            }

            @Override
            public void onErro(String mensagemErro) {
                if (!isDestroyed()) geo.setText(mensagemErro);
            }
        });
    }

    private void pedirCamera() {
        if (enviando) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            camera.launch(null);
        } else {
            pedidoCamera.launch(Manifest.permission.CAMERA);
        }
    }

    private void aplicarFoto(Bitmap bitmap) {
        new Thread(() -> {
            byte[] jpeg = Fotos.jpeg(bitmap);
            Bitmap previa = Fotos.amostra(bitmap, 800);
            runOnUiThread(() -> {
                fotoJpeg = jpeg;
                preview.setImageBitmap(previa);
                preview.setVisibility(android.view.View.VISIBLE);
                removerFoto.setVisibility(android.view.View.VISIBLE);
                mostrarErro(erro, null);
            });
        }).start();
    }

    private void carregarUri(Uri uri) {
        new Thread(() -> {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) throw new java.io.IOException();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int lido;
                int total = 0;
                while ((lido = in.read(buffer)) != -1) {
                    total += lido;
                    if (total > 12_000_000) throw new java.io.IOException();
                    out.write(buffer, 0, lido);
                }
                Bitmap bitmap = Fotos.decodificar(out.toByteArray());
                if (bitmap == null) throw new java.io.IOException();
                runOnUiThread(() -> aplicarFoto(bitmap));
            } catch (Exception e) {
                runOnUiThread(() -> mostrarErro(erro, getString(R.string.foto_falhou)));
            }
        }).start();
    }

    private void limparFoto() {
        fotoJpeg = null;
        preview.setImageDrawable(null);
        preview.setVisibility(android.view.View.GONE);
        removerFoto.setVisibility(android.view.View.GONE);
    }

    private void enviar() {
        if (tipo == null || enviando) {
            mostrarErro(erro, getString(R.string.escolha_tipo));
            return;
        }
        enviando = true;
        enviar.setEnabled(false);
        enviar.setText(R.string.enviando);
        mostrarErro(erro, null);
        if (relatoCriado == null) {
            api.criarRelato(codigo(), tipo, textoMensagem(), lat, lng, local, new br.com.embarcai.data.Api.Callback<>() {
                @Override
                public void onSuccess(Long id) {
                    relatoCriado = id;
                    enviarFotoOuConcluir();
                }

                @Override
                public void onError(String mensagemErro) {
                    falhouEnvio(mensagemErro);
                }
            });
            return;
        }
        enviarFotoOuConcluir();
    }

    private void enviarFotoOuConcluir() {
        if (fotoJpeg == null || relatoCriado == null) {
            concluir();
            return;
        }
        api.enviarFoto(relatoCriado, fotoJpeg, new br.com.embarcai.data.Api.Callback<>() {
            @Override public void onSuccess(Void dado) { concluir(); }
            @Override public void onError(String mensagemErro) { falhouEnvio(mensagemErro); }
        });
    }

    private void concluir() {
        startActivity(Rotas.intent(this, "/linha/" + codigo() + "/sucesso"));
        finish();
    }

    private void falhouEnvio(String mensagemErro) {
        enviando = false;
        enviar.setEnabled(true);
        enviar.setText(R.string.enviar);
        mostrarErro(erro, mensagemErro);
    }

    private String textoMensagem() {
        return mensagem.getText() == null ? "" : mensagem.getText().toString().trim();
    }
}
