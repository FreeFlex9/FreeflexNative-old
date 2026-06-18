package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class PropostasActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_PROPOSTAS_URL = BASE_URL + "api_prestador_propostas.php";

    private ImageView btnBack;
    private ProgressBar progressPropostas;
    private RecyclerView recyclerPropostas;
    private View emptyStatePropostas;
    private ChipGroup chipGroupFiltro;
    private Chip chipTodos, chipPendentes, chipAceitas, chipRecebidas;
    
    private String userId;
    private List<Proposta> todasPropostas = new ArrayList<>();
    private List<Proposta> propostasFiltradas = new ArrayList<>();
    private PropostaAdapter adapter;
    private String filtroAtual = "todos";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_propostas);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarPropostasTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackPropostas);
        progressPropostas = findViewById(R.id.progressPropostas);
        recyclerPropostas = findViewById(R.id.recyclerPropostas);
        emptyStatePropostas = findViewById(R.id.emptyStatePropostas);
        chipGroupFiltro = findViewById(R.id.chipGroupFiltro);
        chipTodos = findViewById(R.id.chipTodos);
        chipPendentes = findViewById(R.id.chipPendentes);
        chipAceitas = findViewById(R.id.chipAceitas);
        chipRecebidas = findViewById(R.id.chipRecebidas);
    }

    private void setupRecycler() {
        recyclerPropostas.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PropostaAdapter();
        recyclerPropostas.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        chipGroupFiltro.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipTodos)) {
                filtroAtual = "todos";
            } else if (checkedIds.contains(R.id.chipPendentes)) {
                filtroAtual = "pendentes";
            } else if (checkedIds.contains(R.id.chipAceitas)) {
                filtroAtual = "aceitas";
            } else if (checkedIds.contains(R.id.chipRecebidas)) {
                filtroAtual = "recebidas";
            }
            aplicarFiltro();
        });
    }

    private void aplicarFiltro() {
        propostasFiltradas.clear();
        
        for (Proposta p : todasPropostas) {
            boolean incluir = false;
            
            switch (filtroAtual) {
                case "todos":
                    incluir = true;
                    break;
                case "pendentes":
                    incluir = p.status.contains("pendente");
                    break;
                case "aceitas":
                    incluir = p.status.equals("aceita");
                    break;
                case "recebidas":
                    incluir = p.origem.equals("recebida");
                    break;
            }
            
            if (incluir) {
                propostasFiltradas.add(p);
            }
        }
        
        emptyStatePropostas.setVisibility(propostasFiltradas.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerPropostas.setVisibility(propostasFiltradas.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private class CarregarPropostasTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            progressPropostas.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(API_PROPOSTAS_URL + "?user_id=" + userId);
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
                
                todasPropostas.clear();
                JSONArray data = json.getJSONArray("data");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    todasPropostas.add(new Proposta(
                        obj.getInt("id"),
                        obj.getString("titulo"),
                        obj.getString("subtitulo"),
                        obj.getString("data_hora"),
                        obj.optString("valor", "R$ 0,00"),
                        obj.optString("status", "pendente"),
                        obj.optString("origem", "enviada"),
                        obj.optString("distancia", "")
                    ));
                }
                
                aplicarFiltro();
                
            } catch (Exception e) {
                e.printStackTrace();
                emptyStatePropostas.setVisibility(View.VISIBLE);
            }
        }
    }

    private class ResponderPropostaTask extends AsyncTask<String, Void, Boolean> {
        private String acao;
        
        ResponderPropostaTask(String acao) {
            this.acao = acao;
        }
        
        @Override
        protected Boolean doInBackground(String... params) {
            try {
                URL url = new URL(BASE_URL + "responder_proposta_direta.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "proposta_id=" + params[0] + "&acao=" + acao;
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
                Toast.makeText(PropostasActivity.this, msg, Toast.LENGTH_SHORT).show();
                new CarregarPropostasTask().execute();
            } else {
                Toast.makeText(PropostasActivity.this, "Erro ao processar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Modelo
    private static class Proposta {
        int id;
        String servico;
        String empresa;
        String dataHora;
        String valor;
        String status;
        String origem;
        String distancia;

        Proposta(int id, String servico, String empresa, String dataHora, String valor, 
                 String status, String origem, String distancia) {
            this.id = id;
            this.servico = servico;
            this.empresa = empresa;
            this.dataHora = dataHora;
            this.valor = valor;
            this.status = status;
            this.origem = origem;
            this.distancia = distancia;
        }
    }

    // Adapter
    private class PropostaAdapter extends RecyclerView.Adapter<PropostaAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_proposta_detalhada, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Proposta proposta = propostasFiltradas.get(position);
            
            holder.txtServico.setText(proposta.servico);
            holder.txtEmpresa.setText(proposta.empresa);
            holder.txtDataHora.setText(proposta.dataHora);
            holder.txtValor.setText(proposta.valor);
            holder.txtDistancia.setText(proposta.distancia.isEmpty() ? "N/D" : proposta.distancia);
            
            // Origem
            boolean isRecebida = proposta.origem.equals("recebida");
            holder.txtOrigem.setText(isRecebida ? "Recebida" : "Enviada");
            holder.badgeOrigem.setBackgroundResource(isRecebida ? 
                R.drawable.bg_badge_recebida : R.drawable.bg_badge_enviada);
            holder.iconOrigem.setColorFilter(getResources().getColor(
                isRecebida ? R.color.info : R.color.primary, null));
            holder.txtOrigem.setTextColor(getResources().getColor(
                isRecebida ? R.color.info : R.color.primary, null));
            
            // Status
            holder.txtStatus.setText(formatarStatus(proposta.status));
            holder.txtStatus.setBackgroundResource(getStatusBackground(proposta.status));
            
            // Ações (apenas para propostas recebidas pendentes)
            boolean mostrarAcoes = isRecebida && proposta.status.equals("pendente_aceite_prestador");
            holder.layoutAcoes.setVisibility(mostrarAcoes ? View.VISIBLE : View.GONE);
            
            if (mostrarAcoes) {
                holder.btnAceitar.setOnClickListener(v -> {
                    new AlertDialog.Builder(PropostasActivity.this)
                        .setTitle("Aceitar Proposta")
                        .setMessage("Deseja aceitar esta solicitação?")
                        .setPositiveButton("Aceitar", (d, w) -> {
                            new ResponderPropostaTask("aceitar").execute(String.valueOf(proposta.id));
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
                
                holder.btnRejeitar.setOnClickListener(v -> {
                    new AlertDialog.Builder(PropostasActivity.this)
                        .setTitle("Rejeitar Proposta")
                        .setMessage("Deseja rejeitar esta solicitação?")
                        .setPositiveButton("Rejeitar", (d, w) -> {
                            new ResponderPropostaTask("rejeitar").execute(String.valueOf(proposta.id));
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
                });
            }
        }
        
        private String formatarStatus(String status) {
            switch (status) {
                case "pendente": return "Aguardando";
                case "pendente_aceite_prestador": return "Seu Aceite";
                case "aceita": return "Agendado";
                case "rejeitada": return "Rejeitada";
                case "pendente_aprovacao_admin": return "Aguard. Admin";
                default: return status;
            }
        }
        
        private int getStatusBackground(String status) {
            switch (status) {
                case "aceita": return R.drawable.bg_status_approved;
                case "rejeitada": 
                case "rejeitada_prestador":
                case "rejeitada_admin": return R.drawable.bg_status_rejected;
                default: return R.drawable.bg_status_pending;
            }
        }

        @Override
        public int getItemCount() {
            return propostasFiltradas.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtServico, txtEmpresa, txtDataHora, txtValor, txtDistancia;
            TextView txtOrigem, txtStatus;
            LinearLayout badgeOrigem, layoutAcoes;
            ImageView iconOrigem;
            MaterialButton btnAceitar, btnRejeitar;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtServico = itemView.findViewById(R.id.txtServicoNome);
                txtEmpresa = itemView.findViewById(R.id.txtEmpresaNome);
                txtDataHora = itemView.findViewById(R.id.txtDataHora);
                txtValor = itemView.findViewById(R.id.txtValorProposta);
                txtDistancia = itemView.findViewById(R.id.txtDistancia);
                txtOrigem = itemView.findViewById(R.id.txtOrigem);
                txtStatus = itemView.findViewById(R.id.txtStatusProposta);
                badgeOrigem = itemView.findViewById(R.id.badgeOrigem);
                iconOrigem = itemView.findViewById(R.id.iconOrigem);
                layoutAcoes = itemView.findViewById(R.id.layoutAcoes);
                btnAceitar = itemView.findViewById(R.id.btnAceitar);
                btnRejeitar = itemView.findViewById(R.id.btnRejeitar);
            }
        }
    }
}



