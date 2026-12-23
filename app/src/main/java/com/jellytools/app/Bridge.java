package com.jellytools.app;

import android.content.Context;
import android.webkit.JavascriptInterface;

public class Bridge {
    private final Context ctx;

    public Bridge(Context c) {
        this.ctx = c.getApplicationContext();
    }

    @JavascriptInterface
    public void saveLoans(String json) {
        ctx.getSharedPreferences("jt", Context.MODE_PRIVATE)
                .edit().putString("loans", json).apply();
    }
}
