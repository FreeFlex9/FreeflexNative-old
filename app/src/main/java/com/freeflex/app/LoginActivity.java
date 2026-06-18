package com.freeflex.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class LoginActivity extends AppCompatActivity {

    private EditText editLogin, editSenha;
    private Button btnLogin;
    private MaterialButton btnCadastroPrestador;
    private MaterialButton btnCadastroEmpresa;
    private ProgressBar progressBar;
    private TextView txtEsqueceuSenha;
    
    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_URL = BASE_URL + "api_auth.php"; 

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Verifica se já está logado
        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        if (prefs.contains("user_id")) {
            abrirDashboard();
            return;
        }

        setContentView(R.layout.activity_login);

        editLogin = findViewById(R.id.editLogin);
        editSenha = findViewById(R.id.editSenha);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
        txtEsqueceuSenha = findViewById(R.id.txtEsqueceuSenha);
        
        // Carregar logo
        ImageView logoView = findViewById(R.id.logoLogin);
        if (logoView != null) {
            ImageLoader.loadLogo(logoView);
        }

        btnLogin.setOnClickListener(v -> {
            String login = editLogin.getText().toString().trim();
            String senha = editSenha.getText().toString();

            if (!login.isEmpty() && !senha.isEmpty()) {
                new LoginTask().execute(login, senha);
            } else {
                Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
            }
        });

        btnCadastroPrestador = findViewById(R.id.btnCadastroPrestador);
        btnCadastroPrestador.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(BASE_URL + "cadastro_prestador.php"));
            startActivity(browserIntent);
        });

        btnCadastroEmpresa = findViewById(R.id.btnCadastroEmpresa);
        btnCadastroEmpresa.setOnClickListener(v -> {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(BASE_URL + "cadastro_empresa.php"));
            startActivity(browserIntent);
        });

        if (txtEsqueceuSenha != null) {
            txtEsqueceuSenha.setOnClickListener(v -> {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(BASE_URL + "esqueci_senha.php?tipo=prestador"));
                startActivity(browserIntent);
            });
        }
    }

    private void abrirDashboard() {
        Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
        startActivity(intent);
        finish();
    }

    private class LoginTask extends AsyncTask<String, Void, String> {
        private static final String TAG = "LoginTask";
        private int httpResponseCode = 0;
        private String errorMessage = "";

        @Override
        protected void onPreExecute() {
            Log.d(TAG, "Iniciando processo de login");
            progressBar.setVisibility(View.VISIBLE);
            btnLogin.setEnabled(false);
        }

        @Override
        protected String doInBackground(String... params) {
            String login = params[0];
            String senha = params[1];
            String result = "";

            Log.d(TAG, "Tentando login: " + login);

            try {
                URL url = new URL(API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);

                JSONObject jsonParam = new JSONObject();
                jsonParam.put("login", login);
                jsonParam.put("senha", senha);

                Log.d(TAG, "Enviando requisição para: " + API_URL);

                try(OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonParam.toString().getBytes("utf-8");
                    os.write(input, 0, input.length);
                    Log.d(TAG, "Dados enviados: " + jsonParam.toString().replace("\"senha\":\"" + senha + "\"", "\"senha\":\"***\""));
                }

                httpResponseCode = conn.getResponseCode();
                Log.d(TAG, "Código de resposta HTTP: " + httpResponseCode);

                if (httpResponseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    String line;
                    StringBuilder sb = new StringBuilder();
                    while ((line = in.readLine()) != null) {
                        sb.append(line);
                    }
                    in.close();
                    result = sb.toString();
                    Log.d(TAG, "Resposta recebida: " + result);
                } else {
                    // Tentar ler mensagem de erro do servidor
                    try {
                        BufferedReader errorReader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                        StringBuilder errorSb = new StringBuilder();
                        String errorLine;
                        while ((errorLine = errorReader.readLine()) != null) {
                            errorSb.append(errorLine);
                        }
                        errorReader.close();
                        result = errorSb.toString();
                        Log.e(TAG, "Erro HTTP " + httpResponseCode + ": " + result);
                    } catch (Exception e) {
                        errorMessage = "Erro HTTP " + httpResponseCode;
                        Log.e(TAG, "Erro ao ler resposta de erro: " + e.getMessage(), e);
                        result = "{\"status\":\"error\",\"message\":\"" + errorMessage + "\"}";
                    }
                }
            } catch (java.net.SocketTimeoutException e) {
                errorMessage = "Tempo de conexão esgotado. Verifique sua internet.";
                Log.e(TAG, "Timeout na conexão: " + e.getMessage(), e);
                result = "{\"status\":\"error\",\"message\":\"" + errorMessage + "\"}";
            } catch (java.net.UnknownHostException e) {
                errorMessage = "Não foi possível conectar ao servidor. Verifique sua internet.";
                Log.e(TAG, "Host desconhecido: " + e.getMessage(), e);
                result = "{\"status\":\"error\",\"message\":\"" + errorMessage + "\"}";
            } catch (Exception e) {
                errorMessage = "Erro de conexão: " + e.getMessage();
                Log.e(TAG, "Exceção durante login: " + e.getMessage(), e);
                result = "{\"status\":\"error\",\"message\":\"" + errorMessage + "\"}";
            }
            return result;
        }

        @Override
        protected void onPostExecute(String result) {
            progressBar.setVisibility(View.GONE);
            btnLogin.setEnabled(true);

            if (result == null || result.isEmpty()) {
                Log.e(TAG, "Resposta vazia do servidor");
                Toast.makeText(LoginActivity.this, "Erro: Sem resposta do servidor. Verifique sua conexão.", Toast.LENGTH_LONG).show();
                return;
            }

            try {
                Log.d(TAG, "Processando resposta: " + result);
                JSONObject json = new JSONObject(result);
                
                if (json.has("status") && json.getString("status").equals("success")) {
                    Log.d(TAG, "Login bem-sucedido");
                    // Salvar Login Localmente
                    SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
                    SharedPreferences.Editor editor = prefs.edit();
                    editor.putString("user_id", json.getString("user_id"));
                    editor.putString("nome", json.getString("nome"));
                    editor.putString("tipo", json.getString("tipo"));
                    if (json.has("ativo")) {
                        editor.putInt("ativo", json.getInt("ativo"));
                    }
                    editor.apply();
                    Log.d(TAG, "Dados salvos localmente - User ID: " + json.getString("user_id"));

                    abrirDashboard();
                } else {
                    String msg = json.has("message") ? json.getString("message") : "Erro no login";
                    Log.e(TAG, "Erro no login: " + msg);
                    Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
                }
            } catch (org.json.JSONException e) {
                Log.e(TAG, "Erro ao parsear JSON: " + e.getMessage(), e);
                Log.e(TAG, "Resposta recebida: " + result);
                // Se não for JSON válido, mostrar resposta bruta para debug
                String errorMsg = "Erro na resposta do servidor";
                if (result.length() > 0) {
                    errorMsg += ": " + result.substring(0, Math.min(200, result.length()));
                }
                Toast.makeText(LoginActivity.this, errorMsg, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Log.e(TAG, "Erro inesperado: " + e.getMessage(), e);
                Toast.makeText(LoginActivity.this, "Erro inesperado: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }
}
