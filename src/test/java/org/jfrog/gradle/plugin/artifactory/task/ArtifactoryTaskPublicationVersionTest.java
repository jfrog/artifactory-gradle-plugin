package org.jfrog.gradle.plugin.artifactory.task;

import org.gradle.api.Project;
import org.gradle.api.publish.PublishingExtension;
import org.gradle.api.publish.maven.MavenPublication;
import org.gradle.testfixtures.ProjectBuilder;
import org.jfrog.gradle.plugin.artifactory.ArtifactoryPlugin;
import org.jfrog.gradle.plugin.artifactory.dsl.ArtifactoryPluginConvention;
import org.jfrog.gradle.plugin.artifactory.utils.ExtensionsUtils;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/**
 * A Maven publication with its own explicit version must keep it, while a publication that tracks project.version
 * still follows a project.version assigned after the task was evaluated.
 */
public class ArtifactoryTaskPublicationVersionTest {

    private static ArtifactoryTask evaluate(String publicationVersion) {
        Project project = ProjectBuilder.builder().withName("demo").build();
        project.getPlugins().apply("java");
        project.getPlugins().apply("maven-publish");
        project.setGroup("com.example");
        project.getExtensions().getByType(PublishingExtension.class).getPublications().create("mavenJava", MavenPublication.class, pub -> {
            pub.setArtifactId("demo");
            if (publicationVersion != null) {
                pub.setVersion(publicationVersion);
            }
        });
        project.getPlugins().apply(ArtifactoryPlugin.class);
        ArtifactoryPluginConvention extension = ExtensionsUtils.getArtifactoryExtension(project);
        extension.publish(publisher -> {
            publisher.setContextUrl("http://localhost:8081/artifactory");
            publisher.repository(repository -> repository.setRepoKey("libs-release-local"));
            publisher.defaults(task -> task.publications("mavenJava"));
        });
        ArtifactoryTask task = (ArtifactoryTask) project.getTasks().getByName("artifactoryPublish");
        task.evaluateTask();
        // Late assignment, as a convention plugin or afterEvaluate would do before execution.
        task.getProjectVersionProvider().set("1.0.0");
        task.collectDeployDetails();
        return task;
    }

    @Test
    public void explicitPublicationVersionIsKept() {
        assertEquals(evaluate("1.2.3").getMavenPublicationSnapshots().get(0).getVersion(), "1.2.3");
    }

    @Test
    public void publicationTrackingProjectVersionFollowsLateAssignment() {
        assertEquals(evaluate(null).getMavenPublicationSnapshots().get(0).getVersion(), "1.0.0");
    }
}
