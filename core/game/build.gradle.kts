import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Lógica do jogo em Kotlin puro (sem Android): regras, solver e gerador de fases.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    testImplementation(libs.junit)
}

// Gera app/src/main/assets/levels.txt.  Uso: ./gradlew :core:game:generateLevels
val levelsFile = rootProject.layout.projectDirectory.file("app/src/main/assets/levels.txt").asFile.absolutePath

tasks.register<JavaExec>("generateLevels") {
    group = "poptubes"
    description = "Gera as fases do jogo em app/src/main/assets/levels.txt"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.games.poppuzzle.core.LevelGenKt")
    args(levelsFile, "1500")
}
