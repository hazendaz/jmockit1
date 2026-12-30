### Problem or proposed enhancement

Give the JMockit coordinates and version, the expected behavior and what happened instead.
For an enhancement, include a short example test showing how it would be useful.

### Reproduction for a defect

Include a small test and build files that run without edits, the exact command or IDE steps and the
first relevant stack trace. Remove credentials and private paths. Mark unknown details as unknown.

* Does it fail alone, in the suite or both? Give the smallest failing order, fork reuse and parallel settings.
* Which OS and test JVM did you use? Include vendor and full build from the test JVM's `java -version`.
* Which build tool or IDE, test runner, engine and provider actually ran the test? Include versions.
* Did you use the classpath or module path? Include relevant module options.
* List all `-javaagent` arguments in startup order with versions and options. Does JMockit alone reproduce it?
* For affected classes, give the loaded JAR or classes directory, compiler and debug settings
  (`-g`, `-g:none`, `-parameters` or equivalents). Mention generated or previously instrumented bytecode.

### Scope

 - [ ] The issue does not fall outside the scope of the project (for example, attempting to use
  JMockit APIs from Groovy or Scala code, or with an Android runtime).

 - [ ] The JDK where the problem occurs is a final release, not a development build.
