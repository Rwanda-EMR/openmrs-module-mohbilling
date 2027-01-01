package org.openmrs.module.mohbilling.irembo;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import org.openmrs.module.mohbilling.irembo.util.Environment;
import org.openmrs.module.mohbilling.irembo.util.IremboHttpLogInterceptor;
import org.openmrs.module.mohbilling.irembo.util.IremboHttpTimeouts;

abstract public class Config {
    /**
     * Irembo Pay v2 responses include paymentLinkUrl on invoice and batch invoice payloads.
     */
    protected static final String API_VERSION = "2";

    private static final Object HTTP_CLIENT_LOCK = new Object();
    private static OkHttpClient sharedHttpClient;
    private static String sharedHttpClientSignature;

    protected String apiKey;
    protected Environment environment;
    protected String baseUrl;

    public Config(String apiKey, Environment environment) {
        this.apiKey = apiKey;
        this.environment = environment;
        switch (environment) {
            case SANDBOX:
                baseUrl = "https://api.sandbox.irembopay.com/payments";
                break;
            case CHECKOUT:
                baseUrl = "https://checkout.uat.irembopay.com/payments";
                break;
            case PRODUCTION:
                baseUrl = "https://api.irembopay.com/payments";
                break;

        }
    }

    /**
     * Shared OkHttp client for all Irembo Pay HTTP calls (connection pooling + consistent timeouts).
     * Timeouts come from global properties and are reapplied when those values change.
     */
    protected OkHttpClient httpClient() {
        IremboHttpTimeouts timeouts = IremboHttpTimeouts.current();
        String signature = timeouts.signature();
        OkHttpClient existing = sharedHttpClient;
        if (existing != null && signature.equals(sharedHttpClientSignature)) {
            return existing;
        }
        synchronized (HTTP_CLIENT_LOCK) {
            if (sharedHttpClient == null || !signature.equals(sharedHttpClientSignature)) {
                sharedHttpClient = new OkHttpClient.Builder()
                        .connectTimeout(timeouts.getConnectSeconds(), TimeUnit.SECONDS)
                        .readTimeout(timeouts.getReadSeconds(), TimeUnit.SECONDS)
                        .writeTimeout(timeouts.getWriteSeconds(), TimeUnit.SECONDS)
                        .callTimeout(timeouts.getCallSeconds(), TimeUnit.SECONDS)
                        .addInterceptor(new IremboHttpLogInterceptor())
                        .build();
                sharedHttpClientSignature = signature;
            }
            return sharedHttpClient;
        }
    }

    protected void applyStandardHeaders(okhttp3.Request.Builder builder) {
        builder.addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .addHeader("irembopay-secretKey", apiKey)
                .addHeader("X-API-Version", API_VERSION)
                .addHeader("User-Agent", "IremboPaySDK");
    }

    protected okhttp3.Request.Builder newAuthenticatedRequest(String url) {
        okhttp3.Request.Builder builder = new okhttp3.Request.Builder().url(url);
        applyStandardHeaders(builder);
        return builder;
    }

    protected String checkoutBaseUrl() {
        if (environment == Environment.PRODUCTION) {
            return "https://checkout.irembopay.com/";
        }
        if (environment == Environment.CHECKOUT) {
            return "https://checkout.uat.irembopay.com/";
        }
        return "https://checkout.sandbox.irembopay.com/";
    }
}
