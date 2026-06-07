package com.menko.building.domain.valueobject;

public record PageRequest(int page, int size, String sortBy, String sortDirection) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE    = 100;

    public PageRequest {
        if (page < 0)                      throw new IllegalArgumentException("La page doit être >= 0");
        if (size < 1 || size > MAX_SIZE)   throw new IllegalArgumentException("La taille doit être entre 1 et " + MAX_SIZE);
    }

    public static PageRequest of(int page, int size) {
        return new PageRequest(page, size, "createdAt", "DESC");
    }

    public static PageRequest ofDefault() {
        return new PageRequest(0, DEFAULT_SIZE, "createdAt", "DESC");
    }
}
