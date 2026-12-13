package com.jusiann.pawbook.view.memory;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Photos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder> {
    private final List<Memory> memories = new ArrayList<>();
    private final Consumer<Memory> onClick;

    public MemoryAdapter(Consumer<Memory> onClick) {
        this.onClick = onClick;
    }

    public void setMemories(List<Memory> newMemories) {
        memories.clear();
        memories.addAll(newMemories);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new MemoryViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_memory_thumb, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        Memory memory = memories.get(position);
        Photos.loadInto(holder.ivPhoto, memory.getPhotoPath(),
                holder.itemView.getResources().getDimensionPixelSize(R.dimen.memory_thumb));
        holder.itemView.setOnClickListener(e -> onClick.accept(memory));
    }

    @Override
    public int getItemCount() {
        return memories.size();
    }

    static class MemoryViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;

        MemoryViewHolder(View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
        }
    }
}
