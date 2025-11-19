// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.utils.Strings.EMPTY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Iterator;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.utils.ModelUtil;
import nl.cge.reborn.refactor.Argument;
import nl.cge.reborn.refactor.RefactorModel;
import nl.cge.renaissance.extract.Extractor.State;
import org.eclipse.emf.common.util.EList;
import org.junit.jupiter.api.Test;

final class CapabilityTest {
    @Test
    void testCanBeCreated() {

        var it = new Capability(Arguments.parse());

        assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testCanBeCreatedWithArgs() {

        var it = new Capability(Arguments.parse(EMPTY));

        assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testHasState() {
        var it = new Capability(Arguments.parse(EMPTY));

        var state = it.getState();

        assertThat(state).as("state isEqualTo Capability.State.INIT").isEqualTo(Capability.State.INIT);
    }

    @Test
    void testChangeState() {
        var it = new Capability(Arguments.parse(EMPTY));

        it.setState(State.PROCESSED);

        assertThat(it.getState()).as("it.getState() isEqualTo Capability.State.EXECUTED").isEqualTo(State.PROCESSED);
    }

    @Test
    void testCanPrepareScope() {
        var it = new Capability(Arguments.parse());
        var model = mock(RefactorModel.class);
        var arg = mock(Argument.class);
        when(model.getCodeBase()).thenReturn(arg);
        when(model.getFileFilter()).thenReturn(arg);
        when(arg.getValue()).thenReturn(".");
        var list = mock(EList.class);
        when(model.getPostRefactors()).thenReturn(list);
        try (var util = mockStatic(ModelUtil.class)) {
            util.when(() -> ModelUtil.tryLoadModel(any(), any())).thenReturn(model);
            var iter = mock(Iterator.class);
            when(list.iterator()).thenReturn(iter);
            when(iter.hasNext()).thenReturn(false);
            it.prepareScope();

        }

        assertThat(it.getState()).as("it.getState() isEqualTo Capability.State.READY").isEqualTo(Capability.State.READY);
    }

    @Test
    void testCanPrintSummarywithoutModel() {
        var it = new Capability(Arguments.parse(EMPTY));

        it.printSummary();

        assertThat(it.getState()).as("it.getState() isEqualTo Capability.State.FINISHED").isEqualTo(Capability.State.FINISHED);
    }

    @Test
    void testCanExecute() {
        var it = new Capability(Arguments.parse(EMPTY));

        it.execute();

        assertThat(it.getState()).as("it.getState() isEqualTo Capability.State.EXECUTED").isEqualTo(State.PROCESSED);
    }
}
