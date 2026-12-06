package com.lab.controller;

import com.lab.util.paging.Page;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.util.function.BiFunction;

/**
 * Shows the elements of a table one page at a time, with a "Page x of y" label
 * and previous / next buttons that are disabled at the first and at the last page
 *
 * @param <T> the type of the elements in the table
 */
public class TablePaginator<T> {
    private final ObservableList<T> elementsOnPage = FXCollections.observableArrayList();
    private final Label pageLabel;
    private final Button previousButton;
    private final Button nextButton;
    private final int pageSize;
    private final BiFunction<Integer, Integer, Page<T>> loadPage;
    private int pageNumber;
    private int totalPages;

    public TablePaginator(TableView<T> table, Label pageLabel, Button previousButton, Button nextButton, int pageSize, BiFunction<Integer, Integer, Page<T>> loadPage) {
        this.pageLabel = pageLabel;
        this.previousButton = previousButton;
        this.nextButton = nextButton;
        this.pageSize = pageSize;
        this.loadPage = loadPage;
        table.setItems(elementsOnPage);
        previousButton.setOnAction(event -> goToPage(pageNumber - 1));
        nextButton.setOnAction(event -> goToPage(pageNumber + 1));
    }

    /**
     * Loads the current page again, for example after the data changed.
     * If the current page no longer exists, the last existing page is shown.
     *
     * @throws com.lab.exceptions.RepositoryException if the storage cannot be accessed
     */
    public void reload() {
        Page<T> page = loadPage.apply(pageNumber, pageSize);
        totalPages = Math.max(1, (page.totalNumberOfElements() + pageSize - 1) / pageSize);
        if (pageNumber >= totalPages) {
            pageNumber = totalPages - 1;
            page = loadPage.apply(pageNumber, pageSize);
        }
        elementsOnPage.clear();
        page.elementsOnPage().forEach(elementsOnPage::add);
        pageLabel.setText("Page " + (pageNumber + 1) + "/" + totalPages);
        previousButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber == totalPages - 1);
    }

    private void goToPage(int newPageNumber) {
        if (newPageNumber >= 0 && newPageNumber < totalPages) {
            pageNumber = newPageNumber;
            reload();
        }
    }
}
