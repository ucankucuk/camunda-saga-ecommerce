package io.github.ucankucuk.saga.notification;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.github.ucankucuk.saga.architecture.HexagonalArchitectureRules;

@AnalyzeClasses(packages = ArchitectureTest.BASE_PACKAGE, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    static final String BASE_PACKAGE = "io.github.ucankucuk.saga.notification";

    @ArchTest
    static final ArchRule layersDependInwards = HexagonalArchitectureRules.layersDependInwards(BASE_PACKAGE);

    @ArchTest
    static final ArchRule domainIsFrameworkFree = HexagonalArchitectureRules.domainIsFrameworkFree(BASE_PACKAGE);

    @ArchTest
    static final ArchRule inboundAdaptersDoNotUseOutboundAdapters =
            HexagonalArchitectureRules.inboundAdaptersDoNotUseOutboundAdapters(BASE_PACKAGE);
}
