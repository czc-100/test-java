// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.utils.FileUtil.fromRes;
import static nl.cge.codeserver.utils.Strings.BODYFILE;
import static nl.cge.codeserver.utils.Strings.BODY_END;
import static nl.cge.codeserver.utils.Strings.BODY_START;
import static nl.cge.codeserver.utils.Strings.EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.interfaces.NeoNode;
import nl.cge.reborn.cli.utils.AnalysableUtil;
import nl.cge.renaissance.extract.Extractor;
import nl.cge.renaissance.extract.Extractor.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class DeadCodeFinderTest {
    private static final String IS_CONSTRUCTOR = "isConstructor";
    private static final String IS_DESTRUCTOR = "isDestructor";
    Path base;
    Arguments args;

    @BeforeEach
    void setup() {
        base = fromRes(getClass(), "/codebase/main.c");
        args = Arguments.parse("-c=%s".formatted(base.getParent()), "-o=%s".formatted(base), "-s=true", "-i=inc", "-si=inc", "-t=inc",
            "-ff=cge",
            "-p=esi", "-pt=eclipse", "%s/sample.refactor".formatted(base));

    }

    @Test
    void testCanBeCreated() {
        var it = new DeadCodeFinder(args);

        assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testPreparesScopeWithNonExistingCodebase() {
        var it = new DeadCodeFinder(Arguments.parse("-c=body"));

        it.prepareScope();

        assertThat(it.getState()).as("it.getState() isEqualTo Extractor.State.READY").isEqualTo(Extractor.State.READY);
    }

    @Test
    void testCantPreparesScopeWithoutOutput() {

        var it = new DeadCodeFinder(Arguments.parse("-c=."));

        assertThatNoException().isThrownBy(it::prepareScope);

        assertThat(it.getState()).as("it.getState() as it.getState() isEqualTo Capability.State.READY and isEqualTo Extractor.State.READY")
            .isEqualTo(Extractor.State.READY);
    }

    @Test
    void testCanPreparesScopeWithoutCodebase() {
        assertThatNoException().isThrownBy(() -> {
            var it = new DeadCodeFinder(Arguments.parse(EMPTY));
            it.prepareScope();
        });
    }

    @Test
    void testShouldCloneProjectWithoutPreparing() {
        var it = new DeadCodeFinder(args);

        assertThatException().isThrownBy(it::execute);

        assertThat(it.getState())
            .as("it is PROCESSED")
            .isNotEqualTo(State.PROCESSED);
    }

    @Test
    void testShouldCloneProject() {
        var it = new DeadCodeFinder(args);

        it.prepareScope().execute();

        assertThat(it.getState()).as("it.getState() isEqualTo State.READY").isEqualTo(State.READY);
    }

    @Test
    void testMainIsNotDeadCode() {
        var it = new DeadCodeFinder(args);

        NeoNode node = new NeoNode("main", "function", Map.of());
        var main = AnalysableUtil.isDeadCode(it.analyzable, node, "");

        boolean deadCode = true;
        assertThat(main).isNotEqualTo(deadCode);
    }

    @Test
    void testConstructorIsNotDeadCode() {
        var it = new DeadCodeFinder(args);

        NeoNode node = new NeoNode("Finder()", "function", Map.of(IS_CONSTRUCTOR, true));
        var constructor = AnalysableUtil.isDeadCode(it.analyzable, node, "");

        boolean deadCode = true;
        assertThat(constructor).isNotEqualTo(deadCode);
    }

    @Test
    void testDestructorIsNotDeadCode() {
        var it = new DeadCodeFinder(args);

        NeoNode node = new NeoNode("Finder()", "function", Map.of(IS_DESTRUCTOR, true));
        var destructor = AnalysableUtil.isDeadCode(it.analyzable, node, "");

        boolean deadCode = true;
        assertThat(destructor).isNotEqualTo(deadCode);
    }

    @Test
    void testRemoveCorrectSection() {
        try (var f = mockStatic(Files.class)) {
            var it = new DeadCodeFinder(args);
            it.setCodebase(Path.of("base"));
            Path path = Path.of("base", "file");
            NeoNode node = new NeoNode("id", "function", Map.of(BODYFILE, "file", BODY_START, 3, BODY_END, 7));
            f.when(() -> Files.exists(any())).thenReturn(true);
            var list = List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15");
            var content = new ArrayList<>(list);
            f.when(() -> Files.readAllLines(any())).thenReturn(content);

            AnalysableUtil.remove("base", node);

            f.verify(() -> Files.readAllLines(eq(path)));
            f.verify(() -> Files.writeString(eq(path), eq("1\n2\n8\n9\n10\n11\n12\n13\n14\n15")));
        }

    }

    @Test
    void testRemoveNonExisting() {
        try (var f = mockStatic(Files.class)) {
            var it = new DeadCodeFinder(args);
            NeoNode node = new NeoNode("id", "function", Map.of(BODYFILE, "file", BODY_START, 10, BODY_END, 20));
            it.setCodebase(Path.of("base"));
            Path path = Path.of("base", "file");
            f.when(() -> Files.exists(eq(path))).thenReturn(false);
            AnalysableUtil.remove("base", node);
            f.verify(() -> Files.readAllLines(any()), times(0));
            f.verify(() -> Files.writeString(any(), any()), times(0));
        }

    }

}
