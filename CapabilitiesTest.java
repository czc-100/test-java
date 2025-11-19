// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;

import nl.cge.codeserver.base.ProcessingContext;
import nl.cge.codeserver.interfaces.Processor;
import org.eclipse.xtext.ide.server.ServerLauncher;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class CapabilitiesTest {
    ProcessingContext ctx;
    Processor proc = mock(Processor.class);
    Map<String, Processor> mockCapabilities = Map.of("key1", proc);

    @Test
    void testGenerate() {
        ProcessingContext mockContext = mock(ProcessingContext.class);
        Capabilities.generate(mockContext);
        verify(mockContext, times(1)).next(anyMap());
    }

    @Test
    void testMigrate() {
        ProcessingContext mockContext = mock(ProcessingContext.class);
        Capabilities.migrate(mockContext);
        verify(mockContext, times(1)).next(anyMap());
    }

    @Test
    void testExtract() {
        ProcessingContext mockContext = mock(ProcessingContext.class);
        Capabilities.extract(mockContext);
        verify(mockContext, times(1)).next(anyMap());
    }

    @Test
    void testLsp() {
        ProcessingContext mockContext = mock(ProcessingContext.class);
        String[] mockArgs = {"arg1", "arg2"};

        when(mockContext.getArgsRaw()).thenReturn(mockArgs);

        try (MockedStatic<ServerLauncher> serverLauncherMock = Mockito.mockStatic(ServerLauncher.class)) {
            Capabilities.lsp(mockContext);

            serverLauncherMock.verify(() -> ServerLauncher.main(mockArgs), times(1));
        }
    }

    @Test
    void testCanExtractNonExistingFunctionality() {
        ctx = new ProcessingContext("ipc-comma-suit-or-otheripc-like-sscf");
        assertThat(ctx).as("ctx isNotNull").isNotNull();
        assertThatIllegalArgumentException().isThrownBy(() -> Capabilities.extract(ctx));
    }

    @Test
    void testCanMigrateWithValidContext() {
        ctx = new ProcessingContext("vcx-to-cmake");

        assertThatRuntimeException().isThrownBy(() -> Capabilities.migrate(ctx));
    }

    @Test
    void testCanMigrateWithInvalidContext() {
        ctx = new ProcessingContext("migrate-unknown");

        assertThatIllegalArgumentException().isThrownBy(() -> Capabilities.migrate(ctx));
    }

    @Test
    void testGenerateSkeleton() {
        ctx = new ProcessingContext("skeleton");
        assertThatNoException().isThrownBy(() -> Capabilities.generate(ctx));
    }

}
