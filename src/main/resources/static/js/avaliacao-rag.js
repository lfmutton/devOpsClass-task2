// Pagina de avaliacao do RAG: lista os traces, pede a avaliacao RAGAS e mostra as notas.
// Usa api(), entrar() e mostrarMensagem() de rag-comum.js.
// As recomendacoes sao feitas na outra aba (recomendacoes.html); cada uma vira um trace aqui.

const NOTAS = [
    ["faithfulness", "Fidelidade"],
    ["answer_relevancy", "Relevância"],
    ["context_precision", "Precisão ctx"],
    ["context_recall", "Recall ctx"]
];
const acompanhando = new Set();

function aoEntrar() {
    carregarTudo();
}

// ---------- montagem do HTML (textContent em tudo que vem da API: nada de HTML injetado) ----------

function celula(conteudo, classe) {
    const td = document.createElement("td");
    if (classe) td.className = classe;
    if (conteudo instanceof Node) td.appendChild(conteudo); else td.textContent = conteudo ?? "";
    return td;
}

function barraNota(rotulo, valor) {
    const linha = document.createElement("div");
    linha.className = "nota";
    const nome = document.createElement("span");
    nome.className = "rotulo";
    nome.textContent = rotulo;
    const barra = document.createElement("span");
    barra.className = "barra";
    const preenchido = document.createElement("i");
    preenchido.style.width = valor == null ? "0%" : Math.round(valor * 100) + "%";
    barra.appendChild(preenchido);
    const numero = document.createElement("span");
    numero.className = "valor";
    numero.textContent = valor == null ? "-" : valor.toFixed(2);
    linha.append(nome, barra, numero);
    return linha;
}

function notasDe(job) {
    if (emAndamento(job)) return document.createTextNode(job.status === "PENDENTE" ? "na fila..." : "calculando...");
    if (job.status === "FALHOU") return document.createTextNode(motivoDaFalha(job.erro));
    const bloco = document.createElement("div");
    NOTAS.filter(([chave]) => job.notas && chave in job.notas)
        .forEach(([chave, rotulo]) => bloco.appendChild(barraNota(rotulo, job.notas[chave])));
    return bloco;
}

// Traduz os erros mais comuns do juiz (plano gratuito do Gemini) para quem le a tabela.
function motivoDaFalha(erro) {
    const texto = (erro || "").trim();
    if (texto.startsWith("TimeoutError")) return "Tempo esgotado: o juiz (Gemini) demorou demais. Tente de novo.";
    if (texto.includes("429")) return "Cota do Gemini esgotada no momento. Tente de novo em 1 minuto.";
    if (texto.includes("reiniciou")) return "Interrompida: o serviço de avaliação reiniciou.";
    return texto || "falhou";
}

// PENDENTE = esperando na fila avaliacao.solicitada; EM_EXECUCAO = o worker ja pegou
function emAndamento(job) {
    return job.status === "PENDENTE" || job.status === "EM_EXECUCAO";
}

function selo(status) {
    const span = document.createElement("span");
    // cores do tema: liberado = verde, bloqueado = vermelho, pendente = amarelo
    span.className = "badge " + ({ CONCLUIDA: "liberado", FALHOU: "bloqueado", EM_EXECUCAO: "pendente", PENDENTE: "neutro" }[status] || "neutro");
    span.textContent = { PENDENTE: "na fila", EM_EXECUCAO: "calculando", CONCLUIDA: "concluída", FALHOU: "falhou" }[status] || status;
    return span;
}

function dataCurta(iso) {
    return iso ? new Date(iso).toLocaleString("pt-BR") : "";
}

// ---------- telas ----------

function desenharTraces(traces) {
    const corpo = document.getElementById("traces");
    corpo.replaceChildren();
    traces.forEach(t => {
        const tr = document.createElement("tr");
        const referencia = document.createElement("input");
        referencia.placeholder = "ex.: SQL Basico cobre sql";
        const botao = document.createElement("button");
        botao.textContent = "Avaliar";
        botao.onclick = () => avaliar(t.id, referencia.value, botao);
        tr.append(
            celula("#" + t.id + " · " + dataCurta(t.criadoEm)),
            celula(t.pergunta),
            celula(t.resposta, "resposta"),
            celula(String(t.contextos.length)),
            celula(referencia),
            celula(botao));
        corpo.appendChild(tr);
    });
    if (!traces.length) corpo.appendChild(linhaVazia(6, "Nenhuma recomendação ainda. Faça uma em POST /api/recomendacoes."));
}

function desenharAvaliacoes(jobs) {
    const corpo = document.getElementById("avaliacoes");
    corpo.replaceChildren();
    jobs.forEach(job => {
        const tr = document.createElement("tr");
        tr.append(celula("#" + job.traceId), celula(selo(job.status)), celula(notasDe(job)), celula(dataCurta(job.solicitadaEm)));
        corpo.appendChild(tr);
    });
    if (!jobs.length) corpo.appendChild(linhaVazia(4, "Nenhuma avaliação pedida ainda."));
}

function desenharResumo(jobs) {
    const concluidas = jobs.filter(j => j.status === "CONCLUIDA");
    const media = chave => {
        const valores = concluidas.map(j => j.notas && j.notas[chave]).filter(v => v != null);
        return valores.length ? (valores.reduce((a, b) => a + b, 0) / valores.length).toFixed(2) : "-";
    };
    const cartoes = [
        ["Avaliações concluídas", String(concluidas.length)],
        ["Falharam", String(jobs.filter(j => j.status === "FALHOU").length)],
        ["Fidelidade média", media("faithfulness")],
        ["Relevância média", media("answer_relevancy")]
    ];
    const resumo = document.getElementById("resumo");
    resumo.replaceChildren(...cartoes.map(([rotulo, valor]) => {
        const div = document.createElement("div");
        div.className = "cartao";
        const span = document.createElement("span");
        span.textContent = rotulo;
        const strong = document.createElement("strong");
        strong.textContent = valor;
        div.append(span, strong);
        return div;
    }));
}

function linhaVazia(colunas, texto) {
    const tr = document.createElement("tr");
    const td = celula(texto, "pequeno");
    td.colSpan = colunas;
    tr.appendChild(td);
    return tr;
}

// ---------- acoes ----------

async function carregarTudo() {
    try {
        const [traces, jobs] = await Promise.all([api("/traces"), api("/avaliacoes")]);
        desenharTraces(traces);
        desenharAvaliacoes(jobs);
        desenharResumo(jobs);
        jobs.filter(emAndamento).forEach(j => acompanhar(j.id));
    } catch (erro) {
        mostrarMensagem(erro.message, "erro");
    }
}

async function avaliar(traceId, referencia, botao) {
    botao.disabled = true;
    try {
        const corpo = referencia.trim() ? { referencia: referencia.trim() } : null;
        const job = await api("/traces/" + traceId + "/avaliacao",
            { method: "POST", body: corpo ? JSON.stringify(corpo) : undefined });
        mostrarMensagem("Avaliação do trace #" + traceId + " pedida. Leva de alguns segundos a 2 minutos.", "sucesso");
        acompanhar(job.id);
        await carregarTudo();
    } catch (erro) {
        mostrarMensagem(erro.message, "erro");
    } finally {
        botao.disabled = false;
    }
}

// Consulta a avaliacao a cada 3 s ate concluir ou falhar, e atualiza as tabelas.
function acompanhar(jobId) {
    if (acompanhando.has(jobId)) return;
    acompanhando.add(jobId);
    const consultar = async () => {
        try {
            const job = await api("/avaliacoes/" + jobId);
            if (emAndamento(job)) { setTimeout(consultar, 3000); return; }
            acompanhando.delete(jobId);
            await carregarTudo();
        } catch (erro) {
            acompanhando.delete(jobId);
        }
    };
    setTimeout(consultar, 3000);
}

carregarTudo();
