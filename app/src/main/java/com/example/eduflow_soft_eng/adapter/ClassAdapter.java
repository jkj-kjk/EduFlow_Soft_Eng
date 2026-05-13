package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.ClassRoom;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

public class ClassAdapter extends RecyclerView.Adapter<ClassAdapter.ViewHolder> {

    public interface OnClassClickListener {
        void onClassClick(ClassRoom cls, int position);
        void onClassLongClick(ClassRoom cls, int position);
    }

    private List<ClassRoom> classes = new ArrayList<>();
    private OnClassClickListener listener;

    public ClassAdapter(OnClassClickListener listener) {
        this.listener = listener;
    }

    public void setClasses(List<ClassRoom> classes) {
        this.classes = classes != null ? classes : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_class, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ClassRoom cls = classes.get(position);
        holder.tvSubjectName.setText(cls.subjectName);
        holder.tvSubjectCode.setText(cls.subjectCode);
        holder.tvFacultyName.setText("Faculty: " + (cls.facultyName != null ? cls.facultyName : cls.facultyId));
        holder.tvSemester.setText(cls.semester + " | " + cls.section);
        holder.tvDepartment.setText(cls.department);
        int studentCount = cls.studentIds != null ? cls.studentIds.size() : 0;
        holder.chipStudentCount.setText(studentCount + " Students");

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onClassClick(cls, position);
        });
        holder.cardView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onClassLongClick(cls, position);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return classes.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvSubjectName, tvSubjectCode, tvFacultyName, tvSemester, tvDepartment;
        Chip chipStudentCount;

        public ViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardClass);
            tvSubjectName = itemView.findViewById(R.id.tvSubjectName);
            tvSubjectCode = itemView.findViewById(R.id.tvSubjectCode);
            tvFacultyName = itemView.findViewById(R.id.tvFacultyName);
            tvSemester = itemView.findViewById(R.id.tvSemester);
            tvDepartment = itemView.findViewById(R.id.tvDepartment);
            chipStudentCount = itemView.findViewById(R.id.chipStudentCount);
        }
    }
}
