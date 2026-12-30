package ru.yandex.practicum.filmorate.storage.film;


import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.Film;


import java.util.*;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {

    private final Map<Long, Film> films = new HashMap<>();

    @Override
    public Collection<Film> findAll() {
        return films.values();
    }

    @Override
    public Film create(Film film) {
        film.setId(getNextId());
        films.put(film.getId(), film);
        log.info("Добавлен фильм: {}", film);
        return film;
    }

    @Override
    public Film update(Film newFilm) {
        films.put(newFilm.getId(), newFilm);
        log.info("Обновлен фильм: {}", newFilm);
        return newFilm;
    }

    @Override
    public Optional<Film> findById(long id) {
       return Optional.ofNullable(films.get(id));
    }

    @Override
    public List<Film> getPopular(int count) {
        return findAll().stream()
                .sorted((f1, f2) -> Integer.compare(f2.getLikes().size(),
                f1.getLikes().size()))
                .limit(count)
                .toList();
    }

    private long getNextId() {
        long currentMaxId = films.keySet()
                .stream()
                .mapToLong(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }

    @Override
    public void addLike(long filmId, long userId) {
    }

    @Override
    public void removeLike(long filmId, long userId) {
    }


}
