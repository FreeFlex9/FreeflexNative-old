package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class DetalhesDemandaActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView txtTitulo;
    private ImageView btnBack;
    
    private String demandaId;
    private String userId;

    private static final String API_URL = "https://freeflex.com.br/api_empresa_propostas.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalhes_demanda);

        recyclerView = findViewById(R.id.recyclerPropostas);
        progressBar = findViewById(R.id.progressDetalhes);
        txtTitulo = findViewById(R.id.txtTituloDetalhes);
        btnBack = findViewById(R.id.btnBackDetalhes);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        demandaId = getIntent().getStringExtra("demanda_id");
        String titulo = getIntent().getStringExtra("titulo");
        
        txtTitulo.setText(titulo != null ? titulo : "Detalhes da Demanda");
        btnBack.setOnClickListener(v -> finish());

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        if(demandaId != null && !userId.isEmpty()) {
            new FetchPropostasTask().execute(userId, demandaId);
        } else {
            Toast.makeText(this, "Erro ao carregar ID da demanda", Toast.LENGTH_SHORT).show();
        }
    }

    private class FetchPropostasTask extends AsyncTask<String, Void, String> {
        @Override
        protected void onPreExecute() {
            progressBar.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(String... params) {
            StringBuilder result = new StringBuilder();
            try {
                URL url = new URL(API_URL + "?user_id=" + params[0] + "&demanda_id=" + params[1]);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                
                BufferedReader rd = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String line;
                while ((line = rd.readLine()) != null) result.append(line);
                rd.close();
            } catch (Exception e) { return null; }
            return result.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            progressBar.setVisibility(View.GONE);
            if (result != null) {
                try {
                    JSONObject json = new JSONObject(result);
                    if (json.getString("status").equals("success")) {
                        JSONArray data = json.getJSONArray("data");
                        PropostaAdapter adapter = new PropostaAdapter(data);
                        recyclerView.setAdapter(adapter);
                        
                        if(data.length() == 0) {
                            Toast.makeText(DetalhesDemandaActivity.this, "Nenhuma proposta recebida ainda.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(DetalhesDemandaActivity.this, "Erro: " + json.optString("message"), Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(DetalhesDemandaActivity.this, "Erro de formato.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(DetalhesDemandaActivity.this, "Erro de conexão.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}