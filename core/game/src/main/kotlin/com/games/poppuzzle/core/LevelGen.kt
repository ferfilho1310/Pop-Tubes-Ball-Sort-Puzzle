package com.games.poppuzzle.core

import java.io.File

/**
 * Gera o arquivo de fases do app.
 *
 * Pelo Gradle:  ./gradlew :core:game:generateLevels
 * Argumentos:   <arquivo de saída> <quantidade de fases>
 */
fun main(args: Array<String>) {
    val output = File(args.getOrElse(0) { "levels.txt" })
    val count = args.getOrElse(1) { "1500" }.toInt()

    val started = System.currentTimeMillis()
    val lines = ArrayList<String>(count + 1)
    lines.add("# Pop Tubes - fases geradas por :core:game:generateLevels. Não edite à mão.")
    for (n in 1..count) {
        val level = LevelGenerator.generate(n)
        lines.add(LevelCodec.encode(level))
        if (n % 100 == 0) println("Fase $n/$count (${level.colors} cores, par ${level.par}${if (level.isChallenge) ", desafio" else ""})")
    }
    output.parentFile?.mkdirs()
    output.writeText(lines.joinToString("\n", postfix = "\n"))
    val seconds = (System.currentTimeMillis() - started) / 1000
    println("Gravadas $count fases em ${output.path} (${seconds}s)")
}
