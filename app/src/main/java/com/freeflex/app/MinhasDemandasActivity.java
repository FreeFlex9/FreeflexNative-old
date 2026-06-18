package com.freeflex.app;

import android.content.Intent;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class MinhasDemandasActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_DEMANDAS_URL = BASE_URL + "api_empresa_demandas.php";

    private ImageView btnBack;
    private ProgressBar progressDemandas;
    private RecyclerView recyclerDemandas;
    private View emptyStateDemandas;
    private ChipGroup chipGroupFiltro;
    private Chip chipTodas, chipAbertas, chipAgendadas, chipConcluidas;
    
    private String userId;
    private List<Demanda> todasDemandas = new ArrayList<>();
    private List<Demanda> demandasFiltradas = new ArrayList<>();
    private DemandaAdapter adapter;
    private String filtroAtual = "todos";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minhas_demandas);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupRecycler();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarDemandasTask().execute();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackDemandas);
        progressDemandas = findViewById(R.id.progressDemandas);
        recyclerDemandas = findViewById(R.id.recyclerDemandas);
        emptyStateDemandas = findViewById(R.id.emptyStateDemandas);
        chipGroupFiltro = findViewById(R.id.chipGroupFiltroDemandas);
        chipTodas = findViewById(R.id.chipTodasDemandas);
        chipAbertas = findViewById(R.id.chipAbertas);
        chipAgendadas = findViewById(R.id.chipAgendadas);
        chipConcluidas = findViewById(R.id.chipConcluidas);
    }

    private void setupRecycler() {
        recyclerDemandas.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DemandaAdapter();
        recyclerDemandas.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        chipGroupFiltro.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipTodasDemandas)) {
                filtroAtual = "todos";
            } else if (checkedIds.contains(R.id.chipAbertas)) {
                filtroAtual = "aberta";
            } else if (checkedIds.contains(R.id.chipAgendadas)) {
                filtroAtual = "agendada";
            } else if (checkedIds.contains(R.id.chipConcluidas)) {
                filtroAtual = "concluida";
            }
            aplicarFiltro();
        });
    }

    private void aplicarFiltro() {
        demandasFiltradas.clear();
        
        for (Demanda d : todasDemandas) {
            boolean incluir = false;
            
            switch (filtroAtual) {
                case "todos":
                    incluir = true;
                    break;
                case "aberta":
                    incluir = d.status.equals("aberta") || 
                             d.status.equals("pendente_aprovacao_admin") ||
                             d.status.equals("pendente_aceite_prestador");
                    break;
                case "agendada":
                    incluir = d.status.equals("agendada") || 
                             d.status.equals("parcialmente_agendada");
                    break;
                case "concluida":
                    incluir = d.status.equals("concluida");
                    break;
            }
            
            if (incluir) {
                demandasFiltradas.add(d);
            }
        }
        
        emptyStateDemandas.setVisibility(demandasFiltradas.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerDemandas.setVisibility(demandasFiltradas.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private class CarregarDemandasTask extends AsyncTask<Void, Void, String> {
        @Override
        protected void onPreExecute() {
            progressDemandas.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(Void... voids) {
            try {
                URL url = new URL(API_DEMANDAS_URL + "?user_id=" + userId);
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
            progressDemandas.setVisibility(View.GONE);
            
            if (result == null) {
                emptyStateDemandas.setVisibility(View.VISIBLE);
                return;
            }
            
            try {
                JSONObject json = new JSONObject(result);
                if (!json.getString("status").equals("success")) {
                    emptyStateDemandas.setVisibility(View.VISIBLE);
                    return;
                }
                
                todasDemandas.clear();
                JSONArray data = json.getJSONArray("data");
                
                for (int i = 0; i < data.length(); i++) {
                    JSONObject obj = data.getJSONObject(i);
                    todasDemandas.add(new Demanda(
                        obj.getInt("id"),
                        obj.getString("titulo"),
                        obj.getString("status_texto"),
                        obj.getString("data"),
                        obj.optString("hora_inicio", ""),
                        obj.getInt("quantidade_confirmada"),
                        obj.getInt("quantidade_necessaria"),
                        obj.optInt("total_propostas", 0)
                    ));
                }
                
                aplicarFiltro();
                
            } catch (Exception e) {
                e.printStackTrace();
                emptyStateDemandas.setVisibility(View.VISIBLE);
            }
        }
    }

    // Modelo
    private static class Demanda {
        int id;
        String servico;
        String status;
        String data;
        String horaInicio;
        int quantidadeConfirmada;
        int quantidadeNecessaria;
        int totalPropostas;

        Demanda(int id, String servico, String status, String data, String horaInicio,
                int quantidadeConfirmada, int quantidadeNecessaria, int totalPropostas) {
            this.id = id;
            this.servico = servico;
            this.status = status;
            this.data = data;
            this.horaInicio = horaInicio;
            this.quantidadeConfirmada = quantidadeConfirmada;
            this.quantidadeNecessaria = quantidadeNecessaria;
            this.totalPropostas = totalPropostas;
        }
    }

    // Adapter
    private class DemandaAdapter extends RecyclerView.Adapter<DemandaAdapter.ViewHolder> {
        
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_demanda, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Demanda demanda = demandasFiltradas.get(position);
            
            holder.txtServico.setText(demanda.servico);
            holder.txtStatus.setText(formatarStatus(demanda.status));
            holder.txtStatus.setBackgroundResource(getStatusBackground(demanda.status));
            
            String dataHora = demanda.data + (demanda.horaInicio.isEmpty() ? "" : " - " + demanda.horaInicio.substring(0, 5));
            holder.txtDataHora.setText(dataHora);
            
            holder.txtVagas.setText(demanda.quantidadeConfirmada + "/" + demanda.quantidadeNecessaria);
            holder.txtPropostas.setText(demanda.totalPropostas + " proposta" + (demanda.totalPropostas != 1 ? "s" : ""));
            
            holder.itemView.setOnClickListener(v -> {
                // Abre tela de propostas para esta demanda
                Intent intent = new Intent(MinhasDemandasActivity.this, VerPropostasActivity.class);
                intent.putExtra("demanda_id", demanda.id);
                startActivity(intent);
            });
        }
        
        private String formatarStatus(String status) {
            switch (status) {
                case "aberta": return "Aberta";
                case "agendada": return "Agendada";
                case "parcialmente_agendada": return "Parcial";
                case "concluida": return "Concluída";
                case "cancelada": return "Cancelada";
                case "pendente_aprovacao_admin": return "Aguard. Admin";
                case "pendente_aceite_prestador": return "Aguard. Prestador";
                default: return status;
            }
        }
        
        private int getStatusBackground(String status) {
            switch (status) {
                case "agendada":
                case "concluida": return R.drawable.bg_status_approved;
                case "cancelada": return R.drawable.bg_status_rejected;
                default: return R.drawable.bg_status_pending;
            }
        }

        @Override
        public int getItemCount() {
            return demandasFiltradas.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtServico, txtStatus, txtDataHora, txtVagas, txtPropostas;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                txtServico = itemView.findViewById(R.id.txtServicoDemanda);
                txtStatus = itemView.findViewById(R.id.txtStatusDemanda);
                txtDataHora = itemView.findViewById(R.id.txtDataHoraDemanda);
                txtVagas = itemView.findViewById(R.id.txtVagasDemanda);
                txtPropostas = itemView.findViewById(R.id.txtPropostasDemanda);
            }
        }
    }
}
