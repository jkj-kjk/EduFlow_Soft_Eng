package com.example.eduflow_soft_eng;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SubmissionAdapter extends RecyclerView.Adapter<SubmissionAdapter.ViewHolder> {

    public interface OnGradeListener {
        void onGrade(FirebaseHelper.Submission submission, int marks);
    }

    private List<FirebaseHelper.Submission> submissions = new ArrayList<>();
    private OnGradeListener listener;

    public SubmissionAdapter(OnGradeListener listener) {
        this.listener = listener;
    }

    public void setSubmissions(List<FirebaseHelper.Submission> submissions) {
        this.submissions = submissions != null ? submissions : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_submission, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FirebaseHelper.Submission submission = submissions.get(position);
        holder.tvStudentName.setText("Student: " + submission.studentUsername);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        String submittedStr = submission.submittedAt > 0 ? sdf.format(new Date(submission.submittedAt)) : "N/A";
        holder.tvSubmittedAt.setText("Submitted: " + submittedStr);
        holder.tvFileName.setText("File: " + (submission.fileName != null ? submission.fileName : "N/A"));

        if ("graded".equals(submission.status)) {
            holder.etMarks.setText(String.valueOf(submission.marks));
            holder.etMarks.setEnabled(false);
            holder.btnGrade.setText("Graded");
            holder.btnGrade.setEnabled(false);
        } else {
            holder.etMarks.setText("");
            holder.etMarks.setEnabled(true);
            holder.btnGrade.setText("Grade");
            holder.btnGrade.setEnabled(true);
            holder.btnGrade.setOnClickListener(v -> {
                String marksStr = holder.etMarks.getText().toString().trim();
                if (!marksStr.isEmpty()) {
                    int marks = Integer.parseInt(marksStr);
                    if (listener != null) listener.onGrade(submission, marks);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return submissions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvSubmittedAt, tvFileName;
        TextInputEditText etMarks;
        Button btnGrade;

        public ViewHolder(View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvSubmittedAt = itemView.findViewById(R.id.tvSubmittedAt);
            tvFileName = itemView.findViewById(R.id.tvSubmissionFile);
            etMarks = itemView.findViewById(R.id.etMarks);
            btnGrade = itemView.findViewById(R.id.btnGrade);
        }
    }
}
