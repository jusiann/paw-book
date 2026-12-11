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

public class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder> {
    private final List<Memory> memories = new ArrayList<>();
    private final boolean thumbnails;
    private final Consumer<Memory> onClick;

    public MemoryAdapter(boolean thumbnails, Consumer<Memory> onClick) {
        this.thumbnails = thumbnails;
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
        int layout = thumbnails ? R.layout.item_memory_thumb : R.layout.item_memory;
        return new MemoryViewHolder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        Memory memory = memories.get(position);
        Photos.loadInto(holder.ivPhoto, memory.getPhotoPath(), holder.itemView.getResources()
                .getDimensionPixelSize(thumbnails ? R.dimen.memory_thumb : R.dimen.memory_card));
        if (thumbnails) {
            holder.itemView.setOnClickListener(e -> onClick.accept(memory));
            return;
        }
        holder.tvNote.setText(memory.getNote());
        holder.tvDate.setText(Dates.format(holder.itemView.getContext(), memory.getDate()));
        holder.btnDelete.setOnClickListener(e -> onClick.accept(memory));
    }

    @Override
    public int getItemCount() {
        return memories.size();
    }

    static class MemoryViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;
        final TextView tvNote;
        final TextView tvDate;
        final MaterialButton btnDelete;

        MemoryViewHolder(View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
            tvNote = itemView.findViewById(R.id.tvNote);
            tvDate = itemView.findViewById(R.id.tvDate);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
