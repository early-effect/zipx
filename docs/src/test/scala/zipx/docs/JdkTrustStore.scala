package zipx.docs

import specular.*
import specular.ziotest.DocSpecSuite
import zipx.core.PlanConfig

object JdkTrustStore extends DocSpecSuite:

  def doc = page("JDK trust store")(
    md"""
CVE-2026-91403 is eight compromised intermediate CAs in the JDK trust store. A hand-copied fingerprint list misses
the re-encodings JDK-8395142 generates, so zipx does not append fingerprints and does not run `keytool -delete`.

zipx does not decide whether a JDK build is fixed. Running a current JDK is your job.
""",
    section("What CI installs")(
      md"""
Generated sbt jobs stay on the Ubuntu runner. `actions/setup-java` takes `distribution` from `zipxJdkDistribution`
(default `${PlanConfig.DefaultJdkDistribution.setupJava}`) and `java-version` from `zipxJavaVersion` (a major, default
`${PlanConfig.DefaultJdkVersion: String}`). Every generated JDK step sets `check-latest: true`. Hosted runners
preinstall Temurin builds that lag the latest patch, and without it the action keeps that copy instead of the current
build of the major.

`zipxJdkDistribution := JdkDistribution.Zulu` (or any other case) changes the CI vendor. The cloud agent from
`zipxAgentEnv` installs only Temurin, so generate refuses another distribution while the agent is on. The optional
`zipxSbtImage` path pulls an `eclipse-temurin` sbt image and skips `setup-java`.

A module's `dockerBaseImage` is the image you publish. It is not the JDK that runs sbt.
"""
    ),
  )
end JdkTrustStore
