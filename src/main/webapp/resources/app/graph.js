document.addEventListener("DOMContentLoaded", () => {
    const byId = id => document.getElementById(id);

    function read(input) {
        const value = input ? input.value.trim() : "";
        return value.length <= 50 && /^[+-]?\d+(?:[.,]\d+)?$/.test(value)
            ? Number(value.replace(",", "."))
            : NaN;
    }

    function validR(r) {
        return r > 1 && r < 4;
    }

    function surface(canvas) {
        const ctx = canvas.getContext("2d");
        if (!ctx) return null;
        const cx = canvas.width / 2;
        const cy = canvas.height / 2;
        const edge = Math.min(cx, cy) - 13;
        const colors = ["#b590df", "#9463cf", "#7850b3"];

        function figures(r, unit, x, y, angle) {
            const size = r * unit;
            ctx.save();
            ctx.translate(x * unit, -y * unit);
            ctx.rotate(-angle * Math.PI / 180);
            ctx.strokeStyle = "#493166";
            ctx.lineWidth = 1.25;

            ctx.fillStyle = colors[0];
            ctx.fillRect(0, -size / 2, size, size / 2);
            ctx.strokeRect(0, -size / 2, size, size / 2);

            ctx.fillStyle = colors[1];
            ctx.beginPath();
            ctx.moveTo(-size, 0);
            ctx.lineTo(0, -size);
            ctx.lineTo(0, 0);
            ctx.closePath();
            ctx.fill();
            ctx.stroke();

            ctx.fillStyle = colors[2];
            ctx.beginPath();
            ctx.moveTo(0, 0);
            ctx.arc(0, 0, size, 0, Math.PI / 2);
            ctx.closePath();
            ctx.fill();
            ctx.stroke();
            ctx.restore();
        }

        function axes(unit, extent) {
            ctx.beginPath();
            ctx.moveTo(-edge, 0);
            ctx.lineTo(edge, 0);
            ctx.moveTo(0, -edge);
            ctx.lineTo(0, edge);
            const tick = Math.ceil(extent / 6);
            const labels = [];
            for (let i = -5; i <= 5; i++) {
                if (i === 0) continue;
                const value = i * tick;
                const n = value * unit;
                if (Math.abs(n) > edge - 5) continue;
                ctx.moveTo(n, -3);
                ctx.lineTo(n, 3);
                ctx.moveTo(-3, -n);
                ctx.lineTo(3, -n);
                labels.push([value, n]);
            }
            ctx.strokeStyle = "#332b3d";
            ctx.lineWidth = 1.1;
            ctx.stroke();

            ctx.font = "11px sans-serif";
            ctx.lineWidth = 2;
            ctx.strokeStyle = "#fff";
            ctx.fillStyle = "#352b41";
            for (const [value, n] of labels) {
                ctx.textAlign = "center";
                ctx.strokeText(value, n, 15);
                ctx.fillText(value, n, 15);
                ctx.textAlign = "right";
                ctx.strokeText(value, -7, -n + 4);
                ctx.fillText(value, -7, -n + 4);
            }
            ctx.textAlign = "left";
            ctx.fillText("X", edge, -8);
            ctx.fillText("Y", 7, -edge);
        }

        let scale;
        return {
            draw({ x, y, angle, r, point }) {
                const extent = Math.max(6, Math.abs(x) + 4.5, Math.abs(y) + 4.5);
                scale = Math.min(cx, cy) / extent;
                ctx.setTransform(1, 0, 0, 1, cx, cy);
                ctx.fillStyle = "#fff";
                ctx.fillRect(-cx, -cy, canvas.width, canvas.height);
                if (validR(r)) figures(r, scale, x, y, angle);
                axes(scale, extent);
                if (point) {
                    ctx.fillStyle = "#26193a";
                    ctx.beginPath();
                    ctx.arc(point.x * scale, -point.y * scale, 4, 0, 2 * Math.PI);
                    ctx.fill();
                }
            },
            pointAt(event) {
                const bounds = canvas.getBoundingClientRect();
                return {
                    x: ((event.clientX - bounds.left) * canvas.width / bounds.width - cx) / scale,
                    y: (cy - (event.clientY - bounds.top) * canvas.height / bounds.height) / scale
                };
            }
        };
    }

    const canvas = byId("pointPlot");
    if (canvas) {
        const plot = surface(canvas);
        const radios = [...document.getElementsByName("pointForm:x")];
        const yInput = byId("pointForm:y:input");
        const rInput = byId("pointForm:r");
        const submit = byId("pointForm:check");
        const message = byId("graphMessage");
        if (!plot || !radios.length || !yInput || !rInput || !submit || !message) return;

        function draw() {
            const selected = radios.find(input => input.checked);
            const y = read(yInput);
            const r = read(rInput);
            plot.draw({
                x: Number(canvas.dataset.shiftX) || 0,
                y: Number(canvas.dataset.shiftY) || 0,
                angle: Number(canvas.dataset.angle) || 0,
                r: rInput.value.trim() === "" ? Number(canvas.dataset.previewRadius) : r,
                point: selected && y > -3 && y < 5 ? {x: Number(selected.value), y} : null
            });
        }

        function validate(event) {
            const y = read(yInput);
            let input;
            if (!validR(read(rInput))) {
                message.textContent = "Введите R строго между 1 и 4.";
                input = rInput;
            } else if (!(y > -3 && y < 5)) {
                message.textContent = "Введите Y строго между −3 и 5.";
                input = yInput;
            } else if (!radios.some(radio => radio.checked)) {
                message.textContent = "Выберите X.";
                input = radios[0];
            } else {
                message.textContent = "";
                return;
            }
            event.preventDefault();
            event.stopImmediatePropagation();
            input.focus();
        }

        canvas.addEventListener("click", event => {
            if (!validR(read(rInput))) {
                message.textContent = "Введите R строго между 1 и 4.";
                rInput.focus();
                return;
            }
            const point = plot.pointAt(event);
            const nearest = radios.reduce((a, b) =>
                Math.abs(Number(b.value) - point.x) < Math.abs(Number(a.value) - point.x) ? b : a
            );
            nearest.checked = true;
            yInput.value = String(Math.max(-2.99, Math.min(4.99, Math.round(point.y * 100) / 100)));
            draw();
            submit.click();
        });

        submit.addEventListener("click", validate, true);
        submit.form.addEventListener("submit", validate, true);
        radios.forEach(radio => radio.addEventListener("change", draw));
        yInput.addEventListener("input", draw);
        rInput.addEventListener("input", () => {
            message.textContent = "";
            draw();
        });
        draw();
    }

    const draft = byId("draftPlot");
    if (draft) {
        const plot = surface(draft);
        const fields = ["shiftX", "shiftY", "angle"].map(name => byId("areaForm:" + name));
        const message = byId("draftGraphMessage");
        if (!plot || fields.some(input => !input) || !message) return;

        let transform = {x: 0, y: 0, angle: 0};
        function drawDraft() {
            const [x, y, angle] = fields.map(read);
            if (Math.abs(x) <= 1000 && Math.abs(y) <= 1000 && Math.abs(angle) <= 360) {
                transform = {x, y, angle};
                message.textContent = "";
            } else {
                message.textContent = "Предпросмотр обновится после корректного ввода.";
            }
            plot.draw({...transform, r: Number(draft.dataset.previewRadius)});
        }
        fields.forEach(input => input.addEventListener("input", drawDraft));
        drawDraft();
    }
});