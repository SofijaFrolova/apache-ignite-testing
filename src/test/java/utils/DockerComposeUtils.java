package utils;

import config.TestConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class DockerComposeUtils {

    private static final Logger log = LoggerFactory.getLogger(DockerComposeUtils.class);
    private static final long COMMAND_TIMEOUT = TestConfig.getLong("docker.command.timeout.seconds");

    private DockerComposeUtils() {
    }

    public static void stopNode(String nodeName) {
        log.info("Stopping node: {}", nodeName);
        executeCommand("docker", "compose", "stop", nodeName);
    }

    public static void startNode(String nodeName) {
        log.info("Starting node: {}", nodeName);
        executeCommand("docker", "compose", "start", nodeName);
    }

    private static void executeCommand(String... command) {
        Process process = null;
        String commandText = String.join(" ", command);

        try {
            log.debug("Executing Docker command: {}", commandText);

            process = new ProcessBuilder(command)
                    .inheritIO()
                    .start();

            if (!process.waitFor(COMMAND_TIMEOUT, TimeUnit.SECONDS)) {
                log.error("Docker command timed out: {}", commandText);
                throw new IllegalStateException("Docker command timed out: " + commandText);
            }

            if (process.exitValue() != 0) {
                log.error("Docker command failed with exit code {}: {}", process.exitValue(), commandText);
                throw new IllegalStateException("Docker command failed: " + commandText);
            }

            log.info("Docker command completed: {}", commandText);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to execute Docker command", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Docker command interrupted", e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}