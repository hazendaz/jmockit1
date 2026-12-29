# Jmockit

[![Java CI](https://github.com/hazendaz/jmockit1/actions/workflows/ci.yaml/badge.svg)](https://github.com/hazendaz/jmockit1/actions/workflows/ci.yaml)
[![Coverage Status](https://coveralls.io/repos/github/hazendaz/jmockit1/badge.svg?branch=master)](https://coveralls.io/github/hazendaz/jmockit1?branch=master)
[![Maven Central](https://img.shields.io/maven-central/v/com.github.hazendaz.jmockit/jmockit.svg)](https://central.sonatype.com/artifact/com.github.hazendaz.jmockit/jmockit)
[![MIT](https://img.shields.io/badge/license-MIT-blue.svg)](https://opensource.org/licenses/MIT)

![hazendaz](src/site/resources/images/hazendaz-banner.jpg)

Codebase for JMockit 1.x releases - [Documentation](https://jmockit.github.io) - [Historical Release notes](https://jmockit.github.io/changes.html)

All releases under 'hazendaz' since 1.49 are located in github releases

See site pages [here](https://hazendaz.github.io/jmockit1/)

### Verifying the packaged agent

Run `./mvnw -pl main -am integration-test` to check the agent before installing it. The earlier `test` phase uses a released agent archive because the reactor JAR has yet to be built. After packaging, a separate JVM uses the newly built JAR for both `-javaagent` and the JMockit API, with the reactor class directories excluded.

The consumer checks the manifest and service registrations, runs one test each through JUnit Jupiter, JUnit Vintage and TestNG, and verifies that a fake is removed after the Jupiter test. To check TestNG discovery in the LoginService sample, run `./mvnw -pl samples/LoginService -am test` and look for both `LoginServiceIntegrationTest` and `LoginServiceNGTest`.

### Choosing JUnit Jupiter extensions

When Jupiter is on the classpath, the JMockit agent defaults the JVM property `junit.jupiter.extensions.autodetection.enabled` to `true`. Jupiter then discovers JMockit and **all other service-loaded extensions**. The agent preserves an explicit JVM setting.

To disable automatic discovery, pass `-Djunit.jupiter.extensions.autodetection.enabled=false` to the test JVM at startup. Keep `-javaagent` and annotate the test classes that use JMockit with `@ExtendWith(JMockitExtension.class)`. Import `org.junit.jupiter.api.extension.ExtendWith` and `mockit.integration.junit5.JMockitExtension`.

If your build already sets the JVM property to `false`, earlier agent versions overrode it. Add the annotation or remove that setting before upgrading.

### Running tests concurrently

JMockit changes class definitions for the entire JVM. Run test classes and methods sequentially within a JVM and use separate JVM forks for parallel execution. JUnit rejects a competing runner thread while another test owns JMockit state. TestNG workers wait up to five seconds for an active invocation to finish before reporting a conflict. Keep setup, recording, verification and teardown on the runner thread. Worker threads can replay expectations during a test.

### Checking coverage in a build

XML and serialized reports default to `target/` when `basedir` is set or `target/` already exists. Otherwise they go in the working directory. Set `-Dcoverage-outputDir=reports` to choose a different report directory.

With `-Dcoverage-check=80`, fail the build if `coverage.check.failed` exists in the default directory after the JVM exits. The marker stays there even with a custom report directory. A shutdown hook failure can leave the Java exit code at zero, so also check that the requested reports were created in a clean output directory.

Thresholds accept whole percentages from 0 through 100. Separate multiple checks with semicolons, for example `-Dcoverage-check=80;perFile:60;com.example:90` (quote the argument in your shell). An empty selection fails the check. For modules that intentionally have no measurable code, `-Dcoverage-allowEmpty=true` turns that failure into a warning. Invalid percentages still fail.

Coverage instruments classes separately for each defining loader. Definitions that map to the same source file share its line hits. Use separate runs for incompatible builds of the same source. Reports include executable lines even when no code in their file ran, which can lower previously reported coverage.

Use serialized coverage data only from trusted builds. Append and aggregation accept files up to 256 MiB and restrict the serialized types and graph size. Choose trusted source and output directories and keep them stable during reporting. Derived paths must be relative and cannot traverse symbolic links below those directories.

How to build the project:
* use JDK 21 or newer
* use Maven 3.9.16 or newer; the following are the top-level modules:
    1. main/pom.xml: builds jmockit-2.n.jar, running JUnit 3|4|5|6 and TestNG test suites
    2. coverageTests/pom.xml: runs JUnit 6 tests for the coverage tool
    3. samples/pom.xml: various sample test suites (tutorial, LoginService, java8testing) using JUnit 6 or TestNG 7
    4. samples/petclinic/pom.xml: integration testing example using Java EE 11

This fork contains pull requests from main repo as well as updated libraries within build.

  - [665](https://github.com/jmockit/jmockit1/pull/665) from fork [vimil](https://github.com/vimil/jmockit1) condy arrayindexoutofboundsexception fix
  - [695](https://github.com/jmockit/jmockit1/pull/695) from fork [don-vip](https://github.com/don-vip/jmockit1) Fix NPE when className is null
  - [697](https://github.com/jmockit/jmockit1/pull/697) from fork [Saljack](https://github.com/Saljack/jmockit1) Fix Tested fullyInitialized instance with interfaces in constructor
  - [712](https://github.com/jmockit/jmockit1/pull/712) from fork [Saljack](https://github.com/Saljack/jmockit1) Add method name check for generic methods Expectations
  - [734](https://github.com/jmockit/jmockit1/pull/734) from fork [tsmock](https://github.com/tsmock/jmockit1) Mocks created by JUnit4 tests are not cleaned up when run with JUnit5
  - [736](https://github.com/jmockit/jmockit1/pull/736) from fork [Col-E](https://github.com/Col-E/jmockit1) Add suport for Java 11+ based off this repo
  - [68](https://github.com/hazendaz/jmockit1/pull/68) from fork [Col-E](https://github.com/Col-E/jmockit1) after sync up from PR 736.

This fork is the new home for jmockit continuation.  All pull requests are welcome including anyone that wants to bring back support that was deleted from original making upgrades difficult.

Considerations

  - Testing confirmed to work from jdk 11 through jdk 27
  - New launcher pom in root to build entire project and entire project with demos are distributed to maven central now.

TODO - go back to not distributing the parts that are unnecessary.  Look at splitting agent out and instead release jmockit and jmockit-agent.  Take the demo app entirely off the project and
create a separate project for that usage based on released version only that does not release at all.
