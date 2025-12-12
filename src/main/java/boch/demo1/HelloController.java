package boch.demo1;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Callback;

// Явно указываем классы из Apache POI
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class HelloController {

    @FXML
    private TextField descriptionField;

    @FXML
    private TextField amountField;

    @FXML
    private DatePicker datePicker;

    @FXML
    private ComboBox<ExpenseCategory> categoryComboBox;

    @FXML
    private Button addButton;

    @FXML
    private TableView<Expense> expenseTable;

    @FXML
    private TableColumn<Expense, String> dateColumn;

    @FXML
    private TableColumn<Expense, String> categoryColumn;

    @FXML
    private TableColumn<Expense, String> descriptionColumn;

    @FXML
    private TableColumn<Expense, String> amountColumn;

    @FXML
    private TableColumn<Expense, Void> actionColumn;

    @FXML
    private Label totalLabel;

    @FXML
    private Button statisticsButton;

    @FXML
    private Button exportButton;

    @FXML
    private ComboBox<String> filterCategoryComboBox;

    @FXML
    private DatePicker filterDatePicker;

    @FXML
    private Button filterButton;

    @FXML
    private Button resetFilterButton;

    private ObservableList<Expense> expenses = FXCollections.observableArrayList();
    private ObservableList<Expense> filteredExpenses = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Устанавливаем текущую дату по умолчанию
        datePicker.setValue(LocalDate.now());

        // Заполняем ComboBox категориями
        categoryComboBox.setItems(FXCollections.observableArrayList(ExpenseCategory.values()));
        categoryComboBox.setValue(ExpenseCategory.ПРОЧЕЕ);

        // Заполняем фильтр категорий
        List<String> filterCategories = new ArrayList<>();
        filterCategories.add("Все категории");
        for (ExpenseCategory cat : ExpenseCategory.values()) {
            filterCategories.add(cat.getDisplayName());
        }
        filterCategoryComboBox.setItems(FXCollections.observableArrayList(filterCategories));
        filterCategoryComboBox.setValue("Все категории");

        // Настраиваем колонки таблицы
        dateColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getDate().toString())
        );

        categoryColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getCategory())
        );

        descriptionColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getDescription())
        );

        amountColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(String.format("%.2f ₽", cellData.getValue().getAmount()))
        );

        // Настраиваем колонку с кнопкой удаления
        actionColumn.setCellFactory(new Callback<TableColumn<Expense, Void>, TableCell<Expense, Void>>() {
            @Override
            public TableCell<Expense, Void> call(TableColumn<Expense, Void> param) {
                return new TableCell<Expense, Void>() {
                    private final Button deleteButton = new Button("Удалить");

                    {
                        deleteButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white;");
                        deleteButton.setOnAction(event -> {
                            Expense expense = getTableView().getItems().get(getIndex());
                            handleDeleteExpense(expense);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            setGraphic(deleteButton);
                        }
                    }
                };
            }
        });

        // Связываем таблицу с данными
        filteredExpenses.addAll(expenses);
        expenseTable.setItems(filteredExpenses);
    }

    @FXML
    private void handleAddExpense() {
        String description = descriptionField.getText().trim();
        String amountText = amountField.getText().trim();
        LocalDate date = datePicker.getValue();
        ExpenseCategory category = categoryComboBox.getValue();

        // Валидация
        if (description.isEmpty() || amountText.isEmpty()) {
            showAlert("Ошибка", "Заполните все поля!");
            return;
        }

        if (date == null) {
            showAlert("Ошибка", "Выберите дату!");
            return;
        }

        if (category == null) {
            showAlert("Ошибка", "Выберите категорию!");
            return;
        }

        try {
            double amount = Double.parseDouble(amountText);

            if (amount <= 0) {
                showAlert("Ошибка", "Сумма должна быть больше нуля!");
                return;
            }

            // Создаём и добавляем трату
            Expense expense = new Expense(description, amount, date, category.getDisplayName());
            expenses.add(expense);

            // Очищаем поля
            descriptionField.clear();
            amountField.clear();
            datePicker.setValue(LocalDate.now());
            categoryComboBox.setValue(ExpenseCategory.ПРОЧЕЕ);

            // Обновляем фильтрованный список
            applyFilter();

            // Обновляем итоговую сумму
            updateTotal();

        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Введите корректную сумму!");
        }
    }

    private void handleDeleteExpense(Expense expense) {
        expenses.remove(expense);
        applyFilter();
        updateTotal();
    }

    @FXML
    private void handleFilter() {
        applyFilter();
        updateTotal();
    }

    @FXML
    private void handleResetFilter() {
        filterCategoryComboBox.setValue("Все категории");
        filterDatePicker.setValue(null);
        applyFilter();
        updateTotal();
    }

    private void applyFilter() {
        String selectedCategory = filterCategoryComboBox.getValue();
        LocalDate selectedDate = filterDatePicker.getValue();

        filteredExpenses.clear();

        List<Expense> filtered = expenses.stream()
                .filter(expense -> {
                    boolean categoryMatch = selectedCategory.equals("Все категории") ||
                            expense.getCategory().equals(selectedCategory);
                    boolean dateMatch = selectedDate == null ||
                            expense.getDate().equals(selectedDate);
                    return categoryMatch && dateMatch;
                })
                .collect(Collectors.toList());

        filteredExpenses.addAll(filtered);
    }

    private void updateTotal() {
        double total = filteredExpenses.stream()
                .mapToDouble(Expense::getAmount)
                .sum();
        totalLabel.setText(String.format("%.2f ₽", total));
    }

    @FXML
    private void handleStatistics() {
        if (expenses.isEmpty()) {
            showAlert("Предупреждение", "Нет данных для отображения статистики!");
            return;
        }

        Stage statisticsStage = new Stage();
        statisticsStage.initModality(Modality.APPLICATION_MODAL);
        statisticsStage.setTitle("Статистика трат");

        VBox vbox = new VBox(15);
        vbox.setStyle("-fx-padding: 20; -fx-background-color: #f5f5f5;");

        // Общая сумма
        double totalAmount = expenses.stream()
                .mapToDouble(Expense::getAmount)
                .sum();

        Label totalLabelStats = new Label("Общая сумма трат: " + String.format("%.2f ₽", totalAmount));
        totalLabelStats.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");

        // Статистика по категориям
        Map<String, Double> categoryStats = expenses.stream()
                .collect(Collectors.groupingBy(
                        Expense::getCategory,
                        Collectors.summingDouble(Expense::getAmount)
                ));

        Label categoryLabel = new Label("Расходы по категориям:");
        categoryLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 0 5 0;");

        VBox categoryBox = new VBox(5);
        for (Map.Entry<String, Double> entry : categoryStats.entrySet()) {
            double percentage = (entry.getValue() / totalAmount) * 100;
            Label catLabel = new Label(String.format("%s: %.2f ₽ (%.1f%%)",
                    entry.getKey(), entry.getValue(), percentage));
            catLabel.setStyle("-fx-font-size: 12;");
            categoryBox.getChildren().add(catLabel);
        }

        // Комбо для выбора категории
        Label selectCatLabel = new Label("Статистика по выбранной категории:");
        selectCatLabel.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-padding: 10 0 5 0;");

        ComboBox<String> categorySelectCombo = new ComboBox<>();
        List<String> categories = new ArrayList<>(categoryStats.keySet());
        categorySelectCombo.setItems(FXCollections.observableArrayList(categories));

        Label selectedCategoryStats = new Label("");
        selectedCategoryStats.setStyle("-fx-font-size: 12;");

        categorySelectCombo.setOnAction(e -> {
            String selectedCat = categorySelectCombo.getValue();
            if (selectedCat != null) {
                double amount = categoryStats.get(selectedCat);
                double percentage = (amount / totalAmount) * 100;
                long count = expenses.stream()
                        .filter(exp -> exp.getCategory().equals(selectedCat))
                        .count();
                selectedCategoryStats.setText(String.format(
                        "Категория: %s\nСумма: %.2f ₽\nПроцент от общей суммы: %.1f%%\nКоличество трат: %d",
                        selectedCat, amount, percentage, count
                ));
            }
        });

        Button closeButton = new Button("Закрыть");
        closeButton.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-padding: 10 20;");
        closeButton.setOnAction(e -> statisticsStage.close());

        ScrollPane scrollPane = new ScrollPane();
        VBox contentBox = new VBox(10);
        contentBox.getChildren().addAll(
                totalLabelStats,
                categoryLabel,
                categoryBox,
                selectCatLabel,
                categorySelectCombo,
                selectedCategoryStats
        );
        scrollPane.setContent(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(400);

        vbox.getChildren().addAll(scrollPane, closeButton);

        Scene scene = new Scene(vbox, 500, 500);
        statisticsStage.setScene(scene);
        statisticsStage.show();
    }

    @FXML
    private void handleExport() {
        if (expenses.isEmpty()) {
            showAlert("Предупреждение", "Нет данных для экспорта!");
            return;
        }

        // Диалог выбора: все траты или по категории
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Экспорт в Excel");
        alert.setHeaderText("Выберите тип экспорта");
        alert.setContentText("Что вы хотите экспортировать?");

        ButtonType buttonAll = new ButtonType("Все траты");
        ButtonType buttonCategory = new ButtonType("По категории");
        ButtonType buttonCancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(buttonAll, buttonCategory, buttonCancel);

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            if (result.get() == buttonAll) {
                exportToExcel(expenses);
            } else if (result.get() == buttonCategory) {
                showCategoryExportDialog();
            }
        }
    }

    private void showCategoryExportDialog() {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setTitle("Выбор категории");

        VBox vbox = new VBox(15);
        vbox.setStyle("-fx-padding: 20;");

        Label label = new Label("Выберите категорию для экспорта:");
        ComboBox<String> categoryCombo = new ComboBox<>();

        Set<String> categories = expenses.stream()
                .map(Expense::getCategory)
                .collect(Collectors.toSet());
        categoryCombo.setItems(FXCollections.observableArrayList(categories));

        Button exportBtn = new Button("Экспортировать");
        exportBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");
        exportBtn.setOnAction(e -> {
            String selectedCat = categoryCombo.getValue();
            if (selectedCat != null) {
                List<Expense> categoryExpenses = expenses.stream()
                        .filter(exp -> exp.getCategory().equals(selectedCat))
                        .collect(Collectors.toList());
                exportToExcel(categoryExpenses);
                dialogStage.close();
            } else {
                showAlert("Ошибка", "Выберите категорию!");
            }
        });

        Button cancelBtn = new Button("Отмена");
        cancelBtn.setOnAction(e -> dialogStage.close());

        vbox.getChildren().addAll(label, categoryCombo, exportBtn, cancelBtn);

        Scene scene = new Scene(vbox, 300, 200);
        dialogStage.setScene(scene);
        dialogStage.showAndWait();
    }

    private void exportToExcel(List<Expense> expensesToExport) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить Excel файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel Files", "*.xlsx")
        );
        fileChooser.setInitialFileName("траты.xlsx");

        File file = fileChooser.showSaveDialog(expenseTable.getScene().getWindow());
        if (file != null) {
            try (Workbook workbook = new XSSFWorkbook()) {
                Sheet sheet = workbook.createSheet("Траты");

                // Создаем стиль для заголовка
                CellStyle headerStyle = workbook.createCellStyle();
                Font headerFont = workbook.createFont();
                headerFont.setBold(true);
                headerStyle.setFont(headerFont);

                // Заголовки
                Row headerRow = sheet.createRow(0);
                String[] columns = {"Дата", "Категория", "Описание", "Сумма (₽)"};
                for (int i = 0; i < columns.length; i++) {
                    org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                    cell.setCellValue(columns[i]);
                    cell.setCellStyle(headerStyle);
                }

                // Данные
                int rowNum = 1;
                for (Expense expense : expensesToExport) {
                    Row row = sheet.createRow(rowNum++);
                    row.createCell(0).setCellValue(expense.getDate().toString());
                    row.createCell(1).setCellValue(expense.getCategory());
                    row.createCell(2).setCellValue(expense.getDescription());
                    row.createCell(3).setCellValue(expense.getAmount());
                }

                // Итоговая строка
                Row totalRow = sheet.createRow(rowNum);
                totalRow.createCell(2).setCellValue("ИТОГО:");
                double total = expensesToExport.stream()
                        .mapToDouble(Expense::getAmount)
                        .sum();
                org.apache.poi.ss.usermodel.Cell totalCell = totalRow.createCell(3);
                totalCell.setCellValue(total);

                CellStyle totalStyle = workbook.createCellStyle();
                Font totalFont = workbook.createFont();
                totalFont.setBold(true);
                totalStyle.setFont(totalFont);
                totalCell.setCellStyle(totalStyle);

                // Автоширина колонок
                for (int i = 0; i < columns.length; i++) {
                    sheet.autoSizeColumn(i);
                }

                // Сохраняем файл
                try (FileOutputStream fileOut = new FileOutputStream(file)) {
                    workbook.write(fileOut);
                }

                showInfoAlert("Успех", "Данные успешно экспортированы в Excel!");

            } catch (IOException e) {
                showAlert("Ошибка", "Не удалось сохранить файл: " + e.getMessage());
            }
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfoAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}