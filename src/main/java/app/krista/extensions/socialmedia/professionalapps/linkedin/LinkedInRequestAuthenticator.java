package app.krista.extensions.socialmedia.professionalapps.linkedin;

import app.krista.extension.authorization.MustAuthenticateException;
import app.krista.extension.authorization.MustAuthorizeException;
import app.krista.extension.authorization.RequestAuthenticator;
import app.krista.extension.request.ProtoRequest;
import app.krista.extension.request.ProtoResponse;
import app.krista.model.field.NamedField;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * API-key request authenticator (auth pattern A) — there is no OAuth flow.
 *
 * <p>The administrator pastes a pre-issued key on the Setup tab, so the invoker itself is the
 * authenticated account and there is nothing to authorise interactively.
 *
 * <p>Built with plain {@code new} from {@link LinkedInExtension}'s constructor, never by HK2: it
 * carries no {@code @Service}/{@code @Inject}, because HK2 cannot bind the bare {@code String}
 * invoker id in this container and a failure here would blank every custom tab.
 */
public class LinkedInRequestAuthenticator implements RequestAuthenticator {

    private final String invokerId;

    public LinkedInRequestAuthenticator(String invokerId) {
        this.invokerId = invokerId;
    }

    @Override
    public String getScheme() {
        return "API_KEY";
    }

    @Override
    public Set<String> getSupportedProtocols() {
        return Set.of("http");
    }

    @Override
    public String getAuthenticatedAccountId(ProtoRequest request) {
        // Key-based: the invoker is the authenticated account.
        return invokerId;
    }

    @Override
    public boolean setServiceAuthorization(String authorization) {
        return false;
    }

    @Override
    public Map<String, NamedField> getAttributeFields() {
        return Collections.emptyMap();
    }

    @Override
    public ProtoResponse getMustAuthenticateResponse(MustAuthenticateException exception, ProtoRequest request) {
        return null;
    }

    @Override
    public AuthorizationResponse getMustAuthenticateResponse(MustAuthenticateException exception) {
        return new AuthorizationResponse(null, List.of());
    }

    @Override
    public ProtoResponse getMustAuthorizeResponse(MustAuthorizeException exception, ProtoRequest request) {
        return null;
    }

    @Override
    public AuthorizationResponse getMustAuthorizeResponse(MustAuthorizeException exception) {
        return new AuthorizationResponse(null, List.of());
    }
}
