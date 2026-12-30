package ru.yandex.practicum.filmorate.storage.user;

import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.BaseRepository;

import java.sql.Date;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@Primary
public class UserDbStorage extends BaseRepository<User> implements UserStorage {

    private static final String FIND_ALL_QUERY = "SELECT * FROM users";
    private static final String FIND_BY_ID_QUERY = "SELECT * FROM users WHERE id = ?";

    private static final String INSERT_QUERY = """
            INSERT INTO users (email, login, name, birthday)
            VALUES (?, ?, ?, ?)
            """;

    private static final String UPDATE_QUERY = """
            UPDATE users
            SET email = ?, login = ?, name = ?, birthday = ?
            WHERE id = ?
            """;

    private static final String GET_FRIENDS_QUERY = """
            SELECT u.*
            FROM users AS u
            INNER JOIN friendships AS f ON u.id = f.friend_id
            WHERE f.user_id = ?
            """;

    private static final String GET_COMMON_FRIENDS_QUERY = """
            SELECT u.*
            FROM users AS u
            INNER JOIN friendships AS f1 ON u.id = f1.friend_id
            INNER JOIN friendships AS f2 ON u.id = f2.friend_id
            WHERE f1.user_id = ? AND f2.user_id = ?
            """;

    public UserDbStorage(JdbcTemplate jdbc, RowMapper<User> mapper) {
        super(jdbc, mapper);
    }

    @Override
    public Collection<User> findAll() {
        return findMany(FIND_ALL_QUERY);
    }

    @Override
    public User create(User user) {
        long id = insert(
                INSERT_QUERY,
                user.getEmail(),
                user.getLogin(),
                user.getName(),
                Date.valueOf(user.getBirthday())
        );
        user.setId(id);
        return user;
    }

    @Override
    public User update(User newUser) {
        if (findById(newUser.getId()).isEmpty()) {
            throw new NotFoundException("Пользователь с id = " + newUser.getId() + " не найден");
        }
        update(
                UPDATE_QUERY,
                newUser.getEmail(),
                newUser.getLogin(),
                newUser.getName(),
                Date.valueOf(newUser.getBirthday()),
                newUser.getId()
        );
        return newUser;
    }

    @Override
    public Optional<User> findById(long id) {
        return findOne(FIND_BY_ID_QUERY, id);
    }

    @Override
    public void addFriend(long userId, long friendId) {
        // Проверяем, отправлял ли второй пользователь заявку ранее
        String checkSql = "SELECT COUNT(*) FROM friendships WHERE user_id = ? AND friend_id = ?";
        Integer count = jdbc.queryForObject(checkSql, Integer.class, friendId, userId);
        boolean isConfirmed = count != null && count > 0;

        // Добавляем или обновляем заявку от userId к friendId
        String mergeSql = "MERGE INTO friendships (user_id, friend_id, status) KEY (user_id, friend_id) VALUES (?, ?, ?)";
        jdbc.update(mergeSql, userId, friendId, isConfirmed);

        // Если заявка взаимная, подтверждаем статус и у второго пользователя
        if (isConfirmed) {
            jdbc.update("UPDATE friendships SET status = TRUE WHERE user_id = ? AND friend_id = ?", friendId, userId);
        }
    }

    @Override
    public void removeFriend(long userId, long friendId) {
        jdbc.update("DELETE FROM friendships WHERE user_id = ? AND friend_id = ?", userId, friendId);
        jdbc.update("UPDATE friendships SET status = FALSE WHERE user_id = ? AND friend_id = ?", friendId, userId);
    }

    @Override
    public List<User> getFriends(long userId) {
        return findMany(GET_FRIENDS_QUERY, userId);
    }

    @Override
    public List<User> getCommonFriends(long userId, long otherId) {
        return findMany(GET_COMMON_FRIENDS_QUERY, userId, otherId);
    }
}
