package com.freeflex.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class DashboardActivity extends AppCompatActivity {

    private TextView txtWelcome, txtUserType;
    private TextView lblCard1, txtCard1Value;
    private TextView lblCard2, txtCard2Value;
    
    // Botões Prestador
    private Button btnPerfilPrestador, btnMinhasAtividades, btnBuscarServicos, btnMinhasPropostas, btnAvaliacoesRecebidas;
    // Botões Empresa
    private Button btnCriarDemanda, btnMinhasDemandasEmpresa, btnVerPropostasEmpresa, btnBuscarPrestadores, btnPerfilEmpresa;
    // Comum
    private ImageButton btnLogout;
    
    private String userId, userType;
    
    // URL Base para APIs e Autologin - Verifique se está acessível do dispositivo
    private static final String BASE_URL = "https://freeflex.com.br/"; 
    private static final String API_DASHBOARD_URL = BASE_URL + "api_dashboard_data.php"; 

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");
        userType = prefs.getString("tipo", "");
        String userName = prefs.getString("nome", "Usuário");

        txtWelcome = findViewById(R.id.txtWelcome);
        txtUserType = findViewById(R.id.txtUserType);
        lblCard1 = findViewById(R.id.lblCard1);
        txtCard1Value = findViewById(R.id.txtCard1Value);
        lblCard2 = findViewById(R.id.lblCard2);
        txtCard2Value = findViewById(R.id.txtCard2Value);
        
        // Prestador Mapeamento
        btnPerfilPrestador = findViewById(R.id.btnPerfilPrestador);
        btnMinhasAtividades = findViewById(R.id.btnMinhasAtividades);
        btnBuscarServicos = findViewById(R.id.btnBuscarServicos);
        btnMinhasPropostas = findViewById(R.id.btnMinhasPropostas);
        btnAvaliacoesRecebidas = findViewById(R.id.btnAvaliacoesRecebidas);
        
        // Empresa Mapeamento
        btnCriarDemanda = findViewById(R.id.btnCriarDemanda);
        btnMinhasDemandasEmpresa = findViewById(R.id.btnMinhasDemandasEmpresa);
        btnVerPropostasEmpresa = findViewById(R.id.btnVerPropostasEmpresa);
        btnBuscarPrestadores = findViewById(R.id.btnBuscarPrestadores);
        btnPerfilEmpresa = findViewById(R.id.btnPerfilEmpresa);
        
        btnLogout = findViewById(R.id.btnLogout);

        txtWelcome.setText("Olá, " + userName);
        if (userType != null && userType.length() > 0) {
            txtUserType.setText(userType.substring(0, 1).toUpperCase() + userType.substring(1));
        } else {
            txtUserType.setText("Painel");
        }

        // --- Configuração de Visibilidade por Tipo de Usuário ---
        if ("empresa".equals(userType)) {
            // Dashboard Labels
            lblCard1.setText("Serviços Agendados");
            lblCard2.setText("Demandas Abertas");
            
            // Botões Empresa: VISÍVEIS
            btnCriarDemanda.setVisibility(View.VISIBLE);
            btnMinhasDemandasEmpresa.setVisibility(View.VISIBLE);
            btnVerPropostasEmpresa.setVisibility(View.VISIBLE);
            btnBuscarPrestadores.setVisibility(View.VISIBLE);
            btnPerfilEmpresa.setVisibility(View.VISIBLE);
            findViewById(R.id.layoutEmpresaExtra).setVisibility(View.VISIBLE);
            
            // Botões Prestador: OCULTOS
            btnPerfilPrestador.setVisibility(View.GONE);
            btnMinhasAtividades.setVisibility(View.GONE);
            btnBuscarServicos.setVisibility(View.GONE);
            btnMinhasPropostas.setVisibility(View.GONE);
            btnAvaliacoesRecebidas.setVisibility(View.GONE);
            
        } else {
            // Prestador (Padrão)
            lblCard1.setText("Serviços Agendados");
            lblCard2.setText("Propostas Enviadas");
            
            // Botões Prestador: VISÍVEIS
            btnPerfilPrestador.setVisibility(View.VISIBLE);
            btnMinhasAtividades.setVisibility(View.VISIBLE);
            btnBuscarServicos.setVisibility(View.VISIBLE);
            btnMinhasPropostas.setVisibility(View.VISIBLE);
            btnAvaliacoesRecebidas.setVisibility(View.VISIBLE);
            
            // Botões Empresa: OCULTOS
            btnCriarDemanda.setVisibility(View.GONE);
            btnMinhasDemandasEmpresa.setVisibility(View.GONE);
            btnVerPropostasEmpresa.setVisibility(View.GONE);
            btnBuscarPrestadores.setVisibility(View.GONE);
            btnPerfilEmpresa.setVisibility(View.GONE);
            findViewById(R.id.layoutEmpresaExtra).setVisibility(View.GONE);
        }

        // Carregar dados da API
        if (!userId.isEmpty()) {
            new DashboardTask().execute(userId, userType);
        }

        // --- PREPARA URL DE AUTOLOGIN ---
        // Ex: https://freeflex.com.br/autologin.php?id=123&tipo=prestador&redirect=
        String autoLoginBase = BASE_URL + "autologin.php?id=" + userId + "&tipo=" + userType + "&redirect=";

        // --- AÇÕES PRESTADOR ---
        
        // 1. Meu Perfil (TELA NATIVA)
        btnPerfilPrestador.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, PerfilActivity.class);
            startActivity(intent);
        });

        // 2. Minhas Atividades (TELA NATIVA)
        btnMinhasAtividades.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, MinhasAtividadesActivity.class);
            startActivity(intent);
        });

        // 3. Buscar Serviços (WebView - mantido para filtros complexos)
        btnBuscarServicos.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, WebViewActivity.class);
            intent.putExtra("url", autoLoginBase + "buscar_servicos_prestador.php");
            intent.putExtra("titulo", "Buscar Serviços");
            startActivity(intent);
        });

        // 4. Minhas Propostas (TELA NATIVA com filtros)
        btnMinhasPropostas.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, PropostasActivity.class);
            startActivity(intent);
        });

        // 5. Avaliações Recebidas (TELA NATIVA com estrelas)
        btnAvaliacoesRecebidas.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, AvaliacoesActivity.class);
            startActivity(intent);
        });


        // --- AÇÕES EMPRESA ---
        
        btnCriarDemanda.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, CriarDemandaActivity.class);
            startActivity(intent);
        });

        btnMinhasDemandasEmpresa.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, MinhasDemandasActivity.class);
            startActivity(intent);
        });

        btnVerPropostasEmpresa.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, VerPropostasActivity.class);
            startActivity(intent);
        });

        btnBuscarPrestadores.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, BuscarPrestadoresActivity.class);
            startActivity(intent);
        });

        btnPerfilEmpresa.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, PerfilEmpresaActivity.class);
            startActivity(intent);
        });


        // --- COMUM ---
        btnLogout.setOnClickListener(v -> {
            SharedPreferences.Editor editor = prefs.edit();
            editor.clear();
            editor.apply();
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userId != null && !userId.isEmpty()) {
            new DashboardTask().execute(userId, userType);
        }
    }

    private class DashboardTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... params) {
            String id = params[0];
            String tipo = params[1];
            String result = "";
            try {
                URL url = new URL(API_DASHBOARD_URL + "?user_id=" + id + "&tipo=" + tipo);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    String line;
                    StringBuilder sb = new StringBuilder();
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();
                    result = sb.toString();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return result;
        }

        @Override
        protected void onPostExecute(String result) {
            if (result == null || result.isEmpty()) return;
            
            try {
                JSONObject json = new JSONObject(result);
                if (json.has("error")) return;

                if ("empresa".equals(userType)) {
                    if (json.has("servicos_agendados")) txtCard1Value.setText(json.getString("servicos_agendados"));
                    if (json.has("demandas_abertas")) txtCard2Value.setText(json.getString("demandas_abertas"));
                } else {
                    if (json.has("servicos_agendados")) txtCard1Value.setText(json.getString("servicos_agendados"));
                    if (json.has("propostas_enviadas")) txtCard2Value.setText(json.getString("propostas_enviadas"));
                }
            } catch (Exception e) {
                // Erro silencioso
            }
        }
    }
}