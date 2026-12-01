dependencies {
  implementation(project(":deltapets-api"))
  implementation(project(":deltapets-core"))
  compileOnly(libs.paper.api)
  compileOnly(libs.trigger.engine.paper)

  testImplementation(libs.paper.api)
  testImplementation(libs.trigger.engine.core)
}
