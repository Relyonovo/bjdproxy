dependencies {
    api(project(":plugin-base12111"))
    implementation(project(":interceptors"))
}

version = "3.0.0"
tasks.jar { archiveBaseName.set("Codexus.Heypixel.Plugin") }
