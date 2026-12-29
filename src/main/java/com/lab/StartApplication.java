package com.lab;

import com.lab.controller.LoginController;
import com.lab.controller.MessageAlert;
import com.lab.controller.UserController;
import com.lab.controller.Views;
import com.lab.domain.Friendship;
import com.lab.domain.FriendshipRequest;
import com.lab.domain.Tuple;
import com.lab.domain.User;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ValidationException;
import com.lab.repository.MessageRepository;
import com.lab.repository.PagingRepository;
import com.lab.repository.Repository;
import com.lab.repository.factory.RepositoryFactory;
import com.lab.service.*;
import com.lab.validator.FriendshipRequestValidator;
import com.lab.validator.FriendshipValidator;
import com.lab.validator.UserValidator;
import com.lab.validator.Validator;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The JavaFX application: builds the services and shows the main window of the social network.
 */
public class StartApplication extends Application {
    private static final String CONFIG_FILE = "config.properties";
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    /**
     * Called by JavaFX after it starts; builds the services and shows the main window.
     * If the application cannot start, the reason is shown in an error window
     *
     * @param primaryStage the main window, created by JavaFX
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            RepositoryFactory repositoryFactory = RepositoryFactory.getInstance(CONFIG_FILE);
            showMainWindow(primaryStage, repositoryFactory);
        } catch (IllegalArgumentException | RepositoryException | IOException e) {
            MessageAlert.showErrorMessage(null, "The application cannot start", e.getMessage());
            Platform.exit();
        }


    }

    @Override
    public void stop() throws Exception {
        executor.shutdown();
    }

    private void showMainWindow(Stage stage, RepositoryFactory repositoryFactory) throws IOException {
        //Validator
        Validator<User> userValidator = new UserValidator()
                .andThen(user -> {
                    if (user.getFirstName().length() > 50 || user.getLastName().length() > 50)
                        throw new ValidationException("Names must have at most 50 characters");
                });
        Validator<FriendshipRequest> requestValidator = new FriendshipRequestValidator();

        //Repositories
        PagingRepository<Long, User> userRepository = repositoryFactory.createUserRepository(userValidator);
        Repository<Tuple<Long, Long>, Friendship> friendshipRepository = repositoryFactory.createFriendshipRepository(new FriendshipValidator());
        Repository<Long, FriendshipRequest> friendshipRequestRepository = repositoryFactory.createFriendshipRequestRepository(requestValidator);
        MessageRepository messageRepository = repositoryFactory.createMessageRepository();

        //Services
        UserService userService = new UserService(userRepository);
        FriendshipService friendshipService = new FriendshipService(friendshipRepository);
        NetworkService networkService = new NetworkService(friendshipService, userService);
        FriendshipRequestService requestService = new FriendshipRequestService(friendshipRequestRepository, friendshipService, userService);
        ReportService reportService = new ReportService(friendshipService, userService, requestService);
        MessageService messageService = new MessageService(messageRepository,userService,friendshipService,executor);

        FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource(Views.LOGIN));
        stage.setScene(new Scene(loader.load()));
        LoginController loginController = loader.getController();
        loginController.setServices(userService, networkService, friendshipService, requestService, reportService,messageService, repositoryFactory.getPageSize());
        stage.setTitle("Login");
        stage.show();
    }
}
