package com.exemplo.usuario.shared.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

// Sem LLM_API_KEY o Spring AI do Gemini derruba a aplicacao na subida
// ("project-id must be set"). Aqui o RAG e desligado nesse caso e o resto do core
// sobe normal; o modulo recomendacao responde 503 (RagDesligadoController).
// Roda depois do ConfigData, entao ja enxerga o .env importado no application.properties.
public class RagSemChaveEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String PROPRIEDADE_HABILITADO = "plataforma.rag.habilitado";
    private static final String CONEXAO_EMBEDDING =
            "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        if (StringUtils.hasText(env.getProperty("spring.ai.google.genai.api-key"))) {
            return;
        }
        Map<String, Object> props = new LinkedHashMap<>();
        props.put(PROPRIEDADE_HABILITADO, "false");
        props.put("spring.ai.model.chat", "none");
        props.put("spring.ai.model.embedding.text", "none");
        props.put("spring.ai.vectorstore.type", "none");
        props.put("spring.ai.chat.client.enabled", "false");
        props.put("spring.autoconfigure.exclude", comExclusao(env.getProperty("spring.autoconfigure.exclude")));
        env.getPropertySources().addFirst(new MapPropertySource("rag-sem-chave", props));
    }

    private static String comExclusao(String atual) {
        if (!StringUtils.hasText(atual)) {
            return CONEXAO_EMBEDDING;
        }
        return atual.contains(CONEXAO_EMBEDDING) ? atual : atual + "," + CONEXAO_EMBEDDING;
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
