plugins {
    id("org.jetbrains.kotlin.android") version "1.9.20" apply false
    id("org.jetbrains.kotlin.multiplatform") version "1.9.20" apply false
    id("com.android.application") version "8.5.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.20" apply false
    id("com.google.dagger.hilt.android") version "2.51" apply false
    id("com.google.devtools.ksp") version "1.9.20-1.0.13" apply false
    id("org.jlleitschuh.gradle.ktlint") version "12.2.0" apply false
    id("io.gitlab.arturbosch.detekt") version "1.23.6" apply false
}

allprojects {
    group = "com.epubreader"
    version = "1.0.0"
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}

// Configure ktlint
ktlint {
    version.set(libs.ktlint.get())
    android.set(true)
    ktlintIde.set("\n")
    outputToConsole.set(true)
    reporters {
        plain {
            enabled.set(true)
        }
        checkstyle {
            enabled.set(true)
            output.set(file("build/reports/ktlint/ktlint-checkstyle.xml"))
        }
    }
}

// Configure detekt
detekt {
    toolVersion = libs.detekt.get()
    config = files("$projectDir/config/detekt/detekt.yml")
    baseline = file("$projectDir/config/detekt/baseline.xml")
    buildUponDefaultConfig = true
    allRules = true
    reports {
        html {
            enabled = true
            destination = file("$buildDir/reports/detekt/detekt.html")
        }
        xml {
            enabled = true
            destination = file("$buildDir/reports/detekt/detekt.xml")
        }
        txt {
            enabled = true
            destination = file("$buildDir/reports/detekt/detekt.txt")
        }
    }
}