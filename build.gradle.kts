plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

group = "com.osdl"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

javafx {
    version = "21.0.2"
    modules = listOf("javafx.controls", "javafx.fxml", "javafx.graphics")
}

dependencies {
    implementation("com.h2database:h2:2.2.224")
}

application {
    mainClass.set("com.osdl.hotel.HotelApp")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}
