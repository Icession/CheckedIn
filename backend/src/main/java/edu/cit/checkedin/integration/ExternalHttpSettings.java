package edu.cit.checkedin.integration;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

/**
 * Time limits for every call to an outside service: Brevo, GitHub's email list, and GitHub's sign-in token and
 * profile calls (checkedin.http.* in application.properties). Covers NFR-023 / NFR-026: without them, a slow
 * service would make a sign-in request wait forever instead of failing with a clear message.
 */
@ConfigurationProperties(prefix = "checkedin.http")
public record ExternalHttpSettings(Duration connectTimeout, Duration readTimeout) {

    /** The HTTP connection settings with both time limits, used by RestClient and RestTemplate. */
    public SimpleClientHttpRequestFactory requestFactory() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeout);
        requestFactory.setReadTimeout(readTimeout);
        return requestFactory;
    }
}
