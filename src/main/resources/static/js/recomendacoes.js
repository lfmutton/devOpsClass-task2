// Pagina de recomendacao de cursos (RAG). Usa api() e mostrarMensagem() de rag-comum.js.
// Sem colaboradorId: a recomendacao so precisa de nivel e competencias (RNF03).

function aoEntrar() {
    recomendar();
}

async function recomendar() {
    const competencias = document.getElementById("competencias").value
        .split(",").map(c => c.trim()).filter(Boolean);
    if (!competencias.length) {
        mostrarMensagem("Informe ao menos uma competência.", "erro");
        return;
    }
    const botao = document.getElementById("botaoRecomendar");
    botao.disabled = true;
    botao.textContent = "Recomendando...";
    try {
        const resposta = await api("", {
            method: "POST",
            body: JSON.stringify({ nivel: document.getElementById("nivel").value, competencias })
        });
        desenharRecomendacao(resposta.cursos);
    } catch (erro) {
        mostrarMensagem(erro.message, "erro");
    } finally {
        botao.disabled = false;
        botao.textContent = "Recomendar";
    }
}

// textContent em tudo que vem da API: nada de HTML injetado.
function desenharRecomendacao(cursos) {
    const area = document.getElementById("recomendacao");
    area.replaceChildren();
    if (!cursos.length) {
        const vazio = document.createElement("p");
        vazio.className = "pequeno";
        vazio.textContent = "Nenhum curso do catálogo cobre essas competências.";
        area.appendChild(vazio);
        return;
    }
    cursos.forEach(curso => {
        const cartao = document.createElement("div");
        cartao.className = "curso";
        const titulo = document.createElement("h3");
        titulo.textContent = curso.titulo;
        const motivo = document.createElement("p");
        motivo.className = "motivo";
        motivo.textContent = curso.motivo;
        cartao.append(titulo, motivo);
        // fontes: o curso e os trechos de documentos (ementa...) que embasaram o motivo
        curso.fontes.forEach(fonte => {
            const linha = document.createElement("p");
            linha.className = "fonte";
            const nome = document.createElement("b");
            nome.textContent = fonte.titulo + ": ";
            linha.append(nome, document.createTextNode(fonte.trecho));
            cartao.appendChild(linha);
        });
        area.appendChild(cartao);
    });
}
