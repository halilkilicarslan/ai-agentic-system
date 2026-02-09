package com.agenticsystem.app.config;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.execution.instrumentation.ChainedInstrumentation;
import graphql.execution.instrumentation.Instrumentation;
import graphql.scalars.ExtendedScalars;
import org.springframework.boot.autoconfigure.graphql.GraphQlSourceBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.util.List;

@Configuration
public class GraphQlRuntimeConfig {

    @Bean
    public RuntimeWiringConfigurer runtimeWiringConfigurer() {
        return wiringBuilder -> wiringBuilder
                .scalar(ExtendedScalars.DateTime)
                .scalar(ExtendedScalars.GraphQLLong)
                .scalar(ExtendedScalars.Json);
    }

    @Bean
    public GraphQlSourceBuilderCustomizer graphQlSourceBuilderCustomizer(BackendProperties properties) {
        return builder -> builder.configureGraphQl(graphQlBuilder -> {
            Instrumentation instrumentation = new ChainedInstrumentation(List.of(
                    new MaxQueryDepthInstrumentation(properties.getGraphql().getDepth()),
                    new MaxQueryComplexityInstrumentation(properties.getGraphql().getComplexity())
            ));
            graphQlBuilder.instrumentation(instrumentation);
        });
    }
}
