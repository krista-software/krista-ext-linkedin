package app.krista.extensions.socialmedia.professionalapps.linkedin.catalog;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.ExtensionResponseBuilder;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.CatalogRequest;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Field;
import app.krista.extensions.socialmedia.professionalapps.linkedin.service.SuggestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Setup area — the standard Test Connection + Health Check requests.
 *
 * <p>Test Connection issues one real, minimal call against the configured text-generation endpoint,
 * so a pass proves the API Key, the Anthropic Version header and the Model id are all accepted — not
 * merely that the appliance has network access. The API key never reaches the response message.
 */
@Domain(id = "catEntryDomain_5890473e-5719-4bc1-970f-3bf36d4336c2",
        name = "Professional Apps",
        ecosystemId = "catEntryEcosystem_0666db5b-aeff-408c-9b44-f6a2b7bd81a7",
        ecosystemName = "Social Media",
        ecosystemVersion = "62948a81-d402-4973-8b28-5e39c3456db9")
public class SetupArea {

    private static final Logger LOG = LoggerFactory.getLogger(SetupArea.class);

    private final SuggestionService service;
    private final String invokerId;

    @Inject
    public SetupArea(SuggestionService service, Invoker invoker) {
        this.service = service;
        this.invokerId = invoker.getInvokerId();
    }

    @CatalogRequest(
            id = "localDomainRequest_3f2a9c14-7b58-4e61-9d02-1c7a4e5b8f30",
            name = "Test Connection",
            description = "Validate the API Key and reachability of the text-generation service",
            area = "Setup",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = true)
    @Field.Boolean(name = "Success", required = false)
    @Field.Text(name = "Message", required = false)
    public ExtensionResponse testConnection() {
        Map<String, Object> out = new LinkedHashMap<>();
        try {
            if (!service.isConfigured()) {
                out.put("Success", false);
                out.put("Message", "API Key is not configured. Enter it in the Setup tab, then try again.");
                return new ExtensionResponseBuilder().success(out).build();
            }
            service.verifyConnectivity();
            out.put("Success", true);
            out.put("Message", "Connected to " + service.getAttributes().getMessagesUrl()
                    + " using model " + service.getAttributes().getModel() + ".");
        } catch (Exception e) {
            // Full exception to the log; only the friendly message (never the key) to the caller.
            LOG.error("Test connection failed for invoker {}", invokerId, e);
            out.put("Success", false);
            out.put("Message", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        return new ExtensionResponseBuilder().success(out).build();
    }

    @CatalogRequest(
            id = "localDomainRequest_6b14d8e2-0c93-4a7f-8e55-2d9f1a6c47b8",
            name = "Health Check",
            description = "Check extension configuration and JVM health without calling the external service",
            area = "Setup",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = true)
    @Field.Boolean(name = "Is Healthy", required = false)
    @Field(name = "Heap Used MB", type = "Number", required = false)
    @Field.Text(name = "Details", required = false)
    public ExtensionResponse healthCheck() {
        Map<String, Object> out = new LinkedHashMap<>();
        MemoryMXBean memBean = ManagementFactory.getMemoryMXBean();
        long heapUsedMb = memBean.getHeapMemoryUsage().getUsed() / (1024 * 1024);
        boolean configured = service.isConfigured();
        out.put("Is Healthy", configured);
        out.put("Heap Used MB", (double) heapUsedMb);
        out.put("Details", configured
                ? "Configured for " + service.getAttributes().getMessagesUrl()
                        + " using model " + service.getAttributes().getModel() + "."
                : "API Key is not configured. Complete the Setup tab.");
        return new ExtensionResponseBuilder().success(out).build();
    }
}
