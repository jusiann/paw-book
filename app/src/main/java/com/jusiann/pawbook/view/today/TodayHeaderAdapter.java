package com.jusiann.pawbook.view.today;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.util.Transitions;

import java.util.List;

public class TodayHeaderAdapter extends RecyclerView.Adapter<TodayHeaderAdapter.HeaderViewHolder> {
    private static final Object PAYLOAD_VALUES = new Object();

    private String date = "";
    private int done;
    private int total;
    private int streak;
    private int shownProgress = -1;
    private int shownStreak = -1;

    public void setDate(String date) {
        this.date = date;
        notifyItemChanged(0, PAYLOAD_VALUES);
    }

    public void setProgress(int done, int total) {
        this.done = done;
        this.total = total;
        notifyItemChanged(0, PAYLOAD_VALUES);
    }

    public void setStreak(int streak) {
        this.streak = streak;
        notifyItemChanged(0, PAYLOAD_VALUES);
    }

    @NonNull
    @Override
    public HeaderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_today_header, parent, false);
        return new HeaderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HeaderViewHolder holder, int position) {
        bind(holder, false);
    }

    @Override
    public void onBindViewHolder(@NonNull HeaderViewHolder holder, int position, @NonNull List<Object> payloads) {
        bind(holder, !payloads.isEmpty());
    }

    private void bind(HeaderViewHolder holder, boolean animate) {
        holder.tvDate.setText(date);
        holder.progressCard.setVisibility(total == 0 ? View.GONE : View.VISIBLE);
        holder.tvProgress.setText(holder.itemView.getContext().getString(R.string.today_progress, done, total));
        int progress = total == 0 ? 0 : done * 100 / total;
        if (animate && shownProgress >= 0)
            Transitions.animateProgress(holder.pbToday, progress);
        else
            holder.pbToday.setProgress(progress);
        shownProgress = progress;

        holder.tvStreak.setText(holder.itemView.getResources()
                .getQuantityString(R.plurals.today_streak, streak, streak));
        if (animate && shownStreak >= 0 && streak > shownStreak)
            Transitions.pop(holder.ivStreak);
        shownStreak = streak;
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDate;
        final TextView tvStreak;
        final TextView tvProgress;
        final ProgressBar pbToday;
        final View progressCard;
        final View ivStreak;

        HeaderViewHolder(View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvStreak = itemView.findViewById(R.id.tvStreak);
            tvProgress = itemView.findViewById(R.id.tvProgress);
            pbToday = itemView.findViewById(R.id.pbToday);
            progressCard = itemView.findViewById(R.id.progressCard);
            ivStreak = itemView.findViewById(R.id.ivStreak);
        }
    }
}
