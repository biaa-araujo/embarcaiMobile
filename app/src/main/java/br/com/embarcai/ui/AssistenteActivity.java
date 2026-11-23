package br.com.embarcai.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import br.com.embarcai.R;
import br.com.embarcai.data.Modelos;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AssistenteActivity extends Tela {
    private final List<Msg> mensagens = new ArrayList<>();
    private RecyclerView lista;
    private LinearLayout chips;
    private TextView digitando;
    private EditText pergunta;
    private MaterialButton enviar;
    private ChatAdapter adapter;
    private String linha;
    private boolean enviando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assistente);
        voltar();
        linha = getIntent().getStringExtra("linha");
        if (linha == null) linha = "";
        lista = findViewById(R.id.lista);
        chips = findViewById(R.id.chips);
        digitando = findViewById(R.id.digitando);
        pergunta = findViewById(R.id.pergunta);
        enviar = findViewById(R.id.enviar);
        adapter = new ChatAdapter();
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);
        mensagens.add(new Msg(false, getString(R.string.assistente_ola),
            Arrays.asList("Como está a linha 020?", "Tem alagamento agora?", "Quais linhas existem?"), null));
        adapter.notifyItemInserted(0);
        pintarChips();
        enviar.setOnClickListener(v -> perguntar(texto()));
    }

    private void perguntar(String texto) {
        String conteudo = texto == null ? "" : texto.trim();
        if (conteudo.isEmpty() || enviando) return;
        pergunta.setText("");
        mensagens.add(new Msg(true, conteudo, null, null));
        adapter.notifyItemInserted(mensagens.size() - 1);
        enviando = true;
        digitando.setVisibility(View.VISIBLE);
        pintarChips();
        rolar();
        api.assistente(conteudo, linha, new br.com.embarcai.data.Api.Callback<>() {
            @Override
            public void onSuccess(Modelos.RespostaAssistente resposta) {
                enviando = false;
                digitando.setVisibility(View.GONE);
                if (resposta.linha != null && !resposta.linha.trim().isEmpty()) linha = resposta.linha;
                mensagens.add(new Msg(false, resposta.resposta, resposta.sugestoes, resposta.acao));
                adapter.notifyItemInserted(mensagens.size() - 1);
                pintarChips();
                rolar();
            }

            @Override
            public void onError(String mensagem) {
                enviando = false;
                digitando.setVisibility(View.GONE);
                mensagens.add(new Msg(false, mensagem, null, null));
                adapter.notifyItemInserted(mensagens.size() - 1);
                pintarChips();
                rolar();
            }
        });
    }

    private void pintarChips() {
        chips.removeAllViews();
        if (mensagens.isEmpty() || enviando) return;
        Msg ultima = mensagens.get(mensagens.size() - 1);
        if (ultima.eu || ultima.sugestoes == null) return;
        for (String sugestao : ultima.sugestoes) {
            MaterialButton botao = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            botao.setText(sugestao);
            botao.setAllCaps(false);
            botao.setOnClickListener(v -> perguntar(sugestao));
            chips.addView(botao);
        }
    }

    private void rolar() {
        if (!mensagens.isEmpty()) lista.scrollToPosition(mensagens.size() - 1);
    }

    private String texto() {
        return pergunta.getText() == null ? "" : pergunta.getText().toString();
    }

    private static final class Msg {
        final boolean eu;
        final String texto;
        final List<String> sugestoes;
        final Modelos.Acao acao;

        Msg(boolean eu, String texto, List<String> sugestoes, Modelos.Acao acao) {
            this.eu = eu;
            this.texto = texto;
            this.sugestoes = sugestoes;
            this.acao = acao;
        }
    }

    private final class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Msg msg = mensagens.get(position);
            holder.texto.setText(msg.texto);
            holder.bolha.setBackgroundResource(msg.eu ? R.drawable.bg_bubble_eu : R.drawable.bg_bubble_bot);
            holder.texto.setTextColor(getColor(msg.eu ? R.color.white : R.color.ink));
            android.widget.FrameLayout.LayoutParams params = (android.widget.FrameLayout.LayoutParams) holder.bolha.getLayoutParams();
            params.gravity = msg.eu ? android.view.Gravity.END : android.view.Gravity.START;
            holder.bolha.setLayoutParams(params);
            if (msg.acao == null) {
                holder.acao.setVisibility(View.GONE);
            } else {
                holder.acao.setVisibility(View.VISIBLE);
                holder.acao.setText(msg.acao.rotulo + " ›");
                holder.acao.setOnClickListener(v -> Rotas.abrir(AssistenteActivity.this, msg.acao.rota));
            }
        }

        @Override
        public int getItemCount() {
            return mensagens.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final LinearLayout bolha;
            final TextView texto;
            final MaterialButton acao;

            Holder(View itemView) {
                super(itemView);
                bolha = itemView.findViewById(R.id.bolha);
                texto = itemView.findViewById(R.id.texto);
                acao = itemView.findViewById(R.id.acao);
            }
        }
    }
}
