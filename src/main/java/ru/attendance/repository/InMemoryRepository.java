package ru.attendance.repository;

import ru.attendance.model.Entity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Реализация репозитория, хранящая сущности в оперативной памяти.
 * Сохранение на диск выполняет отдельный класс {@link ru.attendance.storage.CsvStorage}.
 */
public class InMemoryRepository<T extends Entity> implements Repository<T> {

    private final Map<Long, T> items = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items.values());
    }

    @Override
    public Optional<T> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<T> findBy(Predicate<T> condition) {
        return items.values().stream().filter(condition).collect(Collectors.toList());
    }

    @Override
    public T save(T entity) {
        if (entity.isNew()) {
            entity.setId(nextId++);
        } else if (entity.getId() >= nextId) {
            nextId = entity.getId() + 1;
        }
        items.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public boolean delete(long id) {
        return items.remove(id) != null;
    }

    @Override
    public int deleteBy(Predicate<T> condition) {
        List<Long> ids = items.values().stream()
                .filter(condition)
                .map(Entity::getId)
                .collect(Collectors.toList());
        ids.forEach(items::remove);
        return ids.size();
    }

    @Override
    public int count() {
        return items.size();
    }

    @Override
    public void clear() {
        items.clear();
        nextId = 1;
    }
}
