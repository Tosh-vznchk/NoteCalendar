package org.example.exceptions;

/** Бросается при попытке изменить или удалить заметку,
 * которой нет в хранилище. */
public class NoteNotFoundException extends RuntimeException {

    public NoteNotFoundException(String id) {
        super("Заметка с id=" + id + " не найдена");
    }
}