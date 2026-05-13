package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.SubmissionV2;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SubmissionV2Adapter extends RecyclerView.Adapter<SubmissionV2Adapter.ViewHolder> {

    public interface OnSubmissionActionListener {
        void onReviewClicked(SubmissionV2 submission, int position);
        void onOpenFileClicked(SubmissionV2 submission, int position);
    }

    private List<SubmissionV2> submissions = new ArrayList<>();
    private OnSubmissionActionListener listener;

    public SubmissionV2Adapter(OnSubmissionActionListener listener) {
        this.listener = listener;
    }

    public void setSubmissions(List<SubmissionV2> submissions) {
        this.submissions = submissions != null ? submissions : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_submission_v2, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SubmissionV2 s = submissions.get(position);
        holder.tvStudentName.setText(s.studentName != null ? s.studentName : s.studentId);
        holder.tvFileName.setText(s.fileName != null ? s.fileName : "Unknown file");

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
        holder.tvSubmittedAt.setText("Submitted: " + sdf.format(new Date(s.submittedAt)));

        if (s.isLate) {
            holder.chipStatus.setText("Late");
            holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_red_light);
        } else {
            holder.chipStatus.setText(s.submissionStatus);
            if ("Reviewed".equals(s.submissionStatus)) {
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_green_light);
            } else if ("Submitted".equals(s.submissionStatus)) {
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_blue_light);
            } else {
                holder.chipStatus.setChipBackgroundColorResource(android.R.color.holo_orange_light);
            }
        }

        if (s.marks >= 0) {
            holder.tvMarks.setText("Marks: " + s.marks);
            holder.tvMarks.setVisibility(View.VISIBLE);
        } else {
            holder.tvMarks.setVisibility(View.GONE);
        }

        holder.btnReview.setOnClickListener(v -> {
            if (listener != null) listener.onReviewClicked(s, position);
        });

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onOpenFileClicked(s, position);
        });
    }

    @Override
    public int getItemCount() {
        return submissions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvStudentName, tvFileName, tvSubmittedAt, tvMarks;
        Chip chipStatus;
        MaterialButton btnReview;

        public ViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardSubmission);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvSubmittedAt = itemView.findViewById(R.id.tvSubmittedAt);
            tvMarks = itemView.findViewById(R.id.tvMarks);
            chipStatus = itemView.findViewById(R.id.chipStatus);
            btnReview = itemView.findViewById(R.id.btnReview);
        }
    }
}
