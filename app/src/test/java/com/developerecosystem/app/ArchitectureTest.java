package com.developerecosystem.app;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

@AnalyzeClasses(
        packages = "com.developerecosystem",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ArchitectureTest {

    private static final String BASE_PACKAGE = "com.developerecosystem";

    private static final ArchCondition<JavaClass> ACCESS_FOREIGN_MODULES_ONLY_THROUGH_API_OR_SHARED =
            new ArchCondition<>("access other modules only through their api package or shared") {
                @Override
                public void check(JavaClass item, ConditionEvents events) {
                    String sourceModule = moduleOf(item.getPackageName());
                    if (sourceModule == null) {
                        return;
                    }

                    for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                        JavaClass target = dependency.getTargetClass();
                        String targetModule = moduleOf(target.getPackageName());

                        if (targetModule == null
                                || targetModule.equals(sourceModule)
                                || targetModule.equals("shared")) {
                            continue;
                        }

                        String apiPackage = BASE_PACKAGE + "." + targetModule + ".api";
                        boolean targetIsPublicApi = target.getPackageName().equals(apiPackage)
                                || target.getPackageName().startsWith(apiPackage + ".");

                        if (!targetIsPublicApi) {
                            events.add(SimpleConditionEvent.violated(
                                    item,
                                    "%s depends on %s outside the api package of module '%s'"
                                            .formatted(item.getName(), target.getName(), targetModule)
                            ));
                        }
                    }
                }
            };

    @ArchTest
    static final ArchRule modules_may_access_foreign_modules_only_through_api_or_shared = classes()
            .that().resideInAPackage("com.developerecosystem.*..")
            .and().resideOutsideOfPackages(
                    "com.developerecosystem.app..",
                    "com.developerecosystem.shared.."
            )
            .should(ACCESS_FOREIGN_MODULES_ONLY_THROUGH_API_OR_SHARED);

    @ArchTest
    static final ArchRule domain_must_not_depend_on_frameworks_or_outer_layers = noClasses()
            .that().resideInAPackage("com.developerecosystem..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..",
                    "jakarta.persistence..",
                    "com.developerecosystem..api..",
                    "com.developerecosystem..infrastructure.."
            );

    private static String moduleOf(String packageName) {
        String prefix = BASE_PACKAGE + ".";
        if (!packageName.startsWith(prefix)) {
            return null;
        }

        String remainder = packageName.substring(prefix.length());
        int separator = remainder.indexOf('.');
        return separator < 0 ? remainder : remainder.substring(0, separator);
    }
}
