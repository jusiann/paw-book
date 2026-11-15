package com.jusiann.pawbook.util;

import android.util.Patterns;

import com.jusiann.pawbook.R;

/**
 * Form doğrulama kuralları. Her metot hata varsa mesajın kaynak id'sini, yoksa null döndürür.
 */
public final class Validators {

    // Supabase Auth'un varsayılan en kısa şifre uzunluğu
    public static final int PASSWORD_MIN_LENGTH = 6;

    private Validators() {
    }

    public static Integer validateName(String name) {
        if (name.isEmpty())
            return R.string.err_name_empty;
        return null;
    }

    public static Integer validateEmail(String email) {
        if (email.isEmpty())
            return R.string.err_email_empty;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches())
            return R.string.err_email_invalid;
        return null;
    }

    /** Girişte yalnızca boş olup olmadığına bakılır, uzunluğu Supabase kontrol eder. */
    public static Integer validatePasswordFilled(String password) {
        if (password.isEmpty())
            return R.string.err_password_empty;
        return null;
    }

    public static Integer validateNewPassword(String password) {
        if (password.isEmpty())
            return R.string.err_password_empty;
        if (password.length() < PASSWORD_MIN_LENGTH)
            return R.string.err_password_short;
        return null;
    }

    public static Integer validatePasswordMatch(String password, String confirm) {
        if (!password.equals(confirm))
            return R.string.err_password_mismatch;
        return null;
    }

    // HAYVAN FORMU
    public static Integer validatePetName(String name) {
        if (name.isEmpty())
            return R.string.err_pet_name_empty;
        return null;
    }

    /** birthDate yyyy-MM-dd biçiminde ya da seçilmediyse null. */
    public static Integer validateBirthDate(String birthDate) {
        if (birthDate == null)
            return R.string.err_birth_date_empty;
        if (Dates.isFuture(birthDate))
            return R.string.err_birth_date_future;
        return null;
    }

    public static Integer validateWeight(String weight) {
        if (weight.isEmpty())
            return R.string.err_weight_empty;
        if (Forms.parseDecimal(weight) <= 0)
            return R.string.err_weight_invalid;
        return null;
    }

    // OLAY FORMU
    public static Integer validateEventTitle(String title) {
        if (title.isEmpty())
            return R.string.err_event_title_empty;
        return null;
    }

    /** date yyyy-MM-dd biçiminde ya da seçilmediyse null. Geçmiş tarih de girilebilir (yapılmış bir aşıyı kaydetmek için). */
    public static Integer validateEventDate(String date) {
        if (date == null)
            return R.string.err_event_date_empty;
        return null;
    }
}
