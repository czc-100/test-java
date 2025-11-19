// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.utils.FileUtil.fromRes;
import static nl.cge.codeserver.utils.ModelUtil.resolvePath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Iterator;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.base.ProcessingContext;
import nl.cge.codeserver.utils.ConfigurationManager;
import nl.cge.codeserver.utils.LogUtil;
import nl.cge.codeserver.utils.ModelUtil;
import nl.cge.reborn.refactor.Argument;
import nl.cge.reborn.refactor.RefactorModel;
import nl.cge.reborn.refactor.runRecipe;
import nl.cge.rejuvenation.rewrite.CcppConfiguration;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.eclipse.emf.common.util.BasicEList;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EObjectEList;
import org.junit.jupiter.api.Test;

class RefactorDslTest {

    @Test
    void testResolvePathWithAbsolutePath() {
        String parent = "/parent";
        String path = "/absolute/path";

        String result = resolvePath(parent, path);

        assertThat(result).as("result hasSizeGreaterThanOrEqualTo path.length()")
            .hasSizeGreaterThanOrEqualTo(path.length());
    }

    @Test
    void testResolvePathWithRelativePath() {
        String parent = "/parent";
        String path = "relative/path";

        String result = resolvePath(parent, path);

        assertThat(result).as("result isEqualTo /parent/relative/path").isEqualTo("/parent/relative/path");
    }

    @Test
    void testRefactorCodebase() {

        try (var logUtilMock = mockStatic(LogUtil.class)) {
            RefactorDsl.refactorCodebase(new ProcessingContext());

            logUtilMock.verify(() -> LogUtil.exception(any(Exception.class)), never());
        }
    }

    @Test
    void testCanBeCreated() {
        var it = new RefactorDsl(Arguments.parse("-c=.", "refacter"));
        assertThat(it).as("it isNotNull").isNotNull();
    }

    @Test
    void testShouldVisitFileOnce() {
        Path p = fromRes(getClass(), "/codebase/main.c");
        var it = new RefactorDsl(Arguments.parse("-c=.", "refacter"));

        ThrowingCallable action = () -> it.visitFile(p, null, null);

        assertThatNoException().isThrownBy(action);
    }

    @Test
    void testAcceptsPostProcessing() {
        var ctx = new ProcessingContext(fromRes(getClass(), "/refactor/sample.refactor").toString(),
            fromRes(getClass(), "/refactor/post.refactor").toString(), "--help");

        ThrowingCallable action = () -> RefactorDsl.refactorCodebase(ctx);

        assertThatNoException().isThrownBy(action);
    }


    @Test
    void testRefactor() {
        var ctx = mock(ProcessingContext.class);
        var args = mock(Arguments.class);
        var model = mock(RefactorModel.class);
        var resource = mock(Resource.class);
        var resourceSet = mock(ResourceSet.class);
        var elist = mock(EList.class);
        var iterator = mock(Iterator.class);
        var arg = mock(Argument.class);
        when(ctx.getArguments()).thenReturn(args);
        when(args.getMacroFiles()).thenReturn(new String[0]);
        when(args.getAllIncludePath()).thenReturn(new String[0]);
        when(args.getFilterPath()).thenReturn("model");
        when(args.getPostProcess()).thenReturn(new String[0]);
        when(args.getCodebase()).thenReturn(Path.of("."));
        when(model.eResource()).thenReturn(resource);
        when(resource.getResourceSet()).thenReturn(resourceSet);
        when(resource.getErrors()).thenReturn(elist);
        when(elist.isEmpty()).thenReturn(true);
        when(model.getRunRefactor()).thenReturn(elist);
        when(elist.iterator()).thenReturn(iterator);

        when(model.getPostRefactors()).thenReturn(elist);
        when(model.getFilterPath()).thenReturn(arg);
        when(arg.getValue()).thenReturn("refactor");
        ThrowingCallable refactor = () -> RefactorDsl.refactorCodebase(ctx);

        try (var util = mockStatic(ModelUtil.class)) {
            util.when(() -> ModelUtil.tryLoadModel(any(), any())).thenReturn(model);
            assertThatNoException().isThrownBy(refactor);
        }

    }

    @Test
    void testSetArgument() {
        var args = mock(Arguments.class);
        when(args.getMacroFiles()).thenReturn(new String[0]);
        when(args.getAllIncludePath()).thenReturn(new String[0]);
        var elist = mock(EList.class);
        var iterator = mock(Iterator.class);
        var it = new RefactorDsl(args);
        try (var util = mockStatic(ModelUtil.class)) {
            var model = mock(RefactorModel.class);
            util.when(() -> ModelUtil.tryLoadModel(any(), any())).thenReturn(model);
            when(model.getPostRefactors()).thenReturn(elist);
            when(elist.iterator()).thenReturn(iterator);
            when(iterator.hasNext()).thenReturn(false);
            ThrowingCallable setArgs = it::prepareScope;
            when(args.getPostProcess()).thenReturn(new String[0]);
            assertThatNoException().isThrownBy(setArgs);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void testSetArgumentWithNonNullIncludePath() throws Exception {

        var args = mock(Arguments.class);
        var ctx = mock(ProcessingContext.class);
        var model = mock(RefactorModel.class);
        var includePath = mock(Argument.class);
        var systemIncludePath = mock(Argument.class);
        var postRefactors = mock(EList.class);
        var postProcess = new String[]{"postProcessPath1", "postProcessPath2"};
        var filterPath = mock(Argument.class);

        var it = spy(new RefactorDsl(args));

        when(ctx.getArguments()).thenReturn(args);
        when(args.getFilterPath()).thenReturn("filterPath");
        when(model.getIncludePath()).thenReturn(includePath);
        when(includePath.getValue()).thenReturn("path1;path2");
        when(model.getSystemIncludePath()).thenReturn(systemIncludePath);
        when(systemIncludePath.getValue()).thenReturn("systemPath1;systemPath2");
        when(model.getPostRefactors()).thenReturn(postRefactors);
        when(postRefactors.iterator()).thenReturn(new BasicEList<>().iterator());
        when(args.getPostProcess()).thenReturn(postProcess);
        when(model.getFilterPath()).thenReturn(filterPath);
        when(filterPath.getValue()).thenReturn("filterPathValue");

        // Mock necessary methods to prevent NullPointerException
        when(args.getMacroFiles()).thenReturn(new String[0]);
        when(args.getAllIncludePath()).thenReturn(new String[0]);

        // Ensure args.getIncludePath() returns the expected value
        when(args.getIncludePath()).thenReturn("path1;path2");

        try (var util = mockStatic(ModelUtil.class)) {
            util.when(() -> ModelUtil.tryLoadModel(any(), any())).thenReturn(model);
            it.prepareScope();


            // Use reflection to access the private includePaths field
            Field includePathsField = RefactorDsl.class.getDeclaredField("includePaths");
            includePathsField.setAccessible(true);
            String[] includePaths = (String[]) includePathsField.get(it);

            assertThat(includePaths).isEqualTo(new String[]{"path1", "path2"});
        }
    }

    @Test
    void testIncludePathIsNull() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        it.model = model;
        when(model.getIncludePath()).thenReturn(null);
        assertArrayEquals(new String[0], it.initializeIncludePaths());

    }

    @Test
    void testIncludePathHasValue() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var includePath = mock(Argument.class);
        it.model = model;
        when(model.getIncludePath()).thenReturn(includePath);
        when(includePath.getValue()).thenReturn("path1;path2");
        assertArrayEquals(new String[]{"path1", "path2"}, it.initializeIncludePaths());

    }

    @Test
    void testIncludePathHasEmptyString() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var includePath = mock(Argument.class);
        it.model = model;
        when(model.getIncludePath()).thenReturn(includePath);
        when(includePath.getValue()).thenReturn("");
        assertArrayEquals(new String[]{""}, it.initializeIncludePaths());

    }

    @Test
    void testSystemIncludePathIsNull() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        it.model = model;
        when(model.getSystemIncludePath()).thenReturn(null);
        assertArrayEquals(new String[0], it.initializeSystemIncludePaths());

    }

    @Test
    void testSystemIncludePathHasValue() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var systemIncludePath = mock(Argument.class);
        it.model = model;
        when(model.getSystemIncludePath()).thenReturn(systemIncludePath);
        when(systemIncludePath.getValue()).thenReturn("path1;path2");
        assertArrayEquals(new String[]{"path1", "path2"}, it.initializeSystemIncludePaths());

    }

    @Test
    void testSystemIncludePathHasEmptyString() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var systemIncludePath = mock(Argument.class);
        it.model = model;
        when(model.getSystemIncludePath()).thenReturn(systemIncludePath);
        when(systemIncludePath.getValue()).thenReturn("");
        assertArrayEquals(new String[]{""}, it.initializeSystemIncludePaths());

    }

    @Test
    void testInitializeCompilationDbWhenArgumentIsNull() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        it.model = model;
        when(model.getCompilationDb()).thenReturn(null);

        Path result = it.initializeCompilationDb();
        assertNull(result);
    }

    @Test
    void testInitializeCompilationDbWhenArgumentHasValue() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var compilationDb = mock(Argument.class);
        it.model = model;
        when(model.getCompilationDb()).thenReturn(compilationDb);
        when(compilationDb.getValue()).thenReturn("/some/path");

        Path result = it.initializeCompilationDb();
        assertEquals(Path.of("/some/path"), result);
    }

    @Test
    void testInitializeCompilationDbWhenArgumentHasEmptyString() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var compilationDb = mock(Argument.class);
        it.model = model;
        when(model.getCompilationDb()).thenReturn(compilationDb);
        when(compilationDb.getValue()).thenReturn("");

        Path result = it.initializeCompilationDb();
        assertEquals(Path.of(""), result);
    }

    @Test
    void testConfigureManagerClearCase() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var configManagerArg = mock(Argument.class);
        when(args.getConfigManager()).thenReturn("CC");
        when(configManagerArg.getValue()).thenReturn("CC");

        ConfigurationManager result = it.initializeConfigurationManager();
        assertEquals(ConfigurationManager.CLEAR_CASE, result);
    }

    @Test
    void testConfigureManagerGit() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var configManagerArg = mock(Argument.class);
        when(args.getConfigManager()).thenReturn("Git");
        when(configManagerArg.getValue()).thenReturn("Git");

        ConfigurationManager result = it.initializeConfigurationManager();
        assertEquals(ConfigurationManager.GIT, result);
    }

    @Test
    void testConfigureManagerDefaultToGit() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var configManagerArg = mock(Argument.class);
        when(args.getConfigManager()).thenReturn("Other");
        when(configManagerArg.getValue()).thenReturn("Other");

        ConfigurationManager result = it.initializeConfigurationManager();
        assertEquals(ConfigurationManager.GIT, result);
    }

    @Test
    void testLogChangeRequestInfoWithCrId() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var crIdArg = mock(Argument.class);
        it.model = model;
        when(model.getCrId()).thenReturn(crIdArg);
        when(crIdArg.getValue()).thenReturn("CR123");

        try (var logUtilMock = mockStatic(LogUtil.class)) {
            it.logChangeRequestInfo();
            logUtilMock.verify(() -> LogUtil.summary("Writing history for change request: {0}", "CR123"));
        }
    }

    @Test
    void testLogChangeRequestInfoWithoutCrId() {

        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        it.model = model;
        when(model.getCrId()).thenReturn(null);

        try (var logUtilMock = mockStatic(LogUtil.class)) {
            it.logChangeRequestInfo();
            logUtilMock.verify(() -> LogUtil.summary("Not writing history"));
        }
    }

    @Test
    void testCreateCcppConfigurationWithTrackChangeDir() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var trackChangeDirArg = mock(Argument.class);
        it.model = model;
        var includePaths = new String[]{"path1", "path2"};
        var systemIncludePaths = new String[]{"sysPath1", "sysPath2"};
        when(model.getTrackChangeDir()).thenReturn(trackChangeDirArg);
        when(trackChangeDirArg.getValue()).thenReturn("/track/change/dir");

        CcppConfiguration result = it.createCcppConfiguration(includePaths, systemIncludePaths);

        assertArrayEquals(includePaths, result.getIncludePaths().stream().map(Path::toString).toArray(String[]::new));
        assertArrayEquals(systemIncludePaths, result.getSystemIncludePaths().stream().map(Path::toString).toArray(String[]::new));
        assertEquals(Path.of("/track/change/dir"), result.getTrackChangeDir());

    }

    @Test
    void testCreateCcppConfigurationWithoutTrackChangeDir() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        it.model = model;
        var includePaths = new String[]{"path1", "path2"};
        var systemIncludePaths = new String[]{"sysPath1", "sysPath2"};
        when(model.getTrackChangeDir()).thenReturn(null);

        CcppConfiguration result = it.createCcppConfiguration(includePaths, systemIncludePaths);

        assertArrayEquals(includePaths, result.getIncludePaths().stream().map(Path::toString).toArray(String[]::new));
        assertArrayEquals(systemIncludePaths, result.getSystemIncludePaths().stream().map(Path::toString).toArray(String[]::new));
        assertNull(result.getTrackChangeDir());

    }

    @Test
    void testPrepareScope() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);

        assertThat(it.inmemoryCodebase).as("it.inmemoryCodebase isNull").isNull();
    }

    @Test
    void testExecuteCompilationDb() {
        var args = mock(Arguments.class);
        var model = mock(RefactorModel.class);

        var arg = mock(Argument.class);
        when(args.getCompilationDb()).thenReturn(Path.of("."));
        when(args.getCodebase()).thenReturn(Path.of("."));
        when(args.getMacroFiles()).thenReturn(new String[0]);
        when(args.getAllIncludePath()).thenReturn(new String[0]);
        when(model.getProjectType()).thenReturn(arg);
        when(arg.getValue()).thenReturn("direcotry");

        var it = new RefactorDsl(args);

        it.compilationDb = Path.of(".");
        it.model = model;
        when(model.getRunRecipe()).thenReturn(new EObjectEList<>(runRecipe.class, null, 0));
        assertThatExceptionOfType(RuntimeException.class).isThrownBy(it::execute);

    }

    @Test
    void testExecuteCodebase() {
        var args = mock(Arguments.class);
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);

        var arg = mock(Argument.class);
        var path = Path.of(".");
        when(args.getCompilationDb()).thenReturn(path);
        when(args.getCodebase()).thenReturn(path);
        when(args.getMacroFiles()).thenReturn(new String[0]);
        when(args.getAllIncludePath()).thenReturn(new String[0]);
        when(model.getProjectType()).thenReturn(arg);
        when(model.getCodeBase()).thenReturn(arg);
        when(arg.getValue()).thenReturn(".");

        it.model = model;
        when(model.getRunRecipe()).thenReturn(new EObjectEList<>(runRecipe.class, null, 0));
        assertThatNoException().isThrownBy(it::execute);

    }

    @Test
    void testPrintSummaryNoCodebase() {
        var it = new RefactorDsl(Arguments.parse());
        try (var util = mockStatic(LogUtil.class)) {
            it.printSummary();
            util.verify(() -> LogUtil.summary(any(),
                any(), any(),
                eq("None"), any(), any(), any(), any(), any()));

        }
    }

    @Test
    void testPrintSummaryCodebase() {
        var args = Arguments.parse("-c=codebase");
        var it = new RefactorDsl(args);
        var model = mock(RefactorModel.class);
        var elist = mock(EList.class);
        var iterator = mock(Iterator.class);
        var arg = mock(Argument.class);
        try (var util = mockStatic(LogUtil.class);
            var util2 = mockStatic(ModelUtil.class)) {
            util2.when(() -> ModelUtil.tryLoadModel(any(), any())).thenReturn(model);
            when(model.getPostRefactors()).thenReturn(elist);
            when(model.getCodeBase()).thenReturn(arg);
            when(arg.getValue()).thenReturn("codebase");
            when(elist.iterator()).thenReturn(iterator);
            when(iterator.hasNext()).thenReturn(false);

            it.prepareScope();

            util.verify(() -> LogUtil.summary(any(), any(), any(), any()));

            it.printSummary();
            util.verify(() -> LogUtil.summary(any(),
                any(), eq(".refactor"),
                endsWith("codebase"),
                any(), eq(0L),
                eq(0L),
                eq(0L),
                any()));

        }
    }
}
