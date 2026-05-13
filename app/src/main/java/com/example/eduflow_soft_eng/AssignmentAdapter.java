package com.example.eduflow_soft_eng;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.ViewHolder> {

    public interface OnAssignmentActionListener {
        void onSubmitClicked(FirebaseHelper.Assignment assignment, int position);
        void onViewSubmissionsClicked(FirebaseHelper.Assignment assignment, int position);
        void onDownloadClicked(FirebaseHelper.Assignment assignment);
    }

    private List<FirebaseHelper.Assignment> assignments = new ArrayList<>();
    private List<FirebaseHelper.Submission> studentSubmissions = new ArrayList<>();
    private boolean isFaculty;
    private OnAssignmentActionListener listener;

    public AssignmentAdapter(boolean isFaculty, OnAssignmentActionListener listener) {
        this.isFaculty = isFaculty;
        this.listener = listener;
    }

    public void setAssignments(List<FirebaseHelper.Assignment> assignments) {
        this.assignments = assignments != null ? assignments : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setStudentSubmissions(List<FirebaseHelper.Submission> submissions) {
        this.studentSubmissions = submissions != null ? submissions : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FirebaseHelper.Assignment assignment = assignments.get(position);
        holder.tvTitle.setText(assignment.title);
        holder.tvDescription.setText(assignment.description);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        String deadlineStr = assignment.deadline > 0 ? sdf.format(new Date(assignment.deadline)) : "No deadline";
        holder.tvDeadline.setText("Deadline: " + deadlineStr);

        holder.tvFileName.setText(assignment.fileName != null && !assignment.fileName.isEmpty()
                ? "Attachment: " + assignment.fileName : "No attachment");

        if (isFaculty) {
            holder.tvStatus.setText("Created by you");
            holder.tvStatus.setTextColor(0xFF4CAF50);
            holder.tvMarks.setVisibility(View.GONE);
            holder.btnAction.setText("View Submissions");
            holder.btnAction.setOnClickListener(v -> {
                if (listener != null) listener.onViewSubmissionsClicked(assignment, position);
            });
        } else {
            FirebaseHelper.Submission submission = findSubmission(assignment.id);
            if (submission != null) {
                if ("graded".equals(submission.status)) {
                    holder.tvStatus.setText("Graded");
                    holder.tvStatus.setTextColor(0xFF4CAF50);
                    holder.tvMarks.setVisibility(View.VISIBLE);
                    holder.tvMarks.setText("Marks: " + submission.marks);
                    holder.btnAction.setText("View Submission");
                } else {
                    holder.tvStatus.setText("Submitted");
                    holder.tvStatus.setTextColor(0xFF2196F3);
                    holder.tvMarks.setVisibility(View.GONE);
                    holder.btnAction.setText("View Submission");
                }
            } else {
                boolean isOverdue = assignment.deadline > 0 && System.currentTimeMillis() > assignment.deadline;
                if (isOverdue) {
                    holder.tvStatus.setText("Overdue");
                    holder.tvStatus.setTextColor(0xFFF44336);
                    holder.btnAction.setEnabled(false);
                } else {
                    holder.tvStatus.setText("Pending");
                    holder.tvStatus.setTextColor(0xFFFF9800);
                    holder.btnAction.setEnabled(true);
                }
                holder.tvMarks.setVisibility(View.GONE);
                holder.btnAction.setText("Submit Assignment");
            }
            holder.btnAction.setOnClickListener(v -> {
                if (listener != null) listener.onSubmitClicked(assignment, position);
            });
        }

        holder.tvFileName.setOnClickListener(v -> {
            if (assignment.fileUrl != null && !assignment.fileUrl.isEmpty() && listener != null) {
                listener.onDownloadClicked(assignment);
            }
        });
    }

    private FirebaseHelper.Submission findSubmission(String assignmentId) {
        for (FirebaseHelper.Submission s : studentSubmissions) {
            if (s.assignmentId.equals(assignmentId)) return s;
        }
        return null;
    }

    @Override
    public int getItemCount() {
        return assignments.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDescription, tvDeadline, tvFileName, tvStatus, tvMarks;
        Button btnAction;

        public ViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvAssignmentTitle);
            tvDescription = itemView.findViewById(R.id.tvAssignmentDescription);
            tvDeadline = itemView.findViewById(R.id.tvDeadline);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMarks = itemView.findViewById(R.id.tvMarks);
            btnAction = itemView.findViewById(R.id.btnAction);
        }
    }
}
