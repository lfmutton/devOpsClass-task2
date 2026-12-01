// Home: abas Entrar e Cadastrar do colaborador (RF01).
// Cadastrar -> POST /api/colaboradores (201; 409 e-mail repetido; 400 dados invalidos) e ja entra.
// Entrar    -> POST /api/auth/login (devolve o JWT; 401 e-mail ou senha errados).

function mostrarMensagem(texto, tipo) {
    const el = document.getElementById("mensagem");
    el.textContent = texto;
    el.className = tipo;
}

function mostrarAba(aba) {
    const entrar = aba === "entrar";
    document.getElementById("form-entrar").hidden = !entrar;
    document.getElementById("form-cadastrar").hidden = entrar;
    document.getElementById("aba-entrar").classList.toggle("ativa", entrar);
    document.getElementById("aba-cadastrar").classList.toggle("ativa", !entrar);
    mostrarMensagem("", "");
}

// erro de validacao (400) vem como {"erros": {"campo": "mensagem"}}; os outros como {"erro": "..."}
function mensagemDeErro(corpo) {
    if (corpo && corpo.erros) return Object.values(corpo.erros).join(" · ");
    return (corpo && corpo.erro) || "Não foi possível concluir. Tente de novo.";
}

async function postar(url, dados) {
    const resposta = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Requested-With": "XMLHttpRequest" },
        body: JSON.stringify(dados)
    });
    const texto = await resposta.text();
    let corpo = null;
    try {
        corpo = texto ? JSON.parse(texto) : null;
    } catch (ignored) {
        // corpo nao era JSON
    }
    if (!resposta.ok) throw new Error(mensagemDeErro(corpo));
    return corpo;
}

async function abrirSessao(email, senha) {
    const sessao = await postar("/api/auth/login", { email, senha });
    guardarSessao(sessao);
    location.href = "/painel.html";
}

async function entrar(evento) {
    evento.preventDefault();
    try {
        await abrirSessao(
            document.getElementById("entrarEmail").value,
            document.getElementById("entrarSenha").value);
    } catch (erro) {
        mostrarMensagem(erro.message, "erro");
    }
}

async function cadastrar(evento) {
    evento.preventDefault();
    const dados = {
        nome: document.getElementById("cadNome").value,
        email: document.getElementById("cadEmail").value,
        senha: document.getElementById("cadSenha").value,
        cargo: document.getElementById("cadCargo").value || null,
        area: document.getElementById("cadArea").value || null
    };
    try {
        await postar("/api/colaboradores", dados);
        await abrirSessao(dados.email, dados.senha);
    } catch (erro) {
        mostrarMensagem(erro.message, "erro");
    }
}
