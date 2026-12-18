package com.aiplatform.middleware.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

class HexagonalArchitectureTest {

	private static final String ROOT = "com.aiplatform.middleware";

	private final JavaClasses classes = new ClassFileImporter()
		.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
		.importPackages(ROOT);

	@Test
	void domainDependsOnNothingElse() {
		noClasses().that().resideInAPackage(ROOT + ".domain..")
			.should().dependOnClassesThat()
			.resideInAnyPackage(ROOT + ".application..", ROOT + ".infrastructure..", "org.springframework..",
					"jakarta.persistence..")
			.check(classes);
	}

	@Test
	void applicationDoesNotDependOnInfrastructureOrFrameworks() {
		noClasses().that().resideInAPackage(ROOT + ".application..")
			.should().dependOnClassesThat()
			.resideInAnyPackage(ROOT + ".infrastructure..", "org.springframework..", "jakarta.persistence..")
			.check(classes);
	}

	@Test
	void adaptersOnlyTalkThroughPorts() {
		noClasses().that().resideInAPackage(ROOT + ".infrastructure.adapter..")
			.should().dependOnClassesThat()
			.resideInAPackage(ROOT + ".application.service..")
			.check(classes);
	}

}
