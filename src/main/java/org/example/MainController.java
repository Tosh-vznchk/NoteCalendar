package org.example;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.util.Callback;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.exceptions.NoteNotFoundException;
import org.example.exceptions.StorageException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** Контроллер окна приложения. */
public class MainController {

    private static final Logger log = LogManager.getLogger(MainController.class);

    /** Интерактивный календарь. */
    @FXML private DatePicker datePicker;
    /** Строка для праздника. */
    @FXML private Label holidayLabel;
    /** Таблица заметок. */
    @FXML private TableView<Note> notesTable;
    /** Столбец номер. */
    @FXML private TableColumn<Note, Integer> numberColumn;
    /** Столбец id. */
    @FXML private TableColumn<Note, String> idColumn;
    /** Столбец текст. */
    @FXML private TableColumn<Note, String> textColumn;
    /** Столбец время создания. */
    @FXML private TableColumn<Note, LocalDateTime> timeColumn;

    /** Инструмент управления заметками. */
    private NoteManager noteManager;
    /** Инструмент получения информации о праздниках. */
    private WhatHoliday whatHoliday;
    /** Формат времени для обрезки наносекунд в интерфейсе. */
    private static final DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** Множество дат, на которые есть заметки (для подсветки) */
    private final Set<LocalDate> datesWithNotes = new HashSet<>();

    @FXML
    public void initialize() {
        boolean isCorrupted = false;

        try {
            noteManager = new NoteManager(new NoteStorage());
        } catch (StorageException e) {
            // Если файл поврежден - ошибка
            log.error("Файл заметок поврежден, запускаем с пустым списком", e);
            isCorrupted = true;

            // Создаем менеджер с новым пустым файлом notes_recovered.json
            // Поврежденный файл notes.json не трогаем
            noteManager = new NoteManager(new NoteStorage(java.nio.file.Path.of("notes_recovered.json")));
        }

        whatHoliday = new WhatHoliday();
        setupTableColumns();
        setupDatePickerHighlight();

        // По умолчанию сортировка по времени
        notesTable.getSortOrder().add(timeColumn);
        timeColumn.setSortType(TableColumn.SortType.ASCENDING);

        datePicker.valueProperty().addListener((obs,
                                                oldDate,
                                                newDate) -> onDateSelected(newDate));
        datePicker.setValue(LocalDate.now());
        updateDatesWithNotes();

        // Предупреждение, если файл поврежден
        if (isCorrupted) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Внимание");
            alert.setHeaderText("Файл заметок поврежден");
            alert.setContentText("Не удалось прочитать старый файл notes.json.\n" +
                    "Приложение запущено с пустым списком.\n" +
                    "Новые заметки будут сохраняться в notes_recovered.json.");
            alert.showAndWait();
        }
    }


    private void setupTableColumns() {
        // 1.Колонка "№"
        numberColumn.setCellValueFactory(cell -> new
                ReadOnlyObjectWrapper<>(cell.getValue().getNumber()));
        numberColumn.setStyle("-fx-alignment: CENTER;");

        // 2.Колонка "ID"
        idColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getId()));

        // 3.Колонка "Содержимое"
        textColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getText()));

        // По двойному нажатию на текст заметки, открывает его полностью в ноом окне
        notesTable.setRowFactory(tv -> {
            TableRow<Note> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    Note selected = row.getItem();
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Чтение заметки");
                    alert.setHeaderText("Заметка от " +
                            selected.getCreateDate().toLocalTime().format(timeFormat));
                    TextArea textArea = new TextArea(selected.getText());
                    textArea.setEditable(false);
                    textArea.setWrapText(true);
                    textArea.setPrefHeight(200);
                    alert.getDialogPane().setContent(textArea);
                    alert.showAndWait();
                }
            });
            return row;
        });

        // 4.Колонка "Время создания"
        timeColumn.setCellValueFactory(cell ->
                new ReadOnlyObjectWrapper<>(cell.getValue().getCreateDate()));

        // Подгон под заданный формат
        timeColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.format(timeFormat));
                }
            }
        });
    }

    /** Настройка подсветки дней, на которые есть заметки. */
    private void setupDatePickerHighlight() {
        final Callback<DatePicker, DateCell> dayCellFactory = new Callback<>() {
            @Override
            public DateCell call(final DatePicker datePicker) {
                return new DateCell() {
                    @Override
                    public void updateItem(LocalDate item, boolean empty) {
                        super.updateItem(item, empty);

                        // Сброс стиля
                        setStyle("");

                        if (empty || item == null) {
                            return;
                        }

                        // Если на дату есть заметка - красим ячейку в зеленый
                        if (datesWithNotes.contains(item)) {
                            setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 3px;");
                        }
                    }
                };
            }
        };
        datePicker.setDayCellFactory(dayCellFactory);
    }

    /** Обновляет список дат с заметками и перерисовывает календарь. */
    private void updateDatesWithNotes() {
        datesWithNotes.clear();
        List<Note> allNotes = noteManager.getAllNotes();
        datesWithNotes.addAll(allNotes.stream().map(Note::getDate).collect(Collectors.toSet()));

        setupDatePickerHighlight();
    }


    // Выбор дня
    private void onDateSelected(LocalDate date) {
        if (date == null) {
            notesTable.getItems().clear();
            holidayLabel.setText("");
            return;
        }

        // Загрузка заметок
        try {
            List<Note> notes = noteManager.getNotesByDate(date);
            notesTable.setItems(FXCollections.observableArrayList(notes));
            notesTable.refresh();
        } catch (Exception e) {
            log.error("Ошибка загрузки заметок", e);
            showError("Не удалось загрузить заметки", e.getMessage());
        }

        holidayLabel.setText("");
        holidayLabel.setStyle("");

        // Праздник узнается асинхронно, чтобы загрузка заметок не тормозила
        CompletableFuture.supplyAsync(() -> whatHoliday.getHolidayInfo(date))
                .thenAccept(result -> Platform.runLater(() -> {
                    if (result.isPresent()) {
                        String text = result.get();
                        if (text.startsWith("Ошибка")) {
                            holidayLabel.setText("⚠ " + text);
                            holidayLabel.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold;");
                        } else {
                            holidayLabel.setText("🎉 " + text + " 🎉");
                            holidayLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;");
                        }
                    }
                    // Если result пустой, никакой текст не выводится
                }));
    }


    // --- ОБРАБОТЧИКИ КНОПОК ---

    @FXML
    private void onAddNote() {
        LocalDate date = datePicker.getValue();
        if (date == null) return;

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Новая заметка");
        dialog.setHeaderText("Добавление заметки на " + date);
        dialog.setContentText("Текст:");

        dialog.showAndWait().ifPresent(text -> {
            try {
                noteManager.createNote(date, text);
                updateDatesWithNotes();
                onDateSelected(date);
            } catch (StorageException e) {
                showError("Ошибка сохранения", e.getMessage());
            }
        });
    }

    @FXML
    private void onEditNote() {
        Note selected = notesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Выберите заметку для изменения");
            return;
        }

        // Создание окна с двумя полями
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Изменение заметки");
        dialog.setHeaderText("Измените дату или текст заметки");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextArea contentField = new TextArea(selected.getText());
        contentField.setPrefRowCount(3);
        DatePicker dateField = new DatePicker(selected.getDate());
        dateField.setEditable(false);

        grid.add(new Label("Текст:"), 0, 0);
        grid.add(contentField, 1, 0);
        grid.add(new Label("Дата:"), 0, 1);
        grid.add(dateField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    boolean changed = false;

                    // Проверяем и обновляем дату
                    if (!dateField.getValue().equals(selected.getDate())) {
                        noteManager.updateNoteDate(selected.getId(), dateField.getValue());
                        changed = true;
                    }
                    // Проверяем и обновляем текст
                    if (!contentField.getText().equals(selected.getText())) {
                        noteManager.updateNoteText(selected.getId(), contentField.getText());
                        changed = true;
                    }

                    // Обновляем интерфейс только если что-то реально изменилось
                    if (changed) {
                        updateDatesWithNotes();
                        // Если дата изменилась, переключаемся на неё, иначе просто обновляем таблицу
                        if (!dateField.getValue().equals(datePicker.getValue())) {
                            datePicker.setValue(dateField.getValue());
                        } else {
                            onDateSelected(datePicker.getValue());
                        }
                    }
                } catch (NoteNotFoundException | StorageException e) {
                    showError("Ошибка обновления", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void onDeleteNote() {
        Note selected = notesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Выберите заметку для удаления");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Вы уверены, что хотите удалить эту заметку?",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Подтверждение удаления");
        alert.setHeaderText("Удаление заметки");

        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                noteManager.deleteNote(selected.getId());
                updateDatesWithNotes();
                onDateSelected(datePicker.getValue());
            } catch (NoteNotFoundException | StorageException e) {
                showError("Ошибка удаления", e.getMessage());
            }
        });
    }

    @FXML
    private void onClearDay() {
        LocalDate date = datePicker.getValue();
        if (date == null) return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить все заметки за " + date + "?",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Подтверждение удаления");
        alert.setHeaderText("Удаление заметок за день");
        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                noteManager.clearDay(date);
                updateDatesWithNotes();
                onDateSelected(date);
            } catch (StorageException e) {
                showError("Ошибка очистки", e.getMessage());
            }
        });
    }

    @FXML
    private void onClearAll() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить ВСЕ заметки из базы? Действие необратимо.",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Подтверждение удаления");
        alert.setHeaderText("Удаление всех заметок");
        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            try {
                noteManager.clearAll();
                updateDatesWithNotes();
                onDateSelected(datePicker.getValue());
            } catch (StorageException e) {
                showError("Ошибка очистки", e.getMessage());
            }
        });
    }

    // Вспомогательные окна-предупреждения

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Внимание");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String headerText, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(headerText);
        alert.setContentText(message);
        alert.showAndWait();
    }
}