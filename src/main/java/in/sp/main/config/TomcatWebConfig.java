package in.sp.main.config;

import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Increases Tomcat's multipart/form-post size and part limits so multi-file forms
 * (casting briefs, vendor logos/documents, media uploads) never fail with HTTP 413.
 */
@Configuration
public class TomcatWebConfig {

    /** 100 MB expressed in bytes — covers the full multipart request. */
    private static final int MAX_POST_BYTES = 100 * 1024 * 1024;

    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcatMultipartCustomizer() {
        return factory -> factory.addConnectorCustomizers(connector -> {
            connector.setMaxPostSize(MAX_POST_BYTES);
            connector.setMaxSavePostSize(MAX_POST_BYTES);
            connector.setMaxPartCount(500);
            connector.setMaxParameterCount(10000);
        });
    }
}
