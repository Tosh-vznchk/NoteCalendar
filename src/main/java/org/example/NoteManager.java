package org.example;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.exceptions.NoteNotFoundException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Класс для работы с заметками {@link Note} и их хранилищем {@link NoteStorage}. */
public class NoteManager {

    private static final Logger log = LogManager.getLogger(NoteManager.class);
    /** Репозиторий заметок. */
    private final NoteStorage storage;

    /** Конструктор класса {@link NoteManager}. */
    public NoteManager(NoteStorage storage) {
        this.storage = storage;
    }

    /** Возвращает список заметок за указанный день.
     * Сортировка (от старых к новым) выполняется внутри репозитория.
     * @param date дата
     * @return {@code List<Note>} список заметок (может быть пустым) */
    public List<Note> getNotesByDate(LocalDate date) {
        List<Note> notes = storage.findByDate(date); // Заметки уже отсортированы по времени

        for (int i = 0; i < notes.size(); i++) {
            notes.get(i).setNumber(i + 1);
        }

        return notes;
    }

    /** Создает заметку и добавляет ее в репозиторий.
     * @param date дата привязки
     * @param text текст заметки */
    public void createNote(LocalDate date, String text) {
        Note note = new Note(date, text);
        storage.add(note);
        log.info("Создана заметка на {}", date);
    }

    /** Проверка существования заметки, используется для ее изменения.
     * @param id
     * @return {@link Note} заметку, если она есть
     * @throws NoteNotFoundException, если заметка не найдена */
    private Note findNote(String id) {
        Optional<Note> noteOpt = storage.findById(id);
        if (noteOpt.isEmpty()) {
            throw new NoteNotFoundException(id);
        }
        return noteOpt.get();
    }

    /** Обновляет содержимое заметки.
     * @param id
     * @param newText новый текст
     * @throws NoteNotFoundException если заметка не найдена */
    public void updateNoteText(String id, String newText) {
        Note note = findNote(id);
        note.updateText(newText);
        storage.save();
        log.info("Обновлена заметка id={}", id);
    }

    /** Обновляет дату, к которой привязана заметка.
     * @param id
     * @param newDate новая дата
     * @throws NoteNotFoundException если заметка не найдена */
    public void updateNoteDate(String id, LocalDate newDate) {
        Note note = findNote(id);
        note.updateDate(newDate);
        storage.save();
        log.info("Изменена дата заметки id={} на {}", id, newDate);
    }

    public List<Note> getAllNotes() {
        return storage.getAllNotes();
    }

    /** Удаляет заметку по id
     * @param id
     * @throws NoteNotFoundException если заметка не найдена */
    public void deleteNote(String id) {
        boolean deleted = storage.deleteById(id);
        if (!deleted) {
            throw new NoteNotFoundException(id);
        }
        log.info("Удалена заметка id={}", id);
    }

    /** Стирает все заметки за данную дату.
     * @param date дата */
    public void clearDay(LocalDate date) {
        storage.clearDate(date);
        log.info("Очищен день {}", date);
    }

    /** Полностью очищает все хранилище. */
    public void clearAll() {
        storage.clearAll();
        log.info("Очищен весь репозиторий");
    }
}