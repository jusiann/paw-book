package com.jusiann.pawbook.view.vet;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Vet;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class VetAdapter extends RecyclerView.Adapter<VetAdapter.VetViewHolder> {
    private static final int METERS_PER_KM = 1000;

    private final List<Vet> vets = new ArrayList<>();
    private final Consumer<Vet> onOpenMap;

    public VetAdapter(Consumer<Vet> onOpenMap) {
        this.onOpenMap = onOpenMap;
    }

    public void setVets(List<Vet> newVets) {
        vets.clear();
        vets.addAll(newVets);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_vet, parent, false);
        return new VetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VetViewHolder holder, int position) {
        Vet vet = vets.get(position);
        Context context = holder.itemView.getContext();
        holder.tvVetName.setText(vet.getName().isEmpty() ? context.getString(R.string.vets_unnamed) : vet.getName());
        holder.tvVetAddress.setText(vet.getAddress());
        holder.tvVetAddress.setVisibility(vet.getAddress().isEmpty() ? View.GONE : View.VISIBLE);
        holder.tvDistance.setText(formatDistance(context, vet.getDistanceMeters()));
        holder.btnMap.setOnClickListener(e -> onOpenMap.accept(vet));
        holder.itemView.setOnClickListener(e -> onOpenMap.accept(vet));
    }

    private static String formatDistance(Context context, float meters) {
        if (meters < METERS_PER_KM)
            return context.getString(R.string.distance_m, Math.round(meters));
        return context.getString(R.string.distance_km, new DecimalFormat("0.0").format(meters / METERS_PER_KM));
    }

    @Override
    public int getItemCount() {
        return vets.size();
    }

    static class VetViewHolder extends RecyclerView.ViewHolder {
        final TextView tvVetName;
        final TextView tvVetAddress;
        final TextView tvDistance;
        final MaterialButton btnMap;

        VetViewHolder(View itemView) {
            super(itemView);
            tvVetName = itemView.findViewById(R.id.tvVetName);
            tvVetAddress = itemView.findViewById(R.id.tvVetAddress);
            tvDistance = itemView.findViewById(R.id.tvDistance);
            btnMap = itemView.findViewById(R.id.btnMap);
        }
    }
}
