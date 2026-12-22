package com.app.api;

import com.app.auth.SessionAccount;
import com.app.service.CheckService;
import com.app.service.IdempotencyConflict;
import jakarta.inject.Inject;
import jakarta.json.JsonException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AreaCheckServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(AreaCheckServlet.class.getName());
    private static final int MAX_BYTES = 256 * 1024;

    @Inject private CheckService checks;
    @Inject private SessionAccount account;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String type = request.getContentType();
        if (type == null || !"application/json".equalsIgnoreCase(type.split(";", 2)[0].strip())) {
            ApiResponse.error(response, 415, "Отправьте JSON в UTF-8 с Content-Type: application/json.");
            return;
        }

        if (request.getContentLengthLong() > MAX_BYTES) {
            ApiResponse.error(response, 413, "Размер JSON не должен превышать 256 КиБ.");
            return;
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BYTES + 1);
        if (body.length > MAX_BYTES) {
            ApiResponse.error(response, 413, "Размер JSON не должен превышать 256 КиБ.");
            return;
        }

        String key = request.getHeader("Idempotency-Key");
        if (key != null && !key.matches("[A-Za-z0-9._:-]{1,128}")) {
            ApiResponse.error(response, 400, "Недопустимый Idempotency-Key.");
            return;
        }

        try {
            var payload = AreaRequest.read(body);
            var result = checks.checkBatch(account.requireId(), payload.versionId(), payload.points(),
                    key, key == null ? null : payload.fingerprint());
            if (result.replayed()) response.setHeader("Idempotency-Replayed", "true");
            ApiResponse.json(response, 200, result.body());
        } catch (JsonException | ArithmeticException e) {
            ApiResponse.error(response, 400, "Некорректный JSON или тип числа.");
        } catch (IllegalArgumentException e) {
            ApiResponse.error(response, 400, e.getMessage());
        } catch (IdempotencyConflict e) {
            ApiResponse.error(response, 409, e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Не удалось выполнить пакетную проверку", e);
            if (!response.isCommitted()) ApiResponse.error(response, 500, "Проверка не сохранена.");
        }
    }
}