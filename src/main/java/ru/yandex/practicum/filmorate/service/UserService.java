package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Service
public class UserService {
    private final UserStorage userStorage;

    public Collection<User> findAll() {
        return userStorage.findAll();
    }

    public User create(User user) {
        validate(user);
        return userStorage.create(user);
    }

    public User update(User newUser) {
        if (newUser.getId() == null) {
            throw new ValidationException("Id должен быть указан");
        }
        if (userStorage.findById(newUser.getId()).isEmpty()) {
            throw new NotFoundException("Пользователь с id = " + newUser.getId() + " не найден");
        }
        validate(newUser);
        return userStorage.update(newUser);
    }

    public void addFriendById(long id, long friendId) {

        if (id == friendId) {
            throw new ValidationException("Id должны быть различны");
        }

        User user = userStorage.findById(id).orElseThrow(() ->
                new NotFoundException("Пользователь с id = " + id + " не найден"));
        User friend = userStorage.findById(friendId).orElseThrow(() ->
                new NotFoundException("Пользователь с id = " + friendId + " не найден"));

        user.getFriends().add(friendId);
        friend.getFriends().add(id);
    }

    private void validate(User user) {
        if (user.getEmail() == null || user.getEmail().isBlank() || !user.getEmail().contains("@")) {
            throw new ValidationException("Некорректный формат email");
        }
        if (user.getLogin() == null || user.getLogin().isBlank() || user.getLogin().contains(" ")) {
            throw new ValidationException("Некорректный формат логина");
        }

        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }

        if (user.getBirthday() == null || user.getBirthday().isAfter(LocalDate.now())) {
            throw new ValidationException("Некорректная дата рождения");
        }
    }

    public User findById(long id) {
        return userStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id = " + id + " не найден"));
    }

    public void removeFriend(long id, long friendId) {

        User user = userStorage.findById(id).orElseThrow(() ->
                new NotFoundException("Пользователь с id = " + id + " не найден"));
        User friend = userStorage.findById(friendId).orElseThrow(() ->
                new NotFoundException("Пользователь с id = " + friendId + " не найден"));

        user.getFriends().remove(friendId);
        friend.getFriends().remove(id);
    }

    public List<User> getCommonFriends(long id, long otherId) {
        User user = findById(id);
        User otherUser = findById(otherId);

        return user.getFriends().stream()
                .filter(otherUser.getFriends()::contains)
                .map(this::findById)
                .toList();
    }

    public List<User> getFriends(long id) {
        User user = findById(id);

        return user.getFriends().stream()
                .map(this::findById)
                .toList();
    }
}
