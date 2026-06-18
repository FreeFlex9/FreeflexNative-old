package com.freeflex.app;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONObject;

public class PropostaAdapter extends RecyclerView.Adapter<PropostaAdapter.ViewHolder> {

    private JSONArray data;

    public PropostaAdapter(JSONArray data) {
        this.data = data;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_proposta, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        try {
            JSONObject item = data.getJSONObject(position);
            holder.nome.setText(item.getString("prestador"));
            holder.avaliacao.setText(item.getString("avaliacao"));
            holder.mensagem.setText(item.getString("mensagem"));
            holder.valor.setText(item.getString("valor"));
            
            holder.status.setText(item.getString("status"));
            if(item.has("status_cor")) {
                holder.status.setTextColor(Color.parseColor(item.getString("status_cor")));
            }
            
            // Nota: Carregar imagem requer biblioteca externa ou AsyncTask complexa.
            // Mantendo o icone padrão por simplicidade no código nativo puro.
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public int getItemCount() {
        return data.length();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nome, avaliacao, mensagem, valor, status;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            nome = itemView.findViewById(R.id.txtPrestadorNome);
            avaliacao = itemView.findViewById(R.id.txtAvaliacao);
            mensagem = itemView.findViewById(R.id.txtMensagem);
            valor = itemView.findViewById(R.id.txtValorProposta);
            status = itemView.findViewById(R.id.txtStatusProposta);
        }
    }
}