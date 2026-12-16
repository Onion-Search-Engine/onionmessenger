// The I2P router and its streaming library, packed into one jar. They bring their own, partly older
// copy of some Bouncy Castle classes, which would clash with the version the app uses, so that copy
// is moved to another package.
plugins {
    `java-library`
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(libs.i2p.router)
    implementation(libs.i2p.streaming)
}

tasks.shadowJar {
    archiveClassifier = "all"
    relocate("org.bouncycastle", "net.i2p.bouncycastle")
}
