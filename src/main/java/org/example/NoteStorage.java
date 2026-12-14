package org.example;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.example.exceptions.StorageException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Хранилище заметок в json-файле.
 * Держит все заметки в памяти ({@code notes}), файл перезаписывается
 * после каждого изменения. Запись производится сначала во временный файл,
 * затем {@link Files#move} с заменой. */
public class NoteStorage {

    private static final Logger log = LogManager.getLogger(NoteStorage.class);

    /** Путь к файлу с заметками. */
    private final Path file;
    /** Маппер Jackson для сериализации и десериализации заметок в json.
     * Настроен на поддержку {@code LocalDate}, {@code LocalDateTime}. */
    private final ObjectMapper mapper;
    /** Список всех заметок, загруженных из файла в оперативную память.
     * Используется как кэш для быстрого поиска и фильтрации. */
    private final List<Note> notes = new ArrayList<>();

    /** Создает репозиторий, используя файл {@code notes.json} в рабочей директории. */
    public NoteStorage() {
        this(Path.of("notes.json"));
    }

    /** Полный конструктор класса {@link NoteStorage}.
     * @param file путь к json-файлу
     * @throws StorageException если файл существует, но не читается */
    public NoteStorage(Path file) {
        this.file = file.toAbsolutePath();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        load();
    }

    /** Читает файл в память, при отсутствии файла создает новый. */
    private void load() {
        if (!Files.exists(file)) {
            log.info("Файл {} отсутствует, начинаем с пустого списка", file);
            return;
        }
        try {
            List<Note> loaded = mapper.readValue(file.toFile(), new TypeReference<List<Note>>() {});
            notes.clear();
            notes.addAll(loaded);
            log.info("Загружено {} заметок из {}", notes.size(), file);
        } catch (IOException e) {
            log.error("Ошибка чтения {}: {}", file, e.getMessage());
            throw new StorageException("Не удалось прочитать файл заметок: " + file, e);
        }
    }

    /** Безопасно сохраняет список в файл. */
    public void save() {
        try {
            // Сначала происходит запись во временный файл
            // При ошибке записи в хранилище не попадет неполный текст
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), notes);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            log.debug("Сохранено {} заметок в {}", notes.size(), file);
        } catch (IOException e) {
            log.error("Ошибка записи {}: {}", file, e.getMessage());
            throw new StorageException("Не удалось сохранить заметки в файл: " + file, e);
        }
    }

    /** Поиск заметок, привязанных к данной дате.
     * @param date дата
     * @return {@code List<Note>} заметки за день, отсортированные по времени создания */
    public List<Note> findByDate(LocalDate date) {
        return notes.stream()
                .filter(n -> n.getDate().equals(date))
                .sorted(Comparator.comparing(Note::getCreateDate).thenComparing(Note::getId))
                .collect(Collectors.toList());
    }

    /** Поиск заметки по id
     * @param id
     * @return {@code Optional<Note>} заметка, если есть */
    public Optional<Note> findById(String id) {
        return notes.stream()
                .filter(n -> n.getId().equals(id))
                .findFirst();
    }

    /** Добавляет заметку в список заметок без записи в репозиторий.
     * @param note заметка для добавления */
    public void add(Note note) {
        notes.add(note);
        save();
    }

    public List<Note> getAllNotes() { return new ArrayList<>(notes); }

    /** Удаляет заметку по её id.
     * @param id
     * @return {@code true}, если заметка найдена и удалена */
    public boolean deleteById(String id) {
        Optional<Note> found = findById(id);
        if (found.isEmpty()) {
            log.info("Заметка id={} не найдена для удаления", id);
            return false;
        }
        notes.remove(found.get());
        save();
        return true;
    }

    /** Удаляет все заметки за указанную дату.
     * @param date дата */
    public void clearDate(LocalDate date) {
        boolean removed = notes.removeIf(n -> n.getDate().equals(date));
        if (removed) {
            save();
            log.info("Очищены заметки за {}", date);
        } else {
            log.info("За {} заметок не было", date);
        }
    }

    /** Полностью очищает хранилище - удаляет все заметки из файла. */
    public void clearAll() {
        notes.clear();
        save();
        log.info("Все заметки удалены");
    }
}