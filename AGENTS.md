# Working on JMockit

These instructions apply throughout this repository. Read [CONTRIBUTING.md](CONTRIBUTING.md)
and the [build instructions](README.md#building-this-repository) before changing the build,
test engines, instrumentation or lifecycle code. Follow more specific instructions in a
subdirectory when present.

## Start with the working tree

- Run `git status --short` and inspect relevant staged and unstaged diffs. Preserve work
  already in progress. Recheck before staging because another build or contributor may
  have edited the same files.
- For a planning request, keep runtime and test changes out of the working tree unless
  requested. Distinguish proposed behavior from behavior verified on the current revision.
- Use the Maven wrapper from the repository root. The normal build uses JDK 25. Check
  `java -version` and `./mvnw -version`, then confirm which Java executable the test fork
  uses. Respect the module's compiler release and supported dependency versions.
- Formatting and license processing may edit sources during a test run. Review the diff
  after each build. Avoid concurrent Maven runs sharing the same checkout and output
  directories. Use a separate worktree for a clean baseline if necessary.
- Keep local probes, logs, agent output and downloaded artifacts out of version control.
  Maven clean removes build directories. Preserve any needed evidence first.

## Choose the tests that can detect the regression

For a runner, agent or shared-state change, exercise the following layers separately.
For a localized change, select the relevant layers and explain any omitted verification.
Do not infer that a particular scenario ran just because the reactor succeeded.

1. **Reproduce the failure.** Write the smallest fixture that exhibits it. Run it on the
   unfixed implementation and record the specific wrong result or exception. Confirm
   that discovery, compilation or agent startup did not cause an unrelated failure.
2. **Run the focused regression alone.** Use a fresh JVM for each independent scenario.
   Check the expected test count, engine, result and cleanup. A zero-test run, an
   unexpected skip or an unrelated exception is a failed reproduction.
3. **Run the necessary sequence in one JVM.** For leaks and order dependencies, launch
   the producer followed by the observer without restarting Java. Check the real
   behavior immediately after the producer returns, before another test can clean up
   for it. Repeat in reverse order and with a failing producer where relevant. Use
   explicit runner calls for ordering. The order of names in `-Dtest` is not a guarantee.
4. **Exercise isolation.** Run a plain test on a worker while another thread holds
   a JMockit session. Prove that the plain test succeeds and the owning test can
   still replay and verify its expectations. Separately check that a competing mock
   cannot take ownership. Use bounded waits and always terminate executors.
5. **Verify the packaged agent.** Run the consumer and, for an agent regression, repeat
   the reproducer with the new JAR in a separate JVM. Confirm which JAR supplied the
   classes. A green in-reactor test alone cannot verify the packaged agent.
6. **Run the reactor.** For changes affecting shared code, run root `verify` without a
   test filter. Check every module, including coverage tests and samples. Inspect
   failures, skips, new warnings and coverage checks before reporting success.

## Commands

The examples use PowerShell. On Unix use `./mvnw` in place of `.\mvnw.cmd`.
Run each line independently and check its exit status before continuing.

~~~powershell
.\mvnw.cmd -version
.\mvnw.cmd -B -pl main -am test '-Dtest=NegativeRunnerTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=ConcurrentRunnerTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=JUnit4TimeoutTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=JUnit38StyleTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=LauncherIsolationTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=JupiterLifecycleTest,JupiterVerdictTest'
.\mvnw.cmd -B -pl main -am test '-Dtest=TestedAbstractClassTest,AbstractClassOrderTest'
.\mvnw.cmd -B -pl main -am integration-test
.\mvnw.cmd -B verify
~~~

For TestNG changes also run `./mvnw -pl samples/LoginService -am test` and check
discovery of both `LoginServiceIntegrationTest` and `LoginServiceNGTest`. Inspect
the affected module's `target/surefire-reports` and the actual build log. Check
report timestamps after retries. Do not carry a focused filter into the full build.
Use offline mode only with a complete local cache. Record any skipped plugins,
profiles or checks and why they were skipped.

## Runner and agent test design

- [NegativeRunnerTest](main/src/test/java/mockit/NegativeRunnerTest.java) uses
  [AgentProcess](main/src/test/java/mockit/AgentProcess.java) to launch an isolated
  child JVM. Keep deliberate failures out of normal discovery. Select the fixture
  explicitly and assert the exact failure type, phase and meaningful message.
  Check both test and container failures, especially when setup prevents any test
  from starting. A child process exiting successfully is meaningful only if its
  assertions actually executed.
- Put plain and reflective fixtures outside the `mockit` package. Check their
  bytecode dependencies, including nested classes, base classes and helpers.
  For a dynamic-only case, pass the helper name from the launcher at runtime.
  Assert that `JUnitTestClass.usesJMockit` is false before launching it. Keep
  JMockit state assertions in the launcher so they do not change classification.
- For a fake, assert the original value, the fake value at the intended point, and
  restoration after the owning scope. For expectations, verify a successful replay
  and a deliberately missing call. Assert release of the session after success,
  setup failure, assertion failure and teardown failure. When nested, check that
  the original owner and its mocks remain intact.
- Use [ConcurrentRunnerTest](main/src/test/java/mockit/ConcurrentRunnerTest.java)
  for overlap and timeout ownership. Use [JUnit4TimeoutTest](main/src/test/java/mockit/JUnit4TimeoutTest.java)
  for JUnit 4 workers. Exercise Jupiter separate-thread timeouts and preemptive
  assertions independently. Include ordinary worker threads as a negative control.
- Exercise class setup, static initialization, first-instance construction, method
  setup, the test body and teardown separately. A static initializer runs once per
  class loader. Use distinct classes or fresh processes for different initializations.
  Check a class fake through user teardown and a method fake after method cleanup.
  Include Jupiter `PER_CLASS` and `PER_METHOD` when construction timing matters.
- Check plain reflection and, when relevant, Mockito-only tests both alone and
  alongside JMockit. A framework callback or the presence of an agent on the JVM
  is insufficient evidence that a test uses JMockit. Check observable isolation.

### JUnit 3 requires its own checks

The build runs JUnit 3 style tests through Vintage. The JUnit 4
`JUnit38ClassRunner` adapter delegates to `junit.framework.TestResult`. Do not
assume it emits the same suite callbacks as `ParentRunner` or invokes
`FrameworkMethod`. A direct JUnit 3 launcher can bypass JUnit 4 entirely.

- [JUnit38StyleTest](main/src/test/java/otherTests/JUnit38StyleTest.java) checks
  restoration in `setUp` and the test body. Run it after the relevant JUnit 4
  producer in the same JVM as well as alone. Its reference to
  `mockit.ClassWithObjectOverrides` makes it unsuitable as the only plain-test control.
- For lifecycle changes, add or select a plain `TestCase` with no JMockit references.
  Compare Vintage, JUnit 4's adapter and direct `TestSuite.run(TestResult)` when
  claiming coverage of those paths. Check `runCount()`, failures and errors separately.
  Avoid duplicate execution through multiple engines or double cleanup through adapters.
- Cover construction during suite assembly, static `suite()`, `setUp`, the test
  method, `tearDown` and `junit.extensions.TestSetup` when relevant. Check failure
  before the first test and the next unrelated class. Record any unverified path.

### Initialization before runner control

Treat this as an ownership question. Reproduce it in a fresh JVM by initializing
the fixture explicitly before creating a runner or asking the platform to discover
tests. Confirm initialization actually ran. A class literal alone does not trigger it.
Compare with initialization under runner control and with a plain helper.

Use [JUnitScope](main/src/main/java/mockit/JUnitScope.java) around the entire
synchronous launch, starting before initialization. Run
[LauncherIsolationTest](main/src/test/java/mockit/LauncherIsolationTest.java)
to exercise direct JUnit 3, its adapter, Vintage, early initialization and suite
assembly in separate JVMs. Check rollback if discovery fails or no test runs.
Distinguish intentional process-wide startup fakes from launcher changes.
Include two candidate test classes sharing a helper, a failed initializer,
and an unrelated active session. Never assign unknown global changes to whichever
test starts next. A snapshot taken after initialization cannot restore the original
state. Document any required launcher opt-in and unsupported paths.

## Reproduce a reported environment

The main module's early Maven test phase uses a released agent archive. The
[packaged consumer](main/src/it/java/consumer/PackagedAgent.java) checks the new
JAR after packaging. For comparisons, use the same new JAR for `-javaagent` and
the JMockit API. Exclude reactor main classes and older agent JARs from the
consumer classpath. Check the loaded class source when in doubt.

For an issue such as [#609](https://github.com/hazendaz/jmockit1/issues/609),
record the test JVM vendor and full build, runner and engine versions, coverage
version, agent arguments in order, and any dynamically attached agents. Compare
JMockit alone with the reported combination. The reported compatibility case
uses JDK 21.0.13, JUnit 4.13.1 and JaCoCo 0.8.14. Keep those overrides local to
the reproducer. Verify dependency checksums and avoid changing project defaults.
Use separate coverage output per JVM. Report exactly which probes ran on each
configuration and any version differences.

## Finish and report

- Match local style and preserve meaningful Javadoc. Avoid duplicate comments,
  mechanical boilerplate and unrelated formatting changes.
- Run `git diff --check`, review `git diff` and `git diff --cached`, and check
  `git status --short`. Stage only intended changes when asked to commit. Keep
  regression tests with their fix and follow the contributing guide for messages.
- Summarize the reproduction, change, commands, test counts, skipped checks and
  remaining limitations. Separate full-build results from compatibility probes.
  Redact private paths and credentials from reports. Do not publish issue replies,
  push commits or deploy artifacts without authorization.
