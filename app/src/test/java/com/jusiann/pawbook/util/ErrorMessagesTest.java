package com.jusiann.pawbook.util;

import static org.junit.Assert.assertEquals;

import com.jusiann.pawbook.R;

import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;

public class ErrorMessagesTest {
    @Test
    public void exceptionsMapToUserMessages() {
        assertEquals(R.string.err_timeout, ErrorMessages.of(new SocketTimeoutException()));
        assertEquals(R.string.err_network, ErrorMessages.of(new IOException()));
        assertEquals(R.string.err_unknown, ErrorMessages.of(new IllegalStateException()));
    }
}
