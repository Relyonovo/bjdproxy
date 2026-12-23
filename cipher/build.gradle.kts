plugins { `java-library` }

dependencies {
    api(project(":development-sdk"))
    // Only the 4399 captcha recognizer references ONNX; the proxy never uses it.
    compileOnly(libs.onnxruntime)
}
