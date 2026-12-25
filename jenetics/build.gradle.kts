import io.jenetics.gradle.dsl.moduleName

/*
 * Java Genetic Algorithm Library (@__identifier__@).
 * Copyright (c) @__year__@ Franz Wilhelmstötter
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Author:
 *    Franz Wilhelmstötter (franz.wilhelmstoetter@gmail.com)
 */

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 1.2
 * @version 6.1
 */
plugins {
	`java-library`
	`maven-publish`
	alias(libs.plugins.jmh)
}

moduleName = "io.jenetics.base"
description = "Jenetics - Java Genetic Algorithm Library"

dependencies {
	testImplementation(libs.assertj.core)
	testImplementation(libs.commons.rng.sampling)
	testImplementation(libs.commons.rng.simple)
	testImplementation(libs.commons.statistics.descriptive)
	testImplementation(libs.equalsverifier)
	testImplementation(libs.jpx)
	testImplementation(libs.prngine)
	testImplementation(libs.testng)
	testImplementation(project(":jenetics.distassert"))
	testImplementation(project(":jenetics.incubator"))

	jmh(libs.prngine)
}

// TestNG group of the expensive statistical tests.
val statistics = "statistics"

tasks.test {
	dependsOn(tasks.compileJmhJava)
	useTestNG { excludeGroups(statistics) }
}

/**
 * Runs the statistical tests, which are not part of the normal build. The seed
 * and the p-value of the tests can be changed with the 'statisticsSeed' and the
 * 'statisticsPValue' project properties.
 */
tasks.register<Test>("statisticalTest") {
	group = LifecycleBasePlugin.VERIFICATION_GROUP
	description = "Runs the expensive statistical tests."

	testClassesDirs = sourceSets.test.get().output.classesDirs
	classpath = sourceSets.test.get().runtimeClasspath
	useTestNG { includeGroups(statistics) }
	maxParallelForks = (Runtime.getRuntime().availableProcessors()/2).coerceIn(1, 8)

	// Print the test count, for making skipped tests visible in the CI log.
	addTestListener(object : TestListener {
		override fun beforeSuite(suite: TestDescriptor) {}
		override fun beforeTest(test: TestDescriptor) {}
		override fun afterTest(test: TestDescriptor, result: TestResult) {}
		override fun afterSuite(suite: TestDescriptor, result: TestResult) {
			if (suite.parent == null) {
				logger.lifecycle(
					"Statistical tests: ${result.testCount} total, " +
					"${result.failedTestCount} failed, " +
					"${result.skippedTestCount} skipped."
				)
			}
		}
	})

	// Not part of the coverage report.
	extensions.configure<JacocoTaskExtension> { isEnabled = false }

	providers.gradleProperty("statisticsSeed").orNull
		?.let { systemProperty("io.jenetics.statistics.seed", it.toLong()) }
	providers.gradleProperty("statisticsPValue").orNull
		?.let { systemProperty("io.jenetics.statistics.pvalue", it.toDouble()) }
}

jmh {
	includes.add(".*ProxySorterPerf.*")
}
