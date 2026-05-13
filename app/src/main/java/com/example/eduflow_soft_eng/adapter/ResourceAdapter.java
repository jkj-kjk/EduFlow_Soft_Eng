package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.Resource;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ResourceAdapter extends RecyclerView.Adapter<ResourceAdapter.ViewHolder> {

    public interface OnResourceClickListener {
        void onResourceClick(Resource resource, int position);
        void onResourceLongClick(Resource resource, int position);
    }

    private List<Resource> resources = new ArrayList<>();
    private OnResourceClickListener listener;

    public ResourceAdapter(OnResourceClickListener listener) {
        this.listener = listener;
    }

    public void setResources(List<Resource> resources) {
        this.resources = resources != null ? resources : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_resource, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Resource r = resources.get(position);
        holder.tvTitle.setText(r.title);
        holder.tvDescription.setText(r.description != null ? r.description : "");
        holder.tvUploadedBy.setText("By: " + (r.uploadedByName != null ? r.uploadedByName : r.uploadedBy));
        holder.chipType.setText(r.resourceType != null ? r.resourceType : "Document");

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        holder.tvDate.setText(sdf.format(new Date(r.uploadedAt)));

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onResourceClick(r, position);
        });
        holder.cardView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onResourceLongClick(r, position);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return resources.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvTitle, tvDescription, tvUploadedBy, tvDate;
        Chip chipType;

        public ViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardResource);
            tvTitle = itemView.findViewById(R.id.tvResourceTitle);
            tvDescription = itemView.findViewById(R.id.tvResourceDescription);
            tvUploadedBy = itemView.findViewById(R.id.tvUploadedBy);
            tvDate = itemView.findViewById(R.id.tvDate);
            chipType = itemView.findViewById(R.id.chipResourceType);
        }
    }
}
