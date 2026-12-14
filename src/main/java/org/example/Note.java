package org.example;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Заметка, привязанная к определённой дате.
 * Содержимое - текст {@link String}. */
public class Note {

    private static final Logger log = LogManager.getLogger(Note.class);

    /** Уникальный id заметки. */
    private final String id;
    /** Дата, к которой привязана заметка. */
    private LocalDate date;
    /** Содержимое заметки. */
    private String text;
    /** Момент создания заметки для сортировки и нумерации в конкретной дате. */
    private final LocalDateTime createDate;
    /** Порядковый номер заметки в рамках дня (вычисляется при загрузке). */
    @JsonIgnore // Это поле не сохраняется в json
    private int number;

    /** Создаёт новую заметку со сгенерированным id и {@code createDate}.
     * @param date дата привязки, не {@code null}
     * @param text содержимое, не {@code null}
     * @throws IllegalArgumentException если любой из аргументов {@code null} */
    public Note(LocalDate date, String text) {
        this(UUID.randomUUID().toString(),
                date,
                text,
                LocalDateTime.now());
    }

    /** Полный конструктор класса {@link Note}, используется при десериализации json.
     * @param id уникальный id, не {@code null}
     * @param date дата привязки, не {@code null}
     * @param text текст заметки, не {@code null}
     * @param createDate момент создания, не {@code null}
     * @throws IllegalArgumentException если любой из аргументов {@code null} */
    @JsonCreator
    public Note(@JsonProperty("id") String id,
                @JsonProperty("date") LocalDate date,
                @JsonProperty("text") String text,
                @JsonProperty("createDate") LocalDateTime createDate) {
        this.id = Objects.requireNonNull(id, "id");
        this.date = Objects.requireNonNull(date, "date");
        this.text = Objects.requireNonNull(text, "text");
        this.createDate = Objects.requireNonNull(createDate, "createDate");
        log.debug("Создана заметка id={}, date={}", id, date);
    }

    /** Изменяет содержимое заметки.
     * @param newText новый текст, не {@code null}
     * @throws IllegalArgumentException если {@code newText == null} */
    public void updateText(String newText) {
        if (newText == null) {
            log.warn("Попытка записи null-содержимого для заметки id={}", id);
            throw new IllegalArgumentException("content не может быть null");
        }
        this.text = newText;
        log.debug("Обновлено содержимое заметки id={}", id);
    }

    /** Изменяет дату привязки заметки.
     * @param newDate новая дата, не {@code null}
     * @throws IllegalArgumentException если {@code newDate == null} */
    public void updateDate(LocalDate newDate) {
        if (newDate == null) {
            log.warn("Попытка записи null-даты для заметки id={}", id);
            throw new IllegalArgumentException("date не может быть null");
        }
        this.date = newDate;
        log.debug("Обновлена дата заметки id={} - {}", id, newDate);
    }

    public String getId() { return id; }

    public LocalDate getDate() { return date; }

    public String getText() { return text; }

    public LocalDateTime getCreateDate() { return createDate; }

    public int getNumber() { return number; }

    public void setNumber(int number) { this.number = number; }

    /** Сравнение по {@code id}: две заметки равны, только если совпадают id.
     * @param o объект для сравнения
     * @return {@code true}, если это заметка с тем же id */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Note other)) return false;
        return id.equals(other.id);
    }

    /** @return {@code int} хэш по {@code id} */
    @Override
    public int hashCode() {
        return id.hashCode();
    }

}