package org.example;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.Month;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

/** Сервис для проверки, является ли день праздничным в РФ, и получения его названия. */
public class WhatHoliday {

    private static final Logger log = LogManager.getLogger(WhatHoliday.class);

    /** Шаблон URL для запроса к API. %s заменяется на дату в формате {@link dateFormat}. */
    private static final String apiUrl = "https://isdayoff.ru/%s?holiday=1";

    /** Формат даты, ожидаемый API (год, месяц, день без разделителей). */
    private static final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** HTTP-клиент для отправки запросов. */
    private final HttpClient httpClient = HttpClient.newHttpClient();

    /** Словарь фиксированных праздников (кроме новогодних каникул).
     * Используется для сопоставления даты и названия праздника. */
    private static final Map<MonthDay, String> HolidayNames = Map.of(
            MonthDay.of(Month.JANUARY, 7), "Рождество Христово",
            MonthDay.of(Month.FEBRUARY, 23), "День защитника Отечества",
            MonthDay.of(Month.MARCH, 8), "Международный женский день",
            MonthDay.of(Month.MAY, 1), "Праздник Весны и Труда",
            MonthDay.of(Month.MAY, 9), "День Победы",
            MonthDay.of(Month.JUNE, 12), "День России",
            MonthDay.of(Month.NOVEMBER, 4), "День народного единства"
    );

    /** Проверяет, является ли день праздничным, и возвращает его название.
     * @param date дата для проверки
     * @return {@link Optional} с названием праздника, если день является официальным
     *         праздником РФ. Пустой {@link Optional} в противном случае. */
    public Optional<String> getHolidayInfo(LocalDate date) {
        if (date == null) {
            log.warn("Запрошена информация о празднике для null-даты");
            return Optional.empty();
        }

        try {
            String response = requestApi(date);

            // API возвращает "8" только для официальных праздничных дней
            if ("8".equals(response)) {
                return holidayName(date);
            }

            return Optional.empty();

        } catch (java.net.ConnectException e) {
            return Optional.of("Ошибка: нет подключения к интернету");
        } catch (Exception e) {
            // Сюда попадут таймауты, 404, 500 и т.д.
            return Optional.of("Ошибка: сервер API недоступен");
        }
    }

    /** Отправляет HTTP-запрос к API isdayoff.ru для указанной даты.
     * @param date дата для запроса
     * @return {@link String} строка ответа от API
     * @throws Exception если произошла ошибка ввода-вывода или прерывание потока */
    private String requestApi(LocalDate date) throws Exception {
        String formattedDate = date.format(dateFormat);
        String url = String.format(apiUrl, formattedDate);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        log.debug("Отправка запроса к API: {}", url);
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        return response.body().trim();
    }

    /** Определяет название праздника по дате на основе словаря.
     * Вызывается только в том случае, если API подтвердило, что день является праздничным.
     * @param date дата праздника
     * @return {@link Optional} с названием праздника */
    private Optional<String> holidayName(LocalDate date) {
        // Новогодние каникулы: любой день в январе, кроме 7-го (Рождество)
        if (date.getMonth() == Month.JANUARY && date.getDayOfMonth() != 7) {
            return Optional.of("Новогодние выходные");
        }

        // Поиск в словаре фиксированных праздников
        String name = HolidayNames.get(MonthDay.from(date));
        if (name != null) {
            return Optional.of(name);
        }

        // Если вдруг API подтвердило праздник, но в словаре его нет
        return Optional.of("Праздничный день");
    }
}