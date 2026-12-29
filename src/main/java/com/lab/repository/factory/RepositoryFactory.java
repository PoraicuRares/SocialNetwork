package com.lab.repository.factory;

import com.lab.domain.Friendship;
import com.lab.domain.FriendshipRequest;
import com.lab.domain.Tuple;
import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.repository.*;
import com.lab.repository.db.FriendshipDBRepository;
import com.lab.repository.db.FriendshipRequestDBRepository;
import com.lab.repository.db.MessageDBRepository;
import com.lab.repository.db.UserDBRepository;
import com.lab.repository.file.FileRepository;
import com.lab.repository.file.LineConverters;
import com.lab.validator.Validator;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;

/**
 * Factory class responsible for instantiating repository implementations
 * based on the configuration file settings.
 */
public class RepositoryFactory {
    private static RepositoryFactory instance = null;

    private final Properties properties;
    private final RepositoryType repositoryType;

    private final Map<RepositoryType, Function<Validator<User>, PagingRepository<Long, User>>> userRepositoryCreators;
    private final Map<RepositoryType, Function<Validator<Friendship>, Repository<Tuple<Long, Long>, Friendship>>> friendshipRepositoryCreators;
    private final Map<RepositoryType, Function<Validator<FriendshipRequest>, Repository<Long, FriendshipRequest>>> friendshipRequestRepositoryCreators;

    private RepositoryFactory(String configFile) {
        properties = loadProperties(configFile);
        repositoryType = readRepositoryType();
        userRepositoryCreators = buildUserRepositoryCreators();
        friendshipRepositoryCreators = buildFriendshipRepositoryCreators();
        friendshipRequestRepositoryCreators = buildFriendshipRequestRepositoryCreators();
    }

    /**
     * Returns the Singleton RepositoryFactory instance
     *
     * @param configFile configuration file name
     * @return the instance of RepositoryFactory
     */
    public static RepositoryFactory getInstance(String configFile) {
        if (instance == null)
            instance = new RepositoryFactory(configFile);
        return instance;
    }

    private Properties loadProperties(String resource) {
        Properties prop = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new RepositoryException("Config file not found in resources: " + resource);
            }
            prop.load(in);
        } catch (IOException e) {
            throw new RepositoryException("Error while reading the config file", e);
        }
        return prop;
    }

    private String getRequiredProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new IllegalArgumentException("The required property '" + key + "' is missing");
        }
        return value;
    }

    private RepositoryType readRepositoryType() {
        String value = properties.getProperty("repository.type");
        if (value == null) {
            throw new IllegalArgumentException("The key repository.type is missing from the properties file");
        }
        return RepositoryType.valueOf(value.trim().toUpperCase());
    }

    private Map<RepositoryType, Function<Validator<User>, PagingRepository<Long, User>>> buildUserRepositoryCreators() {
        return Map.of(
                RepositoryType.MEMORY, validator -> new InMemoryRepository<>(
                        validator,
                        IdGenerators::nextLong
                ),
                RepositoryType.FILE, validator -> new FileRepository<>(validator,
                        IdGenerators::nextLong,
                        getRequiredProperty("repository.file.users"),
                        LineConverters::parseUser, LineConverters::formatUser),
                RepositoryType.DATABASE, validator -> new UserDBRepository(validator,
                        getRequiredProperty("db.url"), getRequiredProperty("db.user"), getRequiredProperty("db.password"))

        );
    }

    private Map<RepositoryType, Function<Validator<Friendship>, Repository<Tuple<Long, Long>, Friendship>>> buildFriendshipRepositoryCreators() {
        return Map.of(
                RepositoryType.MEMORY, InMemoryRepository::new,
                RepositoryType.FILE, validator -> new FileRepository<>(validator,
                        getRequiredProperty("repository.file.friendships"),
                        LineConverters::parseFriendship, LineConverters::formatFriendship),
                RepositoryType.DATABASE, validator -> new FriendshipDBRepository(validator,
                        getRequiredProperty("db.url"), getRequiredProperty("db.user"), getRequiredProperty("db.password"))
        );
    }

    private Map<RepositoryType, Function<Validator<FriendshipRequest>, Repository<Long, FriendshipRequest>>> buildFriendshipRequestRepositoryCreators() {
        return Map.of(
                RepositoryType.DATABASE, validator -> new FriendshipRequestDBRepository(validator,
                        getRequiredProperty("db.url"), getRequiredProperty("db.user"), getRequiredProperty("db.password"))
        );
    }

    private <E, R> R create(
            Map<RepositoryType, Function<Validator<E>, R>> creators,
            Validator<E> validator) {
        return Optional.ofNullable(creators.get(repositoryType))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Unknown repository type provided"));
    }

    /**
     * Creates a user repository based on the configured persistence type.
     *
     * @param validator the validator used for user entities
     * @return a concrete implementation of {@link Repository} for users
     * @throws RepositoryException if the repository type is unknown or configuration fails
     */
    public PagingRepository<Long, User> createUserRepository(Validator<User> validator) {
        return create(userRepositoryCreators, validator);
    }

    /**
     * Creates a friendship repository based on the configured persistence type.
     *
     * @param validator the validator used for friendship entities
     * @return a concrete implementation of {@link Repository} for friendships
     * @throws RepositoryException if the repository type is unknown or configuration fails
     */
    public Repository<Tuple<Long, Long>, Friendship> createFriendshipRepository(Validator<Friendship> validator) {
        return create(friendshipRepositoryCreators, validator);
    }

    public Repository<Long, FriendshipRequest> createFriendshipRequestRepository(Validator<FriendshipRequest> validator) {
        return create(friendshipRequestRepositoryCreators, validator);
    }

    public int getPageSize() {
        int value = Integer.parseInt(getRequiredProperty("page.size").trim());
        if (value <= 0) {
            throw new IllegalArgumentException("page.size must be a positive number");
        }
        return value;
    }

    /**
     * Creates the message repository. Messages are kept only in the database.
     * @return the message repository
     * @throws RepositoryException if the configured storage is not DATABASE
     */
    public MessageRepository createMessageRepository(){
        if(repositoryType != RepositoryType.DATABASE){
            throw new RepositoryException("MessageRepository require database repository type");
        }
        return new MessageDBRepository(
                getRequiredProperty("db.url"),
                getRequiredProperty("db.user"),
                getRequiredProperty("db.password")
        );
    }

}
