// Copyright (c) 2025 Capgemini Engineering, All rights reserved.


package nl.cge.codeserver.capabilities;


import static nl.cge.codeserver.capabilities.Neo4JDeadCodeFinder.filterLastComment;
import static nl.cge.codeserver.capabilities.Neo4JDeadCodeFinder.removeDeclarations;
import static nl.cge.codeserver.capabilities.Neo4JDeadCodeFinder.removeDefinitions;
import static nl.cge.codeserver.capabilities.Neo4JDeadCodeFinder.removePreviousDeclaration;
import static nl.cge.codeserver.utils.Strings.SAMPLE_ARG;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.mockito.Mockito.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import nl.cge.codeserver.base.Neo4JDatabase;
import nl.cge.codeserver.utils.ConfigurationManager;
import nl.cge.codeserver.utils.LogUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class Neo4JDeadCodeFinderTest {

    private Neo4JDeadCodeFinder deadCodeFinder;
    private Neo4JDatabase database;
    private ConfigurationManager config;

    @BeforeEach
    void setUp() {
        database = mock(Neo4JDatabase.class);
        config = mock(ConfigurationManager.class);
        Path path = Path.of(".");
        String blacklist = "";
        deadCodeFinder = new Neo4JDeadCodeFinder(database, path, blacklist, config);
    }

    @Test
    void testExecutewithValidResults() {
        var mockResult = Map.of("file", "testFile.java", "remove", List.of(List.of("method1", "method2")));
        var mockResults = List.of(mockResult);

        when(database.readQuery(anyString(), anyMap())).thenReturn(mockResults);

        var result = deadCodeFinder.execute();

        assertThat(result).as("result isNotNull").isNotNull();
        verify(database, times(2)).readQuery(anyString(), anyMap());
        verify(config, times(1)).reset(any());
    }

    @Test
    void testExecuteWithEmptyResults() {
        when(database.readQuery(anyString(), anyMap())).thenReturn(List.of());

        var result = deadCodeFinder.execute();

        assertThat(result).as("result isNotNull").isNotNull();
        verify(database, times(2)).readQuery(anyString(), anyMap());
        verify(config, times(1)).reset(any());
    }

    @Test
    void testExecutewithException() {
        when(database.readQuery(anyString(), anyMap())).thenThrow(new RuntimeException("Database error"));

        assertThatException().isThrownBy(() -> deadCodeFinder.execute());

        verify(database, times(1)).readQuery(anyString(), anyMap());
        verify(config, times(1)).reset(any());
    }

    @Test
    void testHelperFunctions() {
        LogUtil.summary(filterLastComment("/*/*aap*/blaat/*/*noot*/"));
        LogUtil.summary(filterLastComment("/*/*aap*/blaat/*/*noot*/  "));
        LogUtil.summary(filterLastComment("/*/*aap*/blaat/*/*noot*/  x"));
        LogUtil.summary(filterLastComment("no comments"));
        LogUtil.summary(filterLastComment("""

            /*/*
            aap*/bla
            at/*/*noo
            t*/"""));

        LogUtil.summary(removePreviousDeclaration(SAMPLE_ARG, "blaat(int a);OKAY"));
        LogUtil.summary(removePreviousDeclaration(SAMPLE_ARG, "blaat( int    a);OKAY"));
        LogUtil.summary(removePreviousDeclaration("(int  a)", "blaat( int    a);OKAY"));
        LogUtil.summary(removePreviousDeclaration(SAMPLE_ARG, """

            blaat(
            int
            a)
            ;OKAY"""));
        LogUtil.summary(removePreviousDeclaration("(int& a)", """

            blaat(
            int
            &a)
            ;OKAY"""));
        LogUtil.summary(removePreviousDeclaration("(int *a)", """

            blaat(
            int*
            a)
            ;OKAY"""));

        String testContent = """
            keep
            keep
            /* remove comment 1*/
            toberemoved1(int a)
            /* keep comment */
            tokeep
            /* remove comment 2 */
            toberemoved2( char*
            a, char [] b);

            """;
        LogUtil.summary(removeDefinitions(testContent, List.of(List.of("toberemove1", 4, 4), List.of("toberemoved2", 8, 9))));
        assertThat(removeDeclarations(testContent,
            List.of(List.of("toberemove1", 4, SAMPLE_ARG), List.of("toberemoved2", 8, "(char* a, char[] b)")))).isNotEqualTo(testContent);
    }
}
