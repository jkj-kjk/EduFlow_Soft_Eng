package com.example.eduflow_soft_eng.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eduflow_soft_eng.R;
import com.example.eduflow_soft_eng.model.Announcement;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.ViewHolder> {

    public interface OnAnnouncementClickListener {
        void onAnnouncementClick(Announcement announcement, int position);
    }

    private List<Announcement> announcements = new ArrayList<>();
    private OnAnnouncementClickListener listener;

    public AnnouncementAdapter(OnAnnouncementClickListener listener) {
        this.listener = listener;
    }

    public void setAnnouncements(List<Announcement> announcements) {
        this.announcements = announcements != null ? announcements : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_announcement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Announcement a = announcements.get(position);
        holder.tvTitle.setText(a.title);
        holder.tvMessage.setText(a.message);
        holder.tvPostedBy.setText("By: " + (a.postedByName != null ? a.postedByName : a.postedBy));

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        holder.tvDate.setText(sdf.format(new Date(a.postedAt)));

        holder.chipPinned.setVisibility(a.isPinned ? View.VISIBLE : View.GONE);

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onAnnouncementClick(a, position);
        });
    }

    @Override
    public int getItemCount() {
        return announcements.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvTitle, tvMessage, tvPostedBy, tvDate;
        Chip chipPinned;

        public ViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardAnnouncement);
            tvTitle = itemView.findViewById(R.id.tvAnnouncementTitle);
            tvMessage = itemView.findViewById(R.id.tvAnnouncementMessage);
            tvPostedBy = itemView.findViewById(R.id.tvPostedBy);
            tvDate = itemView.findViewById(R.id.tvDate);
            chipPinned = itemView.findViewById(R.id.chipPinned);
        }
    }
}
