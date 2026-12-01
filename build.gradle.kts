plugins {
  id("io.papermc.paperweight.userdev") version "2.0.0-beta.24" apply false
  id("com.gradleup.shadow") version "9.6.1" apply false
  id("xyz.jpenilla.run-paper") version "3.1.0" apply false
}

allprojects {
  group = "io.github.neoramm"
  version = "1.0.0-SNAPSHOT"
}

private val libsCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

subprojects {
  if (childProjects.isNotEmpty()) {
    return@subprojects
  }

  apply(plugin = "java-library")

  repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
  }

  extensions.configure<JavaPluginExtension> {
    toolchain {
      languageVersion = JavaLanguageVersion.of(25)
    }
  }

  tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial,-classfile"))
  }

  dependencies {
    "compileOnly"(libsCatalog.findLibrary("annotations").get())
    "testImplementation"(platform(libsCatalog.findLibrary("junit-bom").get()))
    "testImplementation"(libsCatalog.findLibrary("junit-jupiter").get())
    "testRuntimeOnly"(libsCatalog.findLibrary("junit-platform-launcher").get())
  }

  tasks.withType<Test>().configureEach {
    useJUnitPlatform()
  }
}
