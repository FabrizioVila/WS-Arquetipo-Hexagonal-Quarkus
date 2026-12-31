package com.empresa.mvcbase.boot;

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

/** Reglas hexagonales: los adaptadores dependen de application, y application, de domain. */
class ArquitecturaTest {

    private static final String BASE = "com.empresa.mvcbase";
    private static final String DOMAIN = BASE + ".domain..";
    private static final String APPLICATION = BASE + ".application..";
    private static final String MODEL = BASE + ".application.model..";
    private static final String PORT = BASE + ".application.port..";
    private static final String SERVICE = BASE + ".application.service..";
    private static final String REST = BASE + ".adapter.in.rest..";
    private static final String RESOURCE = BASE + ".adapter.in.rest";
    private static final String MARIADB = BASE + ".adapter.out.mariadb..";
    private static final String ENTITY = BASE + ".adapter.out.mariadb.entity..";
    private static final String BOOT = BASE + ".boot..";

    private static final ImportOption SIN_CODIGO_GENERADO = ubicacion -> !ubicacion.contains("/adapter/in/rest/dto/")
            && !ubicacion.contains("/adapter/in/rest/api/")
            && !ubicacion.contains("MapperImpl");
    // DoNotIncludeTests reconoce los directorios de pruebas, pero no los JAR con datos de prueba de otros módulos
    private static final ImportOption SIN_DATOS_DE_PRUEBA = ubicacion -> !ubicacion.contains("-tests.jar");

    private static JavaClasses clases;

    @BeforeAll
    static void importarClases() {
        clases = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .withImportOption(SIN_DATOS_DE_PRUEBA)
                .withImportOption(SIN_CODIGO_GENERADO)
                .importPackages(BASE);
    }

    @Test
    void domain_soloDependeDeJava() {
        classes().that().resideInAPackage(DOMAIN)
                .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..", "lombok..")
                .check(clases);
    }

    @Test
    void application_soloDependeDelDominioYDeApisDeCdiTransaccionesLogsYMetricas() {
        classes().that().resideInAPackage(APPLICATION)
                .should().onlyDependOnClassesThat().resideInAnyPackage(APPLICATION, DOMAIN, "java..", "lombok..",
                        "jakarta.enterprise.context..", "jakarta.transaction..", "org.jboss.logging..",
                        "io.micrometer.core.instrument..")
                .check(clases);
    }

    @Test
    void model_soloDependeDeJavaYDelDominio() {
        classes().that().resideInAPackage(MODEL)
                .should().onlyDependOnClassesThat().resideInAnyPackage(MODEL, DOMAIN, "java..", "lombok..")
                .check(clases);
    }

    @Test
    void puertos_sonInterfaces() {
        classes().that().resideInAPackage(PORT).should().beInterfaces().check(clases);
    }

    @Test
    void service_soloSeUsaATravesDeSusPuertos() {
        noClasses().that().resideOutsideOfPackage(SERVICE)
                .should().dependOnClassesThat().resideInAPackage(SERVICE)
                .check(clases);
    }

    @Test
    void rest_noAccedeALaPersistencia() {
        noClasses().that().resideInAPackage(REST)
                .should().dependOnClassesThat().resideInAnyPackage(MARIADB, "jakarta.persistence..", "org.hibernate..",
                        "io.quarkus.hibernate..")
                .check(clases);
    }

    @Test
    void mariadb_noConoceHttp() {
        noClasses().that().resideInAPackage(MARIADB)
                .should().dependOnClassesThat().resideInAnyPackage(REST, "jakarta.ws.rs..")
                .check(clases);
    }

    @Test
    void boot_noLoConoceNingunModulo() {
        noClasses().that().resideOutsideOfPackage(BOOT)
                .should().dependOnClassesThat().resideInAPackage(BOOT)
                .check(clases);
    }

    @Test
    void resource_implementaLaInterfazGeneradaDesdeElContrato() {
        classes().that().resideInAPackage(RESOURCE).and().areTopLevelClasses()
                .should().dependOnClassesThat().resideInAPackage(BASE + ".adapter.in.rest.api..")
                .andShould().notBeAnnotatedWith(Path.class)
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
