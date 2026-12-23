plugins { `java-library` }

dependencies {
    implementation(project(":cipher"))
    implementation(project(":development-sdk"))
    implementation(project(":csharpsup"))
    implementation(project(":interceptors"))
    implementation(project(":plugin-base12111"))
    implementation(project(":plugin-heypixel"))
    implementation(libs.jackson)
    implementation(libs.netty.codec)
    implementation(libs.netty.proxy)
    implementation(libs.netty.http)
}

tasks.register<Jar>("fatJar") {
    archiveBaseName.set("bjdproxy")
    archiveClassifier.set("all")
    archiveVersion.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest { attributes["Main-Class"] = "bjd.Main"; attributes["Premain-Class"] = "bjd.Agent" }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .map { zipTree(it) }
    })
}
