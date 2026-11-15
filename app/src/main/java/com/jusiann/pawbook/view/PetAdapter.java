package com.jusiann.pawbook.view;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.EventStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Hayvan listesi adapter'ı. Aynı veriyi iki görünümde gösterir: 2 sütunlu kart ya da tek sütun liste.
 * Her hayvanın en yakın bekleyen olayı varsa kartta geri sayım yazısı ve çubuğu görünür.
 */
public class PetAdapter extends RecyclerView.Adapter<PetAdapter.PetViewHolder> {

    private final List<Pet> pets = new ArrayList<>();
    // Hayvan id'si → en yakın bekleyen olayı
    private final Map<Long, Event> nextEvents = new HashMap<>();
    private final Consumer<Pet> onPetClick;
    private boolean grid = true;

    public PetAdapter(Consumer<Pet> onPetClick) {
        this.onPetClick = onPetClick;
    }

    public void setPets(List<Pet> newPets) {
        pets.clear();
        pets.addAll(newPets);
        notifyDataSetChanged();
    }

    public void setNextEvents(Map<Long, Event> events) {
        nextEvents.clear();
        nextEvents.putAll(events);
        notifyDataSetChanged();
    }

    public void setGrid(boolean grid) {
        this.grid = grid;
        notifyDataSetChanged();
    }

    // Görünüm türü olarak layout id'si kullanılır, böylece doğru satır tasarımı açılır
    @Override
    public int getItemViewType(int position) {
        return grid ? R.layout.item_pet_card : R.layout.item_pet_row;
    }

    @NonNull
    @Override
    public PetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(viewType, parent, false);
        return new PetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PetViewHolder holder, int position) {
        Pet pet = pets.get(position);
        Context context = holder.itemView.getContext();

        holder.ivSpecies.setImageResource(pet.getSpecies().getIconRes());
        holder.tvPetName.setText(pet.getName());
        holder.tvPetInfo.setText(context.getString(R.string.pet_summary,
                context.getString(pet.getSpecies().getLabelRes()),
                Dates.formatAge(context, pet.getBirthDate())));
        holder.itemView.setOnClickListener(e -> onPetClick.accept(pet));

        // GERİ SAYIM
        Event next = nextEvents.get(pet.getId());
        holder.tvNextEvent.setVisibility(next == null ? View.GONE : View.VISIBLE);
        holder.pbNextEvent.setVisibility(next == null ? View.GONE : View.VISIBLE);
        if (next != null) {
            holder.tvNextEvent.setText(context.getString(R.string.event_summary,
                    next.getTitle(), EventStatus.label(context, next)));
            holder.pbNextEvent.setProgressTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, EventStatus.colorRes(next))));
            holder.pbNextEvent.setProgress(EventStatus.progress(next));
        }
    }

    @Override
    public int getItemCount() {
        return pets.size();
    }

    static class PetViewHolder extends RecyclerView.ViewHolder {

        final ImageView ivSpecies;
        final TextView tvPetName;
        final TextView tvPetInfo;
        final TextView tvNextEvent;
        final ProgressBar pbNextEvent;

        PetViewHolder(View itemView) {
            super(itemView);
            ivSpecies = itemView.findViewById(R.id.ivSpecies);
            tvPetName = itemView.findViewById(R.id.tvPetName);
            tvPetInfo = itemView.findViewById(R.id.tvPetInfo);
            tvNextEvent = itemView.findViewById(R.id.tvNextEvent);
            pbNextEvent = itemView.findViewById(R.id.pbNextEvent);
        }
    }
}
