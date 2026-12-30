# java-filmorate
Template repository for Filmorate project.
![Схема базы данных](diagram.png)

## Описание схемы и примеры SQL-запросов

База данных состоит из 7 таблиц:
* `films` и `users` — основные сущности (фильмы и пользователи).
* `mpa_ratings` и `genres` — справочники возрастных рейтингов и жанров.
* `film_genres` и `film_likes` — связующие таблицы для отношений «многие-ко-многим» (жанры фильмов и лайки пользователей).
* `friendships` — таблица связей дружбы между пользователями с булевым полем `status` (`FALSE` — заявка отправлена, `TRUE` — дружба подтверждена).

### Примеры основных запросов

**1. Получение списка всех фильмов с их возрастным рейтингом MPA:**
```sql
SELECT f.id,
       f.name,
       f.description,
       f.release_date,
       f.duration,
       m.id AS mpa_id,
       m.name AS mpa_name
FROM films AS f
LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.id;
```

**2. Получение топ-N самых популярных фильмов по количеству лайков:**
```sql
SELECT f.id,
       f.name,
       f.description,
       f.release_date,
       f.duration,
       m.name AS mpa_name,
       COUNT(fl.user_id) AS likes_count
FROM films AS f
LEFT JOIN mpa_ratings AS m ON f.mpa_id = m.id
LEFT JOIN film_likes AS fl ON f.id = fl.film_id
GROUP BY f.id, m.name
ORDER BY likes_count DESC
LIMIT 10;
```

**3. Получение жанров конкретного фильма:**
```sql
SELECT g.id,
       g.name
FROM genres AS g
INNER JOIN film_genres AS fg ON g.id = fg.genre_id
WHERE fg.film_id = 1;
```

**4. Получение списка всех друзей пользователя (с учётом статуса дружбы):**
```sql
SELECT u.id,
       u.email,
       u.login,
       u.name,
       u.birthday,
       fr.status
FROM users AS u
INNER JOIN friendships AS fr ON u.id = fr.friend_id
WHERE fr.user_id = 1;
```

**5. Получение списка общих друзей двух пользователей (например, с `id = 1` и `id = 2`):**
```sql
SELECT u.id,
       u.email,
       u.login,
       u.name,
       u.birthday
FROM users AS u
INNER JOIN friendships AS fr1 ON u.id = fr1.friend_id
INNER JOIN friendships AS fr2 ON u.id = fr2.friend_id
WHERE fr1.user_id = 1
  AND fr2.user_id = 2;
```

