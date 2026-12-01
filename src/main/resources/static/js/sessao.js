// Sessao do colaborador (RF01): o JWT devolvido por POST /api/auth/login.
// Fica so nesta aba (sessionStorage) e vai em toda chamada como "Authorization: Bearer <token>".
// Na home (index.html) nao ha guarda; nas outras paginas, sem token valido volta para a home.

const CHAVE_SESSAO = "plataforma.sessao";

function sessaoAtual() {
    try {
        const sessao = JSON.parse(sessionStorage.getItem(CHAVE_SESSAO));
        return sessao && new Date(sessao.expiraEm) > new Date() ? sessao : null;
    } catch (ignored) {
        return null;
    }
}

function guardarSessao(sessao) {
    try {
        sessionStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao));
    } catch (ignored) {
        // sem sessionStorage: a sessao dura so ate sair desta pagina
    }
}

// cabecalhos de toda chamada a /api. X-Requested-With evita a janela de login do navegador
// (o Spring nao manda "WWW-Authenticate: Basic" quando ve esse cabecalho).
function cabecalhosAuth() {
    const sessao = sessaoAtual();
    const headers = { "X-Requested-With": "XMLHttpRequest" };
    if (sessao) headers.Authorization = "Bearer " + sessao.token;
    return headers;
}

function sair() {
    try {
        sessionStorage.removeItem(CHAVE_SESSAO);
    } catch (ignored) {
        // nada a limpar
    }
    location.href = "/";
}

(function guardaDaPagina() {
    const naHome = location.pathname === "/" || location.pathname === "/index.html";
    const sessao = sessaoAtual();
    if (naHome) {
        if (sessao) location.replace("/painel.html");
        return;
    }
    if (!sessao) {
        location.replace("/");
        return;
    }
    // rodape da barra lateral: "Ola, Nome" e o link Sair
    const rodape = document.querySelector(".sidebar-rodape");
    if (rodape) {
        const quem = document.createElement("p");
        quem.className = "quem";
        quem.textContent = `Olá, ${sessao.nome}`;
        const link = document.createElement("a");
        link.href = "/";
        link.textContent = "Sair";
        link.onclick = evento => { evento.preventDefault(); sair(); };
        rodape.prepend(quem, link);
    }
})();
