package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.UserV2;

import java.util.ArrayList;
import java.util.List;

public class StudentSelectionAdapter extends RecyclerView.Adapter<StudentSelectionAdapter.ViewHolder> {

    public interface OnSelectionChangedListener {
        void onSelectionChanged();
    }

    private List<UserV2> students = new ArrayList<>();
    private List<Boolean> checked = new ArrayList<>();
    private OnSelectionChangedListener listener;
    private boolean readOnly;

    public StudentSelectionAdapter(OnSelectionChangedListener listener, boolean readOnly) {
        this.listener = listener;
        this.readOnly = readOnly;
    }

    public StudentSelectionAdapter(OnSelectionChangedListener listener) {
        this(listener, false);
    }

    public void setStudents(List<UserV2> students) {
        this.students = students != null ? students : new ArrayList<>();
        this.checked = new ArrayList<>();
        for (int i = 0; i < this.students.size(); i++) {
            this.checked.add(true);
        }
        notifyDataSetChanged();
    }

    public List<UserV2> getSelectedStudents() {
        List<UserV2> selected = new ArrayList<>();
        for (int i = 0; i < students.size(); i++) {
            if (checked.get(i)) selected.add(students.get(i));
        }
        return selected;
    }

    public void selectAll(boolean select) {
        for (int i = 0; i < checked.size(); i++) {
            checked.set(i, select);
        }
        notifyDataSetChanged();
        if (listener != null) listener.onSelectionChanged();
    }

    public void filter(String query) {
        // This is handled by the activity reloading the list
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_selection, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserV2 s = students.get(position);
        holder.tvName.setText(s.fullName != null ? s.fullName : s.username);
        holder.tvRoll.setText(s.rollNumber != null ? s.rollNumber : s.username);
        holder.tvDept.setText(s.department != null ? s.department : "");

        if (readOnly) {
            holder.checkBox.setVisibility(View.GONE);
            holder.itemView.setOnClickListener(null);
        } else {
            holder.checkBox.setVisibility(View.VISIBLE);
            holder.checkBox.setOnCheckedChangeListener(null);
            holder.checkBox.setChecked(checked.get(position));
            holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos >= 0 && pos < checked.size()) {
                    checked.set(pos, isChecked);
                    if (listener != null) listener.onSelectionChanged();
                }
            });

            holder.itemView.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos >= 0 && pos < checked.size()) {
                    boolean newVal = !checked.get(pos);
                    checked.set(pos, newVal);
                    holder.checkBox.setChecked(newVal);
                    if (listener != null) listener.onSelectionChanged();
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox checkBox;
        TextView tvName, tvRoll, tvDept;

        public ViewHolder(View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.cbSelect);
            tvName = itemView.findViewById(R.id.tvStudentName);
            tvRoll = itemView.findViewById(R.id.tvRollNumber);
            tvDept = itemView.findViewById(R.id.tvDepartment);
        }
    }
}
