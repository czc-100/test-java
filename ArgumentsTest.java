// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.base;

import static nl.cge.codeserver.utils.Strings.EMPTY;
import static nl.cge.codeserver.utils.Strings.SPACE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Modifier;
import java.nio.file.Path;

import nl.cge.codeserver.utils.LogUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

final class ArgumentsTest {

    @Test
    void testShouldCanAlwaysBeCreated() {
        var args = Arguments.parse();
        assertThat(args).as("args isNotNull").isNotNull();
    }

    @Test
    void testShouldParseCodebase() {
        var args = Arguments.parse("-c=c:/random-codebase");
        assertThat(args.getCodebase()).as("args.getCodebase() isNotNull").isNotNull();
    }

    @Test
    void testShouldNotAcceptUnknownArgs() {
        assertThatExceptionOfType(IllegalArgumentException.class).as("filter unknow args")
            .isThrownBy(() -> Arguments.parse("-unknownArgument=aValue"));
    }

    @Test
    void testShouldAcceptFilterPathAndPostFilterAsDefaultArgs() {
        var args = Arguments.parse("a", "b", "c");
        assertThat(args.getFilterPath()).as("args.getFilterPath() as args.getFilterPath() isEqualTo a and isEqualTo a").isEqualTo("a");
        assertThat(String.join(SPACE, args.getPostProcess()))
            .as("String.join( ,args.getPostProcess()) as String.join( ,args.getPostProcess()) isEqualTo b c and isEqualTo b c")
            .isEqualTo("b c");
    }

    @Test
    void testShouldAcceptFilePathFilterAndPostFilterAsDefaultArgs() {
        var args = Arguments.parse("-f=a", "b", "c");
        assertThat(args.getFilterPath()).as("args.getFilterPath() as args.getFilterPath() isEqualTo a and isEqualTo a").isEqualTo("a");
        assertThat(String.join(SPACE, args.getPostProcess()))
            .as("String.join( ,args.getPostProcess()) as String.join( ,args.getPostProcess()) isEqualTo b c and isEqualTo b c")
            .isEqualTo("b c");
    }

    @Test
    void testShouldResolveAllRefactorArguments() {
        var args = Arguments.parse("-cm=xGIT", "-c=z:",
            "-i=com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin", "-si=xifs",
            "-f=%s/include_filter.c".formatted(System.getProperty("java.io.tmpdir")));
        assertThat(args.getCodebase()).as("args.getCodebase() equals z:").hasToString("z:");
        assertThat(args.getIncludePath()).as(
            "args.getIncludePath() as args.getIncludePath() isEqualTo com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin and isEqualTo com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin")
            .as("args.getIncludePath() isEqualTo \"com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin\"")
            .isEqualTo("com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin");
        assertThat(args.getSystemIncludesRaw())
            .as("args.getSystemIncludesRaw() as args.getSystemIncludesRaw() isEqualTo xifs and isEqualTo xifs").isEqualTo("xifs");
        assertThat(args.getConfigManager()).as("args.getConfigManager() as args.getConfigManager() isEqualTo xGIT and isEqualTo xGIT")
            .isEqualTo("xGIT");
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "'', true",
        "'--skipsymboliclinks=true', true",
        "'--skipsymboliclinks=false', false",
        "'--skipsymboliclinks=yes', true",
        "'--skipsymboliclinks=no', false",
        "'-ssl=true', true",
        "'-ssl=false', false"
    })
    void testShouldFollowSkipSymbolicLinksArguments(String arg, boolean expected) {
        var args = Arguments.parse(arg);
        assertEquals(expected, args.getSkipSymbolicLinks(), "%s should lead to getSkipSymbolLinks(){%s}".formatted(arg, expected));
    }

    @Test
    void testShouldParseAllRefactorArguments() {
        var args = Arguments.parse("-cm=xGIT", "--codebase=z:\\got\\kiex",
            "--includes=com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin",
            "--system-includes=xifs", "--filter=include_filter.c");
        assertThat(args.getCodebaseDir()).as("args.getCodebaseDir() isEqualTo result").isEqualTo("z:\\got\\kiex");
        assertThat(args.getIncludePath()).as(
            "args.getIncludePath() as parse include paths and isEqualTo com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin")
            .isEqualTo("com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin");
        assertThat(args.getSystemIncludesRaw()).as("args.getSystemIncludesRaw() isEqualTo xifs").isEqualTo("xifs");
        assertThat(args.getConfigManager()).as("args.getConfigManager() isEqualTo xGIT").isEqualTo("xGIT");
    }

    @Test
    void testShouldDescribeTheNeededArguments() {
        var args = Arguments.parse("-cm=xGIT", "--codebase=z:\\got\\kiex",
            "--includes=com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin",
            "--system-includes=xifs", "--filter=include_filter.c");
        args.getIncludePath();
        args.getCodebase();
        assertThat(args.isValid()).as("args.isValid() isTrue").isTrue();
        String helpText = args.getNeededOptionsHelpText();
        LogUtil.info(helpText);
        assertThat(helpText).as("helpText contains --codebase").contains("--codebase");
    }

    @Test
    void testShouldInvalidateMissingArguments() {
        var args = Arguments.parse("-cm=xGIT",
            "--includes=com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin",
            "--system-includes=xifs", "--filter=include_filter.c");
        var path = args.getIncludePathReq();
        var codebase = args.getCodebaseReq();
        assertThat(path).isEqualTo("com/ext/inc;com/int/inc;com/int/inc/bld;com/ext/inc/bld;com/ext/lib;com/int/lib;com/int/bin");
        assertThat(codebase).isEqualTo(Path.of("."));
        assertThat(args.isValid()).as("args.is not Valid").isFalse();
    }

    @Test
    void testShouldRequestForHelpIfRequiredParsAreMissing() {
        var args = Arguments.parse(EMPTY);
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain --codebase")
            .doesNotContain("--codebase");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain ERROR Missing")
            .doesNotContain("ERROR Missing");
        // mandatory
        args.getCodebaseReq();
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() contains --codebase").contains("--codebase");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() contains ERROR Missing").contains("ERROR Missing");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain Ignored option")
            .doesNotContain("Ignored option");
    }

    @Test
    void testShouldRequestForHelpIfOptionalParsAreMissing() {
        var args = Arguments.parse(EMPTY);
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain --codebase")
            .doesNotContain("--codebase");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain ERROR Missing")
            .doesNotContain("ERROR Missing");
        // options
        args.getCodebase();
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() contains --codebase").contains("--codebase");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain ERROR Missing")
            .doesNotContain("ERROR Missing");
        assertThat(args.getNeededOptionsHelpText()).as("args.getNeededOptionsHelpText() does not contain Ignored option")
            .doesNotContain("Ignored option");
    }

    @Test
    void testShouldBeAbleToCallAllPublicGetters() {
        var args = Arguments.parse(EMPTY);
        for (var method : Arguments.class.getDeclaredMethods()) {
            if ((method.getName().contains("is") || method.getName().startsWith("get")) && Modifier.isPublic(method.getModifiers()) &&
                method.getParameterCount() == 0) {
                assertThatNoException().isThrownBy(() -> method.invoke(args));
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideFilterPathCases")
    void parsesFilterPathVariants(String testName, String[] input, String expectedFilter, String expectedPostProcessJoined) {
        var args = Arguments.parse(input);
        assertThat(args.getFilterPath()).as(testName + " - filter").isEqualTo(expectedFilter);
        if (expectedPostProcessJoined != null) {
            assertThat(String.join(SPACE, args.getPostProcess())).as(testName + " - postProcess").isEqualTo(expectedPostProcessJoined);
        }
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> provideFilterPathCases() {
        return Stream.of(
            org.junit.jupiter.params.provider.Arguments.of("All conditions true",
                new String[] {"filterPath", "postProcess1", "postProcess2"}, "filterPath", "postProcess1 postProcess2"),
            org.junit.jupiter.params.provider.Arguments.of("Short flag -f",
                new String[] {"-f=existingFilter", "postProcess1", "postProcess2"}, "existingFilter", "postProcess1 postProcess2"),
            org.junit.jupiter.params.provider.Arguments.of("Long flag --filter",
                new String[] {"--filter=existingFilter", "postProcess1", "postProcess2"}, "existingFilter", "postProcess1 postProcess2"),
            org.junit.jupiter.params.provider.Arguments.of("Positional filter a",
                new String[] {"a", "b", "c"}, "a", "b c"),
            org.junit.jupiter.params.provider.Arguments.of("File path filter with -f",
                new String[] {"-f=a", "b", "c"}, "a", "b c")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providePostProcessCases")
    void parsesPostProcessVariants(String testName, String[] input, String[] expectedPostProcess) {
        var args = Arguments.parse(input);
        assertThat(args.getPostProcess()).as(testName + " - postProcess").containsExactly(expectedPostProcess);
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> providePostProcessCases() {
        return Stream.of(
            org.junit.jupiter.params.provider.Arguments.of("Short flag -pp", new String[] {"-pp=existingPostProcess", "filterPath"}, new String[] {"existingPostProcess"}),
            org.junit.jupiter.params.provider.Arguments.of("Long flag --post-process", new String[] {"--post-process=existingPostProcess", "filterPath"}, new String[] {"existingPostProcess"}),
            org.junit.jupiter.params.provider.Arguments.of("List with -pp and extras", new String[] {"filterPath", "-pp=existingPostProcess", "postProcess1", "postProcess2"}, new String[] {"existingPostProcess"}),
            org.junit.jupiter.params.provider.Arguments.of("List with --post-process and extras", new String[] {"filterPath", "--post-process=existingPostProcess", "postProcess1", "postProcess2"}, new String[] {"existingPostProcess"})
        );
    }
}
