package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.AssignmentV2;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class AssignmentV2Adapter extends RecyclerView.Adapter<AssignmentV2Adapter.ViewHolder> {

    public interface OnAssignmentClickListener {
        void onAssignmentClick(AssignmentV2 assignment, int position);
    }

    private List<AssignmentV2> assignments = new ArrayList<>();
    private OnAssignmentClickListener listener;

    public AssignmentV2Adapter(OnAssignmentClickListener listener) {
        this.listener = listener;
    }

    public void setAssignments(List<AssignmentV2> assignments) {
        this.assignments = assignments != null ? assignments : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment_v2, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AssignmentV2 a = assignments.get(position);
        holder.tvTitle.setText(a.title);
        holder.tvType.setText(a.assignmentType != null ? a.assignmentType : "Assignment");
        holder.tvDescription.setText(a.description != null ? a.description : "");

        long deadline = a.getFullDeadlineMillis();
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        holder.tvDeadline.setText("Due: " + sdf.format(new Date(deadline)));

        long now = System.currentTimeMillis();
        if (now > deadline) {
            holder.chipStatus.setText("Overdue");
            holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_red_light);
        } else {
            long diff = deadline - now;
            long days = TimeUnit.MILLISECONDS.toDays(diff);
            long hours = TimeUnit.MILLISECONDS.toHours(diff) % 24;
            if (days > 0) {
                holder.chipStatus.setText(days + "d " + hours + "h left");
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_orange_light);
            } else if (hours > 0) {
                holder.chipStatus.setText(hours + "h left");
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_orange_dark);
            } else {
                long mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60;
                holder.chipStatus.setText(mins + "m left");
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_red_dark);
            }
        }

        holder.tvMarks.setText("Marks: " + a.totalMarks);

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onAssignmentClick(a, position);
        });
    }

    @Override
    public int getItemCount() {
        return assignments.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvTitle, tvType, tvDescription, tvDeadline, tvMarks;
        Chip chipStatus;

        public ViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardAssignment);
            tvTitle = itemView.findViewById(R.id.tvAssignmentTitle);
            tvType = itemView.findViewById(R.id.tvAssignmentType);
            tvDescription = itemView.findViewById(R.id.tvAssignmentDescription);
            tvDeadline = itemView.findViewById(R.id.tvDeadline);
            tvMarks = itemView.findViewById(R.id.tvMarks);
            chipStatus = itemView.findViewById(R.id.chipStatus);
        }
    }
}
