// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IncludePathFileResolverTest {

    private IncludePathFileResolver includePathFileResolver;

    @BeforeEach
    void setUp() {
        includePathFileResolver = new IncludePathFileResolver(List.of());
    }

    @Test
    void testNoPath() {
        Path includePath = Path.of("src/test/resources/include");

        includePathFileResolver.addMoreIncludePaths(List.of(includePath));

        // Verify that the include path was added
        var resolvedFile = includePathFileResolver.findInclusion("include", "testFile.h");
        assertThat(resolvedFile).as("resolvedFile isNull").isNull();
    }

    @Test
    void testNotResolved() {
        Path includePath = Path.of("src/test/resources/include");
        String fileName = "testFile.h";
        var expectedPath = "include\\include";
        includePathFileResolver.addMoreIncludePaths(List.of(Path.of("include")));
        try (var f = mockStatic(Files.class)) {
            f.when(() -> Files.exists(any())).thenReturn(false);
            var result = includePathFileResolver.findInclusion("include", fileName);
            assertThat(result).as("result isNull").isNull();
        }
    }

    @Test
    void testResolveFile() {
        Path includePath = Path.of("src/test/resources/include");
        String fileName = "testFile.h";
        var expectedPath = "include" + File.separator + "include";
        includePathFileResolver.addMoreIncludePaths(List.of(Path.of("include")));
        try (var f = mockStatic(Files.class)) {
            f.when(() -> Files.exists(any())).thenReturn(true);
            var result = includePathFileResolver.findInclusion("include", fileName);
            assertThat(result).as("result contains expectedPath").contains(expectedPath);
        }
    }

}
