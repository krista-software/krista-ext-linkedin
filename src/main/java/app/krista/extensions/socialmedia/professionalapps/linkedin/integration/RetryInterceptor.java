package app.krista.extensions.socialmedia.professionalapps.linkedin.integration;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Retries only genuinely transient failures: {@code 429}, any {@code 5xx}, and {@link IOException}.
 * Other 4xx responses (400/401/403/404/422) are caller errors and are never retried.
 *
 * <p>Backoff is exponential with jitter. The previous response is closed before a retry so the
 * connection is released, and the interrupt flag is restored if the sleep is interrupted.
 */
public class RetryInterceptor implements Interceptor {

    private static final Logger LOG = LoggerFactory.getLogger(RetryInterceptor.class);

    private final int maxAttempts;
    private final long baseBackoffMillis;

    public RetryInterceptor() {
        this(3, 500L);
    }

    public RetryInterceptor(int maxAttempts, long baseBackoffMillis) {
        this.maxAttempts = Math.max(1, maxAttempts);
        this.baseBackoffMillis = Math.max(1L, baseBackoffMillis);
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        IOException lastFailure = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Response response = null;
            try {
                response = chain.proceed(request);
                if (!isRetryableStatus(response.code()) || attempt == maxAttempts) {
                    return response;
                }
                LOG.warn("Transient HTTP {} from {} (attempt {}/{}), retrying",
                        response.code(), request.url().encodedPath(), attempt, maxAttempts);
                response.close();
            } catch (IOException e) {
                lastFailure = e;
                if (response != null) {
                    response.close();
                }
                if (attempt == maxAttempts) {
                    throw e;
                }
                LOG.warn("Transport failure calling {} (attempt {}/{}): {}",
                        request.url().encodedPath(), attempt, maxAttempts, e.getMessage());
            }
            if (!sleepBeforeRetry(attempt)) {
                break;
            }
        }
        throw lastFailure != null
                ? lastFailure
                : new IOException("The text-generation service did not respond successfully after "
                        + maxAttempts + " attempts.");
    }

    static boolean isRetryableStatus(int code) {
        return code == 429 || code >= 500;
    }

    /** @return false if the thread was interrupted (caller should stop retrying) */
    private boolean sleepBeforeRetry(int attempt) {
        long backoff = baseBackoffMillis * (1L << (attempt - 1));
        long jitter = ThreadLocalRandom.current().nextLong(baseBackoffMillis);
        try {
            Thread.sleep(backoff + jitter);
            return true;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
