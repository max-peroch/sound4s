# AGENTS.md

sound4s is a thin, resource-safe wrapper around the platform's audio API for Scala 3, on
cats-effect and fs2: the microphone and the speakers as streams of raw PCM, device lookup, and (on
the JVM) audio files from the classpath. The backends are `javax.sound.sampled` on the JVM,
[miniaudio](https://miniaud.io) (vendored) on Scala Native, and Web Audio in the browser on
Scala.js. It is open source (Apache 2.0).

Read [README.md](README.md) for what the library does. The style rules are in
[`.claude/rules/`](.claude/rules): follow them. They are written with concrete `IO`, but the
library API is generic in `F[_]` (tagless final): read `IO` in a rule as `F`. Ask for the weakest
typeclass that does the job; NEVER mention `IO` in `main`. Tests use `IO` through
`CatsEffectSuite`. `/scala-audit` reviews code against the rules.

## Modules

```
sound4s          the library: SoundStreaming, Microphone, Speakers, AudioDevices, AudioFormat,
                   AudioError; per platform: the backend, and on the JVM AudioFile and ResourceName
sound4s-otel4s   AudioTelemetry: traces and metrics on otel4s
```

Both are sbt `crossProject`s for the JVM, Scala Native and Scala.js (`sound4sJVM`,
`sound4sNative`, `sound4sJS`, and the same for `sound4sOtel4s`). `sound4s` is `CrossType.Full`:
`shared/` holds the API and everything that does not touch a platform, and `jvm/`, `native/` and
`js/` hold one backend each. `sound4s-otel4s` is `CrossType.Pure`.

## Packages

```
sound4s           SoundStreaming[F], Microphone[F], Speakers[F], AudioDevices, AudioDevice,
                    AudioFormat, AudioError              shared: no platform type in the API
  AudioBackend    the seam: what a platform must provide (capture, playback, devices)
  jvm             JavaSoundBackend (javax.sound.sampled), AudioFile, ResourceName
  native          NativeBackend, Miniaudio (the vendored C library)
  js              WebAudioBackend, WebCapture, WebPlayback, Worklets, PcmConversion
sound4s.otel4s    AudioTelemetry
```

**Platform types stay out of the API.** The public types are `sound4s.AudioFormat`,
`AudioDevice` and the like, never `javax.sound.sampled.AudioFormat` or a browser type (that
change was 0.4.0). A platform type may appear in a backend, and `AudioFormat.fromJavaFormat` is
the one JVM-only way in.

Test helpers: `JavaSoundStubs` (a stand-in for the `javax.sound` lines, so the JVM tests need no
sound card). The JS tests run on Node, which has no audio, and test the conversion and the
backend's logic.

## Rules

1. **Platform behaviour.** ALWAYS check what a platform does against its own documentation
   (`javax.sound.sampled`, miniaudio, Web Audio), and say what you measured. The platforms
   differ: the README table says which formats and which features each has, and the code must
   not promise more than that. NEVER write platform behaviour from memory.
2. **One seam.** Shared code depends on `AudioBackend` only. A new platform detail goes in that
   platform's backend, and a rule every backend must obey goes in the shared layer, with a test
   over a fake backend, not in each backend.
3. **Types.** NEVER use `throw`, `null`, `return`, `???` or a Boolean mode flag. NEVER add a `var`
   outside a marked hot loop. Failures are values (`AudioError`). Make invalid values
   unrepresentable: opaque types, enums and smart constructors (`ResourceName`, `AudioFormat`).
4. **Resources.** A line, a device, a mixer or an audio context is a `Resource`, released on
   cancel and on error, in reverse order of acquisition. NEVER leave an audio line open: the
   next program cannot use the device.
5. **Logging.** Every entry point takes an explicit `Logger[F]` from log4cats, and the library
   depends only on `log4cats-core`. NEVER add a logging backend.
6. **Tests.** Every change ships with tests. ALWAYS plant the bug the test is for, see it fail,
   and restore the file: a green first run proves little. A mutation that leaves a value unused
   fails to compile (`-Werror`) and proves nothing, so keep the value in use. Test time with
   `TestControl` where the code has no real I/O. NEVER sleep for a fixed time to wait for audio.
   Test cancellation and release, not only the happy path.
7. **Hardware.** Tests never need a real microphone or speaker. NEVER open a real audio device in
   a test or a script unless the maintainer says so, and tell them first: it makes sound, or
   records the room.
8. **Build.** Run `sbt` from the repository root only, and put settings in `build.sbt`. The JVM
   build targets Java 17 (`-release 17`), and CI builds with a newer JDK. `sbt testFull` runs the
   three platforms: Scala Native needs clang and a lot of memory to link (`.jvmopts`, and one
   link at a time), Scala.js needs Node.js. `-Wunused:all -Werror` makes an unused import a build
   error. scalafmt runs on compile and re-wraps lines: read a file again before you edit it
   twice. The full check:

   ```
   sbt "scalafmtSbtCheck; scalafmtCheckAll; testFull; doc"
   ```

   A test run that times out can leave the sbt server spinning: check `ps` and restart sbt
   before you measure anything.
9. **Performance.** Audio moves in 20 ms packets, so the audio path runs fifty times a second
   each way. ALWAYS measure: run `uptime` first, and compare allocation and CPU time, not
   latency, on a busy machine. Do not allocate per sample. Say what you did not measure.
10. **Documentation.** Change `README.md` and `CHANGELOG.md` (`[Unreleased]`) with a user-visible
    change. Document the non-obvious: why, limits, and what a platform does not do. NEVER keep a
    running log of work in the repository: git has it.
11. **Language.** Write short, plain sentences. State results with the numbers, and say what was
    not verified or not done. Name people with they/them unless their pronouns are known.
12. **Commits.** Commit only when asked. List the paths (`git commit -- path ...`): NEVER
    `git add -A` or `git commit -a`. A commit says what changed and why. NEVER touch files in
    `.claude/` that are staged but not part of your change.
13. **Pinned versions.** Scala stays on 3.9.0 (LTS), as in serial4s, modem4s and softphone4s.
    Change a pinned version only when asked, and say why.
14. **Releasing.** Push a tag `vX.Y.Z` on `main`: the `publish` job in `ci.yml` runs
    `sbt ci-release` (the version comes from the tag) once the build passes. It needs the secrets
    `PGP_SECRET`, `PGP_PASSPHRASE`, `SONATYPE_USERNAME` and `SONATYPE_PASSWORD`. Move the
    `[Unreleased]` notes in `CHANGELOG.md` under the version first. NEVER tag without being asked.
