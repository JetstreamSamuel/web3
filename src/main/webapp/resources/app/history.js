document.addEventListener("DOMContentLoaded", () => {
    const panel = document.getElementById("batch");
    if (!panel) return;

    const path = panel.dataset.context;
    const csrf = document.querySelector('#pointForm input[name="csrf"]').value;
    const refresh = document.getElementById("historyForm:refresh");
    const fileInput = document.getElementById("batchFile");
    const submit = document.getElementById("batchSubmit");
    const status = document.getElementById("batchStatus");
    const filename = document.getElementById("batchFileName");

    function showBatchStatus(text, error = false) {
        status.textContent = text;
        status.classList.toggle("is-error", error);
    }
    let timer;
    let pending = false;
    let queued = false;
    let key;

    function refreshHistory() {
        clearTimeout(timer);
        timer = setTimeout(() => {
            if (pending) {
                queued = true;
            } else {
                refresh.click();
            }
        }, 120);
    }

    window.historyRefreshEvent = event => {
        if (event.status === "begin") pending = true;
        if (event.status === "complete") {
            pending = false;
            if (queued) {
                queued = false;
                refreshHistory();
            }
        }
    };

    let reconnectDelay = 500;
    function connect() {
        const url = new URL(path + "/ws/history", location.href);
        url.protocol = location.protocol === "https:" ? "wss:" : "ws:";
        const socket = new WebSocket(url);
        socket.addEventListener("open", () => {
            reconnectDelay = 500;
            refreshHistory();
        });
        socket.addEventListener("message", event => {
            try {
                if (JSON.parse(event.data).type === "history-changed") refreshHistory();
            } catch {
                // На историю влияют только известные события.
            }
        });
        socket.addEventListener("close", async () => {
            try {
                const session = await fetch(path + "/api/session");
                if (session.status === 401) {
                    location.href = path + "/login.xhtml";
                    return;
                }
            } catch {
                // Сеть может быть временно недоступна.
            }
            setTimeout(connect, reconnectDelay);
            reconnectDelay = Math.min(reconnectDelay * 2, 10_000);
        });
    }

    fileInput.addEventListener("change", () => {
        key = undefined;
        const file = fileInput.files[0];
        filename.textContent = file ? file.name : "Файл не выбран";
        filename.title = file ? file.name : "";
        submit.disabled = !file;
        showBatchStatus("");
    });
    submit.addEventListener("click", async () => {
        const file = fileInput.files[0];
        if (!file || file.size > 256 * 1024) {
            showBatchStatus("Выбери JSON-файл размером до 256 КиБ.", true);
            return;
        }

        key ??= Array.from(crypto.getRandomValues(new Uint8Array(16)),
            byte => byte.toString(16).padStart(2, "0")).join("");
        submit.disabled = true;
        fileInput.disabled = true;
        showBatchStatus("Проверяем точки…");
        try {
            const response = await fetch(path + "/api/check", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "X-CSRF-Token": csrf,
                    "Idempotency-Key": key
                },
                body: file
            });
            if (response.status === 401) {
                location.href = path + "/login.xhtml";
                return;
            }
            const data = await response.json();
            if (!response.ok) throw new Error(data.error ?? "Не удалось выполнить проверку.");
            const hits = data.results.filter(point => point.hit).length;
            showBatchStatus(`Проверено: ${data.results.length}, попаданий: ${hits}.`);
            refreshHistory();
        } catch (error) {
            showBatchStatus(error.message, true);
        } finally {
            submit.disabled = !fileInput.files.length;
            fileInput.disabled = false;
        }
    });
    connect();
});