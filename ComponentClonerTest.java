// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.utils.FileUtil.resRoot;
import static nl.cge.codeserver.utils.Strings.EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.file.Path;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.base.ProcessingContext;
import nl.cge.reborn.refactor.Argument;
import nl.cge.reborn.refactor.RefactorModel;
import nl.cge.renaissance.extract.Extractor;
import nl.cge.renaissance.extract.Extractor.State;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class ComponentClonerTest {
    static ComponentCloner it;
    String root = resRoot(getClass());
    Arguments args = Arguments.parse("-c=%s/codebase".formatted(root), "-o=%s/refactor".formatted(root), "-s=true",
        "-ff=cge", "-p=esi", "-pt=eclipse", "%s/xxx.refactor".formatted(root));

    ComponentClonerTest() {
    }

    @Test
    void testCanBeCreated() {
        it = new ComponentCloner(args);

        Assertions.assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testPreparesScope() {
        it = new ComponentCloner(Arguments.parse("-c=original", "-o=clone"));
        var model = Mockito.mock(RefactorModel.class);
        var arg = mock(Argument.class);
        when(model.getCodeBase()).thenReturn(arg);
        when(model.getFileFilter()).thenReturn(arg);
        when(arg.getValue()).thenReturn(".");

        it.prepareScope();

        Assertions.assertThat(it.getState()).as("it.getState() isEqualTo Extractor.State.READY").isEqualTo(Extractor.State.READY);
    }

    @Test
    void testNeedsHelpWhenMandatoryOptionIsMissing() {
        var ctx = new ProcessingContext("-c=.");
        it = new ComponentCloner(ctx.getArguments());

        var needHelp = ctx.checkHelp(EMPTY);

        assertThat(needHelp).as("needHelp isTrue").isTrue();
    }

    @Test
    void testCantPreparesScopeWithoutOutput() {
        var ctx = new ProcessingContext("-c=.");
        it = new ComponentCloner(ctx.getArguments());

        ThrowingCallable action = () -> it.prepareScope();

        assertThatNoException().isThrownBy(action);
        Assertions.assertThat(it.getState()).as("it.getState() isEqualTo Capability.State.READY").isEqualTo(Extractor.State.READY);
    }

    @Test
    void testCanPreparesScopeWithoutCodebase() {

        assertThatNoException().isThrownBy(() -> {
            it = new ComponentCloner(Arguments.parse(EMPTY));
            it.prepareScope();
        });
        Assertions.assertThat(it.getState()).as("it.getState() isNotEqualTo Capability.State.READY").isEqualTo(Extractor.State.READY);
    }

    @Test
    void testCloneProject() {
        it = new ComponentCloner(args);

        it.prepareScope().execute();

        Assertions.assertThat(it.getState()).as("it.getState() isEqualTo State.PROCESSED").isEqualTo(State.PROCESSED);
    }

    @Test
    void testCloneComponent() {
        assertThatNoException().isThrownBy(() -> ComponentCloner.cloneComponent(new ProcessingContext()));
    }

    @Test
    void execute() {
        assertThatException().isThrownBy(() -> it.renameComponentInDir(Path.of("x"), "oldName", "newName"));

    }

    @Test
    void visitFile() {
        var model = mock(RefactorModel.class);
        assertThatException().isThrownBy(() -> it.visitFile(Path.of("x.y"), model));
    }

}
