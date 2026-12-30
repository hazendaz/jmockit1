### For support with suspected bugs, enhancement requests, and other technical issues

Use the [issue template](ISSUE_TEMPLATE.md). For a failure, include the smallest runnable test and build
that reproduce it. Give the command, expected result, actual result and first relevant stack trace.

If the test passes alone, include the smallest failing sequence and its order. Compare IDE and command-line
runs using the same JVM and test engine. For a suite-only capture problem like [#337](https://github.com/hazendaz/jmockit1/issues/337),
include the captured values and the expected values.

For instrumentation problems like [#609](https://github.com/hazendaz/jmockit1/issues/609), show the **test JVM's**
agent arguments in order, including agents added by a coverage tool, IDE or build plugin. If possible,
compare a run with only JMockit to one with all agents. Use `-Xlog:class+load=info` to locate the loaded
class and `javap -v` on that class file to check line numbers, local variables and parameter names.
Share only relevant output and remove credentials and private paths.

### Contributing

Given an open issue (pre-existing or one you created), create a Pull Request with your commit(s).
Every commit should include a descriptive message about the changes.
The final commit should contain the string "closes #nnn", where "nnn" is the number of the associated
issue that is being solved.

Any new or modified Java code should try to conform to the existing formatting style.

New features or enhancements should be accompanied by at least one new acceptance test.

### Running the build

Follow the [build instructions](README.md#building-this-repository). The inherited `format` profile activates
when a module contains `format.xml`. Formatting and license processing can edit tracked files even during
a test run. Keep the profile enabled for normal development and review `git diff` before committing.
For a baseline comparison or a build that must leave your working files untouched, use a disposable clone
or worktree at the commit you want to check.

### Regression tests

* [JupiterLifecycleTest](main/src/test/java/mockit/JupiterLifecycleTest.java) exercises lifecycle parameters,
  setup visibility and shared tested objects. [JupiterVerdictTest](main/src/test/java/mockit/JupiterVerdictTest.java)
  checks the message example from `@ExpectedException`, missing calls and aborted invocations.
* [TestedAbstractClassTest](main/src/test/java/mockit/TestedAbstractClassTest.java) deliberately runs the dynamic
  mock first so later methods check that JMockit restored the superclass. Preserve that sequence when renaming
  methods. [AbstractClassOrderTest](main/src/test/java/mockit/AbstractClassOrderTest.java) also exercises reverse
  and randomized orders. Run both with `./mvnw -pl main -am test -Dtest=TestedAbstractClassTest,AbstractClassOrderTest`.
