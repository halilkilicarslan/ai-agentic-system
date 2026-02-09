package com.agenticsystem.contracts;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import graphql.schema.idl.SchemaParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ContractFilesTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void graphqlSchemaShouldParse() throws Exception {
        try (InputStream stream = getResource("graphql/schema.graphqls")) {
            String schema = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertNotNull(new SchemaParser().parse(schema));
        }
    }

    @Test
    void kafkaSchemasShouldBeValidJsonSchemaDocuments() throws Exception {
        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
        validate(factory, "kafka/envelope.schema.json");
        validate(factory, "kafka/execution-intent.payload.schema.json");
        validate(factory, "kafka/execution-result.payload.schema.json");
    }

    private void validate(JsonSchemaFactory factory, String path) throws Exception {
        try (InputStream stream = getResource(path)) {
            JsonNode node = mapper.readTree(stream);
            JsonSchema schema = factory.getSchema(node);
            assertNotNull(schema, () -> "Schema not created for " + path);
        }
    }

    private InputStream getResource(String path) {
        InputStream stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalStateException("Missing resource: " + path);
        }
        return stream;
    }
}
