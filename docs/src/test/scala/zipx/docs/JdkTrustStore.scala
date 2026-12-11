package zipx.docs

import specular.*
import specular.ziotest.DocSpecSuite

object JdkTrustStore extends DocSpecSuite:

  def doc = page("JDK trust store")(
    md"""
CVE-2026-91403 is eight compromised intermediate CAs in the JDK trust store. A hand-copied fingerprint list misses
the re-encodings JDK-8395142 generates, so zipx does not append fingerprints and does not run `keytool -delete`.

zipx does not decide whether a JDK build is fixed. Running a current JDK is your job.
""",
    section("What CI installs")(
      md"""
Generated sbt jobs stay on the Ubuntu runner. `actions/setup-java` uses distribution `zulu` and `java-version` from
`zipxJavaVersion` (a major, default 21). That installs the current Zulu build of that major. The optional
`zipxSbtImage` path pulls an `eclipse-temurin` sbt image.

A module's `dockerBaseImage` is the image you publish. It is not the JDK that runs sbt.
"""
    ),
  )
end JdkTrustStore
