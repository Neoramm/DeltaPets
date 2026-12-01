dependencies {
  implementation(project(":deltapets-api"))
  implementation(project(":deltapets-core"))
  compileOnly(libs.paper.api)

  testImplementation(libs.paper.api)
}
