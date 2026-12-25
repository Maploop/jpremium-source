plugins {
    java
    id("com.gradleup.shadow") version "9.0.0"
}

group = "ir.mineheaven"
version = "1.26.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://hub.spigotmc.org/nexus/content/groups/public/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
}


dependencies {
    compileOnly("io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT")
    compileOnly("com.velocitypowered:velocity-api:3.3.0-SNAPSHOT")
    compileOnly("net.dmulloy2:ProtocolLib:5.3.0") { isTransitive = false }
    compileOnly("me.clip:placeholderapi:2.11.6")
    compileOnly("com.zaxxer:HikariCP:5.1.0")
    compileOnly("com.sun.mail:jakarta.mail:2.0.1")
    compileOnly("com.sun.activation:jakarta.activation:2.0.1")
    compileOnly("com.github.ben-manes.caffeine:caffeine:3.1.8")
    compileOnly("com.mysql:mysql-connector-j:9.0.0")
    compileOnly("org.mariadb.jdbc:mariadb-java-client:3.4.1")
    compileOnly("org.postgresql:postgresql:42.7.3")
    implementation("com.warrenstrange:googleauth:1.5.0")
    implementation("org.bstats:bstats-velocity:3.0.2")
}

java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
}

tasks.processResources {
    filesMatching(listOf("backend/**", "proxy/**")) { path = "resources/$path" }
    includeEmptyDirs = false
}

tasks.shadowJar {
    archiveClassifier = ""
    listOf("org.bstats", "com.warrenstrange.googleauth", "org.apache.http",
        "org.apache.commons.codec", "org.apache.commons.logging").forEach {
        relocate(it, "ir.mineheaven.caldrex.library.$it")
    }
    exclude("com/destroystokyo/**")
}

tasks.jar { enabled = false }
tasks.build { dependsOn(tasks.shadowJar) }
