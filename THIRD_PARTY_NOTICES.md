# Third-party notices

The MIT license covers the original Algorithms Library code, documentation and synthetic fixtures. The runtime JAR uses Java SE and has no external library dependencies. The source bundle contains the Maven declarations for separately resolved test and build tools.

| Component | Scope and license |
| --- | --- |
| Java SE / Temurin OpenJDK | Separately installed toolchain, GPL version 2 with applicable Classpath Exception. [OpenJDK license](https://openjdk.org/legal/gplv2+ce.html) |
| JUnit Jupiter and Platform 6.1.3 | Tests only, Eclipse Public License 2.0. [JUnit license](https://github.com/junit-team/junit-framework/blob/r6.1.3/LICENSE.md) |
| OpenTest4J 1.3.0, API Guardian 1.1.2 and JSpecify 1.0.0 | Components of the test dependency graph, Apache License 2.0. [OpenTest4J](https://github.com/ota4j-team/opentest4j/blob/main/LICENSE) · [API Guardian](https://github.com/apiguardian-team/apiguardian/blob/master/LICENSE) · [JSpecify](https://github.com/jspecify/jspecify/blob/v1.0.0/LICENSE) |
| Apache Maven and build plugins | Build tooling obtained separately, Apache License 2.0. [Apache Maven license](https://maven.apache.org/ref/current/license.html) |

CI uses separately resolved GitHub Actions and Gitleaks, pinned in the workflow. The Algorithms served as an educational reference for the category. The source, tests, examples and materials in this distribution were written for this project. [Workflow](.github/workflows/ci.yml) · [The Algorithms](https://the-algorithms.com/)
