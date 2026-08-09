package com.agentguard.toolgateway.adapters;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ToolAdapterRegistry {

    private final Map<String, DownstreamToolAdapter> adapterMap;

    public ToolAdapterRegistry(List<DownstreamToolAdapter> adapters) {
        this.adapterMap = adapters.stream()
                .collect(Collectors.toMap(
                        adapter -> adapter.getToolId().toLowerCase(),
                        Function.identity(),
                        (existing, replacement) -> existing
                ));
    }

    public Optional<DownstreamToolAdapter> getAdapter(String toolId) {
        if (toolId == null) return Optional.empty();
        return Optional.ofNullable(adapterMap.get(toolId.toLowerCase()));
    }
}
