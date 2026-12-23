package com.inventory.assistant.model;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record TaskLookup(List<Task> tasks) {

    public Map<String, List<Task>> groupByProduct() {
        return tasks.stream()
                .sorted(Comparator.comparingInt(t -> t.getType().getPriority()))
                .collect(Collectors.groupingBy(
                        t -> t.getProduct() == null ? "UNKNOWN" : t.getProduct().toLowerCase(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
    }
}
