package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

/**
 * Hayvan türleri. Veritabanında İngilizce kod (DOG, CAT...) tutulur, ekranda çevrilmiş adı gösterilir.
 */
public enum Species {

    DOG(R.string.species_dog, R.drawable.ic_species_dog, R.array.vaccines_dog),
    CAT(R.string.species_cat, R.drawable.ic_species_cat, R.array.vaccines_cat),
    BIRD(R.string.species_bird, R.drawable.ic_species_bird, R.array.vaccines_bird),
    RABBIT(R.string.species_rabbit, R.drawable.ic_species_rabbit, R.array.vaccines_rabbit),
    FISH(R.string.species_fish, R.drawable.ic_species_fish, 0);

    private final int labelRes;
    private final int iconRes;
    // Türün hazır aşı listesi (string-array). Balıkta aşı olmadığı için 0
    private final int vaccinesRes;

    Species(int labelRes, int iconRes, int vaccinesRes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
        this.vaccinesRes = vaccinesRes;
    }

    public int getLabelRes() {
        return labelRes;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getVaccinesRes() {
        return vaccinesRes;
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
