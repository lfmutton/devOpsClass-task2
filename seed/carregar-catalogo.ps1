# Carrega o catalogo de exemplo (seed/catalogo.json) pela API do core.
# Pela API, cada curso e documento novo e indexado no RAG sozinho (listeners do modulo recomendacao).
#
# Nao apaga nada e pode rodar de novo:
# - curso que ja existe (mesmo titulo) e pulado (a API de cursos nao tem alteracao);
# - documento que ja existe (mesmo titulo) e atualizado com o texto do catalogo (PUT).
#
# Uso (na raiz do repositorio, com o core no ar):
#   .\seed\carregar-catalogo.ps1
#   .\seed\carregar-catalogo.ps1 -BaseUrl http://localhost:8080 -Usuario admin
# A senha vem de $env:CORE_ADMIN_PASSWORD; sem ela, o script pede na hora. Nunca fica no arquivo.
param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$Usuario = "admin",
    [string]$Arquivo = (Join-Path $PSScriptRoot "catalogo.json")
)

$ErrorActionPreference = "Stop"

$senha = $env:CORE_ADMIN_PASSWORD
if (-not $senha) {
    $segura = Read-Host "Senha do usuario $Usuario" -AsSecureString
    $senha = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura))
}
$token = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${Usuario}:${senha}"))
$cabecalhos = @{ Authorization = "Basic $token" }

function Invoke-Api([string]$Metodo, [string]$Caminho, $Corpo) {
    $parametros = @{ Method = $Metodo; Uri = "$BaseUrl$Caminho"; Headers = $cabecalhos }
    if ($null -ne $Corpo) {
        $parametros.ContentType = "application/json; charset=utf-8"
        $parametros.Body = [Text.Encoding]::UTF8.GetBytes(($Corpo | ConvertTo-Json -Depth 5))
    }
    return Invoke-RestMethod @parametros
}

function Get-MapaPorTitulo([string]$Caminho) {
    $mapa = @{}
    # Sem @(...): no PowerShell 5.1 a lista do Invoke-RestMethod sai da funcao como UM item;
    # @() embrulharia de novo e o "titulo" viraria todos os titulos juntos (e nada bateria).
    $lista = Invoke-Api "GET" $Caminho $null
    foreach ($item in $lista) { $mapa[$item.titulo] = $item.id }
    return $mapa
}

$catalogo = Get-Content $Arquivo -Raw -Encoding UTF8 | ConvertFrom-Json

# 1. Cursos
$cursos = Get-MapaPorTitulo "/api/cursos"
$criados = 0
foreach ($curso in $catalogo.cursos) {
    if ($cursos.ContainsKey($curso.titulo)) { continue }
    $novo = Invoke-Api "POST" "/api/cursos" @{ titulo = $curso.titulo; descricao = $curso.descricao }
    $cursos[$novo.titulo] = $novo.id
    $criados++
    Write-Host "curso criado: $($novo.id) $($novo.titulo)"
}
Write-Host "cursos: $criados criados, $($catalogo.cursos.Count - $criados) ja existiam"

# 2. Documentos (o campo "curso" do JSON vira o cursoId)
$documentos = Get-MapaPorTitulo "/api/documentos"
foreach ($doc in $catalogo.documentos) {
    $cursoId = $null
    if ($doc.curso) {
        if (-not $cursos.ContainsKey($doc.curso)) { throw "Curso '$($doc.curso)' do documento '$($doc.titulo)' nao existe" }
        $cursoId = $cursos[$doc.curso]
    }
    $corpo = @{ titulo = $doc.titulo; conteudo = $doc.conteudo; tipo = $doc.tipo; cursoId = $cursoId }
    if ($documentos.ContainsKey($doc.titulo)) {
        Invoke-Api "PUT" "/api/documentos/$($documentos[$doc.titulo])" $corpo | Out-Null
        Write-Host "documento atualizado: $($doc.titulo)"
    } else {
        $novo = Invoke-Api "POST" "/api/documentos" $corpo
        Write-Host "documento criado: $($novo.id) $($doc.titulo)"
    }
}
Write-Host "documentos: $($catalogo.documentos.Count) processados"
Write-Host "Pronto. A indexacao no RAG acontece sozinha; se algo falhar, use POST /api/recomendacoes/indexacao."
