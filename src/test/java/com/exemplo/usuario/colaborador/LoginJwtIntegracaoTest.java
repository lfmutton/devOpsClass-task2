package com.exemplo.usuario.colaborador;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// Home do site (RF01) de ponta a ponta, com a seguranca de verdade:
// criar conta sem login -> entrar -> usar a API com o JWT (Bearer).
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("h2")
class LoginJwtIntegracaoTest {

    @Autowired
    private TestRestTemplate rest;

    // o H2 e compartilhado entre os testes: cada teste usa um e-mail novo
    private String novoEmail() {
        return "colab-" + UUID.randomUUID() + "@empresa.com";
    }

    private ResponseEntity<Map> cadastrar(String email, String senha) {
        return rest.postForEntity("/api/colaboradores",
                Map.of("nome", "Ana", "email", email, "senha", senha), Map.class);
    }

    private ResponseEntity<Map> entrar(String email, String senha) {
        return rest.postForEntity("/api/auth/login", Map.of("email", email, "senha", senha), Map.class);
    }

    private ResponseEntity<String> listarCom(String authorization) {
        HttpHeaders headers = new HttpHeaders();
        if (authorization != null) {
            headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }
        return rest.exchange("/api/colaboradores", HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    @Test
    void criarContaEntrarEUsarAApiComOToken() {
        String email = novoEmail();

        assertThat(cadastrar(email, "segredo1").getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ResponseEntity<Map> login = entrar(email.toUpperCase(), "segredo1");

        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(login.getBody()).containsEntry("nome", "Ana").containsKeys("token", "expiraEm", "colaboradorId");
        String token = (String) login.getBody().get("token");
        assertThat(listarCom("Bearer " + token).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void cadastroNaoDevolveASenha() {
        ResponseEntity<Map> criado = cadastrar(novoEmail(), "segredo1");

        assertThat(criado.getBody()).doesNotContainKeys("senha", "senhaHash");
    }

    @Test
    void senhaErradaDa401() {
        String email = novoEmail();
        cadastrar(email, "segredo1");

        ResponseEntity<Map> login = entrar(email, "senha-errada");

        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login.getBody()).containsEntry("erro", "E-mail ou senha invalidos");
    }

    @Test
    void semTokenOuComTokenFalsoDa401() {
        assertThat(listarCom(null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(listarCom("Bearer nao.e.um-jwt").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void adminComBasicContinuaFuncionando() {
        ResponseEntity<String> r = rest.withBasicAuth("admin", "123456").getForEntity("/api/colaboradores", String.class);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ---------- cadastro unico + matricula de quem esta logado ----------

    private Map sessaoDeUmaContaNova() {
        String email = novoEmail();
        cadastrar(email, "segredo1");
        return entrar(email, "segredo1").getBody();
    }

    private String tokenDeUmaContaNova() {
        return (String) sessaoDeUmaContaNova().get("token");
    }

    private long cursoNovo() {
        ResponseEntity<Map> curso = rest.withBasicAuth("admin", "123456")
                .postForEntity("/api/cursos", Map.of("titulo", "Curso " + UUID.randomUUID()), Map.class);
        assertThat(curso.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return ((Number) curso.getBody().get("id")).longValue();
    }

    private <T> ResponseEntity<T> comToken(String token, HttpMethod metodo, String url, Object corpo, Class<T> tipo) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return rest.exchange(url, metodo, new HttpEntity<>(corpo, headers), tipo);
    }

    @Test
    void colaboradorLogadoSeMatriculaSemInformarOIdDeUsuario() {
        Map sessao = sessaoDeUmaContaNova();
        String token = (String) sessao.get("token");
        long cursoId = cursoNovo();

        ResponseEntity<Map> matricula = comToken(token, HttpMethod.POST, "/api/matriculas/minhas",
                Map.of("cursoId", cursoId), Map.class);
        ResponseEntity<List> minhas = comToken(token, HttpMethod.GET, "/api/matriculas/minhas", null, List.class);

        assertThat(matricula.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(matricula.getBody()).containsEntry("usuarioNome", "Ana");
        // cadastro unico: o usuario (aluno) tem o MESMO id do colaborador
        assertThat(((Number) matricula.getBody().get("usuarioId")).longValue())
                .isEqualTo(((Number) sessao.get("colaboradorId")).longValue());
        assertThat(minhas.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(minhas.getBody()).hasSize(1);
    }

    @Test
    void cadaColaboradorVeSoAsProprias() {
        String ana = tokenDeUmaContaNova();
        String outra = tokenDeUmaContaNova();
        comToken(ana, HttpMethod.POST, "/api/matriculas/minhas", Map.of("cursoId", cursoNovo()), Map.class);

        ResponseEntity<List> daOutra = comToken(outra, HttpMethod.GET, "/api/matriculas/minhas", null, List.class);

        assertThat(daOutra.getBody()).isEmpty();
    }

    @Test
    void adminComBasicNaoTemMatriculasProprias() {
        ResponseEntity<Map> r = rest.withBasicAuth("admin", "123456")
                .getForEntity("/api/matriculas/minhas", Map.class);

        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r.getBody()).containsEntry("erro", "Disponivel so para colaborador logado pela home");
    }
}
