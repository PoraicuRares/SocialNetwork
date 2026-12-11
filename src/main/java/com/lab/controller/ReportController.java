package com.lab.controller;

import com.lab.domain.User;
import com.lab.dto.*;
import com.lab.exceptions.RepositoryException;
import com.lab.exceptions.ValidationException;
import com.lab.service.ReportService;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controls the reports window of a user. Every report is computed when its button is pressed.
 */
public class ReportController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MM.yyyy");

    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private TableView<HistoryEvent> historyTable;
    @FXML
    private TableColumn<HistoryEvent, String> historyDateColumn;
    @FXML
    private TableColumn<HistoryEvent, String> historyTypeColumn;
    @FXML
    private TableColumn<HistoryEvent, String> historyUserColumn;
    @FXML
    private TableColumn<HistoryEvent, String> historyStatusColumn;

    @FXML
    private Spinner<Integer> topNSpinner;
    @FXML
    private TableView<UserStat> topUsersTable;
    @FXML
    private TableColumn<UserStat, String> topNameColumn;
    @FXML
    private TableColumn<UserStat, Long> topFriendsColumn;

    @FXML
    private Tab suggestionsTab;
    @FXML
    private TableView<FriendSuggestion> suggestionsTable;
    @FXML
    private TableColumn<FriendSuggestion, String> suggestionNameColumn;
    @FXML
    private TableColumn<FriendSuggestion, Long> suggestionFriendsColumn;

    @FXML
    private Tab statisticsTab;
    @FXML
    private PieChart statusChart;
    @FXML
    private BarChart<String, Number> monthChart;

    private ReportService reportService;
    private User currentUser;

    @FXML
    private void initialize() {
        historyDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().date().format(DATE_FORMAT)));
        historyTypeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().type().name()));
        historyUserColumn.setCellValueFactory(cell -> new SimpleStringProperty(nameof(cell.getValue().otherUser())));
        historyStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().status() == null ? "" : cell.getValue().status().name()));

        topNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(nameof(cell.getValue().user())));
        topFriendsColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().friendCount()).asObject());

        suggestionNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(nameof(cell.getValue().user())));
        suggestionFriendsColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().commonFriends()).asObject());

        suggestionsTab.setOnSelectionChanged(event -> {
            if (suggestionsTab.isSelected()) onShowSuggestions();
        });

        statisticsTab.setOnSelectionChanged(event -> {
            if (statisticsTab.isSelected()) onShowStatistics();
        });
    }

    /**
     * Gives the controller the service that computes the reports and the user they are computed for
     *
     * @param reportService the service that computes the reports
     * @param currentUser   the user whose reports are shown
     */
    public void setServices(ReportService reportService, User currentUser) {
        this.reportService = reportService;
        this.currentUser = currentUser;
    }

    @FXML
    private void onShowHistory() {
        try {
            DataRange range = new DataRange(fromDatePicker.getValue(), toDatePicker.getValue());
            List<HistoryEvent> events = reportService.history(currentUser.getId(), range);
            historyTable.getItems().setAll(events);
            if (events.isEmpty()) {
                MessageAlert.showMessage(getWindow(), "No events", "The user has no events in the given period");
            }
        } catch (ValidationException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(getWindow(), "Invalid period", e.getMessage());
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "Error", "The events cannot be loaded " + e.getMessage());
        }
    }

    @FXML
    private void onShowTopUsers() {
        int n = topNSpinner.getValue();
        try {
            List<UserStat> topUsers = reportService.getTopUsers(n);
            topUsersTable.getItems().setAll(topUsers);
            if (topUsers.isEmpty()) {
                MessageAlert.showMessage(getWindow(), "No users", "There are no users in the network");
            }
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "Error", "The users cannot be loaded " + e.getMessage());
        }
    }

    private void onShowSuggestions() {
        try {
            List<FriendSuggestion> suggestions = reportService.getFriendSuggestions(currentUser.getId());
            suggestionsTable.getItems().setAll(suggestions);
            if(suggestions.isEmpty()) {
                MessageAlert.showMessage(getWindow(), "No suggestions", "There are no friend suggestions for the user");
            }
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "Error", "The suggestions cannot be loaded " + e.getMessage());
        }
    }

    private void onShowStatistics() {
        try {
            List<StatusCount> statuses = reportService.requestByStatus(currentUser.getId());
            List<MonthCount> months = reportService.friendshipyByMonth(currentUser.getId());

            statusChart.setData(statuses.stream()
                    .filter(s -> s.count() > 0)
                    .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                    .collect(Collectors.toCollection(FXCollections::observableArrayList)));
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().setAll(months.stream()
                    .map(m -> new XYChart.Data<String, Number>(m.month().format(MONTH_FORMAT), m.count()))
                    .collect(Collectors.toList()));
            monthChart.getData().setAll(List.of(series));
            if (statuses.stream().allMatch(s -> s.count() == 0) && months.isEmpty()) {
                MessageAlert.showMessage(getWindow(), "No data", "The user has no requests or friendships");
            }
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(getWindow(), "Error", "The statistics cannot be loaded " + e.getMessage());
        }
    }

    private String nameof(User user) {
        return user == null ? "Unknown user" : user.getFirstName() + " " + user.getLastName();
    }

    private Window getWindow() {
        return historyTable.getScene() == null ? null : historyTable.getScene().getWindow();
    }
}
