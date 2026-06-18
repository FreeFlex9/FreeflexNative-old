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

public class ServicoAdapter extends RecyclerView.Adapter<ServicoAdapter.ViewHolder> {

    private JSONArray data;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(JSONObject item);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public ServicoAdapter(JSONArray data) {
        this.data = data;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_servico, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        try {
            JSONObject item = data.getJSONObject(position);
            holder.titulo.setText(item.getString("titulo"));
            holder.subtitulo.setText(item.getString("subtitulo"));
            holder.data.setText(item.getString("data_hora"));
            holder.valor.setText(item.getString("valor"));
            
            if(item.has("status_cor")) {
                holder.statusColor.setBackgroundColor(Color.parseColor(item.getString("status_cor")));
            }

            holder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onItemClick(item);
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public int getItemCount() {
        return data.length();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView titulo, subtitulo, data, valor;
        View statusColor;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            titulo = itemView.findViewById(R.id.itemTitulo);
            subtitulo = itemView.findViewById(R.id.itemSubtitulo);
            data = itemView.findViewById(R.id.itemData);
            valor = itemView.findViewById(R.id.itemValor);
            statusColor = itemView.findViewById(R.id.viewStatusColor);
        }
    }
}