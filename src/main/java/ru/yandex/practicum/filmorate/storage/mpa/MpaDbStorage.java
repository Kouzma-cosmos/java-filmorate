package ru.yandex.practicum.filmorate.storage.mpa;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.storage.mapper.MpaRowMapper;

import java.util.Collection;
import java.util.Optional;

@Repository
public class MpaDbStorage implements MpaStorage {
    private static final String FIND_ALL_QUERY = """
            SELECT *
            FROM mpa_ratings
            ORDER BY id
            """;

    private static final String FIND_BY_ID_QUERY = """
            SELECT *
            FROM mpa_ratings
            WHERE id = ?
            """;

    private final JdbcTemplate jdbc;
    private final MpaRowMapper mpaRowMapper;

    public MpaDbStorage(JdbcTemplate jdbc, MpaRowMapper mpaRowMapper) {
        this.jdbc = jdbc;
        this.mpaRowMapper = mpaRowMapper;
    }

    @Override
    public Collection<Mpa> findAll() {
        return jdbc.query(FIND_ALL_QUERY, mpaRowMapper);
    }

    @Override
    public Optional<Mpa> findById(long id) {
        try {
            Mpa result = jdbc.queryForObject(FIND_BY_ID_QUERY, mpaRowMapper, id);
            return Optional.ofNullable(result);
        } catch (EmptyResultDataAccessException ignored) {
            return Optional.empty();
        }
    }

}
