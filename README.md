# Jmockit

[![Java CI](https://github.com/hazendaz/jmockit1/actions/workflows/ci.yaml/badge.svg)](https://github.com/hazendaz/jmockit1/actions/workflows/ci.yaml)
[![Coverage Status](https://coveralls.io/repos/github/hazendaz/jmockit1/badge.svg?branch=master)](https://coveralls.io/github/hazendaz/jmockit1?branch=master)
[![Maven Central](https://img.shields.io/maven-central/v/com.github.hazendaz.jmockit/jmockit.svg)](https://central.sonatype.com/artifact/com.github.hazendaz.jmockit/jmockit)
[![MIT](https://img.shields.io/badge/license-MIT-blue.svg)](https://opensource.org/licenses/MIT)

![hazendaz](src/site/resources/images/hazendaz-banner.jpg)

This fork continues JMockit 1.x. The [upstream documentation](https://jmockit.github.io) and [release notes](https://jmockit.github.io/changes.html) are historical. Use the fork coordinates below for 2.x.

All releases under 'hazendaz' since 1.49 are located in github releases

See site pages [here](https://hazendaz.github.io/jmockit1/)

### Building this repository

Use JDK 25 and the Maven wrapper (`mvnw.cmd` on Windows). Run `./mvnw integration-test` from the repository root. The default build can update formatting and license headers.

| Component | Java requirements | Test execution |
| --- | --- | --- |
| Maven build | Maven 3.9.16 or later. Base parent 64 admits JDK 21, 25, 27 and 28. | Use JDK 25 for the full build. The inherited rewrite step can fail on JDK 27. |
| JMockit and coverage tests | Java 11 bytecode. The test engine can require a newer runtime. | JUnit 6 Jupiter, Vintage for JUnit 3 and 4, and the TestNG engine for TestNG 7 |
| Samples | Java 17 bytecode, including the Java 8 language examples in `java8testing` | Jupiter and TestNG. PetClinic demonstrates Jakarta EE 11 integration. |

As of 2026-12-30, [Java CI](.github/workflows/ci.yaml) selects Temurin 25 on Linux, macOS and Windows. See [workflow runs](https://github.com/hazendaz/jmockit1/actions/workflows/ci.yaml) for results by commit. The build JDK list does not establish runtime compatibility on every JVM.

### Using the agent in another project

Add JMockit to the test classpath and start the **test JVM** with the same JAR as a Java agent. The examples use 2.3.0. Change the version in one place when upgrading. Keep your existing test engine dependencies.

#### Maven

Merge these elements into your POM and run `mvn test`. Surefire must fork a JVM. The empty `argLine` default also works when JaCoCo is disabled. If you already define it, keep your existing value. Surefire evaluates `@{argLine}` after JaCoCo's `prepare-agent` goal sets the property.

```xml
<properties>
  <jmockit.version>2.3.0</jmockit.version>
  <argLine/>
</properties>
<dependencies>
  <dependency>
    <groupId>com.github.hazendaz.jmockit</groupId>
    <artifactId>jmockit</artifactId>
    <version>${jmockit.version}</version>
    <scope>test</scope>
  </dependency>
</dependencies>
<build>
  <plugins>
    <plugin>
      <groupId>org.jacoco</groupId>
      <artifactId>jacoco-maven-plugin</artifactId>
      <version>0.8.15</version>
      <executions>
        <execution><goals><goal>prepare-agent</goal></goals></execution>
      </executions>
    </plugin>
    <plugin>
      <groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-surefire-plugin</artifactId>
      <version>3.7.0</version>
      <configuration>
        <argLine>@{argLine} "-javaagent:${settings.localRepository}/com/github/hazendaz/jmockit/jmockit/${jmockit.version}/jmockit-${jmockit.version}.jar"</argLine>
      </configuration>
    </plugin>
  </plugins>
</build>
```

#### Gradle

For a Java project using JUnit Platform, add this to `build.gradle` (Groovy) and run `./gradlew test`. The separate configuration resolves just the agent JAR, even if the test classpath contains other dependencies.

```groovy
repositories { mavenCentral() }
configurations { jmockitAgent { transitive = false } }
def jmockit = 'com.github.hazendaz.jmockit:jmockit:2.3.0'
dependencies {
    testImplementation jmockit
    jmockitAgent jmockit
}
tasks.withType(Test).configureEach {
    useJUnitPlatform()
    jvmArgs "-javaagent:${configurations.jmockitAgent.singleFile.absolutePath}"
}
```

### Matching arguments with predicates and conditions

In the 2.3.1 development version, use `withPredicate` in an `Expectations` or `Verifications` block to match an argument with a Java predicate. No matcher library is required. This example verifies the prefix of a string passed to a mocked service.

```java
new Verifications() {{
    service.process(withPredicate(s -> s != null && s.startsWith("ABC")));
}};
```

If you use AssertJ, add `org.assertj:assertj-core` to the test classpath and pass an `org.assertj.core.api.Condition` to `withCondition`. JMockit includes the condition description in mismatch messages.

```java
Condition<String> code = new Condition<>(s -> s != null && s.startsWith("ABC"), "code starting with ABC");
new Verifications() {{
    service.process(withCondition(code));
}};
```

JMockit's `withArgThat` continues to work with just `org.hamcrest:hamcrest`. Both libraries are optional. Predicates and conditions can receive null and may run more than once. For overloaded methods, use an explicit type such as `this.<String>withPredicate(String::isEmpty)` when the compiler cannot infer the argument type.

### Verifying the packaged agent

Run `./mvnw -pl main -am integration-test` to check the agent before installing it. The earlier `test` phase uses a released agent archive because the reactor JAR has yet to be built. After packaging, a separate JVM uses the newly built JAR for both `-javaagent` and the JMockit API, with the reactor class directories excluded.

The consumer checks the manifest and service registrations, runs one test each through JUnit Jupiter, JUnit Vintage and TestNG, and verifies that a fake is removed after the Jupiter test. To check TestNG discovery in the LoginService sample, run `./mvnw -pl samples/LoginService -am test` and look for both `LoginServiceIntegrationTest` and `LoginServiceNGTest`.

### Initializing tests before JUnit starts

In the 2.3.1 development version, a custom launcher that initializes a test class
or assembles a suite before JUnit takes control can use `mockit.JUnitScope`.
Open the scope **before** calling the code that installs the fake. A class literal
does not run a static initializer.

```java
Class<?> fixture = MyTest.class;
try (JUnitScope scope = JUnitScope.open(fixture)) {
    Class.forName(fixture.getName(), true, fixture.getClassLoader());
    Result result = JUnitCore.runClasses(fixture);
    if (!result.wasSuccessful()) {
        throw new AssertionError(result.getFailures());
    }
}
```

Keep initialization, discovery and execution in the same synchronous launch.
Close nested scopes in reverse order on the opening thread. The first mocking
operation acquires the session. Closing verifies expectations and restores
changes even if initialization fails or discovery finds no tests. A scope cannot
recover state changed before it opened. JMockit does not assign unowned fakes
to the next test. Use separate JVMs for concurrent launches that change the
same JVM-wide class definitions.

JUnit 3 tests executed through `TestResult.runProtected` have automatic cleanup
around `TestCase` setup, execution and teardown, including through the JUnit 4
adapter and Vintage. A `junit.extensions.TestSetup` decorator has its own outer
scope. For earlier work in a constructor or static `suite()` method, wrap both
suite creation and execution in the launcher scope. Direct calls to a test
method or `runBare()` bypass `TestResult`.

### Choosing JUnit Jupiter extensions

When Jupiter is on the classpath, the JMockit agent defaults the JVM property `junit.jupiter.extensions.autodetection.enabled` to `true`. Jupiter then discovers JMockit and **all other service-loaded extensions**. The agent preserves an explicit JVM setting.

To disable automatic discovery, pass `-Djunit.jupiter.extensions.autodetection.enabled=false` to the test JVM at startup. Keep `-javaagent` and annotate the test classes that use JMockit with `@ExtendWith(JMockitExtension.class)`. Import `org.junit.jupiter.api.extension.ExtendWith` and `mockit.integration.junit5.JMockitExtension`.

If your build already sets the JVM property to `false`, earlier agent versions overrode it. Add the annotation or remove that setting before upgrading.

### Running tests concurrently

JMockit changes class definitions for the entire JVM. Run test classes and methods sequentially within a JVM and use separate JVM forks for parallel execution. JUnit rejects a competing runner thread while another test owns JMockit state. TestNG workers wait up to five seconds for an active invocation to finish before reporting a conflict. Keep setup, recording, verification and teardown on the runner thread. Worker threads can replay expectations during a test.

### Checking coverage in a build

JaCoCo's Maven agent records its own execution data in `target/jacoco.exec`. To use JMockit's built-in coverage instead, omit the JaCoCo plugin, append `=coverage` to the JMockit agent path inside the quotes and pass `-Dcoverage-output=xml` to the test JVM. For a single Maven module with a clean `target` directory, check the result after the tests with `test -s target/coverage.xml && test ! -e target/coverage.check.failed` in a POSIX shell.

XML and serialized reports default to `target/` when `basedir` is set or `target/` already exists. Otherwise they go in the working directory. Set `-Dcoverage-outputDir=reports` to choose a different report directory.

With `-Dcoverage-check=80`, fail the build if `coverage.check.failed` exists in the default directory after the JVM exits. The marker stays there even with a custom report directory. A shutdown hook failure can leave the Java exit code at zero, so also check that the requested reports were created in a clean output directory.

Thresholds accept whole percentages from 0 through 100. Separate multiple checks with semicolons, for example `-Dcoverage-check=80;perFile:60;com.example:90` (quote the argument in your shell). An empty selection fails the check. For modules that intentionally have no measurable code, `-Dcoverage-allowEmpty=true` turns that failure into a warning. Invalid percentages still fail.

Coverage instruments classes separately for each defining loader. Definitions that map to the same source file share its line hits. Use separate runs for incompatible builds of the same source. Reports include executable lines even when no code in their file ran, which can lower previously reported coverage.

Use serialized coverage data only from trusted builds. Append and aggregation accept files up to 256 MiB and restrict the serialized types and graph size. Choose trusted source and output directories and keep them stable during reporting. Derived paths must be relative and cannot traverse symbolic links below those directories.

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
