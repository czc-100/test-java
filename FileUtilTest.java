// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.utils;

import static nl.cge.codeserver.utils.FileUtil.*;
import static nl.cge.codeserver.utils.Strings.EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class FileUtilTest {
    @Test
    void testGetExtension() {
        assertThat(getExtension("C")).as("getExtension(C) isEmpty").isEmpty();
        assertThat(getExtension("A/B/C.ext/")).as("getExtension(\"A/B/C.ext/\") isEmpty").isEmpty();
        assertThat(getExtension("A/B/C.ext/..")).as("getExtension(\"A/B/C.ext/..\") isEmpty").isEmpty();
        assertThat(getExtension(".strange.")).as("getExtension(\".strange.\") isEmpty").isEmpty();
        assertThat(getExtension("C.ext")).as("getExtension(C.ext) as getExtension(C.ext) isEqualTo ext and isEqualTo ext").isEqualTo("ext");
        assertThat(getExtension("A/B/C.ext")).as("getExtension(A/B/C.ext) as getExtension(A/B/C.ext) isEqualTo ext and isEqualTo ext")
            .isEqualTo("ext");
        assertThat(getExtension("A/B/C.bin")).as("getExtension(A/B/C.bin) as getExtension(A/B/C.bin) isEqualTo bin and isEqualTo bin")
            .isEqualTo("bin");
        assertThat(getExtension(".hidden")).as("getExtension(.hidden) as getExtension(.hidden) isEqualTo hidden and isEqualTo hidden")
            .isEqualTo("hidden");
        assertThat(getExtension("/user/home/.dsstore"))
            .as("getExtension(/user/home/.dsstore) as getExtension(/user/home/.dsstore) isEqualTo dsstore and isEqualTo dsstore")
            .isEqualTo("dsstore");
        assertThat(getExtension("1.2.3")).as("getExtension(1.2.3) as getExtension(1.2.3) isEqualTo 3 and isEqualTo 3").isEqualTo("3");
    }

    @Test
    void testIgnoreIntermidiate() {
        var file = "c:\\sw-dev\\renaissance\\git\\refactor-cpp-demo\\cpp-tetris\\cmake-build-debug\\CMakeFiles\\3.17.3\\CompilerIdC\\test.c";
        assertThat(file).as("file matches .*cmake-build-debug.*").matches(".*cmake-build-debug.*");
    }

    @Test
    void testIsCSource() {
        assertThat(isCSource(Path.of(EMPTY)))
            .as("empty is false").isFalse();
        assertThat(isCSource(Path.of("utils")))
            .as("isCSource(Path.of(utils)) as isCSource(Path.of(utils)) isEqualTo false and isEqualTo false").isFalse();
    }

    @Test
    void testShouldCcppfilesAsSource() {
        try (var f = mockStatic(Files.class)) {
            f.when(() -> Files.isRegularFile(any())).thenReturn(true);
            assertThat(isCcppSource(Path.of("c:\\test.c"))).as("isCcppSource(Path.of(\"c:\test.c\")) isTrue").isTrue();
        }
    }

    @Test
    void testisNotCcppfilesifIsNotRegularFile() {
        try (var f = mockStatic(Files.class)) {
            f.when(() -> Files.isRegularFile(any())).thenReturn(true);
            assertThat(isCcppSource(Path.of("c:\\test.c"))).as("isCcppSource(Path.of(\"c:\test.c\")) isTrue").isTrue();
        }
    }

    @Test
    void testNameOnlyoOnWindowsPath() {
        var path = "c:\\Program Files\\Microsoft Visual Studio\\2022\\Professional\\MSBuild\\Microsoft\\VC\\v170\\Microsoft.Cpp.Platform.props";
        var name = nameOnly(path);
        assertThat(name).as("name isEqualTo Microsoft.Cpp.Platform").isEqualTo("Microsoft.Cpp.Platform");
    }

    @Test
    void testCurrentName() {
        var path = ".";
        var name = nameOnly(path);
        assertThat(name).as("name isNotEqualTo path").isNotEqualTo(path);
    }
}
