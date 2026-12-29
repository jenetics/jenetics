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
package io.jenetics.util;

import java.util.concurrent.Executor;

import io.jenetics.distassert.assertion.HypothesisTester;
import io.jenetics.distassert.assertion.PearsonsChiSquared;

/**
 * Configuration of the expensive statistical tests. These tests are tagged with
 * the {@link #GROUP} group, and are executed with the {@code statisticalTest}
 * Gradle task instead of the {@code test} task. By default, the tests are using
 * fixed seeds. For using different random numbers, the seed and the p-value can
 * be changed:
 * <pre>
 * ./gradlew :jenetics:statisticalTest -PstatisticsSeed=42 -PstatisticsPValue=1e-5
 * </pre>
 * Valid operators are rejected with the probability of the p-value, for every
 * test case. The p-value should therefore be small when changing the seed.
 */
public final class Statistics {

	/**
	 * The TestNG group of the statistical tests.
	 */
	public static final String GROUP = "statistics";

	private static final Long SEED = Long.getLong("io.jenetics.statistics.seed");

	private static final String P_VALUE =
		System.getProperty("io.jenetics.statistics.pvalue");

	private Statistics() {
	}

	/**
	 * Return the executor for running a statistical test.
	 *
	 * @param seed the fixed seed of the test, which is combined with the
	 *        configured seed, if available
	 * @return the executor for the statistical test
	 */
	public static Executor executor(final long seed) {
		return new StableRandomExecutor(SEED != null ? SEED + seed : seed);
	}

	/**
	 * Return the hypothesis tester for a statistical test.
	 *
	 * @param pValue the p-value, which is used if no other value is configured
	 * @return the hypothesis tester for the statistical test
	 */
	public static HypothesisTester tester(final double pValue) {
		return new PearsonsChiSquared(
			P_VALUE != null ? Double.parseDouble(P_VALUE) : pValue
		);
	}

}
