pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

  val ghUser = providers.gradleProperty("gpr.user").orNull
    ?: System.getenv("GITHUB_ACTOR")
    ?: System.getenv("GPR_USER")
    ?: ""
  val ghToken = providers.gradleProperty("gpr.key").orNull
    ?: System.getenv("GITHUB_TOKEN")
    ?: System.getenv("GPR_KEY")
    ?: ""

  repositories {
    google()
    mavenCentral()
    maven {
      url = uri("https://maven.pkg.github.com/tribalfs/oneui-design")
      credentials {
        username = ghUser
        password = ghToken
      }
    }
    maven {
      url = uri("https://maven.pkg.github.com/tribalfs/sesl-androidx")
      credentials {
        username = ghUser
        password = ghToken
      }
    }
    maven {
      url = uri("https://maven.pkg.github.com/tribalfs/sesl-material-components-android")
      credentials {
        username = ghUser
        password = ghToken
      }
    }
  }
}

rootProject.name = "ConcreteSampleCalculator"

include(":app")
