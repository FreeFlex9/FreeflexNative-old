package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VerPropostasActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_PROPOSTAS_EMPRESA_URL = BASE_URL + "api_empresa_propostas.php";
    private static final String API_ACEITAR_PROPOSTA_URL = BASE_URL + "aceitar_proposta.php";
    private static final String API_REJEITAR_PROPOSTA_URL = BASE_URL + "rejeitar_proposta.php";

    private ImageView btnBack;
    private ProgressBar progressPropostas;
    private RecyclerView recyclerPropostas;
    private View emptyStatePropostas;
    private Spinner spinnerDemanda;
    
    private String userId;
    private int demandaIdSelecionada = 0;
    private List<PropostaEmpresa> propostas = new ArrayList<>();
    private Map<Integer, String> demandasMap = new HashMap<>();
    private PropostaEmpresaAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ver_propostas);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");
        
        demandaIdSelecionada = getIntent().getIntExtra("demanda_id", 0);

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarDemandasTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackPropostasEmpresa);
        progressPropostas = findViewById(R.id.progressPropostasEmpresa);
        recyclerPropostas = findViewById(R.id.recyclerPropostasEmpresa);
        emptyStatePropostas = findViewById(R.id.emptyStatePropostasEmpresa);
        spinnerDemanda = findViewById(R.id.spinnerDemanda);
    }

    private void setupRecycler() {
        recyclerPropostas.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PropostaEmpresaAdapter();
        recyclerPropostas.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
    }

    private void carregarPropostas(int demandaId) {
        if (demandaId > 0) {
            new CarregarPropostasTask().execute(demandaId);
        }
    }

    private class CarregarDemandasTask extends AsyncTask<Void, Void, String> {
        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(BASE_URL + "api_empresa_demandas.php?user_id=" + userId);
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
                
                demandasMap.clear();
                JSONArray data = json.getJSONArray("data");
                List<String> spinnerItems = new ArrayList<>();
                spinnerItems.add("Todas as Demandas");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    int id = obj.getInt("id");
                    String nome = obj.getString("titulo");
                    demandasMap.put(id, nome);
                    spinnerItems.add(nome);
                }
                
                ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(VerPropostasActivity.this,
                    android.R.layout.simple_spinner_item, spinnerItems);
                spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerDemanda.setAdapter(spinnerAdapter);
                
                if (demandaIdSelecionada > 0 && demandasMap.containsKey(demandaIdSelecionada)) {
                    int pos = demandasMap.keySet().stream().mapToInt(k -> k).sorted()
                        .boxed().toList().indexOf(demandaIdSelecionada) + 1;
                    spinnerDemanda.setSelection(pos);
                }
                
                spinnerDemanda.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                        if (position == 0) {
                            demandaIdSelecionada = 0;
                        } else {
                            demandaIdSelecionada = (int) demandasMap.keySet().toArray()[position - 1];
                        }
                        carregarPropostas(demandaIdSelecionada);
                    }

                    @Override
                    public void onNothingSelected(android.widget.AdapterView<?> parent) {}
                });
                
                if (demandaIdSelecionada > 0) {
                    carregarPropostas(demandaIdSelecionada);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private class CarregarPropostasTask extends AsyncTask<Integer, Void, String> {
        @Override
        protected void onPreExecute() {
            progressPropostas.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Integer... params) {
            int demandaId = params[0];
            try {
                URL url = new URL(API_PROPOSTAS_EMPRESA_URL + "?user_id=" + userId + "&demanda_id=" + demandaId);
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
            progressPropostas.setVisibility(View.GONE);
            
            if (result == null) {
                emptyStatePropostas.setVisibility(View.VISIBLE);
                return;
            }
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) {
                    emptyStatePropostas.setVisibility(View.VISIBLE);
                    return;
                }
                
                propostas.clear();
                JSONArray data = json.getJSONArray("data");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    propostas.add(new PropostaEmpresa(
                        obj.getInt("id"),
                        obj.getString("prestador"),
                        obj.optString("foto_url", ""),
                        obj.getString("valor"),
                        obj.optString("mensagem", ""),
                        obj.getString("status"),
                        obj.optString("avaliacao", "-")
                    ));
                }
                
                emptyStatePropostas.setVisibility(propostas.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerPropostas.setVisibility(propostas.isEmpty() ? View.GONE : View.VISIBLE);
                adapter.notifyDataSetChanged();
                
            } catch (Exception e) {
                e.printStackTrace();
                emptyStatePropostas.setVisibility(View.VISIBLE);
            }
        }
    }

    private class ResponderPropostaTask extends AsyncTask<String, Void, Boolean> {
        private String acao;
        private int propostaId;
        
        ResponderPropostaTask(String acao, int propostaId) {
            this.acao = acao;
            this.propostaId = propostaId;
        }
        
        @Override
        protected Boolean doInBackground(String... params) {
            try {
                String urlStr = acao.equals("aceitar") ? API_ACEITAR_PROPOSTA_URL : API_REJEITAR_PROPOSTA_URL;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "proposta_id=" + propostaId;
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
                String msg = acao.equals("aceitar") ? "Proposta aceita!" : "Proposta rejeitada";
                Toast.makeText(VerPropostasActivity.this, msg, Toast.LENGTH_SHORT).show();
                carregarPropostas(demandaIdSelecionada);
            } else {
                Toast.makeText(VerPropostasActivity.this, "Erro ao processar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Modelo
    private static class PropostaEmpresa {
        int id;
        String prestadorNome;
        String fotoUrl;
        String valor;
        String mensagem;
        String status;
        String avaliacao;

        PropostaEmpresa(int id, String prestadorNome, String fotoUrl, String valor, 
                       String mensagem, String status, String avaliacao) {
            this.id = id;
            this.prestadorNome = prestadorNome;
            this.fotoUrl = fotoUrl;
            this.valor = valor;
            this.mensagem = mensagem;
            this.status = status;
            this.avaliacao = avaliacao;
        }
    }

    // Adapter
    private class PropostaEmpresaAdapter extends RecyclerView.Adapter<PropostaEmpresaAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_proposta_empresa, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PropostaEmpresa proposta = propostas.get(position);
            
            holder.txtPrestador.setText(proposta.prestadorNome);
            holder.txtAvaliacao.setText(proposta.avaliacao);
            holder.txtValor.setText(proposta.valor);
            holder.txtStatus.setText(formatarStatus(proposta.status));
            holder.txtStatus.setBackgroundResource(getStatusBackground(proposta.status));
            
            // Ações (apenas para propostas pendentes)
            boolean mostrarAcoes = proposta.status.equalsIgnoreCase("pendente");
            holder.layoutAcoes.setVisibility(mostrarAcoes ? View.VISIBLE : View.GONE);
            
            if (mostrarAcoes) {
                holder.btnAceitar.setOnClickListener(v -> {
                    new AlertDialog.Builder(VerPropostasActivity.this)
                        .setTitle("Aceitar Proposta")
                        .setMessage("Deseja aceitar a proposta de " + proposta.prestadorNome + "?")
                        .setPositiveButton("Aceitar", (d, w) -> {
                            new ResponderPropostaTask("aceitar", proposta.id).execute();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
                
                holder.btnRejeitar.setOnClickListener(v -> {
                    new AlertDialog.Builder(VerPropostasActivity.this)
                        .setTitle("Rejeitar Proposta")
                        .setMessage("Deseja rejeitar a proposta de " + proposta.prestadorNome + "?")
                        .setPositiveButton("Rejeitar", (d, w) -> {
                            new ResponderPropostaTask("rejeitar", proposta.id).execute();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
            }
        }
        
        private String formatarStatus(String status) {
            switch (status.toLowerCase()) {
                case "pendente": return "Pendente";
                case "aceita": return "Aceita";
                case "rejeitada": return "Rejeitada";
                case "pendente_aprovacao_admin": return "Aguard. Admin";
                default: return status;
            }
        }
        
        private int getStatusBackground(String status) {
            switch (status.toLowerCase()) {
                case "aceita": return R.drawable.bg_status_approved;
                case "rejeitada": return R.drawable.bg_status_rejected;
                default: return R.drawable.bg_status_pending;
            }
        }

        @Override
        public int getItemCount() {
            return propostas.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtPrestador, txtAvaliacao, txtValor, txtStatus;
            LinearLayout layoutAcoes;
            MaterialButton btnAceitar, btnRejeitar;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtPrestador = itemView.findViewById(R.id.txtPrestadorNome);
                txtAvaliacao = itemView.findViewById(R.id.txtAvaliacaoPrestador);
                txtValor = itemView.findViewById(R.id.txtValorPropostaEmpresa);
                txtStatus = itemView.findViewById(R.id.txtStatusPropostaEmpresa);
                layoutAcoes = itemView.findViewById(R.id.layoutAcoesProposta);
                btnAceitar = itemView.findViewById(R.id.btnAceitarProposta);
                btnRejeitar = itemView.findViewById(R.id.btnRejeitarProposta);
            }
        }
    }
}