package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

/**
 * Hayvan türleri. Veritabanında İngilizce kod (DOG, CAT...) tutulur, ekranda çevrilmiş adı gösterilir.
 */
public enum Species {

    DOG(R.string.species_dog, R.drawable.ic_species_dog),
    CAT(R.string.species_cat, R.drawable.ic_species_cat),
    BIRD(R.string.species_bird, R.drawable.ic_species_bird),
    RABBIT(R.string.species_rabbit, R.drawable.ic_species_rabbit),
    FISH(R.string.species_fish, R.drawable.ic_species_fish);

    private final int labelRes;
    private final int iconRes;

    Species(int labelRes, int iconRes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
    }

    public int getLabelRes() {
        return labelRes;
    }

    public int getIconRes() {
        return iconRes;
    }

    /** Veritabanındaki kodu türe çevirir. Bilinmeyen kod gelirse köpek kabul edilir. */
    public static Species fromCode(String code) {
        try {
            return valueOf(code);
        } catch (IllegalArgumentException | NullPointerException e) {
            return DOG;
        }
    }
}
