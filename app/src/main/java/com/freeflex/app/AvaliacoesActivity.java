package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class AvaliacoesActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_AVALIACOES_URL = BASE_URL + "api_prestador_avaliacoes.php";

    private ImageView btnBack;
    private ProgressBar progressAvaliacoes;
    private RecyclerView recyclerAvaliacoes;
    private View emptyStateAvaliacoes;
    private TextView txtMediaNota, txtTotalAvaliacoes;
    private ImageView[] estrelasMedia = new ImageView[5];
    
    private String userId;
    private List<Avaliacao> avaliacoes = new ArrayList<>();
    private AvaliacaoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_avaliacoes);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarAvaliacoesTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackAvaliacoes);
        progressAvaliacoes = findViewById(R.id.progressAvaliacoes);
        recyclerAvaliacoes = findViewById(R.id.recyclerAvaliacoes);
        emptyStateAvaliacoes = findViewById(R.id.emptyStateAvaliacoes);
        txtMediaNota = findViewById(R.id.txtMediaNota);
        txtTotalAvaliacoes = findViewById(R.id.txtTotalAvaliacoes);
    }

    private void setupRecycler() {
        recyclerAvaliacoes.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AvaliacaoAdapter();
        recyclerAvaliacoes.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
    }

    private void atualizarResumo() {
        txtTotalAvaliacoes.setText(String.valueOf(avaliacoes.size()));
        
        if (avaliacoes.isEmpty()) {
            txtMediaNota.setText("0.0");
            return;
        }
        
        double somaNotas = 0;
        for (Avaliacao a : avaliacoes) {
            somaNotas += a.nota;
        }
        double media = somaNotas / avaliacoes.size();
        txtMediaNota.setText(String.format("%.1f", media));
    }

    private class CarregarAvaliacoesTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            progressAvaliacoes.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(API_AVALIACOES_URL + "?user_id=" + userId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();
                    return sb.toString();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return null;
        }

        @Override
        protected void onPostExecute(String result) {
            progressAvaliacoes.setVisibility(View.GONE);
            
            if (result == null) {
                emptyStateAvaliacoes.setVisibility(View.VISIBLE);
                return;
            }
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) {
                    emptyStateAvaliacoes.setVisibility(View.VISIBLE);
                    return;
                }
                
                avaliacoes.clear();
                JSONArray data = json.getJSONArray("data");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    
                    // Extrair nota do formato "★ 4"
                    String valorStr = obj.optString("valor", "★ 0");
                    int nota = 0;
                    try {
                        nota = Integer.parseInt(valorStr.replace("★ ", "").trim());
                    } catch (Exception e) {
                        nota = 0;
                    }
                    
                    avaliacoes.add(new Avaliacao(
                        obj.getInt("id"),
                        obj.getString("titulo"),
                        obj.getString("subtitulo"),
                        nota,
                        obj.optString("comentario", ""),
                        obj.getString("data_hora")
                    ));
                }
                
                emptyStateAvaliacoes.setVisibility(avaliacoes.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerAvaliacoes.setVisibility(avaliacoes.isEmpty() ? View.GONE : View.VISIBLE);
                atualizarResumo();
                adapter.notifyDataSetChanged();
                
            } catch (Exception e) {
                e.printStackTrace();
                emptyStateAvaliacoes.setVisibility(View.VISIBLE);
            }
        }
    }

    // Modelo
    private static class Avaliacao {
        int id;
        String servico;
        String empresa;
        int nota;
        String comentario;
        String data;

        Avaliacao(int id, String servico, String empresa, int nota, String comentario, String data) {
            this.id = id;
            this.servico = servico;
            this.empresa = empresa;
            this.nota = nota;
            this.comentario = comentario;
            this.data = data;
        }
    }

    // Adapter
    private class AvaliacaoAdapter extends RecyclerView.Adapter<AvaliacaoAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_avaliacao, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Avaliacao avaliacao = avaliacoes.get(position);
            
            holder.txtEmpresa.setText(avaliacao.empresa);
            holder.txtServico.setText(avaliacao.servico);
            holder.txtData.setText(avaliacao.data);
            holder.txtNota.setText(avaliacao.nota + "/5");
            holder.txtComentario.setText(avaliacao.comentario.isEmpty() ? "Sem comentário" : avaliacao.comentario);
            
            // Colorir estrelas
            int starFilled = getResources().getColor(R.color.star_filled, null);
            int starEmpty = getResources().getColor(R.color.star_empty, null);
            
            holder.star1.setColorFilter(avaliacao.nota >= 1 ? starFilled : starEmpty);
            holder.star2.setColorFilter(avaliacao.nota >= 2 ? starFilled : starEmpty);
            holder.star3.setColorFilter(avaliacao.nota >= 3 ? starFilled : starEmpty);
            holder.star4.setColorFilter(avaliacao.nota >= 4 ? starFilled : starEmpty);
            holder.star5.setColorFilter(avaliacao.nota >= 5 ? starFilled : starEmpty);
        }

        @Override
        public int getItemCount() {
            return avaliacoes.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtEmpresa, txtServico, txtData, txtNota, txtComentario;
            ImageView star1, star2, star3, star4, star5;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtEmpresa = itemView.findViewById(R.id.txtEmpresaAvaliacao);
                txtServico = itemView.findViewById(R.id.txtServicoAvaliacao);
                txtData = itemView.findViewById(R.id.txtDataAvaliacao);
                txtNota = itemView.findViewById(R.id.txtNotaAvaliacao);
                txtComentario = itemView.findViewById(R.id.txtComentarioAvaliacao);
                star1 = itemView.findViewById(R.id.star1);
                star2 = itemView.findViewById(R.id.star2);
                star3 = itemView.findViewById(R.id.star3);
                star4 = itemView.findViewById(R.id.star4);
                star5 = itemView.findViewById(R.id.star5);
            }
        }
    }
}

