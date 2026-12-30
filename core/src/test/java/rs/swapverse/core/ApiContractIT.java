package rs.swapverse.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;

/** The paths in openapi.yaml, which the web app is built from, are exactly the ones the service answers. */
class ApiContractIT extends IntegrationTest {
    private static final Path CONTRACT = Path.of("../frontend/packages/api/openapi.yaml");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlers;

    @Test
    void serviceAnswersExactlyTheAgreedPaths() throws IOException {
        Map<String, Map<String, Map<String, Object>>> contract = new Yaml().load(Files.readString(CONTRACT));
        Set<String> agreed = new TreeSet<>();
        contract.get("paths").forEach((path, methods) -> methods.keySet().forEach(m -> agreed.add(m.toUpperCase() + " " + path)));

        Set<String> served = new TreeSet<>();
        handlers.getHandlerMethods().keySet().forEach(mapping -> mapping.getPatternValues().stream()
                .filter(path -> path.startsWith("/api/"))
                .forEach(path -> mapping.getMethodsCondition().getMethods().forEach(m -> served.add(m + " " + path))));

        assertThat(served).isEqualTo(agreed);
    }
}
