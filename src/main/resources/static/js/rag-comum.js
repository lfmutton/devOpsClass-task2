// Codigo comum das paginas do RAG (recomendacoes.html e avaliacao-rag.html):
// mensagens, login e chamadas a /api/recomendacoes.
// Senha: nada fixo no codigo. Se a API pedir login, a pagina mostra o formulario (#login)
// e guarda as credenciais so nesta aba (sessionStorage). Depois de entrar, chama aoEntrar()
// da pagina.

const API = "/api/recomendacoes";
const CHAVE_AUTH = "rag.auth";

function mostrarMensagem(texto, tipo) {
    const el = document.getElementById("mensagem");
    clearTimeout(mostrarMensagem._timer);
    el.textContent = texto;
    el.className = tipo;
    if (tipo === "sucesso") {
        mostrarMensagem._timer = setTimeout(() => { el.className = ""; el.textContent = ""; }, 4000);
    }
}

function lerAuth() {
    try { return sessionStorage.getItem(CHAVE_AUTH); } catch (e) { return null; }
}

function entrar() {
    const usuario = document.getElementById("usuario").value.trim();
    const senha = document.getElementById("senha").value;
    try { sessionStorage.setItem(CHAVE_AUTH, "Basic " + btoa(usuario + ":" + senha)); } catch (e) { /* sem storage */ }
    document.getElementById("senha").value = "";
    document.getElementById("login").hidden = true;
    mostrarMensagem("", "");
    aoEntrar();
}

async function api(caminho, opcoes = {}) {
    // JWT da sessao (sessao.js); o login Basic desta pagina fica so como alternativa (admin)
    const headers = { "Content-Type": "application/json", ...cabecalhosAuth() };
    const auth = lerAuth();
    if (!headers.Authorization && auth) headers.Authorization = auth;
    const resposta = await fetch(API + caminho, { ...opcoes, headers });
    if (resposta.status === 401) {
        document.getElementById("login").hidden = false;
        throw new Error("Entre com usuário e senha para continuar.");
    }
    const texto = await resposta.text();
    const corpo = texto ? JSON.parse(texto) : null;
    if (resposta.status === 503) {
        throw new Error((corpo && corpo.erro) || "Serviço indisponível no momento. Tente de novo.");
    }
    if (!resposta.ok) throw new Error((corpo && corpo.erro) || "Erro " + resposta.status);
    return corpo;
}
