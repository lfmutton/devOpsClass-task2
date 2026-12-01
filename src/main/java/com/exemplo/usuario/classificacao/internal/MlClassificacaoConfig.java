package com.exemplo.usuario.classificacao.internal;

import java.net.http.HttpClient;
import java.time.Duration;

import com.exemplo.usuario.classificacao.ClassificacaoClient;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// Config do circuit breaker "ml" fica no application.properties (resilience4j.circuitbreaker.instances.ml.*)
@Configuration
public class MlClassificacaoConfig {

    static final String CIRCUIT_BREAKER = "ml";

    @Bean
    ClassificacaoClient classificacaoClient(
            @Value("${plataforma.ml.url:http://localhost:8000}") String url,
            @Value("${plataforma.ml.timeout:1500ms}") Duration timeout,
            @Value("${plataforma.ml.connect-timeout:500ms}") Duration connectTimeout,
            CircuitBreakerRegistry circuitBreakers) {
        return new MlClassificacaoHttpClient(
                restClient(url, timeout, connectTimeout),
                circuitBreakers.circuitBreaker(CIRCUIT_BREAKER));
    }

    static RestClient restClient(String url, Duration timeout, Duration connectTimeout) {
        // HTTP/1.1 fixo: o padrao do HttpClient tenta upgrade pra HTTP/2 (h2c) e o servidor
        // derruba o stream (RST_STREAM). O uvicorn do ml so fala HTTP/1.1 mesmo.
        HttpClient jdk = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(jdk);
        requests.setReadTimeout(timeout);
        return RestClient.builder().baseUrl(url).requestFactory(requests).build();
    }
}
