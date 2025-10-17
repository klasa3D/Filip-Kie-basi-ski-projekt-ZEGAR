package com.example.zadanie;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class TeacherScheduleApp extends Application {

    private TableView<Lesson> lessonTable = new TableView<>();
    private ObservableList<Lesson> lessons = FXCollections.observableArrayList();
    private TableView<Duty> dutyTable = new TableView<>();
    private ObservableList<Duty> duties = FXCollections.observableArrayList();
    private Label timeLabel = new Label();
    private Label currentLessonLabel = new Label();
    private Label dutyStatusLabel = new Label();
    private Gson gson;
    private final String FILE_NAME = "schedule.json";
    private final String DUTY_FILE_NAME = "duties.json";
    private final Set<String> alertedDuties = new HashSet<>();

    private final Map<String, String> lessonTimes = new LinkedHashMap<>();

    {
        lessonTimes.put("Lekcja 0 (07:10-07:55)", "07:10-07:55");
        lessonTimes.put("Lekcja 1 (08:00-08:45)", "08:00-08:45");
        lessonTimes.put("Lekcja 2 (08:50-09:35)", "08:50-09:35");
        lessonTimes.put("Lekcja 3 (09:45-10:30)", "09:45-10:30");
        lessonTimes.put("Lekcja 4 (10:40-11:25)", "10:40-11:25");
        lessonTimes.put("Lekcja 5 (11:40-12:25)", "11:40-12:25");
        lessonTimes.put("Lekcja 6 (12:35-13:20)", "12:35-13:20");
        lessonTimes.put("Lekcja 7 (13:35-14:20)", "13:35-14:20");
        lessonTimes.put("Lekcja 8 (14:25-15:10)", "14:25-15:10");
        lessonTimes.put("Lekcja 9 (15:15-16:00)", "15:15-16:00");
        lessonTimes.put("Lekcja 10 (16:05-16:50)", "16:05-16:50");
        lessonTimes.put("Lekcja 11 (16:55-17:40)", "16:55-17:40");
        lessonTimes.put("Lekcja 12 (17:45-18:30)", "17:45-18:30");
    }

    @Override
    public void start(Stage stage) {

        gson = new GsonBuilder()
                .registerTypeAdapter(LocalTime.class, new TypeAdapter<LocalTime>() {
                    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
                    @Override
                    public void write(JsonWriter out, LocalTime value) throws java.io.IOException {
                        out.value(value.format(formatter));
                    }
                    @Override
                    public LocalTime read(JsonReader in) throws java.io.IOException {
                        return LocalTime.parse(in.nextString(), formatter);
                    }
                })
                .setPrettyPrinting()
                .create();

        loadLessons();
        loadDuties();

        VBox root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("📘 Plan nauczyciela");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #005cb8;");

        timeLabel.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-text-fill: #333;");
        currentLessonLabel.setStyle("-fx-font-size: 18px;");
        dutyStatusLabel.setStyle("-fx-font-size: 16px;");

        TableColumn<Lesson, String> numberCol = new TableColumn<>("Nr lekcji");
        numberCol.setCellValueFactory(d -> d.getValue().lessonNumberProperty());
        TableColumn<Lesson, String> dayCol = new TableColumn<>("Dzień");
        dayCol.setCellValueFactory(d -> d.getValue().dayProperty());
        TableColumn<Lesson, String> subjectCol = new TableColumn<>("Przedmiot");
        subjectCol.setCellValueFactory(d -> d.getValue().subjectProperty());

        subjectCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String subject, boolean empty) {
                super.updateItem(subject, empty);
                if (empty || subject == null) {
                    setText(null);
                    setStyle("");
                } else {
                    Lesson lesson = getTableView().getItems().get(getIndex());
                    String icon = subject.toLowerCase().contains("mobil") ? "📱"
                            : subject.toLowerCase().contains("desk") ? "💻" : "📘";
                    setText(icon + " " + subject + " (" + lesson.getClassName() + ")");
                    setStyle("-fx-text-fill: #005cb8; -fx-font-weight: bold;");
                }
            }
        });

        TableColumn<Lesson, String> timeCol = new TableColumn<>("Godziny");
        timeCol.setCellValueFactory(d -> d.getValue().timeProperty());
        TableColumn<Lesson, String> roomCol = new TableColumn<>("Sala");
        roomCol.setCellValueFactory(d -> d.getValue().roomProperty());
        TableColumn<Lesson, String> classCol = new TableColumn<>("Klasa");
        classCol.setCellValueFactory(d -> d.getValue().classNameProperty());

        lessonTable.getColumns().addAll(numberCol, dayCol, subjectCol, timeCol, roomCol, classCol);
        lessonTable.setItems(lessons);
        lessonTable.setPlaceholder(new Label("Brak lekcji"));

        Button addLessonBtn = new Button("➕ Dodaj lekcję");
        addLessonBtn.setOnAction(e -> openAddLessonWindow());
        Button removeLessonBtn = new Button("❌ Usuń lekcję");
        removeLessonBtn.setOnAction(e -> {
            Lesson selected = lessonTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                lessons.remove(selected);
                saveLessons();
            }
        });
        HBox lessonButtons = new HBox(10, addLessonBtn, removeLessonBtn);
        VBox lessonBoxVBox = new VBox(5, lessonTable, lessonButtons);

        TableColumn<Duty, String> dutyDayCol = new TableColumn<>("Dzień");
        dutyDayCol.setCellValueFactory(d -> d.getValue().dayProperty());
        TableColumn<Duty, String> dutyTimeCol = new TableColumn<>("Godzina");
        dutyTimeCol.setCellValueFactory(d -> d.getValue().timeProperty());
        TableColumn<Duty, String> dutyFloorCol = new TableColumn<>("Piętro");
        dutyFloorCol.setCellValueFactory(d -> d.getValue().floorProperty());

        dutyTable.getColumns().addAll(dutyDayCol, dutyTimeCol, dutyFloorCol);
        dutyTable.setItems(duties);
        dutyTable.setPlaceholder(new Label("Brak dyżurów"));

        Button addDutyBtn = new Button("➕ Dodaj dyżur");
        addDutyBtn.setOnAction(e -> openAddDutyWindow());
        Button removeDutyBtn = new Button("❌ Usuń dyżur");
        removeDutyBtn.setOnAction(e -> {
            Duty selected = dutyTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                duties.remove(selected);
                saveDuties();
            }
        });
        HBox dutyButtons = new HBox(10, addDutyBtn, removeDutyBtn);
        VBox dutyBoxVBox = new VBox(5, dutyButtons, dutyTable);

        VBox statusBox = new VBox(10, timeLabel, currentLessonLabel, dutyStatusLabel);
        statusBox.setPadding(new Insets(10));

        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateStatus()));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();

        root.getChildren().addAll(title, lessonBoxVBox, statusBox, dutyBoxVBox);

        Scene scene = new Scene(root, 1050, 700);
        stage.setScene(scene);
        stage.setTitle("Plan nauczyciela – autor: FK");
        stage.show();
    }

    private void updateStatus() {
        updateCurrentLesson();
        updateCurrentDuty();
    }

    private void updateCurrentLesson() {
        LocalTime now = LocalTime.now();
        DayOfWeek today = LocalDate.now().getDayOfWeek();
        timeLabel.setText(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")));

        Optional<Lesson> current = lessons.stream()
                .filter(l -> l.dayMatches(today))
                .filter(l -> l.isNow(now))
                .findFirst();

        if (current.isPresent()) {
            Lesson l = current.get();
            currentLessonLabel.setText("📚 Teraz: " + l.getSubject() + " z klasą " + l.getClassName() + " (sala " + l.getRoom() + ")");
            currentLessonLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
        } else if (today == DayOfWeek.SATURDAY || today == DayOfWeek.SUNDAY) {
            currentLessonLabel.setText("📅 W dniu dzisiejszym nie ma lekcji (weekend)");
            currentLessonLabel.setStyle("-fx-text-fill: #aa0000;");
        } else {
            currentLessonLabel.setText("🕒 Aktualnie nie trwa żadna lekcja");
            currentLessonLabel.setStyle("-fx-text-fill: #aa0000;");
        }
    }

    private void updateCurrentDuty() {
        LocalTime now = LocalTime.now();
        DayOfWeek today = LocalDate.now().getDayOfWeek();

        Optional<Duty> current = duties.stream()
                .filter(d -> d.dayMatches(today))
                .filter(d -> d.isNow(now))
                .findFirst();

        if (current.isPresent()) {
            Duty d = current.get();
            dutyStatusLabel.setText("🟢 Trwa dyżur na " + d.getFloor());
            dutyStatusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
        } else {
            Optional<Duty> upcoming = duties.stream()
                    .filter(d -> d.dayMatches(today))
                    .filter(d -> {
                        long minutes = java.time.Duration.between(now, d.getStart()).toMinutes();
                        return minutes > 0 && minutes <= 10;
                    })
                    .findFirst();

            if (upcoming.isPresent()) {
                Duty d = upcoming.get();
                long minutes = java.time.Duration.between(now, d.getStart()).toMinutes();
                String key = d.getDay() + "|" + d.getStart().toString() + "|" + d.getFloor();
                dutyStatusLabel.setText("🔔 Dyżur za " + minutes + " min (" + d.getFloor() + ")");
                dutyStatusLabel.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
                if (!alertedDuties.contains(key)) {
                    Alert a = new Alert(Alert.AlertType.INFORMATION);
                    a.setHeaderText("Przypomnienie o dyżurze");
                    a.setContentText("Dyżur za " + minutes + " min na " + d.getFloor());
                    a.show();
                    alertedDuties.add(key);
                }
            } else {
                dutyStatusLabel.setText("");
                if (java.time.LocalTime.now().getHour() == 0 && java.time.LocalTime.now().getMinute() == 0) alertedDuties.clear();
            }
        }
    }

    private void openAddLessonWindow() {
        Stage addStage = new Stage();
        addStage.setTitle("Dodaj lekcję");

        ComboBox<String> dayBox = new ComboBox<>(FXCollections.observableArrayList("Poniedziałek", "Wtorek", "Środa", "Czwartek", "Piątek"));
        ComboBox<String> lessonBox = new ComboBox<>(FXCollections.observableArrayList(lessonTimes.keySet()));
        TextField subjectField = new TextField();
        subjectField.setPromptText("Przedmiot");
        TextField classField = new TextField();
        classField.setPromptText("Klasa");
        TextField roomField = new TextField();
        roomField.setPromptText("Sala");

        Button saveBtn = new Button("💾 Zapisz lekcję");
        saveBtn.setOnAction(e -> {
            if (dayBox.getValue() == null || lessonBox.getValue() == null || subjectField.getText().isEmpty()) return;
            String time = lessonTimes.get(lessonBox.getValue());
            int num = new ArrayList<>(lessonTimes.keySet()).indexOf(lessonBox.getValue());
            Lesson l = new Lesson(dayBox.getValue(), subjectField.getText(), time, roomField.getText(), classField.getText(), num);
            insertLessonChronologically(l);
            saveLessons();
            addStage.close();
        });

        GridPane grid = new GridPane();
        grid.setVgap(10);
        grid.setHgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("Dzień:"), 0, 0);
        grid.add(dayBox, 1, 0);
        grid.add(new Label("Lekcja:"), 0, 1);
        grid.add(lessonBox, 1, 1);
        grid.add(new Label("Przedmiot:"), 0, 2);
        grid.add(subjectField, 1, 2);
        grid.add(new Label("Klasa:"), 0, 3);
        grid.add(classField, 1, 3);
        grid.add(new Label("Sala:"), 0, 4);
        grid.add(roomField, 1, 4);
        grid.add(saveBtn, 0, 5, 2, 1);

        addStage.setScene(new Scene(grid, 350, 300));
        addStage.show();
    }

    private void openAddDutyWindow() {
        Stage dutyStage = new Stage();
        dutyStage.setTitle("Dodaj dyżur");

        ComboBox<String> dayBox = new ComboBox<>(FXCollections.observableArrayList("Poniedziałek", "Wtorek", "Środa", "Czwartek", "Piątek"));
        TextField startField = new TextField();
        startField.setPromptText("Od (np. 10:30)");
        TextField endField = new TextField();
        endField.setPromptText("Do (np. 10:40)");
        TextField floorField = new TextField();
        floorField.setPromptText("Piętro / miejsce");

        Button saveBtn = new Button("💾 Zapisz dyżur");
        saveBtn.setOnAction(e -> {
            try {
                Duty d = new Duty(
                        dayBox.getValue(),
                        LocalTime.parse(startField.getText()),
                        LocalTime.parse(endField.getText()),
                        floorField.getText()
                );
                duties.add(d);
                saveDuties();
                dutyStage.close();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.WARNING, "Niepoprawny format danych!").showAndWait();
            }
        });

        VBox box = new VBox(10, dayBox, startField, endField, floorField, saveBtn);
        box.setPadding(new Insets(15));
        box.setAlignment(Pos.CENTER);

        dutyStage.setScene(new Scene(box, 300, 250));
        dutyStage.show();
    }

    private void insertLessonChronologically(Lesson newLesson) {
        int insertIndex = 0;
        for (; insertIndex < lessons.size(); insertIndex++) {
            Lesson l = lessons.get(insertIndex);
            int dayCompare = dayOfWeekValue(newLesson.getDay()) - dayOfWeekValue(l.getDay());
            if (dayCompare < 0) break;
            else if (dayCompare == 0 && newLesson.getStartTime() != null && l.getStartTime() != null) {
                if (newLesson.getStartTime().isBefore(l.getStartTime())) break;
            }
        }
        lessons.add(insertIndex, newLesson);
    }

    private int dayOfWeekValue(String day) {
        switch (day) {
            case "Poniedziałek": return 1;
            case "Wtorek": return 2;
            case "Środa": return 3;
            case "Czwartek": return 4;
            case "Piątek": return 5;
            default: return 0;
        }
    }

    private void saveLessons() {
        try (FileWriter writer = new FileWriter(FILE_NAME)) {
            List<Map<String, Object>> simple = new ArrayList<>();
            for (Lesson l : lessons) {
                Map<String, Object> m = new HashMap<>();
                m.put("day", l.getDay());
                m.put("subject", l.getSubject());
                m.put("time", l.getTime());
                m.put("room", l.getRoom());
                m.put("className", l.getClassName());
                m.put("lessonNumber", l.getLessonNumber());
                simple.add(m);
            }
            gson.toJson(simple, writer);
        } catch (Exception ignored) {}
    }

    private void loadLessons() {
        try (FileReader reader = new FileReader(FILE_NAME)) {
            Type listType = new TypeToken<List<Map<String, String>>>(){}.getType();
            List<Map<String, String>> raw = gson.fromJson(reader, listType);
            lessons.clear();
            if (raw != null) {
                for (Map<String, String> m : raw) {
                    Lesson l = new Lesson(
                            m.get("day"),
                            m.get("subject"),
                            m.get("time"),
                            m.get("room"),
                            m.get("className"),
                            Integer.parseInt(m.getOrDefault("lessonNumber","0"))
                    );
                    insertLessonChronologically(l);
                }
            }
        } catch (Exception ignored) {}
    }

    private void saveDuties() {
        try (FileWriter writer = new FileWriter(DUTY_FILE_NAME)) {
            List<Map<String, String>> simpleList = new ArrayList<>();
            for (Duty d : duties) {
                Map<String, String> map = new HashMap<>();
                map.put("day", d.getDay());
                map.put("start", d.getStart().toString());
                map.put("end", d.getEnd().toString());
                map.put("floor", d.getFloor());
                simpleList.add(map);
            }
            gson.toJson(simpleList, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadDuties() {
        try (FileReader reader = new FileReader(DUTY_FILE_NAME)) {
            Type listType = new TypeToken<List<Map<String, String>>>(){}.getType();
            List<Map<String, String>> rawList = gson.fromJson(reader, listType);
            duties.clear();
            if (rawList != null) {
                for (Map<String, String> map : rawList) {
                    try {
                        duties.add(new Duty(
                                map.get("day"),
                                LocalTime.parse(map.get("start")),
                                LocalTime.parse(map.get("end")),
                                map.get("floor")
                        ));
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            duties.clear();
        }
    }

    public static void main(String[] args) {
        launch();
    }
}