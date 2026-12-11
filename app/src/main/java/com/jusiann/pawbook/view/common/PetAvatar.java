package com.jusiann.pawbook.view.common;

import android.content.res.ColorStateList;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.model.Species;
import com.jusiann.pawbook.util.PetPhotos;
import com.jusiann.pawbook.util.Photos;

import java.io.File;

public final class PetAvatar {
    private static final int DEFAULT_SIZE_PX = 256;

    private PetAvatar() {
    }

    public static void bind(ImageView view, Pet pet) {
        File photo = PetPhotos.file(view.getContext(), pet.getId());
        if (photo.exists())
            showPhoto(view, photo);
        else
            showSpecies(view, pet.getSpecies());
    }

    public static void showPhoto(ImageView view, File photo) {
        ImageViewCompat.setImageTintList(view, null);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int width = view.getLayoutParams() != null ? view.getLayoutParams().width : 0;
        Photos.loadInto(view, photo.getAbsolutePath(), width > 0 ? width : DEFAULT_SIZE_PX);
    }

    public static void showSpecies(ImageView view, Species species) {
        view.setTag(null);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageResource(species.getIconRes());
        ImageViewCompat.setImageTintList(view,
                ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), R.color.ink)));
    }
}
