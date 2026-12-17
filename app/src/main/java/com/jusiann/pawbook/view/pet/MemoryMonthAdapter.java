package com.jusiann.pawbook.view.pet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Photos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class MemoryMonthAdapter extends RecyclerView.Adapter<MemoryMonthAdapter.MonthViewHolder> {
    private final List<List<Memory>> months = new ArrayList<>();
    private final RecyclerView.RecycledViewPool memoryPool = new RecyclerView.RecycledViewPool();
    private final int columns;
    private final Consumer<List<Memory>> onOpen;
    private final Consumer<Memory> onDelete;

    public MemoryMonthAdapter(int columns, Consumer<List<Memory>> onOpen, Consumer<Memory> onDelete) {
        this.columns = columns;
        this.onOpen = onOpen;
        this.onDelete = onDelete;
    }

    public void setMemories(List<Memory> memories) {
        Map<String, List<Memory>> byMonth = new LinkedHashMap<>();
        for (Memory memory : memories)
            byMonth.computeIfAbsent(memory.date.substring(0, 7), key -> new ArrayList<>()).add(memory);
        months.clear();
        months.addAll(byMonth.values());
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MonthViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_memory_month, parent, false);
        MonthViewHolder holder = new MonthViewHolder(view, new MemoryDayAdapter(onOpen, onDelete));
        holder.rvMonthMemories.setLayoutManager(new GridLayoutManager(parent.getContext(), columns));
        holder.rvMonthMemories.setRecycledViewPool(memoryPool);
        holder.rvMonthMemories.setAdapter(holder.adapter);
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull MonthViewHolder holder, int position) {
        List<Memory> month = months.get(position);
        holder.tvMonth.setText(Dates.formatMonth(holder.itemView.getContext(), month.get(0).date));
        holder.adapter.setDays(Memory.byDay(month));
    }

    @Override
    public int getItemCount() {
        return months.size();
    }

    static class MonthViewHolder extends RecyclerView.ViewHolder {
        final TextView tvMonth;
        final RecyclerView rvMonthMemories;
        final MemoryDayAdapter adapter;

        MonthViewHolder(View itemView, MemoryDayAdapter adapter) {
            super(itemView);
            tvMonth = itemView.findViewById(R.id.tvMonth);
            rvMonthMemories = itemView.findViewById(R.id.rvMonthMemories);
            this.adapter = adapter;
        }
    }

    // Aynı günün fotoğrafları tek kartta, +N rozetiyle
    static class MemoryDayAdapter extends RecyclerView.Adapter<MemoryDayAdapter.DayViewHolder> {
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
            Photos.loadInto(holder.ivPhoto, first.photoPath,
                    holder.itemView.getResources().getDimensionPixelSize(R.dimen.memory_card));
            holder.tvNote.setText(first.note);
            holder.tvDate.setText(Dates.format(holder.itemView.getContext(), first.date));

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
}
