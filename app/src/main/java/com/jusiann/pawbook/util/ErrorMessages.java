package com.jusiann.pawbook.util;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.data.SupabaseClient.Response;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;

public final class ErrorMessages {
    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    private ErrorMessages() {
    }

    public static int of(Exception error) {
        if (error instanceof SocketTimeoutException)
            return R.string.err_timeout;
        if (error instanceof IOException)
            return R.string.err_network;
        return R.string.err_unknown;
    }

    public static int of(Response response) {
        String code = "";
        try {
            JSONObject json = new JSONObject(response.body);
            code = json.optString("error_code", json.optString("error", ""));
        } catch (JSONException ignored) {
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
        if (response.code == HTTP_TOO_MANY_REQUESTS)
            return R.string.err_rate_limit;
        if (response.code == HttpURLConnection.HTTP_UNAUTHORIZED)
            return R.string.err_session_expired;
        return R.string.err_unknown;
    }
}
