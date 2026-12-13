package com.jusiann.pawbook.view.memory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Dates;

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
            byMonth.computeIfAbsent(memory.getDate().substring(0, 7), key -> new ArrayList<>()).add(memory);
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
        holder.tvMonth.setText(Dates.formatMonth(holder.itemView.getContext(), month.get(0).getDate()));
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
}
