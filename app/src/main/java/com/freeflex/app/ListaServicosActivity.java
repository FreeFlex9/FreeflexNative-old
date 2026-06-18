package com.freeflex.app;

import android.content.SharedPreferences;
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

public class ListaServicosActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;

    private String userType = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_servicos);

        recyclerView = findViewById(R.id.recyclerServicos);
        progressBar = findViewById(R.id.progressLista);

        TextView txtTitulo = findViewById(R.id.txtTituloLista);
        ImageView btnBack = findViewById(R.id.btnBack);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        String titulo = getIntent().getStringExtra("titulo");
        String endpoint = getIntent().getStringExtra("endpoint");

        txtTitulo.setText(titulo != null && !titulo.trim().isEmpty() ? titulo : "Serviços");
        btnBack.setOnClickListener(v -> finish());

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        String userId = prefs.getString("user_id", "");
        userType = prefs.getString("tipo", "prestador");

        if (endpoint == null || endpoint.trim().isEmpty() || userId.isEmpty()) {
            Toast.makeText(this, "Erro de configuração", Toast.LENGTH_SHORT).show();
            return;
        }

        String apiUrl = "https://freeflex.com.br/" + endpoint + "?user_id=" + userId;
        fetchData(apiUrl);
    }

    private void fetchData(String apiUrl) {
        new HttpTask(new HttpTask.HttpTaskCallback() {
            @Override
            public void onPreExecute() {
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPostExecute(String result) {
                progressBar.setVisibility(View.GONE);

                if (result == null || result.trim().isEmpty()) {
                    Toast.makeText(ListaServicosActivity.this, "Erro de conexão.", Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    JSONObject json = new JSONObject(result);

                    if (!"success".equalsIgnoreCase(json.optString("status"))) {
                        Toast.makeText(ListaServicosActivity.this, "Erro ao carregar dados.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    JSONArray data = json.optJSONArray("data");
                    if (data == null) data = new JSONArray();

                    // ✅ CORREÇÃO: seu ServicoAdapter aceita APENAS JSONArray
                    ServicoAdapter adapter = new ServicoAdapter(data);
                    recyclerView.setAdapter(adapter);

                    if (data.length() == 0) {
                        Toast.makeText(ListaServicosActivity.this, "Nenhum item encontrado.", Toast.LENGTH_SHORT).show();
                    }

                } catch (Exception e) {
                    Toast.makeText(ListaServicosActivity.this, "Erro de formato.", Toast.LENGTH_SHORT).show();
                }
            }
        }).execute(apiUrl);
    }
}
