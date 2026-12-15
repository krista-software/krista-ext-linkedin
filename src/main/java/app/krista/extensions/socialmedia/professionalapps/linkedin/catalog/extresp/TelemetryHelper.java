package app.krista.extensions.socialmedia.professionalapps.linkedin.catalog.extresp;

import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Request telemetry: start → success / error, with timing.
 *
 * <p>Emitted as structured log records rather than through a metrics SDK, so this class injects
 * nothing and can never fail to construct — a service that cannot be built by HK2 takes the whole
 * extension's custom tabs down with it, and telemetry is not worth that risk.
 *
 * <p>Attributes are deliberately LOW-CARDINALITY: the operation name, a status, and an exception
 * class name. Never an id, a URL, a persona, a post body, or any part of a credential. Recording
 * never throws — every method swallows its own failures.
 */
@Service
public class TelemetryHelper {

    private static final Logger LOG = LoggerFactory.getLogger(TelemetryHelper.class);

    /** @return the start timestamp to hand back to {@link #recordSuccess} / {@link #recordError} */
    public long start(String operation) {
        try {
            LOG.debug("telemetry {}.requests +1", operation);
        } catch (RuntimeException ignored) {
            // telemetry must never break business logic
        }
        return System.currentTimeMillis();
    }

    public void recordSuccess(String operation, long startTime, Map<String, String> tags) {
        try {
            Map<String, String> all = withStatus(tags, "success");
            LOG.info("telemetry {}.success +1 duration={}ms tags={}", operation, elapsed(startTime), all);
        } catch (RuntimeException ignored) {
            LOG.trace("telemetry success failed for {}", operation);
        }
    }

    public void recordError(String operation, long startTime, Exception ex, Map<String, String> tags) {
        try {
            Map<String, String> all = withStatus(tags, "error");
            all.put("error_class", ex == null ? "Unknown" : ex.getClass().getSimpleName());
            LOG.info("telemetry {}.failure +1 duration={}ms tags={}", operation, elapsed(startTime), all);
        } catch (RuntimeException ignored) {
            LOG.trace("telemetry error failed for {}", operation);
        }
    }

    private static Map<String, String> withStatus(Map<String, String> tags, String status) {
        Map<String, String> all = new LinkedHashMap<>(tags == null ? Map.of() : tags);
        all.put("status", status);
        return all;
    }

    private static long elapsed(long startTime) {
        return System.currentTimeMillis() - startTime;
    }
}
