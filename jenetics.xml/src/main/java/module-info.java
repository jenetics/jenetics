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
 * This module contains classes for reading and writing the <em>Jenetics</em>
 * base data structures in XML format.
 * <p>
 * The {@link io.jenetics.xml.Writers} and {@link io.jenetics.xml.Readers}
 * classes support the chromosomes of the base module and whole genotypes. The
 * {@link io.jenetics.xml.stream} package contains the underlying API, which can
 * be used for defining own XML readers and writers.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 7.0
 */
module io.jenetics.xml {
	requires java.xml;
	requires io.jenetics.base;

	exports io.jenetics.xml;
	exports io.jenetics.xml.stream;
}
