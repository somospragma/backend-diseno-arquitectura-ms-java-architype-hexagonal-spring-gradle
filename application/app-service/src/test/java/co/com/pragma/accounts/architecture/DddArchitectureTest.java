package co.com.pragma.accounts.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import co.com.pragma.accounts.model.shared.AggregateRoot;
import co.com.pragma.accounts.model.shared.Entity;
import co.com.pragma.accounts.model.shared.ValueObject;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Reglas de arquitectura DDD tactico (ARQ-O-017): value objects inmutables, raices
 * de agregado sin setters ni referencias a otras raices, repositorios solo con
 * raices, contextos independientes y entidades internas encapsuladas.
 */
class DddArchitectureTest {

    private static final String BASE = "co.com.pragma.accounts.";
    private static final List<String> LAYERS = List.of("model", "ports", "usecase");
    /** Paquetes del shared kernel (no son contextos). */
    private static final Set<String> KERNEL = Set.of("shared", "exception", "sensitive");

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_PACKAGE_INFOS)
            .importPackages("co.com.pragma.accounts");
    }

    private static boolean isDomain(JavaClass javaClass) {
        String pkg = javaClass.getPackageName();
        return LAYERS.stream().anyMatch(layer -> pkg.equals(BASE + layer) || pkg.startsWith(BASE + layer + "."));
    }

    /** Devuelve el contexto (primer segmento tras la capa) o null si es kernel/raiz de capa. */
    private static String contextOf(JavaClass javaClass) {
        String pkg = javaClass.getPackageName();
        for (String layer : LAYERS) {
            String prefix = BASE + layer + ".";
            if (pkg.startsWith(prefix)) {
                String first = pkg.substring(prefix.length()).split("\\.")[0];
                return KERNEL.contains(first) ? null : first;
            }
        }
        return null;
    }

    private static boolean isPublicSetter(JavaMethod method) {
        return method.getModifiers().contains(JavaModifier.PUBLIC) && method.getName().matches("set[A-Z].*");
    }

    @Test
    void valueObjectsMustBeImmutableRecords() {
        List<String> violations = new ArrayList<>();
        int found = 0;
        for (JavaClass javaClass : classes) {
            if (!javaClass.isAssignableTo(ValueObject.class) || javaClass.isEquivalentTo(ValueObject.class)) {
                continue;
            }
            found++;
            if (!javaClass.isAssignableTo(Record.class)) {
                violations.add(javaClass.getName() + " is not a record");
            }
            for (JavaMethod method : javaClass.getMethods()) {
                if (isPublicSetter(method)) {
                    violations.add(javaClass.getName() + " has public setter " + method.getName());
                }
            }
            for (JavaField field : javaClass.getFields()) {
                if (!field.getModifiers().contains(JavaModifier.STATIC)
                    && !field.getModifiers().contains(JavaModifier.FINAL)) {
                    violations.add(javaClass.getName() + " has mutable field " + field.getName());
                }
            }
        }
        assertThat(found).as("value objects found").isGreaterThan(0);
        assertThat(violations).isEmpty();
    }

    @Test
    void aggregateRootsMustHaveNoPublicSettersNorReferencesToOtherRoots() {
        List<String> violations = new ArrayList<>();
        int found = 0;
        for (JavaClass javaClass : classes) {
            if (!javaClass.isAssignableTo(AggregateRoot.class) || javaClass.isEquivalentTo(AggregateRoot.class)) {
                continue;
            }
            found++;
            for (JavaMethod method : javaClass.getMethods()) {
                if (isPublicSetter(method)) {
                    violations.add(javaClass.getName() + " has public setter " + method.getName());
                }
            }
            for (JavaField field : javaClass.getFields()) {
                if (field.getRawType().isAssignableTo(AggregateRoot.class)) {
                    violations.add(javaClass.getName() + "." + field.getName() + " references another aggregate root (use its id)");
                }
            }
        }
        assertThat(found).as("aggregate roots found").isGreaterThan(0);
        assertThat(violations).isEmpty();
    }

    @Test
    void repositoriesMustOnlyExposeAggregateRootsIdsAndCriteria() {
        List<String> violations = new ArrayList<>();
        int found = 0;
        for (JavaClass javaClass : classes) {
            if (!isDomain(javaClass) || !javaClass.getSimpleName().endsWith("Repository")) {
                continue;
            }
            found++;
            for (JavaMethod method : javaClass.getMethods()) {
                List<JavaType> types = new ArrayList<>(method.getParameterTypes());
                types.add(method.getReturnType());
                for (JavaType type : types) {
                    for (JavaClass involved : type.getAllInvolvedRawTypes()) {
                        if (involved.isAssignableTo(Entity.class) && !involved.isAssignableTo(AggregateRoot.class)) {
                            violations.add(javaClass.getName() + "." + method.getName()
                                + " exposes internal entity " + involved.getName());
                        }
                    }
                }
            }
        }
        assertThat(found).as("repositories found").isGreaterThan(0);
        assertThat(violations).isEmpty();
    }

    @Test
    void contextsMustNotDependOnEachOther() {
        List<String> violations = new ArrayList<>();
        Set<String> contexts = new java.util.HashSet<>();
        for (JavaClass javaClass : classes) {
            String context = contextOf(javaClass);
            if (context == null) {
                continue;
            }
            contexts.add(context);
            for (Dependency dependency : javaClass.getDirectDependenciesFromSelf()) {
                String targetContext = contextOf(dependency.getTargetClass());
                if (targetContext != null && !targetContext.equals(context)) {
                    violations.add(javaClass.getName() + " -> " + dependency.getTargetClass().getName());
                }
            }
        }
        assertThat(contexts).as("bounded contexts found").isNotEmpty();
        assertThat(violations).isEmpty();
    }

    @Test
    void internalEntitiesMustNotBeUsedOutsideTheirAggregatePackage() {
        List<String> violations = new ArrayList<>();
        for (JavaClass javaClass : classes) {
            if (!javaClass.isAssignableTo(Entity.class)
                || javaClass.isAssignableTo(AggregateRoot.class)
                || javaClass.isEquivalentTo(Entity.class)) {
                continue;
            }
            for (Dependency dependency : javaClass.getDirectDependenciesToSelf()) {
                JavaClass origin = dependency.getOriginClass();
                boolean samePackage = origin.getPackageName().equals(javaClass.getPackageName());
                boolean persistenceMapper = origin.getPackageName().contains(".infrastructure.persistence");
                if (!samePackage && !persistenceMapper) {
                    violations.add(origin.getName() + " uses internal entity " + javaClass.getName());
                }
            }
        }
        assertThat(violations).isEmpty();
    }

    @Test
    void useCasesMustNotCallOtherUseCases() {
        List<String> violations = new ArrayList<>();
        for (JavaClass javaClass : classes) {
            if (!javaClass.getPackageName().startsWith(BASE + "usecase") || !javaClass.getSimpleName().endsWith("UseCase")) {
                continue;
            }
            for (Dependency dependency : javaClass.getDirectDependenciesFromSelf()) {
                JavaClass target = dependency.getTargetClass();
                if (!target.equals(javaClass) && target.getSimpleName().endsWith("UseCase")) {
                    violations.add(javaClass.getName() + " -> " + target.getName());
                }
            }
        }
        assertThat(violations).isEmpty();
    }

    @Test
    void domainMustNotDependOnProfileAdapters() {
        noClasses()
            .that().resideInAnyPackage("..model..", "..ports..", "..usecase..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("com.prowidesoftware..", "..infrastructure.iso20022..", "..infrastructure.bian..")
            .check(classes);
    }
}
