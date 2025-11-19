

package nl.cge.codeserver.capabilities;

import static nl.cge.codeserver.capabilities.Releaser.releaseSoftware;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import nl.cge.codeserver.base.Arguments;
import nl.cge.codeserver.base.ProcessingContext;
import nl.cge.codeserver.interfaces.RebornException;
import nl.cge.codeserver.utils.ModelUtil;
import nl.cge.reborn.refactor.Argument;
import nl.cge.reborn.refactor.RefactorModel;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.eclipse.jgit.api.CheckoutCommand;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.CommitCommand;
import org.eclipse.jgit.api.CreateBranchCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.ListBranchCommand;
import org.eclipse.jgit.api.PullCommand;
import org.eclipse.jgit.api.PushCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.junit.jupiter.api.Test;

class ReleaserTest {
    @Test
    void testCanBeCreated() {
        var it = new Releaser(Arguments.parse());
        assertThat(it).isNotNull();
    }

    @Test
    void testReleaseNoRefactorFile() {
        try (var util = mockStatic(ModelUtil.class)) {
            var ctx = new ProcessingContext("-c=.", "-cr=5.5", ".refactor");
            ThrowingCallable action = () -> releaseSoftware(ctx);
            assertThatExceptionOfType(RebornException.class).isThrownBy(action);
        }
    }

    @Test
    void testExecuteStopsIfReleaseFailed() {
        var it = spy(new Releaser(Arguments.parse()));
        it.minutes = 1; //shorten the waining time
        when(it.repos()).thenReturn(Stream.of("containers", "2", "3", "4"));
        doNothing().when(it).releaseProject("containers");
        assertThatException().isThrownBy(it::execute);
        verify(it, times(2)).releaseProject(any());
    }

    @Test
    void testExecute() {
        var it = spy(new Releaser(Arguments.parse()));
        it.minutes = 1; //shorten the waining time
        when(it.repos()).thenReturn(Stream.of("1", "2", "3", "4"));
        doNothing().when(it).releaseProject(any());
        it.execute();

        verify(it, times(4)).releaseProject(any());
    }

    @Test
    void testExecuteWithPostProcessing() {
        var it = spy(new Releaser(Arguments.parse("--post-process=latest")));
        when(it.repos()).thenReturn(Stream.of("1", "2"));
        it.minutes = 1; //shorten the waining time
        doNothing().when(it).revertToLatest(any());
        it.execute();

        verify(it, times(2)).revertToLatest(any());
    }

    @Test
    void testReleaseProject() throws GitAPIException, IOException {
        var it = spy(new Releaser(Arguments.parse("-c=.")));

        try (var f = mockStatic(Files.class)) {

            f.when(() -> Files.exists(any())).thenReturn(true);

            doNothing().when(it).open(any());
            doNothing().when(it).branch(any());
            doNothing().when(it).updateVersion();
            doNothing().when(it).update(any(), eq(false));
            var model = mock(RefactorModel.class);
            var arg = mock(Argument.class);
            it.model = model;
            when(model.getCrId()).thenReturn(arg);
            when(model.getMessage()).thenReturn(arg);

            it.releaseProject("module");

            verify(it).open(any());
            verify(it).branch(any());
            verify(it).updateVersion();
            verify(it).update(any(), eq(false));
        }
    }

    @Test
    void testRevertToLatest() throws GitAPIException, IOException {
        var it = spy(new Releaser(Arguments.parse("-c=.")));

        try (var f = mockStatic(Files.class)) {

            f.when(() -> Files.exists(any())).thenReturn(true);

            doNothing().when(it).open(any());
            doNothing().when(it).branch(any());
            doNothing().when(it).updateVersion();
            doNothing().when(it).update(any(), eq(true));
            var model = mock(RefactorModel.class);
            var arg = mock(Argument.class);
            it.model = model;
            when(model.getCrId()).thenReturn(arg);
            when(model.getMessage()).thenReturn(arg);

            it.revertToLatest("module");

            verify(it).open(any());
            verify(it).branch(any());
            verify(it).updateVersion();
            verify(it).update(any(), eq(true));
        }
    }

    @Test
    void testReleaseProjectByClone() throws GitAPIException, IOException {
        var it = spy(new Releaser(Arguments.parse("-c=.")));
        var clone = spy(Git.cloneRepository());

        try (var f = mockStatic(Files.class);
            var g = mockStatic(Git.class)) {
            f.when(() -> Files.exists(any())).thenReturn(false);
            g.when(Git::cloneRepository).thenReturn(clone);

            doNothing().when(it).open(any());
            doNothing().when(it).branch(any());
            doNothing().when(it).updateVersion();
            doNothing().when(it).update(any(), eq(false));

            var model = mock(RefactorModel.class);
            var arg = mock(Argument.class);
            it.model = model;
            when(model.getCrId()).thenReturn(arg);
            when(model.getMessage()).thenReturn(arg);

            it.releaseProject("module");

            verify(it).open(any());
            verify(it).branch(any());
            verify(it).updateVersion();
            verify(it).update(any(), eq(false));
        }
    }

    @Test
    void testUpdateVersion() {
        var it = spy(new Releaser(Arguments.parse("-c=.")));
        var git = mock(Git.class);
        it.git = git;
        var repo = mock(Repository.class);
        when(git.getRepository()).thenReturn(repo);

        try (var tree = mockConstruction(TreeWalk.class)) {
            it.updateVersion();
            verify(it, times(0)).visitFile(any());
        }

    }

    @Test
    void testUpdateVersionWithContent() throws IOException {
        var it = spy(new Releaser(Arguments.parse("-c=.")));
        it.submodule = "module";
        var git = mock(Git.class);
        it.git = git;
        var repo = mock(Repository.class);
        when(git.getRepository()).thenReturn(repo);
        var id = mock(ObjectId.class);
        when(repo.resolve(any())).thenReturn(id);

        try (var tree = mockConstruction(TreeWalk.class, (mock, context) -> {
            when(mock.next()).thenReturn(true, false);
            when(mock.getPathString()).thenReturn("path");

        })) {
            it.updateVersion();

            verify(it).visitFile(any());
        }

    }

    @Test
    void testVisitFile() {
        try (var f = mockStatic(Files.class)) {
            f.when(() -> Files.exists(any())).thenReturn(true);
            f.when(() -> Files.readString(any())).thenReturn("latest\n9.9.9");
            var it = spy(new Releaser(Arguments.parse()));
            when(it.matchesFilter(any())).thenReturn(true);

            ThrowingCallable action = () -> it.visitFile(Path.of("file"));

            assertThatNoException().isThrownBy(action);
        }
    }

    @Test
    void testCloneWithoutRealUrl() {
        var it = new Releaser(Arguments.parse());

        assertThatException().isThrownBy(() -> it.open("module"));

    }

    @Test
    void testOpenWithCLone() {
        var it = new Releaser(Arguments.parse("-c=."));
        var clone = spy(Git.cloneRepository());

        try (var f = mockStatic(Files.class);
            var g = mockStatic(Git.class)) {
            f.when(() -> Files.exists(any())).thenReturn(false);
            g.when(Git::cloneRepository).thenReturn(clone);

            assertThatException().isThrownBy(() -> it.open("sub"));
            g.verify(Git::cloneRepository);
        }
    }

    @Test
    void testOpenExisting() {
        var it = new Releaser(Arguments.parse("-c=."));
        var clone = mock(CloneCommand.class);

        try (var f = mockStatic(Files.class);
            var g = mockStatic(Git.class)) {
            f.when(() -> Files.exists(any())).thenReturn(true);
            g.when(Git::cloneRepository).thenReturn(clone);

            assertThatException().isThrownBy(() -> it.open("sub"));
            g.verify(() -> Git.open(any()));
        }

    }

    @Test
    void testBranchExisting() throws GitAPIException {
        var it = new Releaser(Arguments.parse());
        var git = mock(Git.class);
        var listcommand = mock(ListBranchCommand.class);
        var ref = mock(Ref.class);
        it.git = git;
        when(git.branchList()).thenReturn(listcommand);
        when(listcommand.call()).thenReturn(List.of(ref));
        when(ref.getName()).thenReturn("name");
        var command = mock(CheckoutCommand.class);
        when(git.checkout()).thenReturn(command);
        when(command.setName(any())).thenReturn(command);
        assertThatException().isThrownBy(() -> it.branch("name"));

        verify(git, times(0)).branchCreate();
        verify(git).checkout();
        verify(git).pull();

    }

    @Test
    void testBranchNew() throws GitAPIException {
        var it = new Releaser(Arguments.parse());
        var git = mock(Git.class);
        var listcommand = mock(ListBranchCommand.class);
        var ref = mock(Ref.class);
        it.git = git;
        when(git.branchList()).thenReturn(listcommand);
        when(listcommand.call()).thenReturn(List.of());
        when(ref.getName()).thenReturn("name");
        var command = mock(CheckoutCommand.class);
        when(git.checkout()).thenReturn(command);
        when(command.setName(any())).thenReturn(command);

        var command2 = mock(CreateBranchCommand.class);
        when(git.branchCreate()).thenReturn(command2);
        when(command2.setName(any())).thenReturn(command2);
        when(command2.setUpstreamMode(any())).thenReturn(command2);
        when(command2.setStartPoint((String) any())).thenReturn(command2);

        var command3 = mock(PullCommand.class);
        when(git.pull()).thenReturn(command3);

        it.branch("name");

        verify(git).branchCreate();
        verify(git).checkout();
        verify(git).pull();
    }

    @Test
    void testUpdate() throws GitAPIException {
        var it = new Releaser(Arguments.parse());
        var git = mock(Git.class);
        var command = mock(CommitCommand.class);
        when(git.commit()).thenReturn(command);
        when(command.setMessage(any())).thenReturn(command);
        when(command.setAll(true)).thenReturn(command);

        var command2 = mock(PushCommand.class);
        when(git.push()).thenReturn(command2);
        when(command2.setRemote(any())).thenReturn(command2);
        when(command2.setRefSpecs((RefSpec) any())).thenReturn(command2);
        when(command2.setPushOptions(any())).thenReturn(command2);
        when(command2.setTransportConfigCallback(any())).thenReturn(command2);


        var command3 = mock(PullCommand.class);
        when(git.pull()).thenReturn(command3);

        it.git = git;

        it.update("name", true);

        verify(git).commit();
        verify(git).push();
    }

}
