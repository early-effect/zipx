package zipx.core

import zipx.workflow.*
import scala.collection.immutable.ListMap

/** Puts sbt jobs into [[SbtImagePlan]] and, when tools were baked, publishes that image once per workflow. */
object SbtImageWorkflow:

  val EnvImageJob: String  = "zipx-env-image"
  val EnvImageStep: String = "zipx-env"

  def use(workflow: Workflow, plan: Option[SbtImagePlan], checkout: ActionRef, runnerOs: String): Workflow =
    plan match
      case None        => workflow
      case Some(image) =>
        val decorated = workflow.jobs.map { (id, job) =>
          if id == EnvImageJob || !runsSbt(job) then id -> job
          else id                                       -> decorate(job, image, workflow.permissions)
        }
        val jobs = image.derivedTag match
          case Some(tag)
              if decorated.values.exists(_.needs.contains(EnvImageJob)) && !decorated.contains(EnvImageJob) =>
            ListMap(EnvImageJob -> envImageJob(tag, checkout, runnerOs)) ++ decorated
          case _ => decorated
        workflow.copy(jobs = jobs)

  /** Host setup, or the local composite with the toolchain steps skipped. */
  def toolchain(
      pins: ActionPins,
      javaVersion: String,
      runnerOs: String,
      suffix: String,
      plan: Option[SbtImagePlan],
      jdkDistribution: JdkDistribution = PlanConfig.DefaultJdkDistribution,
  ): List[Step] =
    plan match
      case None =>
        List(
          Step(
            name = Some("Setup JDK"),
            uses = Some(pins.setupJava),
            `with` = ListMap("distribution" -> jdkDistribution, "java-version" -> javaVersion),
          ),
          Step(uses = Some(pins.setupSbt)),
        )
      case Some(_) => List(bakedSetup(pins, javaVersion, runnerOs, suffix, plan, jdkDistribution))

  private def bakedSetup(
      pins: ActionPins,
      javaVersion: String,
      runnerOs: String,
      suffix: String,
      plan: Option[SbtImagePlan],
      jdkDistribution: JdkDistribution,
  ): Step =
    val jdk = JdkVersion.make(javaVersion).fold(err => sys.error(s"zipx: $err"), identity)
    val os  = RunnerOs.make(runnerOs).fold(err => sys.error(s"zipx: $err"), identity)
    val id  = JobId.make(suffix).fold(err => sys.error(s"zipx: $err"), identity)
    ZipxComposites.sbtSetupStep(
      PlanConfig(
        javaVersion = jdk,
        jdkDistribution = jdkDistribution,
        runnerOs = os,
        actions = pins,
        sbtImage = plan,
      ),
      id,
      None,
      LocalCacheMode.Restore,
    )

  private def runsSbt(job: Job): Boolean =
    job.uses.isEmpty && job.steps.exists { step =>
      step.uses.contains(ZipxComposites.SbtSetupRef) || step.run.exists(isSbt)
    }

  private def isSbt(script: String): Boolean =
    script.contains("sbt ") || script.contains("\nsbt ") || script.endsWith("sbt")

  private def decorate(job: Job, plan: SbtImagePlan, workflowPermissions: Map[String, String]): Job =
    val image =
      if plan.dockerfile.isDefined then s"$${{ needs.$EnvImageJob.outputs.image }}"
      else plan.upstream
    val socket = plan.dockerSocket && publishesImages(job)
    val needs  =
      if plan.dockerfile.isDefined && !job.needs.contains(EnvImageJob) then EnvImageJob :: job.needs
      else job.needs
    job.copy(
      container = job.container.orElse(Some(image)),
      containerOptions = job.containerOptions.orElse(Option.when(socket)(SbtImage.SocketOptions)),
      needs = needs,
      permissions = pullPermissions(job.permissions, workflowPermissions, plan.dockerfile.isDefined),
      env = SbtImage.homeEnv(
        SbtImage.overlayEnv(job.env, plan.layerEnv).fold(err => sys.error(err.message), identity),
        plan.cacheHome,
      ),
    )

  /** A private env image is pulled with the job token before any step runs. Effective permissions are the job block,
    * else the workflow block, else the repo default. A non-empty effective set that omits `packages` cannot pull, so
    * that set is written on the job with `packages: read`. An empty effective set still inherits the repo token.
    */
  private def pullPermissions(
      job: Map[String, String],
      workflow: Map[String, String],
      derived: Boolean,
  ): Map[String, String] =
    val effective = if job.nonEmpty then job else workflow
    if !derived || effective.isEmpty || effective.contains("packages") then job
    else effective + ("packages" -> "read")

  private def publishesImages(job: Job): Boolean =
    val name = job.name.getOrElse("")
    name == "docker" || name.startsWith("docker-") || job.steps.exists(_.run.exists(runsDocker))

  /** An sbt `Docker/` task builds inside the job, so the runner socket has to be there. A shell `docker ` does too. */
  private def runsDocker(script: String): Boolean =
    script.contains("docker ") || script.contains("Docker/")

  private def envImageJob(tag: String, checkout: ActionRef, runnerOs: String): Job =
    Job(
      name = Some("Publish zipx env image"),
      runsOn = List(runnerOs),
      permissions = ListMap("contents" -> "read", "packages" -> "write"),
      env = ListMap("GITHUB_TOKEN" -> "${{ github.token }}"),
      outputs = ListMap("image" -> s"$${{ steps.$EnvImageStep.outputs.image }}"),
      steps = List(
        Step(uses = Some(checkout)),
        Step(
          id = Some(EnvImageStep),
          name = Some("Publish zipx env image"),
          run = Some(SbtImage.envImageScript(tag)),
        ),
      ),
    )
end SbtImageWorkflow
