package com.exemplo.usuario.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

class RagSemChaveEnvironmentPostProcessorTest {

    private static final String EXCLUSAO =
            "org.springframework.ai.model.google.genai.autoconfigure.embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration";

    private final RagSemChaveEnvironmentPostProcessor processor = new RagSemChaveEnvironmentPostProcessor();

    private StandardEnvironment ambiente(Map<String, Object> props) {
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("teste", props));
        return env;
    }

    @Test
    void semChaveDesligaORag() {
        StandardEnvironment env = ambiente(Map.of("spring.ai.google.genai.api-key", ""));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("plataforma.rag.habilitado")).isEqualTo("false");
        assertThat(env.getProperty("spring.ai.model.chat")).isEqualTo("none");
        assertThat(env.getProperty("spring.ai.vectorstore.type")).isEqualTo("none");
        assertThat(env.getProperty("spring.autoconfigure.exclude")).isEqualTo(EXCLUSAO);
    }

    @Test
    void semChaveMantemExclusoesQueJaExistiam() {
        StandardEnvironment env = ambiente(Map.of("spring.autoconfigure.exclude", "com.exemplo.Outra"));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getProperty("spring.autoconfigure.exclude")).isEqualTo("com.exemplo.Outra," + EXCLUSAO);
    }

    @Test
    void comChaveNaoMexeEmNada() {
        StandardEnvironment env = ambiente(Map.of("spring.ai.google.genai.api-key", "abc"));

        processor.postProcessEnvironment(env, new SpringApplication());

        assertThat(env.getPropertySources().contains("rag-sem-chave")).isFalse();
        assertThat(env.getProperty("plataforma.rag.habilitado")).isNull();
    }
}
