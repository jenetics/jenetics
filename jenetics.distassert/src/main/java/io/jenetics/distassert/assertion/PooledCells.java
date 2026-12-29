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
package io.jenetics.distassert.assertion;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

import io.jenetics.distassert.distribution.Distribution;
import io.jenetics.distassert.observation.Histogram;

/**
 * The observed and expected sample counts of a histogram, where adjacent
 * buckets with a small expected count are merged. The 𝜒<sup>2</sup>
 * distribution is only a good approximation of the test statistics if the
 * expected count of the cells is not too small.
 *
 * @param cells the pooled cells
 * @param impossible {@code true} if there are samples in buckets with zero
 *        probability
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 9.2
 * @since 9.2
 */
record PooledCells(List<Cell> cells, boolean impossible) {

	/**
	 * The minimal expected count of a cell (Cochran's rule).
	 */
	static final double MIN_EXPECTED = 5.0;

	/**
	 * Probabilities below this value are treated as zero. They are in the range
	 * of the rounding errors when calculating the difference of CDF values.
	 */
	private static final double ZERO_PROBABILITY = 1.0e-14;

	/**
	 * One cell of the 𝜒<sup>2</sup> test.
	 *
	 * @param observed the observed sample count
	 * @param expected the expected sample count
	 */
	record Cell(double observed, double expected) {
	}

	PooledCells {
		cells = List.copyOf(cells);
	}

	/**
	 * Return the degrees of freedom of the pooled cells.
	 *
	 * @return the degrees of freedom
	 */
	int degreesOfFreedom() {
		return cells.size() - 1;
	}

	/**
	 * Sum the given cell {@code statistic}.
	 *
	 * @param statistic the statistic of one cell
	 * @return the overall statistic, or {@link Double#POSITIVE_INFINITY} if the
	 *         observation is not possible for the hypothesis
	 */
	double sum(final ToDoubleFunction<Cell> statistic) {
		if (impossible || cells.isEmpty()) {
			return Double.POSITIVE_INFINITY;
		}

		final var result = cells.stream().mapToDouble(statistic).sum();
		return Double.isFinite(result) ? result : Double.POSITIVE_INFINITY;
	}

	/**
	 * Merge the buckets of the {@code observation}, from left to right, until
	 * every cell has an expected count of at least {@link #MIN_EXPECTED}. The
	 * remaining buckets are added to the last cell. The merging depends only on
	 * the expected, and not on the observed counts. If the overall expected
	 * count is too small, one cell with all buckets is returned.
	 *
	 * @param observation the observation to test
	 * @param hypothesis the zero-hypothesis
	 * @return the pooled cells, which are empty if there are no samples
	 */
	static PooledCells of(
		final Histogram observation,
		final Distribution hypothesis
	) {
		requireNonNull(observation);
		requireNonNull(hypothesis);

		final var samples = observation.samples();
		if (samples == 0) {
			return new PooledCells(List.of(), false);
		}

		final var cdf = hypothesis.cdf();
		final var cells = new ArrayList<Cell>();
		var impossible = false;
		double observed = 0;
		double expected = 0;

		for (var bucket : observation.buckets()) {
			final var probability = cdf.probability(bucket.interval());

			// Merging must not hide samples which can't occur.
			if (!(probability > ZERO_PROBABILITY) && bucket.count() > 0) {
				impossible = true;
			}

			observed += bucket.count();
			expected += probability*samples;
			if (expected >= MIN_EXPECTED) {
				cells.add(new Cell(observed, expected));
				observed = 0;
				expected = 0;
			}
		}

		if (cells.isEmpty()) {
			cells.add(new Cell(observed, expected));
		} else {
			final var last = cells.removeLast();
			cells.add(new Cell(
				last.observed + observed,
				last.expected + expected
			));
		}

		return new PooledCells(cells, impossible);
	}

}
