package ru.attendance.repository;

import ru.attendance.model.Entity;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Обобщённый интерфейс хранилища сущностей (паттерн «Репозиторий»).
 *
 * @param <T> тип сущности
 */
public interface Repository<T extends Entity> {

    List<T> findAll();

    Optional<T> findById(long id);

    List<T> findBy(Predicate<T> condition);

    /**
     * Сохраняет сущность. Если у сущности нет идентификатора,
     * он назначается автоматически.
     */
    T save(T entity);

    boolean delete(long id);

    /** Удаляет все сущности, удовлетворяющие условию; возвращает их количество. */
    int deleteBy(Predicate<T> condition);

    int count();

    void clear();
}
