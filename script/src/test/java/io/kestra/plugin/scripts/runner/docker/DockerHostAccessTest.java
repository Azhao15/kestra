package io.kestra.plugin.scripts.runner.docker;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import io.kestra.core.runners.RunContext;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DockerHostAccessTest {
    private static RunContext runContextWithPluginConfiguration(Map<String, Object> configuration) {
        RunContext runContext = Mockito.mock(RunContext.class);
        Mockito.when(runContext.pluginConfiguration(Mockito.anyString()))
            .thenAnswer(invocation -> Optional.ofNullable(configuration.get(invocation.<String> getArgument(0))));
        return runContext;
    }

    @Test
    void shouldRejectPrivilegedWithoutPluginConfiguration() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of());

        assertThatThrownBy(() -> Docker.checkHostAccessAllowed(runContext, true, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("privileged-enabled");
    }

    @Test
    void shouldRejectPrivilegedWhenPluginConfigurationIsFalse() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of("privileged-enabled", false));

        assertThatThrownBy(() -> Docker.checkHostAccessAllowed(runContext, true, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("privileged-enabled");
    }

    @Test
    void shouldAllowPrivilegedWhenEnabledInPluginConfiguration() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of("privileged-enabled", true));

        assertThatCode(() -> Docker.checkHostAccessAllowed(runContext, true, null)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectHostNetworkWithoutPluginConfiguration() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of());

        assertThatThrownBy(() -> Docker.checkHostAccessAllowed(runContext, null, "host"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("host-network-enabled");
        assertThatThrownBy(() -> Docker.checkHostAccessAllowed(runContext, null, " HOST "))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("host-network-enabled");
    }

    @Test
    void shouldAllowHostNetworkWhenEnabledInPluginConfiguration() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of("host-network-enabled", true));

        assertThatCode(() -> Docker.checkHostAccessAllowed(runContext, null, "host")).doesNotThrowAnyException();
    }

    @Test
    void shouldAllowUnprivilegedAndNonHostNetworkByDefault() {
        RunContext runContext = runContextWithPluginConfiguration(Map.of());

        assertThatCode(() -> Docker.checkHostAccessAllowed(runContext, false, "bridge")).doesNotThrowAnyException();
        assertThatCode(() -> Docker.checkHostAccessAllowed(runContext, null, "none")).doesNotThrowAnyException();
        assertThatCode(() -> Docker.checkHostAccessAllowed(runContext, null, null)).doesNotThrowAnyException();
    }
}
