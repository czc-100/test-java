// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.utils.FileUtil.fromRes;
import static nl.cge.codeserver.utils.FileUtil.resRoot;
import static nl.cge.codeserver.utils.Strings.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.template.CmakeSolutionTemplate;
import nl.cge.renaissance.cmake.project.CMakeProjectContent;
import nl.cge.renaissance.cmake.project.CMakeSolutionContent;
import nl.cge.renaissance.visualstudio.project.VcxProjectContent;
import nl.cge.renaissance.visualstudio.project.VcxSolutionContent;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

final class CmakeMigratorTest {
    String base = resRoot(getClass());

    @Test
    void testItCanBeCreated() {
        var it = new CmakeMigrator(Arguments.parse());
        assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testConvertEmptySolution() {
        var solution = new CMakeSolutionContent(base, List.of(), List.of(), List.of(), List.of());
        var cmakeContent = new CmakeSolutionTemplate().generate(solution);
        assertThat(cmakeContent).as("cmakeContent isNotEmpty").isNotEmpty();
    }

    @Test
    void testConvertPhilipsLikeSolutionToCmake() {
        var macros = List.of("MACRO");
        var include = List.of("coverage");
        var packages = List.of("googletest", "sdl");
        var directories = List.of(SRC, TEST);
        var solution = new CMakeSolutionContent(base, macros, include, packages, directories);
        var cmakeContent = new CmakeSolutionTemplate().generate(solution);
        assertThat(cmakeContent).as("cmakeContent hasSizeGreaterThan 900 , contains googletest and contains $cexp").hasSizeGreaterThan(900)
            .contains("googletest").contains("add_subdirectory(src)");
    }

    @Test
    void testToCmakeProject() {
        var vcx = mock(VcxProjectContent.class);
        var it = new CmakeMigrator(Arguments.parse("-c=/"));
        when(vcx.getIncludePaths()).thenReturn(List.of(INCLUDE));
        when(vcx.getFilePath()).thenReturn(Path.of("/proj/proj.vcxproj"));
        when(vcx.getCcppSourceFiles()).thenReturn(List.of(Path.of("/proj/src/my.cpp")));

        var cmake = it.toCmakeProject(vcx);

        assertThat(cmake.configType()).as("cmake.configType() isEqualTo library").isEqualTo("library");
        assertThat(cmake.getIncludeDefinitions(null)).as("cmake.getIncludeDefinitions(null) contains Path.of(include)")
            .contains(Path.of(INCLUDE));
        assertThat(cmake.getSourceFiles()).contains(Path.of("src/my.cpp"));
    }

    @Test
    void testExecute() {
        var cb = resRoot(getClass());
        var it = new CmakeMigrator(Arguments.parse("-c=%s".formatted(cb)));

        assertThatNoException().isThrownBy(it::execute);
    }

    @Test
    void testMigrate() {
        var cmake = mock(CMakeProjectContent.class);
        var it = new CmakeMigrator(Arguments.parse());
        assertThatException().isThrownBy(() -> it.migrate(cmake));

    }

    @Test
    void testToCmakeSolutionFailsonWrongArgs() {
        var vcx = mock(VcxSolutionContent.class);
        var it = new CmakeMigrator(Arguments.parse("-c=.", "-p=my.sln"));

        ThrowingCallable convert = () -> it.toCmakeSolution(vcx);

        assertThatException().isThrownBy(convert);
    }

    @Test
    void testToCmakePackage() {
        var it = new CmakeMigrator(Arguments.parse());

        var cmake = it.toCmakePackage("ptest");

        assertThat(cmake).as("cmake isEqualTo PTest").isEqualTo("PTest");
    }

    @Test
    void testIsInclude() {
        var it = new CmakeMigrator(Arguments.parse());

        var cmake = it.isInclude("ptest");

        assertThat(cmake).as("cmake isFalse").isFalse();
    }

    @Test
    void testToInclude() {
        var it = new CmakeMigrator(Arguments.parse());

        var sdlIncluded = it.isInclude("sdl2.nuget");

        assertThat(sdlIncluded).as("sdl_included isTrue").isTrue();

    }

    @Test
    void testIsExternal() {
        var it = new CmakeMigrator(Arguments.parse());

        var external = it.isInclude("gtest");

        assertThat(external).as("external isTrue").isTrue();

    }

    @Test
    void testConverGtestProjectToCmakeProject() {
        var file = fromRes(getClass(), "/test.vcxproj");
        var vcx = new VcxProjectContent(file.getParent(), "test", file.toString(), Map.of());
        var it = new CmakeMigrator(Arguments.parse());
        var cmake = it.toCmakeProject(vcx);
        assertThat(cmake.getDependencies()).doesNotContain("test");
        try (var f = mockStatic(Files.class)) {
            var content = it.migrate(cmake);
            assertThat(content).contains("gtest");
        }

    }

}
