package com.jusiann.pawbook.view.today;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;

public class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.SectionViewHolder> {
    private final int iconRes;
    private final int titleRes;

    public SectionAdapter(int iconRes, int titleRes) {
        this.iconRes = iconRes;
        this.titleRes = titleRes;
    }

    @NonNull
    @Override
    public SectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_today_section, parent, false);
        return new SectionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SectionViewHolder holder, int position) {
        holder.ivSectionIcon.setImageResource(iconRes);
        holder.tvSectionTitle.setText(titleRes);
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    static class SectionViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivSectionIcon;
        final TextView tvSectionTitle;

        SectionViewHolder(View itemView) {
            super(itemView);
            ivSectionIcon = itemView.findViewById(R.id.ivSectionIcon);
            tvSectionTitle = itemView.findViewById(R.id.tvSectionTitle);
        }
    }
}
