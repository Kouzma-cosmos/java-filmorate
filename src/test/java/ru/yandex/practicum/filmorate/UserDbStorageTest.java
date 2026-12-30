package ru.yandex.practicum.filmorate;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({UserDbStorage.class, UserRowMapper.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class UserDbStorageTest {
    private final UserDbStorage userStorage;

    @Test
    void testCreateAndFindUserById() {
        User newUser = new User();
        newUser.setEmail("test@mail.ru");
        newUser.setLogin("testLogin");
        newUser.setName("Test Name");
        newUser.setBirthday(LocalDate.of(1995, 5, 15));

        User createdUser = userStorage.create(newUser);
        Optional<User> userOptional = userStorage.findById(createdUser.getId());

        assertThat(userOptional)
                .isPresent()
                .hasValueSatisfying(user -> {
                    assertThat(user.getId()).isEqualTo(createdUser.getId());
                    assertThat(user.getEmail()).isEqualTo("test@mail.ru");
                });
    }

    @Test
    void testAddAndRemoveFriend() {
        User user1 = createSampleUser("u1@mail.ru", "login1");
        User user2 = createSampleUser("u2@mail.ru", "login2");

        userStorage.addFriend(user1.getId(), user2.getId());
        assertThat(userStorage.getFriends(user1.getId()))
                .extracting(User::getId)
                .containsExactly(user2.getId());
        assertThat(userStorage.getFriends(user2.getId())).isEmpty();

        userStorage.removeFriend(user1.getId(), user2.getId());
        assertThat(userStorage.getFriends(user1.getId())).isEmpty();
    }

    private User createSampleUser(String email, String login) {
        User user = new User();
        user.setEmail(email);
        user.setLogin(login);
        user.setName("Name");
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return userStorage.create(user);
    }
}

