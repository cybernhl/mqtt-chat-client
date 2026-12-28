pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "mqtt-chat-client"
include(":shared")
project(":shared").projectDir = file("core/shared")
include( ":clientApp", ":androidApp")
