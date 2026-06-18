package com.freeflex.app;

import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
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

public class AvaliarPrestadorActivity extends AppCompatActivity {

    private static final String BASE_URL = "https://freeflex.com.br/";
    private static final String API_AVALIAR_URL = BASE_URL + "processa_avaliacao.php";

    private ImageView btnBack;
    private ProgressBar progressAvaliar;
    private TextView txtNomePrestador, txtServico;
    private ImageView[] estrelas = new ImageView[5];
    private TextView txtNotaSelecionada;
    private EditText editComentario;
    private MaterialButton btnEnviar;
    
    private String userId;
    private int propostaId;
    private int notaSelecionada = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_avaliar_prestador);

        propostaId = getIntent().getIntExtra("proposta_id", 0);
        if (propostaId == 0) {
            Toast.makeText(this, "Proposta inválida", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        initViews();
        setupListeners();
        setupEstrelas();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBackAvaliar);
        progressAvaliar = findViewById(R.id.progressAvaliar);
        txtNomePrestador = findViewById(R.id.txtNomePrestadorAvaliar);
        txtServico = findViewById(R.id.txtServicoAvaliar);
        txtNotaSelecionada = findViewById(R.id.txtNotaSelecionada);
        editComentario = findViewById(R.id.editComentario);
        btnEnviar = findViewById(R.id.btnEnviarAvaliacao);
        
        estrelas[0] = findViewById(R.id.star1);
        estrelas[1] = findViewById(R.id.star2);
        estrelas[2] = findViewById(R.id.star3);
        estrelas[3] = findViewById(R.id.star4);
        estrelas[4] = findViewById(R.id.star5);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        btnEnviar.setOnClickListener(v -> {
            if (notaSelecionada == 0) {
                Toast.makeText(this, "Selecione uma nota", Toast.LENGTH_SHORT).show();
                return;
            }
            if (editComentario.getText().toString().trim().isEmpty()) {
                Toast.makeText(this, "Digite um comentário", Toast.LENGTH_SHORT).show();
                return;
            }
            new EnviarAvaliacaoTask().execute();
        });
    }

    private void setupEstrelas() {
        int starFilled = getResources().getColor(R.color.star_filled, null);
        int starEmpty = getResources().getColor(R.color.star_empty, null);
        
        for (int i = 0; i < estrelas.length; i++) {
            final int nota = i + 1;
            estrelas[i].setOnClickListener(v -> {
                notaSelecionada = nota;
                atualizarEstrelas(nota);
                String[] textos = {"", "Ruim", "Regular", "Bom", "Muito Bom", "Excelente"};
                txtNotaSelecionada.setText(nota + " - " + textos[nota]);
            });
        }
    }

    private void atualizarEstrelas(int nota) {
        int starFilled = getResources().getColor(R.color.star_filled, null);
        int starEmpty = getResources().getColor(R.color.star_empty, null);
        
        for (int i = 0; i < estrelas.length; i++) {
            estrelas[i].setColorFilter(i < nota ? starFilled : starEmpty);
        }
    }

    private class EnviarAvaliacaoTask extends AsyncTask<Void, Void, Boolean> {
        @Override
        protected void onPreExecute() {
            progressAvaliar.setVisibility(View.VISIBLE);
            btnEnviar.setEnabled(false);
        }

        @Override
        protected Boolean doInBackground(Void... voids) {
            try {
                URL url = new URL(API_AVALIAR_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                
                String postData = "proposta_id=" + propostaId + 
                    "&nota=" + notaSelecionada + 
                    "&comentario=" + java.net.URLEncoder.encode(editComentario.getText().toString(), "UTF-8");
                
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
            progressAvaliar.setVisibility(View.GONE);
            btnEnviar.setEnabled(true);
            
            if (success) {
                Toast.makeText(AvaliarPrestadorActivity.this, "Avaliação enviada!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(AvaliarPrestadorActivity.this, "Erro ao enviar avaliação", Toast.LENGTH_SHORT).show();
            }
        }
    }
}

