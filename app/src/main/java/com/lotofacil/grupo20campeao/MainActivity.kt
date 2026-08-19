package com.lotofacil.grupo20campeao

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

class MainActivity : Activity() {

    private val universo = (1..25).toSet()
    private val primos = setOf(2, 3, 5, 7, 11, 13, 17, 19, 23)
    private val fibonacci = setOf(1, 2, 3, 5, 8, 13, 21)

    private lateinit var status: TextView
    private lateinit var resultado: TextView
    private lateinit var progresso: ProgressBar
    private lateinit var btnAnalisar: Button
    private lateinit var btnSalvar: Button

    private var concursos: MutableList<Set<Int>> = mutableListOf()
    private var relatorioAtual = ""
    private var textoParaSalvar = ""

    private val codigoAbrirTxt = 1001
    private val codigoSalvarTxt = 1002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(248, 245, 252))
        }

        val titulo = TextView(this).apply {
            text = "LOTOFÁCIL • GRUPO 20 CAMPEÃO"
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(74, 20, 140))
            setPadding(8, 10, 8, 6)
        }

        val subtitulo = TextView(this).apply {
            text = "10 falhas fixas + 10 do último → 3.003 grupos → grupo campeão → 15.504 jogos"
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(8, 0, 8, 16)
        }

        val btnCarregar = Button(this).apply {
            text = "CARREGAR TXT"
            setOnClickListener { abrirArquivoTxt() }
        }

        btnAnalisar = Button(this).apply {
            text = "ANALISAR E GERAR JOGO"
            isEnabled = false
            setOnClickListener { executarAnalise() }
        }

        btnSalvar = Button(this).apply {
            text = "SALVAR RELATÓRIO TXT"
            isEnabled = false
            setOnClickListener { salvarRelatorio() }
        }

        progresso = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            progress = 0
        }

        status = TextView(this).apply {
            text = "Carregue o TXT da Lotofácil."
            textSize = 14f
            setPadding(4, 12, 4, 12)
        }

        resultado = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.BLACK)
            setTextIsSelectable(true)
            setPadding(4, 8, 4, 24)
        }

        val scroll = ScrollView(this).apply {
            addView(resultado)
        }

        raiz.addView(titulo)
        raiz.addView(subtitulo)
        raiz.addView(btnCarregar)
        raiz.addView(btnAnalisar)
        raiz.addView(btnSalvar)
        raiz.addView(progresso)
        raiz.addView(status)
        raiz.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(raiz)
    }

    private fun abrirArquivoTxt() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
        }
        startActivityForResult(intent, codigoAbrirTxt)
    }

    @Deprecated("Mantido por compatibilidade com minSdk 24")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == codigoAbrirTxt && resultCode == RESULT_OK) {
            val uri = data?.data ?: return

            try {
                concursos = lerConcursos(uri).toMutableList()

                if (concursos.size < 100) {
                    status.text = "Só foram lidos ${concursos.size} concursos. Confira o TXT."
                    btnAnalisar.isEnabled = false
                    return
                }

                val nome = obterNomeArquivo(uri)
                status.text = "Arquivo: $nome • ${concursos.size} concursos carregados."
                resultado.text = "Último resultado lido:\n${fmt(concursos.last())}"
                btnAnalisar.isEnabled = true
                btnSalvar.isEnabled = false

            } catch (e: Exception) {
                status.text = "Erro ao carregar: ${e.message}"
                btnAnalisar.isEnabled = false
            }

        } else if (requestCode == codigoSalvarTxt && resultCode == RESULT_OK) {
            val uri = data?.data ?: return

            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(textoParaSalvar.toByteArray(Charsets.UTF_8))
                }
                status.text = "Relatório salvo com sucesso."
            } catch (e: Exception) {
                status.text = "Erro ao salvar relatório: ${e.message}"
            }
        }
    }

    private fun obterNomeArquivo(uri: Uri): String {
        var nome = "resultados.txt"

        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

            if (indice >= 0 && cursor.moveToFirst()) {
                nome = cursor.getString(indice)
            }
        }

        return nome
    }

    private fun lerConcursos(uri: Uri): List<Set<Int>> {
        val lista = mutableListOf<Set<Int>>()

        contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { linhas ->
                linhas.forEach { linha ->
                    extrairResultado(linha)?.let { lista.add(it) }
                }
            }
        }

        return lista
    }

    private fun extrairResultado(linha: String): Set<Int>? {
        val nums = Regex("\\d+")
            .findAll(linha)
            .mapNotNull { it.value.toIntOrNull() }
            .filter { it in 1..25 }
            .toList()

        val unicos = mutableListOf<Int>()

        nums.forEach { n ->
            if (n !in unicos) {
                unicos.add(n)
            }
        }

        return when {
            unicos.size == 15 -> unicos.toSet()

            unicos.size > 15 -> {
                val ultimos = unicos.takeLast(15)
                if (ultimos.toSet().size == 15) ultimos.toSet() else null
            }

            else -> null
        }
    }

    private fun executarAnalise() {
        if (concursos.size < 100) return

        btnAnalisar.isEnabled = false
        btnSalvar.isEnabled = false
        resultado.text = ""
        progresso.progress = 0

        Thread {
            try {
                val historico = concursos.toList()
                val ultimo = historico.last()
                val espelho = universo - ultimo

                val combinacoesUltimo = combinacoes(ultimo.sorted(), 10)
                val grupos = ArrayList<GroupScore>(combinacoesUltimo.size)

                combinacoesUltimo.forEachIndexed { indice, parte ->
                    val parteSet = parte.toSet()
                    val grupo = espelho + parteSet

                    grupos.add(
                        analisarGrupo(
                            grupo,
                            parteSet,
                            historico
                        )
                    )

                    if (indice % 50 == 0 || indice == combinacoesUltimo.lastIndex) {
                        val pct = ((indice + 1) * 100 / combinacoesUltimo.size)

                        runOnUiThread {
                            progresso.progress = pct
                            status.text =
                                "Analisando grupos: ${indice + 1}/${combinacoesUltimo.size} ($pct%)"
                        }
                    }
                }

                grupos.sortWith(
                    compareByDescending<GroupScore> { it.score }
                        .thenByDescending { it.m10 }
                        .thenByDescending { it.m20 }
                        .thenByDescending { it.p14 }
                        .thenByDescending { it.p13 }
                )

                val campeao = grupos.first()

                runOnUiThread {
                    progresso.progress = 0
                    status.text = "Grupo campeão encontrado. Gerando 15.504 jogos..."
                }

                val jogos = gerarJogos15(
                    campeao.grupo,
                    ultimo,
                    historico
                )

                val texto = montarRelatorio(
                    historico,
                    espelho,
                    grupos.take(10),
                    campeao,
                    jogos.take(20)
                )

                relatorioAtual = texto
                textoParaSalvar = texto

                runOnUiThread {
                    progresso.progress = 100
                    status.text = "Concluído."
                    resultado.text = texto
                    btnAnalisar.isEnabled = true
                    btnSalvar.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Erro na análise: ${e.message}"
                    btnAnalisar.isEnabled = true
                }
            }
        }.start()
    }

    data class GroupScore(
        val grupo: Set<Int>,
        val parteUltimo: Set<Int>,
        val score: Double,
        val mediaHist: Double,
        val m100: Double,
        val m50: Double,
        val m20: Double,
        val m10: Double,
        val evolucao: Double,
        val p11: Int,
        val p12: Int,
        val p13: Int,
        val p14: Int,
        val p15: Int
    )

    data class GameScore(
        val jogo: List<Int>,
        val score: Double,
        val repetidas: Int,
        val espelho: Int
    )

    data class Perfil(
        val somaMedia: Double,
        val somaDp: Double,
        val imparesMedia: Double,
        val imparesDp: Double,
        val primosMedia: Double,
        val primosDp: Double,
        val fibMedia: Double,
        val fibDp: Double
    )

    private fun analisarGrupo(
        grupo: Set<Int>,
        parteUltimo: Set<Int>,
        resultados: List<Set<Int>>
    ): GroupScore {

        val pontos = resultados.map { resultado ->
            (grupo intersect resultado).size
        }

        val contagem = pontos.groupingBy { it }.eachCount()
        val mediaHist = pontos.average()

        fun mediaJanela(janela: Int): Double {
            val base = pontos.takeLast(minOf(janela, pontos.size))
            return if (base.isEmpty()) 0.0 else base.average()
        }

        val m100 = mediaJanela(100)
        val m50 = mediaJanela(50)
        val m20 = mediaJanela(20)
        val m10 = mediaJanela(10)

        val evolucao =
            0.10 * (m100 - mediaHist) +
            0.20 * (m50 - mediaHist) +
            0.30 * (m20 - mediaHist) +
            0.40 * (m10 - mediaHist)

        val premios =
            (
                contagem.getOrDefault(15, 0) * 20.0 +
                contagem.getOrDefault(14, 0) * 8.0 +
                contagem.getOrDefault(13, 0) * 3.0 +
                contagem.getOrDefault(12, 0) * 1.0 +
                contagem.getOrDefault(11, 0) * 0.25
            ) / resultados.size.toDouble()

        val score = mediaHist + 2.50 * evolucao + premios

        return GroupScore(
            grupo = grupo,
            parteUltimo = parteUltimo,
            score = score,
            mediaHist = mediaHist,
            m100 = m100,
            m50 = m50,
            m20 = m20,
            m10 = m10,
            evolucao = evolucao,
            p11 = contagem.getOrDefault(11, 0),
            p12 = contagem.getOrDefault(12, 0),
            p13 = contagem.getOrDefault(13, 0),
            p14 = contagem.getOrDefault(14, 0),
            p15 = contagem.getOrDefault(15, 0)
        )
    }

    private fun frequencias(
        resultados: List<Set<Int>>,
        janela: Int
    ): Map<Int, Double> {

        val base = resultados.takeLast(minOf(janela, resultados.size))
        val contagem = HashMap<Int, Int>()

        base.forEach { jogo ->
            jogo.forEach { n ->
                contagem[n] = (contagem[n] ?: 0) + 1
            }
        }

        val total = if (base.isEmpty()) 1 else base.size

        return (1..25).associateWith { n ->
            (contagem[n] ?: 0).toDouble() / total.toDouble()
        }
    }

    private fun gerarJogos15(
        grupoCampeao: Set<Int>,
        ultimo: Set<Int>,
        resultados: List<Set<Int>>
    ): List<GameScore> {

        val freq20 = frequencias(resultados, 20)
        val freq50 = frequencias(resultados, 50)

        val historicos = resultados
            .map { it.sorted() }
            .toSet()

        val perfil = perfilEstrutural(
            resultados.takeLast(minOf(300, resultados.size))
        )

        val todos = combinacoes(
            grupoCampeao.sorted(),
            15
        )

        val ranking = ArrayList<GameScore>(todos.size)

        todos.forEachIndexed { indice, jogo ->

            if (jogo !in historicos) {

                val jogoSet = jogo.toSet()
                val repetidas = (jogoSet intersect ultimo).size
                val espelho = 15 - repetidas

                val scoreFreq = jogo.sumOf { n ->
                    0.65 * (freq20[n] ?: 0.0) +
                    0.35 * (freq50[n] ?: 0.0)
                }

                val soma = jogo.sum()
                val impares = jogo.count { it % 2 == 1 }
                val qtdPrimos = jogo.count { it in primos }
                val qtdFib = jogo.count { it in fibonacci }

                var penalidade = 0.0

                penalidade += abs(soma - perfil.somaMedia) / perfil.somaDp
                penalidade += abs(impares - perfil.imparesMedia) / perfil.imparesDp
                penalidade += abs(qtdPrimos - perfil.primosMedia) / perfil.primosDp
                penalidade += abs(qtdFib - perfil.fibMedia) / perfil.fibDp

                val bonusRep = when (repetidas) {
                    8, 9, 10 -> 2.0
                    7, 11 -> 0.5
                    else -> -2.0
                }

                val score = scoreFreq + bonusRep - 0.75 * penalidade

                ranking.add(
                    GameScore(
                        jogo = jogo,
                        score = score,
                        repetidas = repetidas,
                        espelho = espelho
                    )
                )
            }

            if (indice % 300 == 0 || indice == todos.lastIndex) {
                val pct = ((indice + 1) * 100 / todos.size)

                runOnUiThread {
                    progresso.progress = pct
                    status.text =
                        "Gerando jogos: ${indice + 1}/${todos.size} ($pct%)"
                }
            }
        }

        ranking.sortByDescending { it.score }
        return ranking
    }

    private fun perfilEstrutural(
        resultados: List<Set<Int>>
    ): Perfil {

        val somas = resultados.map { it.sum().toDouble() }
        val impares = resultados.map { jogo ->
            jogo.count { n -> n % 2 == 1 }.toDouble()
        }
        val qtdPrimos = resultados.map { jogo ->
            (jogo intersect primos).size.toDouble()
        }
        val qtdFib = resultados.map { jogo ->
            (jogo intersect fibonacci).size.toDouble()
        }

        fun media(valores: List<Double>): Double {
            return if (valores.isEmpty()) 0.0 else valores.average()
        }

        fun dp(valores: List<Double>): Double {
            if (valores.size < 2) return 1.0

            val m = media(valores)
            val variancia = valores.sumOf { v ->
                (v - m) * (v - m)
            } / valores.size.toDouble()

            return sqrt(variancia).coerceAtLeast(0.5)
        }

        return Perfil(
            somaMedia = media(somas),
            somaDp = dp(somas),
            imparesMedia = media(impares),
            imparesDp = dp(impares),
            primosMedia = media(qtdPrimos),
            primosDp = dp(qtdPrimos),
            fibMedia = media(qtdFib),
            fibDp = dp(qtdFib)
        )
    }

    private fun montarRelatorio(
        resultados: List<Set<Int>>,
        espelho: Set<Int>,
        topGrupos: List<GroupScore>,
        campeao: GroupScore,
        topJogos: List<GameScore>
    ): String {

        val sb = StringBuilder()

        sb.appendLine("LOTOFÁCIL - GRUPO CAMPEÃO DE 20")
        sb.appendLine("=".repeat(64))
        sb.appendLine("Concursos carregados: ${resultados.size}")

        sb.appendLine()
        sb.appendLine("ÚLTIMO RESULTADO")
        sb.appendLine(fmt(resultados.last()))

        sb.appendLine()
        sb.appendLine("10 FALHAS / ESPELHO FIXO")
        sb.appendLine(fmt(espelho))

        sb.appendLine()
        sb.appendLine("GRUPO CAMPEÃO DE 20")
        sb.appendLine(fmt(campeao.grupo))
        sb.appendLine("10 do último escolhidas: ${fmt(campeao.parteUltimo)}")

        sb.appendLine(
            String.format(
                Locale.US,
                "Score=%.6f | H=%.3f | U100=%.3f | U50=%.3f | U20=%.3f | U10=%.3f",
                campeao.score,
                campeao.mediaHist,
                campeao.m100,
                campeao.m50,
                campeao.m20,
                campeao.m10
            )
        )

        sb.appendLine(
            "Pontuações do grupo: " +
            "11=${campeao.p11} " +
            "12=${campeao.p12} " +
            "13=${campeao.p13} " +
            "14=${campeao.p14} " +
            "15=${campeao.p15}"
        )

        sb.appendLine()
        sb.appendLine("TOP 10 GRUPOS")

        topGrupos.forEachIndexed { indice, grupo ->
            sb.appendLine(
                "${indice + 1}. ${fmt(grupo.grupo)} | score=" +
                String.format(Locale.US, "%.6f", grupo.score)
            )
        }

        sb.appendLine()
        sb.appendLine("TOP 20 JOGOS DE 15")

        topJogos.forEachIndexed { indice, jogo ->
            sb.appendLine(
                "${indice + 1}. ${fmt(jogo.jogo.toSet())}" +
                " | score=" +
                String.format(Locale.US, "%.6f", jogo.score) +
                " | último=${jogo.repetidas}" +
                " | espelho=${jogo.espelho}"
            )
        }

        if (topJogos.isNotEmpty()) {
            val melhor = topJogos.first()

            sb.appendLine()
            sb.appendLine("JOGO CAMPEÃO DE 15")
            sb.appendLine(fmt(melhor.jogo.toSet()))
            sb.appendLine(
                "Do último=${melhor.repetidas} | do espelho=${melhor.espelho}"
            )
        }

        return sb.toString()
    }

    private fun salvarRelatorio() {
        if (relatorioAtual.isBlank()) return

        textoParaSalvar = relatorioAtual

        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TITLE,
                "RELATORIO_LOTOFACIL_GRUPO20_CAMPEAO.txt"
            )
        }

        startActivityForResult(
            intent,
            codigoSalvarTxt
        )
    }

    private fun fmt(nums: Set<Int>): String {
        return nums
            .sorted()
            .joinToString(" ") { n ->
                String.format(Locale.US, "%02d", n)
            }
    }

    private fun <T> combinacoes(
        lista: List<T>,
        k: Int
    ): List<List<T>> {

        val resultado = ArrayList<List<T>>()
        val atual = ArrayList<T>(k)

        fun rec(inicio: Int) {
            if (atual.size == k) {
                resultado.add(ArrayList(atual))
                return
            }

            val faltam = k - atual.size
            var i = inicio

            while (i <= lista.size - faltam) {
                atual.add(lista[i])
                rec(i + 1)
                atual.removeAt(atual.lastIndex)
                i++
            }
        }

        rec(0)
        return resultado
    }
}
