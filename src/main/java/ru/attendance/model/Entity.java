package ru.attendance.model;

/**
 * Базовый класс всех сущностей системы.
 * Каждая сущность имеет уникальный числовой идентификатор.
 * Идентификатор 0 означает, что сущность ещё не сохранена в хранилище.
 */
public abstract class Entity {

    protected long id;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public boolean isNew() {
        return id == 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Entity other = (Entity) o;
        return id != 0 && id == other.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
