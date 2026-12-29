CREATE TABLE users(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    first_name VARCHAR NOT NULL,
    last_name VARCHAR NOT NULL,
    birth_date DATE NOT NULL,
    email VARCHAR NOT NULL UNIQUE,
    username VARCHAR NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL
);

CREATE TABLE friendships(
    id1 BIGINT NOT NULL,
    id2 BIGINT NOT NULL,
    friends_from TIMESTAMP NOT NULL ,
    CONSTRAINT pk_friendships PRIMARY KEY (id1 ,id2),
    CONSTRAINT ck_friendships_order CHECK(id1 < id2),
    CONSTRAINT fk_friendships_user1 FOREIGN KEY(id1) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_friendships_user2 FOREIGN KEY(id2) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE friend_requests(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    from_id BIGINT NOT NULL ,
    to_id BIGINT NOT NULL,
    status VARCHAR(10) NOT NULL CHECK(status IN('PENDING' , 'APPROVED' , 'REJECTED')),
    date TIMESTAMP NOT NULL,
    CONSTRAINT fk_from_id_user1 FOREIGN KEY(from_id) REFERENCES users(id) ON DELETE CASCADE ,
    CONSTRAINT fk_to_id_user2 FOREIGN KEY(to_id) REFERENCES users(id) ON DELETE CASCADE ,
    CONSTRAINT ck_friend_requests_not_self CHECK(from_id <> to_id)
);

CREATE TABLE messages(
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY ,
    from_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    text VARCHAR NOT NULL,
    date TIMESTAMP NOT NULL,
    reply_to BIGINT REFERENCES messages(id) ON DELETE SET NULL
);

CREATE TABLE message_recipients(
    message_id BIGINT NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    to_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (message_id , to_id)
);
