package de.example.notes;

import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;

/**
 * Architecture rules of MTB_Formular. They run in {@code ./mvnw verify}, which comforge runs on
 * every ticket ({@code comforge verify}); a violation fails the ticket.
 *
 * <p>This file is owner-controlled: comforge.security.json protects it, so an agent's change to it
 * fails {@code comforge verify}. Change the rules on main, not inside a ticket.
 *
 * <p>Package convention (per feature, e.g. {@code de.example.notes.mtbdiagnosis}):
 * {@code web} (controllers, form validators) → {@code service} (transactions, mapping) →
 * {@code repository} (Spring Data) → {@code domain} (JPA entities). {@code dto} holds form and
 * view objects. The vendored MV64e DTOs live in {@code dev.pcvolkmer.mv64e.model} (libs/).
 */
class ArchitectureTest {

	private static final String APP = "de.example.notes";

	private static final String VENDORED_DTOS = "dev.pcvolkmer.mv64e.model";

	/** Our own production code. */
	private static final JavaClasses OWN = new ClassFileImporter()
		.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
		.importPackages(APP);

	/** Our code plus the vendored DTO library. */
	private static final JavaClasses ALL = new ClassFileImporter()
		.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
		.importPackages(APP, VENDORED_DTOS);

	@Test
	void layersAreRespected() {
		layeredArchitecture().consideringOnlyDependenciesInLayers()
			.withOptionalLayers(true)
			.layer("Web").definedBy(APP + "..web..")
			.layer("Service").definedBy(APP + "..service..")
			.layer("Repository").definedBy(APP + "..repository..")
			.layer("Dto").definedBy(APP + "..dto..")
			.whereLayer("Web").mayNotBeAccessedByAnyLayer()
			.whereLayer("Service").mayOnlyBeAccessedByLayers("Web")
			.whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
			.whereLayer("Dto").mayOnlyBeAccessedByLayers("Web", "Service")
			.because("controllers call services, services call repositories")
			.check(OWN);
	}

	@Test
	void entitiesNeverReachWebOrDtos() {
		noClasses().that().resideInAnyPackage(APP + "..web..", APP + "..dto..")
			.should().dependOnClassesThat(annotatedWith(Entity.class).or(annotatedWith(Embeddable.class)))
			.because("entities stay behind the service layer; controllers and forms use DTOs")
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void entitiesLiveInDomain() {
		classes().that().areAnnotatedWith(Entity.class).or().areAnnotatedWith(Embeddable.class)
			.should().resideInAPackage(APP + "..domain..")
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void controllersLiveInWeb() {
		classes().that().areMetaAnnotatedWith(Controller.class)
			.should().resideInAPackage(APP + "..web..")
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void servicesLiveInService() {
		classes().that().areAnnotatedWith(Service.class)
			.should().resideInAPackage(APP + "..service..")
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void repositoriesLiveInRepository() {
		classes().that().areAssignableTo(Repository.class).and().areInterfaces()
			.should().resideInAPackage(APP + "..repository..")
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void vendoredDtosDoNotDependOnOurCode() {
		noClasses().that().resideInAPackage(VENDORED_DTOS + "..")
			.should().dependOnClassesThat().resideInAPackage(APP + "..")
			.because("libs/ is an unchanged copy of the MV64e model and must stay replaceable")
			.allowEmptyShould(true)
			.check(ALL);
	}

	@Test
	void featuresAreFreeOfCycles() {
		slices().matching(APP + ".(*)..")
			.should().beFreeOfCycles()
			.allowEmptyShould(true)
			.check(OWN);
	}

	@Test
	void generalCodingRules() {
		NO_CLASSES_SHOULD_USE_FIELD_INJECTION.check(OWN);
		NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.check(OWN);
		NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING.check(OWN);
		NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS.check(OWN);
	}
}
