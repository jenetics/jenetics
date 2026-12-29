import io.jenetics.gradle.dsl.moduleName

/*
 * Java Genetic Algorithm Library (@__identifier__@).
 * Copyright (c) @__year__@ Franz Wilhelmstötter
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.	See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA  02110-1301  USA
 *
 * Author:
 *   Franz Wilhelmstötter (franz.wilhelmstoetter@gmail.com)
 *
 */

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 6.1
 * @version 6.1
 */
plugins {
	`java-library`
	alias(libs.plugins.jmh)
//	alias(libs.plugins.openapi.generator)
}

moduleName = "io.jenetics.incubator"
description = "Jenetics Genetic Incubator"

dependencies {
	api(project(":jenetics"))
	api(project(":jenetics.ext"))
	api(project(":jenetics.prog"))
	api(libs.jspecify)
	implementation(libs.commons.statistics.distribution)
	implementation("org.slf4j:slf4j-api:2.0.17")
	implementation("org.slf4j:slf4j-jdk14:2.0.17")
//	implementation(libs.jackson.annotations)
//	implementation(libs.jackson.databind.nullable)
//	implementation(libs.jackson.datatype.jsr310)
//	implementation(libs.jakarta.annotation.api)
//	implementation(libs.jakarta.validation.api)
	implementation(libs.swagger.models)
	implementation(libs.swagger.parser)
	implementation(libs.reactor.core)
	implementation(libs.codemodel)


	testImplementation(libs.assertj.core)
	testImplementation(libs.commons.numbers.combinatorics)
	testImplementation(libs.commons.numbers.gamma)
	testImplementation(libs.equalsverifier)
	testImplementation(libs.guava)
	testImplementation(libs.jackson.databind)
	testImplementation(libs.jpx)
	testImplementation(libs.testng)

	jmh(libs.commons.csv)
	jmh(libs.javacsv)
	jmh(libs.opencsv)
	jmh(libs.supercsv)
}

tasks.test { dependsOn(tasks.compileJmhJava) }

jmh {
	includes.add(".*ErfcPerf.*")
}

//object OpenApi {
//	const val DEFINITION = "io/jenetics/incubator/restful/museum-api.yaml"
//	const val OUTPUT_DIR = "generated/museum-api"
//}
//
//// For a full configuration list see:
//// - https://openapi-generator.tech/docs/generators/java
//openApiGenerate {
//	inputSpec = "$projectDir/src/test/resources/${OpenApi.DEFINITION}"
//	outputDir = layout.buildDirectory.dir(OpenApi.OUTPUT_DIR).get().asFile.toString()
//
//	configOptions = mapOf(
//		"useJakartaEe" to "true",
//		"supportUrlQuery" to "false",
//		"dateLibrary" to "java8",
//		"disallowAdditionalPropertiesIfNotPresent" to "false",
//		"serializationLibrary" to "jackson",
//		"enumPropertyNaming" to "MACRO_CASE",
//		"useBeanValidation" to "true"
//	)
//	globalProperties = mapOf(
//		"models" to "",
//		//"importMappings" to "ArrayList=java.util.ArrayList",
//		"supportingFiles" to "JSON.java,RFC3339DateFormat.java," +
//			"AbstractOpenApiSchema.java," +
//			"ApiClient.java," +
//			"Pair.java," +
//			"RFC3339JavaTimeModule.java," +
//			"RFC3339InstantDeserializer.java"
//	)
//
//	generatorName = "java"
//	library = "native"
//	generateAliasAsModel = false
//	generateApiTests = false
//	generateApiDocumentation = false
//	generateModelTests = false
//	generateModelDocumentation = false
//
//	modelPackage = "io.jenetics.incubator.museum.api"
//	apiPackage = "io.jenetics.incubator.museum.api"
//	invokerPackage = "io.jenetics.incubator.museum.api.invoker"
//}
//
//sourceSets.main {
//	java {
//		srcDir(layout.buildDirectory.dir("${OpenApi.OUTPUT_DIR}/src/main/java"))
//	}
//}
//
//tasks.named<JavaCompile>("compileJava") {
//	dependsOn("openApiGenerate")
//}
//
//// Disable compiler warnings for this module, it "only" contains generated code.
//tasks.withType<JavaCompile> {
//	options.compilerArgs.add("-Xlint:none")
//}

tasks.javadoc {
	val doclet = options as StandardJavadocDocletOptions

	// The incubator is not a module, but links to modules. The links are correct,
	// so there is no need for a warning.
	doclet.addStringOption("-link-modularity-mismatch", "info")

	doclet.linksOffline(
		"https://jenetics.io/javadoc/jenetics",
		"${project.rootDir}/buildSrc/resources/javadoc/jenetics.base"
	)
	doclet.linksOffline(
		"https://jenetics.io/javadoc/jenetics.ext",
		"${project.rootDir}/buildSrc/resources/javadoc/jenetics.ext"
	)
	doclet.linksOffline(
		"https://jenetics.io/javadoc/jenetics.prog",
		"${project.rootDir}/buildSrc/resources/javadoc/jenetics.prog"
	)
}

sourceSets {
	main {
		java {
			srcDir(layout.buildDirectory.dir("generated/sources/openapi"))
		}
	}
}

