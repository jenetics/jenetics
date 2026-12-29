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
 * This module contains classes for doing Genetic Programming (GP).
 * <p>
 * Programs are represented as trees of operations
 * ({@link io.jenetics.prog.op.Op}), which are evolved with the evolution
 * {@link io.jenetics.engine.Engine} of the base module. The module comes with a
 * set of mathematical operations ({@link io.jenetics.prog.op.MathOp}) and
 * contains classes for solving symbolic
 * {@linkplain io.jenetics.prog.regression regression} problems.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 7.0
 */
module io.jenetics.prog {
	requires transitive io.jenetics.ext;

	exports io.jenetics.prog;
	exports io.jenetics.prog.op;
	exports io.jenetics.prog.regression;
}
