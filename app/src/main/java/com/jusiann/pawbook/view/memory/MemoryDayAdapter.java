package com.jusiann.pawbook.view.memory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Photos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// Bir ayın kartları: aynı gün eklenen fotoğraflar tek kartta, üstte +N rozetiyle görünür
public class MemoryDayAdapter extends RecyclerView.Adapter<MemoryDayAdapter.DayViewHolder> {
    private final List<List<Memory>> days = new ArrayList<>();
    private final Consumer<List<Memory>> onOpen;
    private final Consumer<Memory> onDelete;

    public MemoryDayAdapter(Consumer<List<Memory>> onOpen, Consumer<Memory> onDelete) {
        this.onOpen = onOpen;
        this.onDelete = onDelete;
    }

    public void setDays(List<List<Memory>> newDays) {
        int old = days.size();
        days.clear();
        notifyItemRangeRemoved(0, old);
        days.addAll(newDays);
        notifyItemRangeInserted(0, days.size());
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new DayViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_memory, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        List<Memory> day = days.get(position);
        Memory first = day.get(0);
        Photos.loadInto(holder.ivPhoto, first.getPhotoPath(),
                holder.itemView.getResources().getDimensionPixelSize(R.dimen.memory_card));
        holder.tvNote.setText(first.getNote());
        holder.tvDate.setText(Dates.format(holder.itemView.getContext(), first.getDate()));

        boolean many = day.size() > 1;
        holder.tvMore.setVisibility(many ? View.VISIBLE : View.GONE);
        holder.tvMore.setText(holder.itemView.getContext().getString(R.string.memory_more, day.size() - 1));
        holder.btnDelete.setVisibility(many ? View.GONE : View.VISIBLE);
        holder.btnDelete.setOnClickListener(e -> onDelete.accept(first));
        holder.itemView.setOnClickListener(e -> onOpen.accept(day));
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;
        final TextView tvNote;
        final TextView tvDate;
        final TextView tvMore;
        final MaterialButton btnDelete;

        DayViewHolder(View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
            tvNote = itemView.findViewById(R.id.tvNote);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvMore = itemView.findViewById(R.id.tvMore);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
