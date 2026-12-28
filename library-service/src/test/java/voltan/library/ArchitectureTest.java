package voltan.library;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(packages = "voltan.library", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersCallServicesAndServicesCallRepositories = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("controller").definedBy("..controller..")
            .layer("scheduler").definedBy("..scheduler..")
            .layer("service").definedBy("..service..")
            .layer("repository").definedBy("..repository..")
            .whereLayer("controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("service").mayOnlyBeAccessedByLayers("controller", "scheduler")
            .whereLayer("repository").mayOnlyBeAccessedByLayers("service");

    @ArchTest
    static final ArchRule controllersImplementTheApiContract = classes().that().areAnnotatedWith(RestController.class)
            .should().implement(resideInAPackage("voltan.library.api"));

    @ArchTest
    static final ArchRule entitiesAreNotPartOfTheApi = noClasses().that().resideInAPackage("..controller..")
            .should().dependOnClassesThat().resideInAPackage("..entity..");

    @ArchTest
    static final ArchRule repositoriesUseSpringData = classes().that().resideInAPackage("..repository..")
            .should().beInterfaces().andShould().beAssignableTo(Repository.class);

    @ArchTest
    static final ArchRule nothingElseTalksToTheDatabase = noClasses()
            .that().resideOutsideOfPackage("..repository..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework.jdbc..", "java.sql..");
}
