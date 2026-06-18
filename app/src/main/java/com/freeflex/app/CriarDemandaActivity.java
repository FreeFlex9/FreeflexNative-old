package com.freeflex.app;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class CriarDemandaActivity extends AppCompatActivity {

    private Spinner spinnerServico, spinnerDuracao;
    private EditText editData, editHora, editQtd, editCep, editLogradouro, editNumero, editBairro, editCidade, editEstado, editDescricao;
    private Button btnSalvar;
    private ImageView btnBack;
    
    private List<ServicoItem> listaServicos = new ArrayList<>();
    private String userId;

    private static final String API_LISTAR_SERVICOS = "https://freeflex.com.br/api_listar_servicos.php";
    private static final String API_CRIAR_DEMANDA = "https://freeflex.com.br/api_empresa_criar_demanda.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_criar_demanda);

        SharedPreferences prefs = getSharedPreferences("FreeFlexPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        btnBack = findViewById(R.id.btnBackCriar);
        spinnerServico = findViewById(R.id.spinnerServico);
        spinnerDuracao = findViewById(R.id.spinnerDuracao);
        editData = findViewById(R.id.editData);
        editHora = findViewById(R.id.editHora);
        editQtd = findViewById(R.id.editQtd);
        editCep = findViewById(R.id.editCep);
        editLogradouro = findViewById(R.id.editLogradouro);
        editNumero = findViewById(R.id.editNumero);
        editBairro = findViewById(R.id.editBairro);
        editCidade = findViewById(R.id.editCidade);
        editEstado = findViewById(R.id.editEstado);
        editDescricao = findViewById(R.id.editDescricao);
        btnSalvar = findViewById(R.id.btnSalvarDemanda);

        btnBack.setOnClickListener(v -> finish());

        // Setup Spinner Duração
        String[] duracoes = {"4", "6", "8"};
        ArrayAdapter<String> adapterDuracao = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, duracoes);
        adapterDuracao.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDuracao.setAdapter(adapterDuracao);

        // Pickers
        editData.setOnClickListener(v -> showDatePicker());
        editHora.setOnClickListener(v -> showTimePicker());

        // Carregar Serviços
        new CarregarServicosTask().execute();

        btnSalvar.setOnClickListener(v -> salvarDemanda());
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String data = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
            editData.setText(data);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            String hora = String.format("%02d:%02d", hourOfDay, minute);
            editHora.setText(hora);
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void salvarDemanda() {
        try {
            JSONObject json = new JSONObject();
            json.put("user_id", userId);
            
            ServicoItem selectedServico = listaServicos.get(spinnerServico.getSelectedItemPosition());
            json.put("servico_id", selectedServico.id);
            
            json.put("data", editData.getText().toString());
            json.put("hora_inicio", editHora.getText().toString());
            json.put("duracao", spinnerDuracao.getSelectedItem().toString());
            json.put("quantidade", editQtd.getText().toString());
            json.put("cep", editCep.getText().toString());
            json.put("endereco", editLogradouro.getText().toString());
            json.put("numero", editNumero.getText().toString());
            json.put("bairro", editBairro.getText().toString());
            json.put("cidade", editCidade.getText().toString());
            json.put("estado", editEstado.getText().toString());
            json.put("descricao", editDescricao.getText().toString());

            new SalvarDemandaTask().execute(json.toString());

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao montar dados: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private class CarregarServicosTask extends AsyncTask<Void, Void, String> {
        @Override
        protected String doInBackground(Void... voids) {
            StringBuilder result = new StringBuilder();
            try {
                URL url = new URL(API_LISTAR_SERVICOS);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                BufferedReader rd = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String line;
                while ((line = rd.readLine()) != null) result.append(line);
                rd.close();
            } catch (Exception e) { return null; }
            return result.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            if (result != null) {
                try {
                    JSONObject json = new JSONObject(result);
                    JSONArray data = json.getJSONArray("data");
                    List<String> nomes = new ArrayList<>();
                    for (int i = 0; i < data.length(); i++) {
                        JSONObject item = data.getJSONObject(i);
                        listaServicos.add(new ServicoItem(item.getString("id"), item.getString("nome")));
                        nomes.add(item.getString("nome"));
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(CriarDemandaActivity.this, android.R.layout.simple_spinner_item, nomes);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerServico.setAdapter(adapter);
                } catch (Exception e) { e.printStackTrace(); }
            }
        }
    }

    private class SalvarDemandaTask extends AsyncTask<String, Void, String> {
        @Override
        protected void onPreExecute() {
            btnSalvar.setEnabled(false);
            btnSalvar.setText("Enviando...");
        }

        @Override
        protected String doInBackground(String... params) {
            String jsonData = params[0];
            StringBuilder result = new StringBuilder();
            try {
                URL url = new URL(API_CRIAR_DEMANDA);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                try(OutputStream os = conn.getOutputStream()) {
                    byte[] input = jsonData.getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                String line;
                while ((line = in.readLine()) != null) result.append(line);
                in.close();
            } catch (Exception e) { return null; }
            return result.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            btnSalvar.setEnabled(true);
            btnSalvar.setText("Publicar Demanda");
            
            if (result != null) {
                try {
                    JSONObject json = new JSONObject(result);
                    if (json.getString("status").equals("success")) {
                        Toast.makeText(CriarDemandaActivity.this, "Sucesso!", Toast.LENGTH_LONG).show();
                        finish(); // Fecha tela
                    } else {
                        Toast.makeText(CriarDemandaActivity.this, json.optString("message"), Toast.LENGTH_LONG).show();
                    }
                } catch (Exception e) {
                    Toast.makeText(CriarDemandaActivity.this, "Erro de resposta: " + result, Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(CriarDemandaActivity.this, "Erro de conexão", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private static class ServicoItem {
        String id, nome;
        ServicoItem(String id, String nome) { this.id = id; this.nome = nome; }
    }
}