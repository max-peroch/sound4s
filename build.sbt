import Dependencies._

ThisBuild / scalaVersion := "3.9.0"
ThisBuild / organization := "io.github.max-peroch"
ThisBuild / homepage     := Some(uri("https://github.com/max-peroch/sound4s"))
ThisBuild / licenses     := List(License.Apache2)
ThisBuild / developers   := List(
  Developer(
    "max-peroch",
    "Maxime Perocheau",
    "max.peroch@hotmail.fr",
    uri("https://perocheau.com")
  )
)
ThisBuild / scalafmtOnCompile := true
ThisBuild / scalacOptions     := Seq(
  "-Wunused:all",
  "-Werror"
)

// Linking a Scala Native binary needs a lot of memory; do one at a time.
Global / concurrentRestrictions += Tags.limit(NativeTags.Link, 1)

// Checked, in binary compatibility, against the version released before the one being built
// (`mimaReportBinaryIssues`).
lazy val againstLastRelease = Seq(
  mimaPreviousArtifacts := previousStableVersion.value
    .map(version => organization.value %% moduleName.value % version)
    .toSet
)

// The JVM build runs on Java 17 (javax.sound.sampled), whatever JDK builds it.
lazy val java17 = Seq(scalacOptions ++= Seq("-release", "17"))

lazy val root = rootProject
  .aggregate(
    sound4s.jvm,
    sound4s.js,
    sound4s.native,
    sound4sOtel4s.jvm,
    sound4sOtel4s.js,
    sound4sOtel4s.native
  )
  .settings(publish / skip := true)

lazy val sound4s = crossProject(JVMPlatform, JSPlatform, NativePlatform)
  .crossType(CrossType.Full)
  .in(file("sound4s"))
  .jvmSettings(java17)
  .settings(
    againstLastRelease,
    name := "sound4s",
    libraryDependencies ++= Seq(
      catsEffect,
      fs2Io,
      fs2Core,
      log4catsCore,
      munit,
      munitCatsEffect,
      log4catsNoop
    )
  )

lazy val sound4sOtel4s = crossProject(JVMPlatform, JSPlatform, NativePlatform)
  .crossType(CrossType.Pure)
  .in(file("sound4s-otel4s"))
  .dependsOn(sound4s)
  .jvmSettings(java17)
  .settings(
    againstLastRelease,
    name := "sound4s-otel4s",
    libraryDependencies ++= Seq(
      otel4sCoreMetrics,
      otel4sCoreTrace,
      munit,
      munitCatsEffect,
      otel4sSdkTestkit
    )
  )
