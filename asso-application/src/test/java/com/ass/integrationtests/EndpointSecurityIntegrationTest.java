package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * The URL-level security rule permits every request and relies on @PreAuthorize on each endpoint
 * (Java contract, section 10). This test is what makes forgetting it a failing build instead of a public endpoint.
 */
class EndpointSecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Test
    void everyApplicationEndpointDeclaresPreAuthorize() {
        List<String> checked = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> endpoint :
                requestMappingHandlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handlerMethod = endpoint.getValue();
            if (!handlerMethod.getBeanType().getPackageName().startsWith("com.ass")) {
                continue; // framework endpoints such as Swagger and the error page
            }
            checked.add(handlerMethod.toString());
            if (!handlerMethod.hasMethodAnnotation(PreAuthorize.class)) {
                missing.add(endpoint.getKey() + " -> " + handlerMethod);
            }
        }
        assertThat(checked).isNotEmpty();
        assertThat(missing).isEmpty();
    }
}
