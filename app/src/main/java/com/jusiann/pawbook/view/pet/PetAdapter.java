package com.jusiann.pawbook.view.pet;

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
import com.jusiann.pawbook.view.common.PetAvatar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class PetAdapter extends RecyclerView.Adapter<PetAdapter.PetViewHolder> {
    private final List<Pet> pets = new ArrayList<>();
    private final Map<Long, Event> nextEvents = new HashMap<>();
    private int warnDays;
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

    public void setWarnDays(int warnDays) {
        this.warnDays = warnDays;
        notifyDataSetChanged();
    }

    public void setGrid(boolean grid) {
        this.grid = grid;
        notifyDataSetChanged();
    }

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

        PetAvatar.bind(holder.ivSpecies, pet);
        holder.tvPetName.setText(pet.getName());
        holder.tvPetInfo.setText(context.getString(R.string.pet_summary,
                pet.getSpecies().getLabel(context),
                Dates.formatAge(context, pet.getBirthDate())));
        holder.itemView.setOnClickListener(e -> onPetClick.accept(pet));

        // COUNTDOWN
        Event next = nextEvents.get(pet.getId());
        holder.tvNextEvent.setVisibility(next == null ? View.GONE : View.VISIBLE);
        holder.pbNextEvent.setVisibility(next == null ? View.GONE : View.VISIBLE);
        if (next != null) {
            holder.tvNextEvent.setText(context.getString(R.string.event_summary,
                    next.getTitle(), Dates.formatCountdown(context, next)));
            holder.pbNextEvent.setProgressTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(context, next.getState(warnDays).getColorRes())));
            holder.pbNextEvent.setProgress(next.getProgress());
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
