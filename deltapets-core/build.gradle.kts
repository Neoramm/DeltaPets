dependencies {
  api(project(":deltapets-api"))
  api(project(":deltapets-storage:storage-spi"))
  compileOnly(libs.paper.api)
  compileOnly(libs.fastminimessage)
  compileOnly(libs.trigger.engine.paper)

  testImplementation(libs.paper.api)
  testImplementation(libs.trigger.engine.core)
}
