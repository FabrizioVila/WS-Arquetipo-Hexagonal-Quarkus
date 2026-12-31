package com.empresa.mvcbase;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import jakarta.inject.Inject;
import jakarta.persistence.Entity;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Path;

/** Reglas de capas: resource (DTO) -> service (modelo) -> repository (entidad). */
class ArquitecturaTest {

    private static final String BASE = ArquitecturaTest.class.getPackageName();
    private static final String RESOURCE = BASE + ".resource..";
    private static final String DTO = BASE + ".dto..";
    private static final String MODEL = BASE + ".model..";
    private static final String ENTITY = BASE + ".entity..";
    private static final String REPOSITORY = BASE + ".repository..";
    private static final String SERVICE = BASE + ".service..";

    private static final ImportOption SIN_CODIGO_GENERADO = ubicacion -> !ubicacion.contains("/dto/")
            && !ubicacion.contains("/resource/api/")
            && !ubicacion.contains("MapperImpl");

    private static JavaClasses clases;

    @BeforeAll
    static void importarClases() {
        clases = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(SIN_CODIGO_GENERADO)
                .importPackages(BASE);
    }

    @Test
    void resource_noAccedeALaPersistencia() {
        noClasses().that().resideInAPackage(RESOURCE)
                .should().dependOnClassesThat().resideInAnyPackage(REPOSITORY, ENTITY)
                .check(clases);
    }

    @Test
    void resource_implementaLaInterfazGeneradaDesdeElContrato() {
        classes().that().resideInAPackage(RESOURCE).and().areTopLevelClasses()
                .should().dependOnClassesThat().resideInAPackage(BASE + ".resource.api..")
                .andShould().notBeAnnotatedWith(Path.class)
                .check(clases);
    }

    @Test
    void service_noConoceDtosNiResources() {
        noClasses().that().resideInAPackage(SERVICE)
                .should().dependOnClassesThat().resideInAnyPackage(DTO, RESOURCE)
                .check(clases);
    }

    @Test
    void repository_noConoceCapasSuperiores() {
        noClasses().that().resideInAnyPackage(REPOSITORY, ENTITY)
                .should().dependOnClassesThat().resideInAnyPackage(DTO, RESOURCE, SERVICE)
                .check(clases);
    }

    @Test
    void repository_soloSeUsaDesdeElService() {
        classes().that().resideInAPackage(REPOSITORY)
                .should().onlyBeAccessed().byAnyPackage(REPOSITORY, SERVICE)
                .check(clases);
    }

    @Test
    void model_soloDependeDeJava() {
        classes().that().resideInAPackage(MODEL)
                .should().onlyDependOnClassesThat().resideInAnyPackage(MODEL, "java..", "lombok..")
                .check(clases);
    }

    @Test
    void entidades_vivenEnSuPaquete() {
        classes().that().areAnnotatedWith(Entity.class)
                .should().resideInAPackage(ENTITY).andShould().haveSimpleNameEndingWith("Entity")
                .check(clases);
    }

    @Test
    void transacciones_seAbrenSoloEnElService() {
        methods().that().areAnnotatedWith(Transactional.class)
                .should().beDeclaredInClassesThat().resideInAPackage(SERVICE).check(clases);
        noClasses().that().resideOutsideOfPackage(SERVICE)
                .should().beAnnotatedWith(Transactional.class)
                .check(clases);
    }

    @Test
    void dependencias_seInyectanPorConstructor() {
        noFields().should().beAnnotatedWith(Inject.class).check(clases);
    }
}
