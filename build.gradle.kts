plugins {
    kotlin("jvm") version "2.2.21"
    kotlin("kapt") version "2.2.21"
    id("io.micronaut.application") version "4.6.2"
    id("io.micronaut.openapi") version "4.6.2"
    id("org.flywaydb.flyway") version "11.0.0"
}

version = "0.1.0"
group = "com.kenjdavidson.teetimes"

repositories {
    mavenCentral()
}

dependencies {
    kapt("io.micronaut:micronaut-inject-java")
    kapt("io.micronaut.data:micronaut-data-processor")
    kapt("io.micronaut.validation:micronaut-validation-processor")
    implementation("io.micronaut.flyway:micronaut-flyway")
    implementation("io.micronaut.data:micronaut-data-jdbc")
    implementation("io.micronaut.sql:micronaut-jdbc-hikari")
    implementation("io.micronaut:micronaut-http-server-netty")
    implementation("io.micronaut:micronaut-jackson-databind")
    implementation("io.micronaut.kotlin:micronaut-kotlin-runtime")
    implementation("io.micronaut.reactor:micronaut-reactor")
    implementation("io.micronaut.security:micronaut-security-jwt")
    implementation("io.micronaut.validation:micronaut-validation")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.postgresql:postgresql:42.7.12")
    implementation("org.springframework.security:spring-security-crypto:6.5.8")
    runtimeOnly("commons-logging:commons-logging:1.3.5")
    implementation("org.yaml:snakeyaml")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.xerial:sqlite-jdbc:3.46.0.1")
    runtimeOnly("ch.qos.logback:logback-classic")
    testImplementation("io.kotest:kotest-runner-junit5-jvm:6.2.7")
    testImplementation("io.kotest:kotest-assertions-core-jvm:6.2.7")
}

tasks.test {
    useJUnitPlatform()
    environment("PII_ENCRYPTION_KEY", System.getenv("PII_ENCRYPTION_KEY") ?: "a".repeat(64))
}

application {
    mainClass = "com.kenjdavidson.teetimes.ApplicationKt"
}

val databaseUrl = System.getenv("DATABASE_URL") ?: "jdbc:sqlite:file:./.local-data/tee-time-troubadour.db?mode=rwc"
val databaseUsername = System.getenv("DATABASE_USERNAME") ?: ""
val databasePassword = System.getenv("DATABASE_PASSWORD") ?: ""
val databaseDriver = if (databaseUrl.startsWith("jdbc:postgresql")) "org.postgresql.Driver" else "org.sqlite.JDBC"

flyway {
    url = databaseUrl
    user = databaseUsername
    password = databasePassword
    driver = databaseDriver
    locations = arrayOf("classpath:db/migration")
    baselineOnMigrate = true
    cleanDisabled = true
}

tasks.named("flywayMigrate") {
    dependsOn(tasks.classes)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

micronaut {
    runtime("netty")
    testRuntime("junit5")
    processing {
        incremental(true)
        annotations("com.kenjdavidson.teetimes.*")
    }
    openapi {
        server(file("src/main/openapi/tee-times.yml")) {
            lang.set("kotlin")
            apiPackageName.set("com.kenjdavidson.teetimes.api")
            modelPackageName.set("com.kenjdavidson.teetimes.api.model")
            serializationFramework.set("JACKSON")
            useReactive.set(true)
            fluxForArrays.set(true)
            useAuth.set(false)
            generatedAnnotation.set(false)
        }
    }
}

tasks.withType<io.micronaut.gradle.openapi.tasks.OpenApiServerGenerator>().configureEach {
    doFirst {
        outputDirectory.get().asFile.deleteRecursively()
    }
}

val npmInstall by tasks.registering(Exec::class) {
    workingDir("frontend")
    commandLine("npm", "ci")
    inputs.files("frontend/package.json", "frontend/package-lock.json")
    outputs.dir("frontend/node_modules")
}

val npmBuild by tasks.registering(Exec::class) {
    dependsOn(npmInstall)
    workingDir("frontend")
    commandLine("npm", "run", "build")
    inputs.files(fileTree("frontend") {
        exclude("node_modules/**", "dist/**", ".react-router/**")
    })
    outputs.dir("frontend/dist")
}

tasks.processResources {
    dependsOn(npmBuild)
    from("frontend/dist/client") {
        into("public")
    }
}
