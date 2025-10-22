plugins {
  id("org.springframework.boot") version "3.3.4"
  id("io.spring.dependency-management") version "1.1.6"
  java
}

group = "com.example"
version = "0.0.1"
java.sourceCompatibility = JavaVersion.VERSION_21

repositories { mavenCentral() }

dependencies {
  implementation("org.springframework.boot:spring-boot-starter-web")
  implementation("com.google.cloud:google-cloud-vertexai:1.1.0")
  implementation("com.fasterxml.jackson.core:jackson-databind")
  implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")
  testImplementation("org.springframework.boot:spring-boot-starter-test")
}

tasks.withType<Test> { useJUnitPlatform() }
