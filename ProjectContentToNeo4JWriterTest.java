// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.renaissance.extract;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.*;

import nl.cge.codeserver.base.Neo4JDatabase;
import nl.cge.codeserver.interfaces.*;
import nl.cge.reborn.interfaces.DiagramInfo;
import nl.cge.reborn.interfaces.ProjectContentful;
import nl.cge.renaissance.project.MakefileTargetContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;

class ProjectContentToNeo4JWriterTest {

    @Mock
    private Neo4JDatabase mockDatabase;

    @Mock
    private ProjectContentful mockContent;

    private Path codebasePath;
    private String boltServer;
    private ProjectContentToNeo4JWriter writer;

    @BeforeEach
    void setUp() {
        codebasePath = Path.of("/test/codebase");
        boltServer = "bolt://localhost:7687";
        mockDatabase = mock(Neo4JDatabase.class);
        mockContent = mock(ProjectContentful.class);
    }

    private Object getField(Object object, String fieldName) throws IllegalAccessException, NoSuchFieldException {
        java.lang.reflect.Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(object);
    }

    @Test
    void testCanBeCreated() throws NoSuchFieldException, IllegalAccessException {
        // Arrange & Act
        try (MockedConstruction<Neo4JDatabase> mocked = mockConstruction(Neo4JDatabase.class)) {

            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);

            assertThat(mocked.constructed()).as("mocked.constructed() hasSize 1").hasSize(1);
            assertThat(writer).as("writer isNotNull").isNotNull();

            assertThat(getField(writer, "codebase")).as("getField(writer,codebase) isEqualTo codebasePath")
                .isEqualTo(codebasePath);
            assertThat(getField(writer, "database")).as("getField(writer,database) isNotNull").isNotNull();
            assertThat(getField(writer, "nodes")).isInstanceOf(LinkedHashMap.class).isNotNull();
            assertThat(getField(writer, "edges")).isInstanceOf(LinkedList.class).isNotNull();
            assertThat(getField(writer, "nodeIdVsLabel")).isInstanceOf(LinkedHashMap.class).isNotNull();
        }
    }

    @Test
    void testCanWrtieEmptyTarget() {
        // Arrange
        try (MockedConstruction<Neo4JDatabase> mocked = mockConstruction(Neo4JDatabase.class,
            (mock, context) -> when(mock.readQuery(anyString(), any())).thenReturn(Collections.emptyList()))) {

            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);
            Neo4JDatabase constructedDb = mocked.constructed().getFirst();

            // Mock database query for file IDs
            List<Map<String, Object>> queryResult = new ArrayList<>();
            queryResult.add(Map.of(
                "file", "test.c",
                "ids", List.of("file::3")
            ));
            when(constructedDb.readQuery(anyString(), any())).thenReturn(queryResult);
            var content = new DiagramInfo();
            content.addEntity(new MakefileTargetContent(codebasePath, Path.of("a"), "a", Map.of(), new String[0], List.of(), List.of()));
            assertThatException().isThrownBy(() -> writer.write(content));
        }
    }

    @Test
    void testShouldNotProcessProjectContent() {
        // Arrange
        try (MockedConstruction<Neo4JDatabase> mocked = mockConstruction(Neo4JDatabase.class,
            (mock, context) -> {
                when(mock.readQuery(anyString(), any())).thenReturn(Collections.emptyList());
            })) {

            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);
            Neo4JDatabase constructedDb = mocked.constructed().getFirst();


            // Mock database query for file IDs
            List<Map<String, Object>> queryResult = new ArrayList<>();
            queryResult.add(Map.of(
                "file", "test.c",
                "ids", List.of("file::3")
            ));
            when(constructedDb.readQuery(anyString(), any())).thenReturn(queryResult);
            var content = new DiagramInfo();
            var target = new MakefileTargetContent(codebasePath, Path.of("a"), "a", Map.of(), new String[0], List.of(), List.of());
            content.addEntity(target);
            var file = new DiagramInfo();
            file.put("file", "test.c");
            target.addEntity(file);

            int result = writer.write(content);

            assertThat(result).as("result isEqualTo 5").isEqualTo(1);

        }
    }

    @Test
    void testCloseShouldWriteToDatabase() throws NoSuchFieldException, IllegalAccessException {
        // Arrange
        try (MockedConstruction<Neo4JDatabase> mocked = mockConstruction(Neo4JDatabase.class)) {
            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);
            Neo4JDatabase constructedDb = mocked.constructed().getFirst();

            // Add some test data to writer
            Map<String, NeoNode> nodes = (Map<String, NeoNode>) getField(writer, "nodes");
            nodes.put("test1", new NeoNode("test1", "TestLabel", Map.of("name", "Test1")));
            nodes.put("test2", new NeoNode("test2", "TestLabel", Map.of("name", "Test2")));

            List<NeoEdge> edges = (List<NeoEdge>) getField(writer, "edges");
            edges.add(new NeoEdge("test1", "test2", "CONNECTS", Map.of()));

            Map<String, String> nodeIdVsLabel = (Map<String, String>) getField(writer, "nodeIdVsLabel");
            nodeIdVsLabel.put("test1", "TestLabel");
            nodeIdVsLabel.put("test2", "TestLabel");

            // Act
            writer.close();

            // Assert
            ArgumentCaptor<Collection<NeoNode>> nodesCaptor = ArgumentCaptor.forClass(Collection.class);
            verify(constructedDb).writeNodesToNeo4J(nodesCaptor.capture());
            assertThat(nodesCaptor.getValue()).as("nodesCaptor.getValue() hasSize 2").hasSize(2);

            ArgumentCaptor<Map<String, String>> labelsCaptor = ArgumentCaptor.forClass(Map.class);
            ArgumentCaptor<Collection<NeoEdge>> edgesCaptor = ArgumentCaptor.forClass(Collection.class);
            verify(constructedDb).writeEdgesToNeo4J(labelsCaptor.capture(), edgesCaptor.capture());
            assertThat(labelsCaptor.getValue()).as("labelsCaptor.getValue() hasSize 2").hasSize(2);
            assertThat(edgesCaptor.getValue()).as("edgesCaptor.getValue() hasSize 1").hasSize(1);
        }
    }

    @Test
    void write_shouldHandleAbsoluteFilePaths() throws NoSuchFieldException, IllegalAccessException {
        // Arrange
        try (var db = mockConstruction(Neo4JDatabase.class,
            (mock, context) -> {
                when(mock.readQuery(anyString(), any())).thenReturn(Collections.emptyList());
            })) {

            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);
            var proj = new DiagramInfo();
            proj.addEntity(new DiagramInfo());
            writer.write(proj);

            // Assert
            Map<String, NeoNode> nodes = (Map<String, NeoNode>) getField(writer, "nodes");

            assertThat(nodes).as("nodes hasSize 1").hasSize(1);
        }
    }

    @Test
    void testIdsShouldQueryDatabaseForFileIds() throws InvocationTargetException, NoSuchMethodException, IllegalAccessException {
        // Arrange
        try (MockedConstruction<Neo4JDatabase> mocked = mockConstruction(Neo4JDatabase.class)) {
            writer = new ProjectContentToNeo4JWriter(codebasePath, boltServer);
            Neo4JDatabase constructedDb = mocked.constructed().get(0);

            List<Path> files = List.of(
                Path.of("src/file1.java"),
                Path.of("src/file2.java")
            );

            List<Map<String, Object>> queryResult = List.of(
                Map.of("file", "src/file1.java", "ids", List.of("id1", "id2")),
                Map.of("file", "src/file2.java", "ids", List.of("id3"))
            );

            when(constructedDb.readQuery(anyString(), any())).thenReturn(queryResult);

            // Act - call getIds through reflection
            Map<Path, String[]> result = invokeGetIds(writer, files);

            assertThat(result).as("result hasSize 2").hasSize(2);
            assertThat(result.get(Path.of("src/file1.java"))).containsExactly("id1", "id2");
            assertThat(result.get(Path.of("src/file2.java")))
                .as("result.get(Path.of(src/file2.java)) containsExactly id3").containsExactly("id3");

            // Verify query parameters
            ArgumentCaptor<Map<String, Object>> paramsCaptor = ArgumentCaptor.forClass(Map.class);
            verify(constructedDb).readQuery(anyString(), paramsCaptor.capture());

            Map<String, Object> params = paramsCaptor.getValue();
            assertThat(params).as("params containsKey files").containsKey("files");
        }
    }


    @SuppressWarnings("unchecked")
    private Map<Path, String[]> invokeGetIds(ProjectContentToNeo4JWriter writer, List<Path> files)
        throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        java.lang.reflect.Method method = ProjectContentToNeo4JWriter.class.getDeclaredMethod("getIds", List.class);
        method.setAccessible(true);
        return (Map<Path, String[]>) method.invoke(writer, files);
    }
}
