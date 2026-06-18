package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MinhasAtividadesActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_ATIVIDADES_URL = BASE_URL + "api_prestador_atividades.php";

    private ImageView btnBack;
    private ProgressBar progressAtividades;
    private Spinner spinnerNovaAtividade;
    private CheckBox checkTermos;
    private MaterialButton btnAdicionarAtividade;
    private RecyclerView recyclerAtividades;
    private TextView txtCountAtividades;
    private View emptyStateAtividades;
    
    private String userId;
    private List<Atividade> atividadesSelecionadas = new ArrayList<>();
    private List<Atividade> atividadesDisponiveis = new ArrayList<>();
    private AtividadeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minhas_atividades);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarAtividadesTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackAtividades);
        progressAtividades = findViewById(R.id.progressAtividades);
        spinnerNovaAtividade = findViewById(R.id.spinnerNovaAtividade);
        checkTermos = findViewById(R.id.checkTermos);
        btnAdicionarAtividade = findViewById(R.id.btnAdicionarAtividade);
        recyclerAtividades = findViewById(R.id.recyclerAtividades);
        txtCountAtividades = findViewById(R.id.txtCountAtividades);
        emptyStateAtividades = findViewById(R.id.emptyStateAtividades);
    }

    private void setupRecycler() {
        recyclerAtividades.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AtividadeAdapter();
        recyclerAtividades.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnAdicionarAtividade.setOnClickListener(v -> {
            if (!checkTermos.isChecked()) {
                Toast.makeText(this, "Aceite os termos para continuar", Toast.LENGTH_SHORT).show();
                return;
            }
            if (spinnerNovaAtividade.getSelectedItemPosition() == 0 || atividadesDisponiveis.isEmpty()) {
                Toast.makeText(this, "Selecione uma atividade", Toast.LENGTH_SHORT).show();
                return;
            }
            
            int pos = spinnerNovaAtividade.getSelectedItemPosition() - 1;
            if (pos >= 0 && pos < atividadesDisponiveis.size()) {
                Atividade atividade = atividadesDisponiveis.get(pos);
                new AdicionarAtividadeTask().execute(String.valueOf(atividade.id));
            }
        });
    }

    private void atualizarUI() {
        txtCountAtividades.setText(atividadesSelecionadas.size() + " serviços");
        emptyStateAtividades.setVisibility(atividadesSelecionadas.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerAtividades.setVisibility(atividadesSelecionadas.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
        
        // Atualizar spinner
        List<String> spinnerItems = new ArrayList<>();
        spinnerItems.add("Selecione...");
        for (Atividade a : atividadesDisponiveis) {
            spinnerItems.add(a.nome + " (R$ " + String.format("%.2f", a.valorRepasse) + "/h)");
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, 
            android.R.layout.simple_spinner_item, spinnerItems);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNovaAtividade.setAdapter(spinnerAdapter);
    }

    // AsyncTask para carregar atividades
    private class CarregarAtividadesTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            progressAtividades.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(API_ATIVIDADES_URL + "?user_id=" + userId);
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
            progressAtividades.setVisibility(View.GONE);
            if (result == null) return;
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) return;
                
                atividadesSelecionadas.clear();
                atividadesDisponiveis.clear();
                
                JSONArray selecionadas = json.getJSONArray("selecionadas");
                for (int i = 0; i < selecionadas.length(); i++) {
                    JSONObject obj = selecionadas.getJSONObject(i);
                    atividadesSelecionadas.add(new Atividade(
                        obj.getInt("id"),
                        obj.getString("nome"),
                        obj.getDouble("valor_repasse"),
                        obj.optBoolean("precisa_cnh", false)
                    ));
                }
                
                if (json.has("disponiveis")) {
                    JSONArray disponiveis = json.getJSONArray("disponiveis");
                    for (int i = 0; i < disponiveis.length(); i++) {
                        JSONObject obj = disponiveis.getJSONObject(i);
                        double valorRepasse = obj.optDouble("valor_repasse", 0.0);
                        atividadesDisponiveis.add(new Atividade(
                            obj.getInt("id"),
                            obj.getString("nome"),
                            valorRepasse,
                            obj.optInt("precisa_cnh", 0) == 1
                        ));
                    }
                }
                
                atualizarUI();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // AsyncTask para adicionar atividade
    private class AdicionarAtividadeTask extends AsyncTask<String, Void, Boolean> {
        @Override
        protected Boolean doInBackground(String... params) {
            try {
                URL url = new URL(API_ATIVIDADES_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "user_id=" + userId + "&action=add&servico_id=" + params[0];
                OutputStream os = conn.getOutputStream();
                os.write(postData.getBytes());
                os.flush();
                os.close();
                
                return conn.getResponseCode() == HttpURLConnection.HTTP_OK;
            } catch (Exception e) {
                e.printStackTrace();
            }
            return false;
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Toast.makeText(MinhasAtividadesActivity.this, "Atividade adicionada!", Toast.LENGTH_SHORT).show();
                checkTermos.setChecked(false);
                new CarregarAtividadesTask().execute();
            } else {
                Toast.makeText(MinhasAtividadesActivity.this, "Erro ao adicionar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // AsyncTask para remover atividade
    private class RemoverAtividadeTask extends AsyncTask<String, Void, Boolean> {
        @Override
        protected Boolean doInBackground(String... params) {
            try {
                URL url = new URL(API_ATIVIDADES_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "user_id=" + userId + "&action=remove&servico_id=" + params[0];
                OutputStream os = conn.getOutputStream();
                os.write(postData.getBytes());
                os.flush();
                os.close();
                
                return conn.getResponseCode() == HttpURLConnection.HTTP_OK;
            } catch (Exception e) {
                e.printStackTrace();
            }
            return false;
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Toast.makeText(MinhasAtividadesActivity.this, "Atividade removida!", Toast.LENGTH_SHORT).show();
                new CarregarAtividadesTask().execute();
            } else {
                Toast.makeText(MinhasAtividadesActivity.this, "Erro ao remover", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Modelo de dados
    private static class Atividade {
        int id;
        String nome;
        double valorRepasse;
        boolean precisaCnh;

        Atividade(int id, String nome, double valorRepasse, boolean precisaCnh) {
            this.id = id;
            this.nome = nome;
            this.valorRepasse = valorRepasse;
            this.precisaCnh = precisaCnh;
        }
    }

    // Adapter
    private class AtividadeAdapter extends RecyclerView.Adapter<AtividadeAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_atividade, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Atividade atividade = atividadesSelecionadas.get(position);
            holder.txtNome.setText(atividade.nome);
            holder.txtValor.setText("R$ " + String.format("%.2f", atividade.valorRepasse) + "/h");
            holder.badgeCnh.setVisibility(atividade.precisaCnh ? View.VISIBLE : View.GONE);
            
            holder.btnRemover.setOnClickListener(v -> {
                new AlertDialog.Builder(MinhasAtividadesActivity.this)
                    .setTitle("Remover Atividade")
                    .setMessage("Deseja remover \"" + atividade.nome + "\"?")
                    .setPositiveButton("Remover", (d, w) -> {
                        new RemoverAtividadeTask().execute(String.valueOf(atividade.id));
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            });
        }

        @Override
        public int getItemCount() {
            return atividadesSelecionadas.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtNome, txtValor, badgeCnh;
            ImageView btnRemover;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtNome = itemView.findViewById(R.id.txtNomeAtividade);
                txtValor = itemView.findViewById(R.id.txtValorAtividade);
                badgeCnh = itemView.findViewById(R.id.badgeCnh);
                btnRemover = itemView.findViewById(R.id.btnRemoverAtividade);
            }
        }
    }
}
