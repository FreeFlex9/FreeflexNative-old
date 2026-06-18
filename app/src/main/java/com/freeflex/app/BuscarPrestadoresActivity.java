package com.freeflex.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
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
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class BuscarPrestadoresActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_BUSCAR_PRESTADORES_URL = BASE_URL + "api_empresa_buscar_prestadores.php";
    private static final String API_CONTRATAR_DIRETO_URL = BASE_URL + "contratar_direto.php";

    private ImageView btnBack;
    private ProgressBar progressBuscar;
    private RecyclerView recyclerPrestadores;
    private View emptyStateBuscar;
    private Spinner spinnerServico;
    private EditText editNome;
    private MaterialButton btnBuscar;
    
    private String userId;
    private List<Prestador> prestadores = new ArrayList<>();
    private List<Servico> servicos = new ArrayList<>();
    private PrestadorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buscar_prestadores);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarServicosTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackBuscar);
        progressBuscar = findViewById(R.id.progressBuscar);
        recyclerPrestadores = findViewById(R.id.recyclerPrestadores);
        emptyStateBuscar = findViewById(R.id.emptyStateBuscar);
        spinnerServico = findViewById(R.id.spinnerServico);
        editNome = findViewById(R.id.editNomePrestador);
        btnBuscar = findViewById(R.id.btnBuscar);
    }

    private void setupRecycler() {
        recyclerPrestadores.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PrestadorAdapter();
        recyclerPrestadores.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnBuscar.setOnClickListener(v -> {
            int servicoId = spinnerServico.getSelectedItemPosition() > 0 ? 
                servicos.get(spinnerServico.getSelectedItemPosition() - 1).id : 0;
            String nome = editNome.getText().toString().trim();
            new BuscarPrestadoresTask().execute(servicoId, nome);
        });
    }

    private class CarregarServicosTask extends AsyncTask<Void, Void, String> {
        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(BASE_URL + "api_listar_servicos.php");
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
            if (result == null) return;
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) return;
                
                servicos.clear();
                JSONArray data = json.getJSONArray("data");
                List<String> spinnerItems = new ArrayList<>();
                spinnerItems.add("Todos os Serviços");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    servicos.add(new Servico(obj.getInt("id"), obj.getString("nome")));
                    spinnerItems.add(obj.getString("nome"));
                }
                
                ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(BuscarPrestadoresActivity.this,
                    android.R.layout.simple_spinner_item, spinnerItems);
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerServico.setAdapter(spinnerAdapter);
                
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private class BuscarPrestadoresTask extends AsyncTask<Object, Void, String> {
        @Override
        protected void onPreExecute() {
            progressBuscar.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Object... params) {
            int servicoId = (Integer) params[0];
            String nome = (String) params[1];
            try {
                String urlStr = API_BUSCAR_PRESTADORES_URL + "?user_id=" + userId;
                if (servicoId > 0) urlStr += "&servico_id=" + servicoId;
                if (!nome.isEmpty()) urlStr += "&nome=" + java.net.URLEncoder.encode(nome, "UTF-8");
                
                URL url = new URL(urlStr);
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
            progressBuscar.setVisibility(View.GONE);
            
            if (result == null) {
                emptyStateBuscar.setVisibility(View.VISIBLE);
                return;
            }
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) {
                    emptyStateBuscar.setVisibility(View.VISIBLE);
                    return;
                }
                
                prestadores.clear();
                JSONArray data = json.getJSONArray("data");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    prestadores.add(new Prestador(
                        obj.getInt("id"),
                        obj.getString("nome"),
                        obj.optString("foto_url", ""),
                        obj.optDouble("media_avaliacoes", 0),
                        obj.optInt("total_avaliacoes", 0),
                        obj.optString("servicos_prestados", ""),
                        obj.optString("distancia", "")
                    ));
                }
                
                emptyStateBuscar.setVisibility(prestadores.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerPrestadores.setVisibility(prestadores.isEmpty() ? View.GONE : View.VISIBLE);
                adapter.notifyDataSetChanged();
                
            } catch (Exception e) {
                e.printStackTrace();
                emptyStateBuscar.setVisibility(View.VISIBLE);
            }
        }
    }

    private class ContratarDiretoTask extends AsyncTask<Integer, Void, Boolean> {
        @Override
        protected Boolean doInBackground(Integer... params) {
            int prestadorId = params[0];
            try {
                URL url = new URL(API_CONTRATAR_DIRETO_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "prestador_id=" + prestadorId + "&empresa_id=" + userId;
                java.io.OutputStream os = conn.getOutputStream();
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
                Toast.makeText(BuscarPrestadoresActivity.this, "Contratação iniciada!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(BuscarPrestadoresActivity.this, "Erro ao contratar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Modelos
    private static class Servico {
        int id;
        String nome;
        Servico(int id, String nome) { this.id = id; this.nome = nome; }
    }

    private static class Prestador {
        int id;
        String nome;
        String fotoUrl;
        double mediaAvaliacoes;
        int totalAvaliacoes;
        String servicos;
        String distancia;

        Prestador(int id, String nome, String fotoUrl, double mediaAvaliacoes, 
                 int totalAvaliacoes, String servicos, String distancia) {
            this.id = id;
            this.nome = nome;
            this.fotoUrl = fotoUrl;
            this.mediaAvaliacoes = mediaAvaliacoes;
            this.totalAvaliacoes = totalAvaliacoes;
            this.servicos = servicos;
            this.distancia = distancia;
        }
    }

    // Adapter
    private class PrestadorAdapter extends RecyclerView.Adapter<PrestadorAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_prestador, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Prestador prestador = prestadores.get(position);
            
            holder.txtNome.setText(prestador.nome);
            holder.txtAvaliacao.setText(String.format("%.1f", prestador.mediaAvaliacoes));
            holder.txtTotalAvaliacoes.setText("(" + prestador.totalAvaliacoes + ")");
            holder.txtServicos.setText("Serviços: " + prestador.servicos);
            holder.txtDistancia.setText(prestador.distancia.isEmpty() ? "N/D" : prestador.distancia);
            
            holder.btnContratar.setOnClickListener(v -> {
                new AlertDialog.Builder(BuscarPrestadoresActivity.this)
                    .setTitle("Contratar Prestador")
                    .setMessage("Deseja contratar " + prestador.nome + " diretamente?")
                    .setPositiveButton("Contratar", (d, w) -> {
                        new ContratarDiretoTask().execute(prestador.id);
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
            });
        }

        @Override
        public int getItemCount() {
            return prestadores.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtNome, txtAvaliacao, txtTotalAvaliacoes, txtServicos, txtDistancia;
            MaterialButton btnContratar;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtNome = itemView.findViewById(R.id.txtNomePrestador);
                txtAvaliacao = itemView.findViewById(R.id.txtAvaliacaoPrestador);
                txtTotalAvaliacoes = itemView.findViewById(R.id.txtTotalAvaliacoes);
                txtServicos = itemView.findViewById(R.id.txtServicosPrestador);
                txtDistancia = itemView.findViewById(R.id.txtDistanciaPrestador);
                btnContratar = itemView.findViewById(R.id.btnContratar);
            }
        }
    }
}

