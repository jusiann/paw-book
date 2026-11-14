package com.jusiann.pawbook.util;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.SupabaseClient.Response;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.SocketTimeoutException;

/**
 * Hataları kullanıcıya gösterilecek mesaja (strings.xml kaynağına) çevirir.
 */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    /** Bağlantı ve ayrıştırma hataları. */
    public static int of(Exception error) {
        if (error instanceof SocketTimeoutException)
            return R.string.err_timeout;
        if (error instanceof IOException)
            return R.string.err_network;
        return R.string.err_unknown;
    }

    /**
     * Supabase'in hata yanıtı. Auth { error_code, msg }, REST { code, message } biçiminde döner.
     */
    public static int of(Response response) {
        String code = "";
        try {
            JSONObject json = new JSONObject(response.body);
            code = json.optString("error_code", json.optString("error", ""));
        } catch (JSONException ignored) {
            // Gövde JSON değilse durum koduna bakılır
        }

        switch (code) {
            case "invalid_credentials":
            case "invalid_grant":
                return R.string.err_invalid_credentials;
            case "user_already_exists":
            case "email_exists":
                return R.string.err_user_exists;
            case "weak_password":
                return R.string.err_weak_password;
            case "email_not_confirmed":
                return R.string.err_email_not_confirmed;
            default:
                break;
        }
        if (response.code == 429)
            return R.string.err_rate_limit;
        if (response.code == 401)
            return R.string.err_session_expired;
        return R.string.err_unknown;
    }
}
