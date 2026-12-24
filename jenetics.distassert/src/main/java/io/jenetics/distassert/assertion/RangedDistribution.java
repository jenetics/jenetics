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

import static java.lang.Math.clamp;
import static java.util.Objects.requireNonNull;

import java.util.Objects;

import io.jenetics.distassert.distribution.Cdf;
import io.jenetics.distassert.distribution.Distribution;
import io.jenetics.distassert.distribution.Pdf;
import io.jenetics.distassert.observation.Interval;

/**
 * Takes a given distribution and restricts its range. The functions {@link #pdf()}}
 * and {@link #cdf()} are adapted to preserve the statistical properties of the
 * restricted distribution:
 * <ul>
 * <li>PDF: </li>The area under the PDF is 1.
 * <li>CDF: </li> cdf(0) = 0 and cdf(infinity) = 1.
 * </ul>
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 8.3
 * @since 8.3
 */
final class RangedDistribution implements Distribution {

	/**
	 * Minimal probability mass of the range, in ULPs of the CDF values. Below
	 * this limit, the difference of the CDF values is dominated by rounding
	 * errors.
	 */
	private static final double MIN_MASS_ULPS = 1.0e4;

	private final Distribution distribution;
	private final Interval range;

	private final double minProbability;
	private final double mass;

	private RangedDistribution(
		final Distribution distribution,
		final Interval range
	) {
		this.distribution = requireNonNull(distribution);
		this.range = requireNonNull(range);

		final var cdf = distribution.cdf();
		final var maxProbability = cdf.apply(range.max());
		minProbability = cdf.apply(range.min());
		mass = maxProbability - minProbability;

		if (!(mass > MIN_MASS_ULPS*Math.ulp(maxProbability))) {
			throw new IllegalArgumentException(
				"Probability of %s within %s is too small: %s."
					.formatted(distribution, range, mass)
			);
		}
	}

	@Override
	public Pdf pdf() {
		final var pdf = distribution.pdf();
		return x -> {
			if (x < range.min() || x > range.max()) {
				return 0;
			}
			return pdf.apply(x)/mass;
		};
	}

	@Override
	public Cdf cdf() {
		final var cdf = distribution.cdf();
		return x -> {
			if (x <= range.min()) {
				return 0;
			}
			if (x >= range.max()) {
				return 1;
			}

			return clamp((cdf.apply(x) - minProbability)/mass, 0, 1);
		};
	}

	/**
	 * Return the underlying, restricted distribution.
	 *
	 * @return the underlying, restricted distribution.
	 */
	public Distribution distribution() {
		return distribution;
	}

	/**
	 * Return the range of the restricted distribution.
	 *
	 * @return the range of the restricted distribution
	 */
	public Interval range() {
		return range;
	}

	@Override
	public int hashCode() {
		return Objects.hash(distribution, range);
	}

	@Override
	public boolean equals(final Object obj) {
		return obj instanceof RangedDistribution dist &&
			Objects.equals(distribution, dist.distribution) &&
			Objects.equals(range, dist.range);
	}

	@Override
	public String toString() {
		return "RangedDistribution[distribution=%s, range=%s]"
			.formatted(distribution, range);
	}

	/**
	 * Return a distribution, restricted to the given {@code range}. The
	 *
	 *
	 * @param distribution the distribution, where only a range is valid
	 * @param range the range of the distribution
	 * @return a distribution, restricted to the given {@code range}
	 * @throws IllegalArgumentException if the probability of the {@code range}
	 *         is too small for normalizing the restricted distribution
	 */
	static Distribution of(final Distribution distribution, final Interval range) {
		if (distribution.domain().equals(range)) {
			return distribution;
		}

		if (range.contains(distribution.domain())) {
			return distribution;
		}

		if (distribution instanceof RangedDistribution rd) {
			final var rng = rd.range.intersect(range).orElseThrow(() ->
				new IllegalArgumentException("Combined range is empty.")
			);
			return of(rd.distribution, rng);
		} else {
			return new RangedDistribution(distribution, range);
		}
	}

}
