package cc.fascinated.monitor.mcp;

import cc.fascinated.monitor.support.IntegrationTestBase;
import cc.fascinated.monitor.support.TestAuthSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the rule that every tool's {@code @RequiresScope} is enforced, and that {@code tools/list} agrees with it. For each scope,
 * a token holding only that scope must see exactly the tools it can call, and every other tool must refuse it even
 * though it is hidden. A new tool without {@code @RequiresScope} fails at startup in {@code McpToolVisibility}, and a tool
 * that is listed but not enforced (or the reverse) fails here.
 */
class McpToolScopeCoverageTest extends IntegrationTestBase {
    private static final List<String> SCOPES = List.of("servers:read", "metrics:read", "alerts:read", "alerts:write");

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listedToolsAreExactlyTheOnesATokenCanCall() throws Exception {
        TestAuthSupport auth = new TestAuthSupport(this.mockMvc, this.objectMapper);
        McpTestSupport mcp = new McpTestSupport(this.mockMvc, this.objectMapper);
        String session = auth.register(TestAuthSupport.uniqueEmail(), "password-1234").token();

        String everything = mcp.createToken(session, "servers:read", "metrics:read", "alerts:write");
        Map<String, JsonNode> allTools = listTools(mcp, everything);
        assertThat(allTools).isNotEmpty();

        Set<String> listedForSomeScope = new HashSet<>();
        for (String scope : SCOPES) {
            String token = mcp.createToken(session, scope);
            Set<String> visible = listTools(mcp, token).keySet();
            assertThat(allTools.keySet()).as("tools listed for %s", scope).containsAll(visible);
            listedForSomeScope.addAll(visible);
            for (Map.Entry<String, JsonNode> tool : allTools.entrySet()) {
                McpTestSupport.ToolResult result = mcp.call(token, tool.getKey(),
                        dummyArguments(tool.getValue().get("inputSchema")));
                boolean refusedForScope = result.isError() && result.text().contains("missing the");
                assertThat(refusedForScope).as("%s with a %s token (listed: %s)", tool.getKey(), scope,
                        visible.contains(tool.getKey())).isEqualTo(!visible.contains(tool.getKey()));
            }
        }
        assertThat(listedForSomeScope).as("every tool is reachable with some scope").isEqualTo(allTools.keySet());
    }

    private Map<String, JsonNode> listTools(McpTestSupport mcp, String token) throws Exception {
        Map<String, JsonNode> tools = new HashMap<>();
        for (JsonNode tool : mcp.body(mcp.rpc(token, "tools/list", Map.of())).get("result").get("tools")) {
            tools.put(tool.get("name").asString(), tool);
        }
        return tools;
    }

    /** Type-correct placeholder values for every required argument. */
    private static Map<String, Object> dummyArguments(JsonNode schema) {
        Map<String, Object> arguments = new HashMap<>();
        JsonNode required = schema.get("required");
        if (required == null) {
            return arguments;
        }
        for (JsonNode field : required) {
            String name = field.asString();
            JsonNode property = schema.get("properties").get(name);
            if (property.has("enum")) {
                arguments.put(name, property.get("enum").get(0).asString());
                continue;
            }
            arguments.put(name, switch (property.get("type").asString()) {
                case "integer", "number" -> 1;
                case "boolean" -> true;
                case "array" -> java.util.List.of();
                case "object" -> Map.of();
                default -> "x";
            });
        }
        return arguments;
    }
}
