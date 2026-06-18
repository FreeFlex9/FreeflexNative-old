package com.freeflex.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class PerfilEmpresaActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_PERFIL_EMPRESA_URL = BASE_URL + "api_empresa_perfil.php";

    private ImageView btnBack;
    private MaterialButton btnEditarPerfil;
    private ProgressBar progressPerfil;
    
    // Views de dados
    private TextView txtNomeFantasia, txtRazaoSocial, txtCnpjEmpresa, txtInscricaoEmpresa;
    private TextView txtEmailEmpresa, txtTelefoneEmpresa;
    private TextView txtEnderecoEmpresa;
    
    private String userId, userType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil_empresa);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");
        userType = prefs.getString("tipo", "empresa");

        initViews();
        setupListeners();
        
        if (!userId.isEmpty()) {
            new CarregarPerfilTask().execute(userId);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recarregar dados ao voltar da edição
        if (!userId.isEmpty()) {
            new CarregarPerfilTask().execute(userId);
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackPerfilEmpresa);
        btnEditarPerfil = findViewById(R.id.btnEditarPerfilEmpresa);
        progressPerfil = findViewById(R.id.progressPerfilEmpresa);
        
        txtNomeFantasia = findViewById(R.id.txtNomeFantasia);
        txtRazaoSocial = findViewById(R.id.txtRazaoSocial);
        txtCnpjEmpresa = findViewById(R.id.txtCnpjEmpresa);
        txtInscricaoEmpresa = findViewById(R.id.txtInscricaoEmpresa);
        txtEmailEmpresa = findViewById(R.id.txtEmailEmpresa);
        txtTelefoneEmpresa = findViewById(R.id.txtTelefoneEmpresa);
        txtEnderecoEmpresa = findViewById(R.id.txtEnderecoEmpresa);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnEditarPerfil.setOnClickListener(v -> {
            // Abre WebView para edição completa
            String autoLoginUrl = BASE_URL + "autologin.php?id=" + userId + "&tipo=" + userType + "&redirect=perfil_empresa.php";
            Intent intent = new Intent(PerfilEmpresaActivity.this, WebViewActivity.class);
            intent.putExtra("url", autoLoginUrl);
            intent.putExtra("titulo", "Editar Perfil");
            startActivity(intent);
        });
    }

    private class CarregarPerfilTask extends AsyncTask<String, Void, String> {
        private static final String TAG = "CarregarPerfilEmpresaTask";
        
        @Override
        protected void onPreExecute() {
            Log.d(TAG, "Iniciando carregamento do perfil da empresa");
            progressPerfil.setVisibility(View.VISIBLE);
        }

        @Override
        protected String doInBackground(String... params) {
            String id = params[0];
            String result = "";
            try {
                String urlStr = API_PERFIL_EMPRESA_URL + "?user_id=" + id;
                Log.d(TAG, "Carregando perfil de: " + urlStr);
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                
                int responseCode = conn.getResponseCode();
                Log.d(TAG, "Código de resposta HTTP: " + responseCode);
                
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    String line;
                    StringBuilder sb = new StringBuilder();
                    while ((line = in.readLine()) != null) sb.append(line);
                    in.close();
                    result = sb.toString();
                    Log.d(TAG, "Resposta recebida: " + result);
                } else {
                    Log.e(TAG, "Erro HTTP " + responseCode);
                    try {
                        BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                        StringBuilder errorSb = new StringBuilder();
                        String errorLine;
                        while ((errorLine = errorReader.readLine()) != null) {
                            errorSb.append(errorLine);
                        }
                        errorReader.close();
                        result = errorSb.toString();
                        Log.e(TAG, "Erro do servidor: " + result);
                    } catch (Exception e) {
                        Log.e(TAG, "Erro ao ler resposta de erro: " + e.getMessage(), e);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Exceção ao carregar perfil: " + e.getMessage(), e);
                e.printStackTrace();
            }
            return result;
        }

        @Override
        protected void onPostExecute(String result) {
            progressPerfil.setVisibility(View.GONE);
            
            if (result == null || result.isEmpty()) {
                Log.e(TAG, "Resposta vazia do servidor");
                Toast.makeText(PerfilEmpresaActivity.this, "Erro ao carregar perfil. Tente novamente.", Toast.LENGTH_LONG).show();
                return;
            }
            
            try {
                Log.d(TAG, "Processando resposta: " + result);
                JSONObject json = new JSONObject(result);
                
                if (!json.getString("status").equals("success")) {
                    String errorMsg = json.has("message") ? json.getString("message") : "Erro ao carregar perfil";
                    Log.e(TAG, "Erro na API: " + errorMsg);
                    Toast.makeText(PerfilEmpresaActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    return;
                }
                
                JSONObject data = json.getJSONObject("data");
                Log.d(TAG, "Dados do perfil carregados com sucesso");
                
                // Preencher dados
                String nomeFantasia = data.optString("nome_fantasia", "");
                if (!nomeFantasia.isEmpty()) {
                    txtNomeFantasia.setText(nomeFantasia);
                } else {
                    txtNomeFantasia.setText("Nome não informado");
                }
                
                String razaoSocial = data.optString("razao_social", "");
                txtRazaoSocial.setText(razaoSocial.isEmpty() ? "" : razaoSocial);
                
                String cnpj = data.optString("cnpj", "");
                if (!cnpj.isEmpty()) {
                    // CNPJ já vem mascarado da API
                    txtCnpjEmpresa.setText(cnpj);
                } else {
                    txtCnpjEmpresa.setText("Não informado");
                }
                
                String inscricao = data.optString("inscricao_estadual", "");
                txtInscricaoEmpresa.setText(inscricao.isEmpty() ? "-" : inscricao);
                
                String email = data.optString("email", "");
                txtEmailEmpresa.setText(email.isEmpty() ? "-" : email);
                
                String telefone = data.optString("telefone", "");
                txtTelefoneEmpresa.setText(telefone.isEmpty() ? "-" : telefone);
                
                // Endereço
                String endereco = data.optString("endereco", "");
                String numero = data.optString("numero", "");
                String bairro = data.optString("bairro", "");
                String cidade = data.optString("cidade", "");
                String estado = data.optString("estado", "");
                String cep = data.optString("cep", "");
                
                StringBuilder enderecoCompleto = new StringBuilder();
                if (!endereco.isEmpty()) {
                    enderecoCompleto.append(endereco);
                    if (!numero.isEmpty()) {
                        enderecoCompleto.append(", ").append(numero);
                    }
                }
                if (!bairro.isEmpty()) {
                    if (enderecoCompleto.length() > 0) enderecoCompleto.append(" - ");
                    enderecoCompleto.append(bairro);
                }
                if (!cidade.isEmpty() || !estado.isEmpty()) {
                    if (enderecoCompleto.length() > 0) enderecoCompleto.append("\n");
                    enderecoCompleto.append(cidade);
                    if (!estado.isEmpty()) {
                        if (!cidade.isEmpty()) enderecoCompleto.append(" - ");
                        enderecoCompleto.append(estado);
                    }
                }
                if (!cep.isEmpty()) {
                    if (enderecoCompleto.length() > 0) enderecoCompleto.append(", CEP ");
                    enderecoCompleto.append(cep);
                }
                txtEnderecoEmpresa.setText(enderecoCompleto.length() > 0 ? enderecoCompleto.toString() : "Endereço não informado");
                
                // Carregar logo
                ImageView logoView = findViewById(R.id.imgLogoEmpresa);
                if (logoView != null) {
                    ImageLoader.loadLogo(logoView);
                }
                
            } catch (org.json.JSONException e) {
                Log.e(TAG, "Erro ao parsear JSON: " + e.getMessage(), e);
                Log.e(TAG, "Resposta recebida: " + result);
                Toast.makeText(PerfilEmpresaActivity.this, "Erro ao processar dados do perfil", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Log.e(TAG, "Erro inesperado: " + e.getMessage(), e);
                Toast.makeText(PerfilEmpresaActivity.this, "Erro ao carregar perfil: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
    
    private String formatarCNPJ(String cnpj) {
        if (cnpj == null || cnpj.length() != 14) return cnpj;
        return cnpj.substring(0, 2) + "." + cnpj.substring(2, 5) + "." + cnpj.substring(5, 8) + "/" + 
               cnpj.substring(8, 12) + "-" + cnpj.substring(12);
    }
}

