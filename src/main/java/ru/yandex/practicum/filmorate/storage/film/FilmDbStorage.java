package ru.yandex.practicum.filmorate.storage.film;

import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.BaseRepository;
import ru.yandex.practicum.filmorate.storage.mapper.GenreRowMapper;

import java.sql.Date;
import java.util.*;

@Repository
@Primary
public class FilmDbStorage extends BaseRepository<Film> implements FilmStorage {

    private static final String FIND_ALL_QUERY = """
            SELECT f.*, m.name AS mpa_name
            FROM films AS f
            LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.id
            """;

    private static final String FIND_BY_ID_QUERY = """
            SELECT f.*, m.name AS mpa_name
            FROM films AS f
            LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.id
            WHERE f.id = ?
            """;

    private static final String INSERT_QUERY = """
            INSERT INTO films (name, description, release_date, duration, mpa_id)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_QUERY = """
            UPDATE films
            SET name = ?, description = ?, release_date = ?, duration = ?, mpa_id = ?
            WHERE id = ?
            """;

    private static final String FIND_POPULAR_QUERY = """
            SELECT f.*, m.name AS mpa_name
            FROM films AS f
            LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.id
            LEFT JOIN film_likes AS fl ON f.id = fl.film_id
            GROUP BY f.id, m.name
            ORDER BY COUNT(fl.user_id) DESC
            LIMIT ?
            """;

    private final GenreRowMapper genreRowMapper;

    public FilmDbStorage(JdbcTemplate jdbc, RowMapper<Film> mapper, GenreRowMapper genreRowMapper) {
        super(jdbc, mapper);
        this.genreRowMapper = genreRowMapper;
    }

    @Override
    public Collection<Film> findAll() {
        List<Film> films = findMany(FIND_ALL_QUERY);
        films.forEach(this::loadFilmDetails);
        return films;
    }

    @Override
    public Film create(Film film) {
        Integer mpaId = (film.getMpa() != null) ? film.getMpa().getId() : null;
        long id = insert(
                INSERT_QUERY,
                film.getName(),
                film.getDescription(),
                Date.valueOf(film.getReleaseDate()),
                film.getDuration(),
                mpaId
        );
        film.setId(id);
        saveGenres(film);
        return findById(film.getId()).orElseThrow();

    }

    @Override
    public Film update(Film newFilm) {
        if (findById(newFilm.getId()).isEmpty()) {
            throw new NotFoundException("Фильм с id = " + newFilm.getId() + " не найден");
        }
        Integer mpaId = (newFilm.getMpa() != null) ? newFilm.getMpa().getId() : null;
        update(
                UPDATE_QUERY,
                newFilm.getName(),
                newFilm.getDescription(),
                Date.valueOf(newFilm.getReleaseDate()),
                newFilm.getDuration(),
                mpaId,
                newFilm.getId()
        );
        saveGenres(newFilm);
        return findById(newFilm.getId()).orElseThrow();

    }

    @Override
    public Optional<Film> findById(long id) {
        Optional<Film> filmOpt = findOne(FIND_BY_ID_QUERY, id);
        filmOpt.ifPresent(this::loadFilmDetails);
        return filmOpt;
    }

    @Override
    public List<Film> getPopular(int count) {
        List<Film> films = findMany(FIND_POPULAR_QUERY, count);
        films.forEach(this::loadFilmDetails);
        return films;
    }

    // Вспомогательные методы для работы с жанрами и лайками
    private void saveGenres(Film film) {
        jdbc.update("DELETE FROM film_genres WHERE film_id = ?", film.getId());
        if (film.getGenres() != null && !film.getGenres().isEmpty()) {
            String sql = "INSERT INTO film_genres (film_id, genre_id) VALUES (?, ?)";
            List<Object[]> batchArgs = film.getGenres().stream()
                    .map(Genre::getId)
                    .distinct()
                    .map(genreId -> new Object[]{film.getId(), genreId})
                    .toList();
            jdbc.batchUpdate(sql, batchArgs);
        }
    }

    private void loadFilmDetails(Film film) {
        String genresSql = """
                SELECT g.id, g.name
                FROM genres AS g
                INNER JOIN film_genres AS fg ON g.id = fg.genre_id
                WHERE fg.film_id = ?
                ORDER BY g.id
                """;
        List<Genre> genres = jdbc.query(genresSql, genreRowMapper, film.getId());
        film.setGenres(new LinkedHashSet<>(genres));

        String likesSql = "SELECT user_id FROM film_likes WHERE film_id = ?";
        List<Long> likes = jdbc.queryForList(likesSql, Long.class, film.getId());
        film.setLikes(new HashSet<>(likes));
    }

    @Override
    public void addLike(long filmId, long userId) {
        String sql = "MERGE INTO film_likes (film_id, user_id) KEY (film_id, user_id) VALUES (?, ?)";
        jdbc.update(sql, filmId, userId);
    }

    @Override
    public void removeLike(long filmId, long userId) {
        String sql = "DELETE FROM film_likes WHERE film_id = ? AND user_id = ?";
        jdbc.update(sql, filmId, userId);
    }

}
