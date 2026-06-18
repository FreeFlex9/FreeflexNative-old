package com.freeflex.app;

import android.content.Intent;
import android.content.SharedPreferences;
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

public class PerfilActivity extends AppCompatActivity {

    private static final String TAG = "PerfilActivity";
    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_PERFIL_URL = BASE_URL + "api_prestador_perfil.php";

    private ImageView btnBack;
    private MaterialButton btnEditarPerfil;
    private ProgressBar progressPerfil;

    private TextView txtNomePerfil, txtCpfPerfil, txtStatusAprovacao;
    private TextView txtEmailPerfil, txtTelefonePerfil;
    private TextView txtEnderecoPerfil;
    private TextView txtInicioExpediente, txtFimExpediente;
    private TextView txtRgPerfil, txtCnhPerfil, txtMeiPerfil;

    private String userId, userType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");
        userType = prefs.getString("tipo", "prestador");

        initViews();
        setupListeners();

        if (!userId.isEmpty()) {
            carregarPerfil();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recarregar dados ao voltar da edição
        if (!userId.isEmpty()) {
            carregarPerfil();
        }
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackPerfil);
        btnEditarPerfil = findViewById(R.id.btnEditarPerfil);
        progressPerfil = findViewById(R.id.progressPerfil);

        txtNomePerfil = findViewById(R.id.txtNomePerfil);
        txtCpfPerfil = findViewById(R.id.txtCpfPerfil);
        txtStatusAprovacao = findViewById(R.id.txtStatusAprovacao);
        txtEmailPerfil = findViewById(R.id.txtEmailPerfil);
        txtTelefonePerfil = findViewById(R.id.txtTelefonePerfil);
        txtEnderecoPerfil = findViewById(R.id.txtEnderecoPerfil);
        txtInicioExpediente = findViewById(R.id.txtInicioExpediente);
        txtFimExpediente = findViewById(R.id.txtFimExpediente);
        txtRgPerfil = findViewById(R.id.txtRgPerfil);
        txtCnhPerfil = findViewById(R.id.txtCnhPerfil);
        txtMeiPerfil = findViewById(R.id.txtMeiPerfil);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnEditarPerfil.setOnClickListener(v -> {
            String autoLoginUrl =
                    BASE_URL + "autologin.php?id=" + userId +
                            "&tipo=" + userType +
                            "&redirect=perfil_prestador.php";

            Intent intent = new Intent(this, WebViewActivity.class);
            intent.putExtra("url", autoLoginUrl);
            intent.putExtra("titulo", "Editar Perfil");
            startActivity(intent);
        });
    }

    private void carregarPerfil() {
        String url = API_PERFIL_URL + "?user_id=" + userId;
        Log.d(TAG, "Carregando perfil de: " + url);
        
        new HttpTask(new HttpTask.HttpTaskCallback() {
            @Override
            public void onPreExecute() {
                progressPerfil.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPostExecute(String result) {
                progressPerfil.setVisibility(View.GONE);
                
                if (result == null || result.isEmpty()) {
                    Log.e(TAG, "Resposta vazia do servidor");
                    Toast.makeText(PerfilActivity.this, "Erro ao carregar perfil. Tente novamente.", Toast.LENGTH_LONG).show();
                    return;
                }

                try {
                    Log.d(TAG, "Resposta recebida: " + result);
                    JSONObject json = new JSONObject(result);
                    
                    if (!"success".equals(json.optString("status"))) {
                        String errorMsg = json.optString("message", "Erro ao carregar perfil");
                        Log.e(TAG, "Erro na API: " + errorMsg);
                        Toast.makeText(PerfilActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                        return;
                    }

                    JSONObject data = json.getJSONObject("data");
                    Log.d(TAG, "Dados do perfil carregados com sucesso");

                    txtNomePerfil.setText(data.optString("nome", "-"));
                    txtCpfPerfil.setText("CPF: " + data.optString("cpf", "Não informado"));
                    txtEmailPerfil.setText(data.optString("email", "-"));
                    txtTelefonePerfil.setText(data.optString("telefone", "-"));

                    String status = data.optString("status_aprovacao", "pendente");
                    txtStatusAprovacao.setText(formatarStatus(status));
                    txtStatusAprovacao.setBackgroundResource(getStatusBackground(status));

                    txtRgPerfil.setText(data.optString("rg_numero", "-"));
                    txtCnhPerfil.setText(data.optInt("possui_cnh", 0) == 1 ? "Sim" : "Não");
                    txtMeiPerfil.setText(
                            data.optString("cnpj_mei", "").isEmpty() ? "Não" : "Sim"
                    );

                    // Horário de expediente
                    String inicioExp = data.optString("inicio_expediente", "08:00");
                    String fimExp = data.optString("fim_expediente", "18:00");
                    txtInicioExpediente.setText(inicioExp.length() >= 5 ? inicioExp.substring(0, 5) : inicioExp);
                    txtFimExpediente.setText(fimExp.length() >= 5 ? fimExp.substring(0, 5) : fimExp);

                    // Montar endereço completo
                    String endereco = data.optString("endereco", "");
                    String numero = data.optString("numero", "");
                    String complemento = data.optString("complemento", "");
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
                        if (!complemento.isEmpty() && !"null".equals(complemento)) {
                            enderecoCompleto.append(" - ").append(complemento);
                        }
                    }
                    if (!bairro.isEmpty()) {
                        if (enderecoCompleto.length() > 0) enderecoCompleto.append("\n");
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
                        if (enderecoCompleto.length() > 0) enderecoCompleto.append("\nCEP: ");
                        enderecoCompleto.append(cep);
                    }
                    txtEnderecoPerfil.setText(enderecoCompleto.length() > 0 ? enderecoCompleto.toString() : "Endereço não informado");

                    // Foto do perfil
                    ImageView foto = findViewById(R.id.imgFotoPerfil);
                    String fotoUrl = data.optString("foto_perfil", "");
                    if (!fotoUrl.isEmpty() && !"null".equals(fotoUrl)) {
                        ImageLoader.loadImage(foto, BASE_URL + fotoUrl);
                    } else {
                        ImageLoader.loadLogo(foto);
                    }

                } catch (Exception e) {
                    Log.e(TAG, "Erro ao processar resposta: " + e.getMessage(), e);
                    Toast.makeText(PerfilActivity.this, "Erro ao processar dados do perfil", Toast.LENGTH_LONG).show();
                }
            }
        }).execute(url);
    }

    private String formatarStatus(String status) {
        switch (status) {
            case "aprovado": return "Aprovado";
            case "rejeitado": return "Rejeitado";
            default: return "Pendente";
        }
    }

    private int getStatusBackground(String status) {
        switch (status) {
            case "aprovado": return R.drawable.bg_status_approved;
            case "rejeitado": return R.drawable.bg_status_rejected;
            default: return R.drawable.bg_status_pending;
        }
    }
}
