package com.jusiann.pawbook.view.memory;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Memory;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Photos;

import java.util.List;
import java.util.function.Consumer;

// Aynı günün fotoğraflarını kitap gibi yana kaydırarak gösteren pencere
public final class MemoryPager {
    private static final int MAX_WIDTH_DP = 400;
    private static final int SIDE_MARGIN_DP = 24;

    private MemoryPager() {
    }

    public static void show(Activity activity, List<Memory> day, Consumer<Memory> onDelete) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_memory_pager, null);
        TextView tvCounter = view.findViewById(R.id.tvPagerCounter);
        RecyclerView rvPager = view.findViewById(R.id.rvPager);

        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.ThemeOverlay_PawBook_Dialog)
                .setView(view)
                .create();

        LinearLayoutManager layoutManager = new LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false);
        rvPager.setLayoutManager(layoutManager);
        rvPager.setAdapter(new PageAdapter(day, memory -> {
            dialog.dismiss();
            onDelete.accept(memory);
        }));
        PagerSnapHelper snapHelper = new PagerSnapHelper();
        snapHelper.attachToRecyclerView(rvPager);

        showCounter(activity, tvCounter, 0, day.size());
        rvPager.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                View snapped = snapHelper.findSnapView(layoutManager);
                if (snapped != null)
                    showCounter(activity, tvCounter, layoutManager.getPosition(snapped), day.size());
            }
        });

        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            float density = activity.getResources().getDisplayMetrics().density;
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(screenWidth - (int) (2 * SIDE_MARGIN_DP * density), (int) (MAX_WIDTH_DP * density));
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private static void showCounter(Activity activity, TextView tvCounter, int position, int total) {
        tvCounter.setText(activity.getString(R.string.memory_pager_counter, position + 1, total));
    }

    private static class PageAdapter extends RecyclerView.Adapter<PageAdapter.PageViewHolder> {
        private final List<Memory> memories;
        private final Consumer<Memory> onDelete;

        PageAdapter(List<Memory> memories, Consumer<Memory> onDelete) {
            this.memories = memories;
            this.onDelete = onDelete;
        }

        @NonNull
        @Override
        public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new PageViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_memory_page, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
            Memory memory = memories.get(position);
            Photos.loadInto(holder.ivPhoto, memory.getPhotoPath(),
                    holder.itemView.getResources().getDimensionPixelSize(R.dimen.memory_page));
            holder.tvNote.setText(memory.getNote());
            holder.tvDate.setText(Dates.format(holder.itemView.getContext(), memory.getDate()));
            holder.btnDelete.setOnClickListener(e -> onDelete.accept(memory));
        }

        @Override
        public int getItemCount() {
            return memories.size();
        }

        static class PageViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivPhoto;
            final TextView tvNote;
            final TextView tvDate;
            final MaterialButton btnDelete;

            PageViewHolder(View itemView) {
                super(itemView);
                ivPhoto = itemView.findViewById(R.id.ivPhoto);
                tvNote = itemView.findViewById(R.id.tvNote);
                tvDate = itemView.findViewById(R.id.tvDate);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }
}
