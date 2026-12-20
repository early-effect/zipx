import sbt.ModuleID
import zipx.*

/** Every library and sbt plugin this build may use; `zipxDepUpdate` rewrites the literals. Main build only: keep
  * `project/Dependencies.scala` in sync when a row `project/dogfood.sbt` uses moves.
  */
object ZipxVersions extends zipx.ZipxVersions:

  val sbt: SbtVersion     = SbtVersion("2.1.2")
  val scala: ScalaVersion = ScalaVersion("3.9.0")

  val zipx: ShipGroup =
    ShipGroup("zipx", "0.23.0")("shell", "workflow", "core", "syntax", "cli", "central", "aws", "agent", "plugin")

  val zio: Lib        = Lib("dev.zio", "zio", "2.1.28")
  val zioTest: Lib    = zio.mod("zio-test").test
  val zioTestSbt: Lib = zio.mod("zio-test-sbt").test
  val zioJson: Lib    = Lib("dev.zio", "zio-json", "1.1.3")
  val mimaCore: Lib   = Lib("com.typesafe", "mima-core", "1.2.1")
  // sbt bundles a shaded copy whose TASTy still names coursier.*, so the plugin compiles against its own. The plexus
  // archive stack is cache extraction, which resolution never uses; sbt drops it too.
  val coursier: Lib = Lib("io.get-coursier", "coursier", "2.1.27").excluding(
    ZipxExclude.org("org.codehaus.plexus", "plexus-archiver"),
    ZipxExclude.org("org.codehaus.plexus", "plexus-container-default"),
  )
  val zioBlocks: Lib      = Lib("dev.zio", "zio-blocks-schema", "0.0.58")
  val zioBlocksYaml: Lib  = zioBlocks.mod("zio-blocks-schema-yaml")
  val neotype: Lib        = Lib("io.github.kitlangton", "neotype", "0.7.2")
  val testcontainers: Lib = Lib("org.testcontainers", "testcontainers", "2.0.5").java.test
  val slf4jSimple: Lib    = Lib("org.slf4j", "slf4j-simple", "2.0.20").java.test

  val specular: Lib        = Lib("rocks.earlyeffect", "specular-core", "0.18.1")
  val specularMermoid: Lib = specular.mod("specular-mermoid")
  val specularZioTest: Lib = specular.mod("specular-zio-test").test
  val specularSite: Lib    = specular.mod("specular-site").test
  val specularTheme: Lib   = specular.mod("early-effect-docs-theme").test

  val scalafmt: Plugin       = Plugin("org.scalameta", "sbt-scalafmt", "2.6.2")
  val pgp: Plugin            = Plugin("com.github.sbt", "sbt-pgp", "2.4.0")
  val specularPlugin: Plugin = Plugin("rocks.earlyeffect", "sbt-specular", "0.22.0")
  val scalajs: Plugin        = Plugin("org.scala-js", "sbt-scalajs", "1.23.0")
  val remoteCache: Plugin    =
    Plugin("org.scala-sbt", "sbt-remote-cache", "2.1.3").excluding(ZipxExclude.org("org.scala-sbt"))

  val checkout: Action =
    Action("actions/checkout", "v7.0.1", sha = "3d3c42e5aac5ba805825da76410c181273ba90b1")
  val setupJava: Action =
    Action("actions/setup-java", "v6.3.0", sha = "d1374f8ac74474200d16ef8ecee22c7ae7a51880")
  val setupSbt: Action =
    Action("sbt/setup-sbt", "v1.6.1", sha = "9491e4c02f17d1c7117b88ca1d882a6eb61c1895")
  val setupNode: Action =
    Action("actions/setup-node", "v7.2.0", sha = "8fccf151e3ba8038c300f83b40c8fd1e94f9c5ce")
  val cache: Action =
    Action("actions/cache", "v6.1.0", sha = "55cc8345863c7cc4c66a329aec7e433d2d1c52a9")
  val uploadArtifact: Action =
    Action("actions/upload-artifact", "v7.0.2", sha = "cf430e030ddbb5b0abf93d22962f4752f3646cd9")
  val downloadArtifact: Action =
    Action("actions/download-artifact", "v8.0.2", sha = "9000827ccba6bdab643e8b6fd33ac0654aef8333")
  val awsCredentials: Action =
    Action(
      "aws-actions/configure-aws-credentials",
      "v6.2.3",
      sha = "e6de054238d6b7531b4efff3b6587d9aade6a06c",
    )
  val ecrLogin: Action =
    Action("aws-actions/amazon-ecr-login", "v2.2.1", sha = "4e2d8e39d7a39068ab482ed3757ebcfbe06f5e47")
  val setupCoursier: Action =
    Action("coursier/setup-action", "v3.1.1", sha = "6eefb29fad2c9de9f52a5f2cef1154195c9d4609")

  val ubuntu: Pin =
    Pin("agent-base", "ubuntu", "sha256:2cdbdced2e493da98397988c0b9d4da21e8d4e4294a9bda51ee17d2df95e246a")
  val dockerCe: Pin  = Pin("agent-docker", "docker-ce", "5:28.5.2-1~ubuntu.24.04~noble")
  val sbtRunner: Pin = Pin("agent-sbt", "sbt-runner", "2.1.3")

  val commonScalacOptions: Seq[String] = Seq(
    "-deprecation",
    "-feature",
    "-Wunused:all",
  )

  def zioDeps: Seq[ModuleID]             = deps(zio, zioTest, zioTestSbt)
  def shellLibraryDeps: Seq[ModuleID]    = deps(neotype)
  def workflowLibraryDeps: Seq[ModuleID] = deps(zioBlocks, zioBlocksYaml)
  def testcontainersDeps: Seq[ModuleID]  = deps(testcontainers, slf4jSimple)
  def remoteCachePlugin: ModuleID        = moduleID(remoteCache)
end ZipxVersions
