plugins {
    `java-library`
    `maven-publish`
}

repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://jitpack.io")
}

dependencies {
    api(project(":api"))
    api("dev.aurelium:slate:1.2.2") {
        exclude("org.spongepowered", "configurate-yaml")
    }
    // api(files("../../Slate/build/libs/Slate-1.2.2-all.jar"))
    compileOnly("org.jetbrains:annotations:24.1.0")
    compileOnly("org.spigotmc:spigot-api:1.21.5-R0.1-SNAPSHOT")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:-options"))
    options.release.set(8)
}

tasks {
    javadoc {
        title = "GraniteSkills API Bukkit (${project.version})"
        source = sourceSets.main.get().allSource + project(":api").sourceSets.main.get().allSource
        classpath = files(sourceSets.main.get().compileClasspath, project(":api").sourceSets.main.get().output)
        options {
            (this as CoreJavadocOptions).addStringOption("Xdoclint:none", "-quiet")
            overview("javadoc/overview.html")
            encoding("UTF-8")
            charset("UTF-8")
        }
    }
}

java {
    withJavadocJar()
    withSourcesJar()
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

if (project.properties.keys.containsAll(setOf("developerId", "developerUsername", "developerEmail", "developerUrl"))) {
    publishing {
        repositories {
            maven {
                name = "StagingDeploy"
                url = uri(layout.buildDirectory.dir("staging-deploy"))
            }
            if (project.properties.keys.containsAll(
                    setOf(
                        "sonatypeUsername",
                        "sonatypePassword"
                    )
                ) && project.version.toString().endsWith("-SNAPSHOT")
            ) {
                maven {
                    name = "Snapshot"
                    url = uri("https://central.sonatype.com/repository/maven-snapshots/")

                    credentials {
                        username = project.property("sonatypeUsername").toString()
                        password = project.property("sonatypePassword").toString()
                    }
                }
            }
        }

        publications.create<MavenPublication>("mavenJava") {
            groupId = "dev.granite"
            artifactId = "graniteskills-api-bukkit"
            version = project.version.toString()

            pom {
                name.set("GraniteSkills API Bukkit")
                description.set("API for GraniteSkills, the ultra-versatile RPG skills plugin for Minecraft")
                url.set("https://github.com/Granite-Works/GraniteSkills")
                inceptionYear.set("2020")
                licenses {
                    license {
                        name.set("The GNU General Public License, Version 3.0")
                        url.set("https://www.gnu.org/licenses/gpl-3.0.en.html")
                    }
                }
                developers {
                    developer {
                        id.set("Granite-Works")
                        name.set("Granite Works")
                        url.set("https://github.com/Granite-Works")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/Granite-Works/GraniteSkills.git")
                    developerConnection.set("scm:git:git://github.com/Granite-Works/GraniteSkills.git")
                    url.set("https://github.com/Granite-Works/GraniteSkills")
                }
            }

            from(components["java"])
        }
    }
}
