package io.kestra.storage.local;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.commons.lang3.RandomStringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.kestra.core.storage.StorageTestSuite;
import io.kestra.core.utils.IdUtils;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalStorageTest extends StorageTestSuite {
    // Launch test from StorageTestSuite

    @Test
    void putLongObjectName() throws URISyntaxException, IOException {
        String longObjectName = "/" + RandomStringUtils.insecure().nextAlphanumeric(260).toLowerCase();

        URI put = storageInterface.put(
            IdUtils.create(),
            null,
            new URI(longObjectName),
            new ByteArrayInputStream("Hello World".getBytes())
        );

        assertThat(put.getPath(), not(longObjectName));
        String suffix = put.getPath().substring(7); // we remove the random 5 char + '-'
        assertTrue(longObjectName.endsWith(suffix));
    }

    @Test
    void backslashTraversalIsRejected() throws IOException {
        String tenantId = IdUtils.create();
        String otherTenantId = IdUtils.create();
        URI secret = URI.create("/" + IdUtils.create() + "/secret.txt");
        storageInterface.put(otherTenantId, null, secret, new ByteArrayInputStream("secret".getBytes()));

        URI traversal = URI.create("kestra:///ns/flow/executions/exec/%5C..%5C..%5C..%5C..%5C..%5C" + otherTenantId + secret.getPath().replace("/", "%5C"));

        assertThrows(IllegalArgumentException.class, () -> storageInterface.get(tenantId, null, traversal));
        assertThrows(IllegalArgumentException.class, () -> storageInterface.exists(tenantId, null, traversal));
        assertThrows(IllegalArgumentException.class, () -> storageInterface.getAttributes(tenantId, null, traversal));
        assertThrows(IllegalArgumentException.class, () -> storageInterface.delete(tenantId, null, traversal));
        assertThrows(IllegalArgumentException.class, () -> storageInterface.list(tenantId, null, URI.create("kestra:///ns%5C..%5C..")));
        assertTrue(storageInterface.exists(otherTenantId, null, secret));
    }

    @Test
    void resolvedPathMustStayUnderBasePath(@TempDir Path tempDir) throws IOException {
        Path base = Files.createDirectories(tempDir.resolve("storage"));
        LocalStorage storage = new LocalStorage() {
            @Override
            public void parentTraversalGuard(URI uri) {
                // simulate a guard bypass to check the containment check on the resolved path
            }
        };
        storage.setBasePath(base);

        assertThrows(IllegalArgumentException.class, () -> storage.getLocalPath("main", URI.create("kestra:///ns/../../outside.txt")));
        assertThrows(IllegalArgumentException.class, () -> storage.getInstancePath(URI.create("kestra:///ns/../../outside.txt")));
        assertTrue(storage.getLocalPath("main", URI.create("kestra:///ns/./file.txt")).toAbsolutePath().normalize().startsWith(base.resolve("main")));
    }
}
