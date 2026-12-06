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
      "org.typelevel" %% "cats-effect"       % "3.7.1",
      "co.fs2"        %% "fs2-io"            % "3.16.0",
      "co.fs2"        %% "fs2-core"          % "3.16.0",
      "org.typelevel" %% "log4cats-core"     % "2.8.0",
      "org.scalameta" %% "munit"             % "1.3.6" % Test,
      "org.typelevel" %% "munit-cats-effect" % "2.2.1" % Test,
      "org.typelevel" %% "log4cats-noop"     % "2.8.0" % Test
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
      "org.typelevel" %% "otel4s-core-metrics" % "1.2.0",
      "org.typelevel" %% "otel4s-core-trace"   % "1.2.0",
      "org.scalameta" %% "munit"               % "1.3.6"  % Test,
      "org.typelevel" %% "munit-cats-effect"   % "2.2.1"  % Test,
      "org.typelevel" %% "otel4s-sdk-testkit"  % "0.19.5" % Test
    )
  )
