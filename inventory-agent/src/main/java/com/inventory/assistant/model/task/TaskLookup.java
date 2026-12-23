package com.inventory.assistant.model.task;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record TaskLookup(List<? extends Task> tasks) {

    public Map<String, List<Task>> groupByProduct() {
        return tasks.stream()
                .sorted(Comparator.comparingInt(t -> t.getType().getPriority()))
                .collect(Collectors.groupingBy(
                        t -> (t.getProduct() == null || t.getProduct().isBlank())
                                ? "UNKNOWN"
                                : t.getProduct().trim().toLowerCase(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
    }
}
