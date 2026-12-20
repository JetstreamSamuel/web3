document.addEventListener("DOMContentLoaded", () => {
    const canvas = document.getElementById("graph");
    const ctx = canvas.getContext("2d");
    const radios = [...document.getElementsByName("pointForm:x")];
    const yInput = document.getElementById("pointForm:y:input");
    const rInput = document.getElementById("pointForm:r");
    const checkButton = document.getElementById("pointForm:check");
    const message = document.getElementById("graphMessage");

    const center = canvas.width / 2;
    const step = 30;
    ctx.translate(center, center);

    function readNumber(input) {
        const text = input.value.trim();
        if (text.length > 50 || !/^[+-]?[0-9]+([.,][0-9]+)?$/.test(text)) {
            return NaN;
        }
        return Number(text.replace(",", "."));
    }

    function radiusIsValid(r) {
        return r > 1 && r < 4;
    }

    function drawArea(r) {
        const distance = r * step;
        ctx.fillStyle = "#d9c9f3";
        ctx.fillRect(0, -distance / 2, distance, distance / 2);

        ctx.beginPath();
        ctx.moveTo(-distance, 0);
        ctx.lineTo(0, -distance);
        ctx.lineTo(0, 0);
        ctx.closePath();
        ctx.fill();

        ctx.beginPath();
        ctx.moveTo(0, 0);
        ctx.arc(0, 0, distance, 0, Math.PI / 2);
        ctx.closePath();
        ctx.fill();
    }

    function draw() {
        ctx.fillStyle = "#fcfbff";
        ctx.fillRect(-center, -center, canvas.width, canvas.height);

        const r = readNumber(rInput);
        if (radiusIsValid(r)) {
            drawArea(r);
        }

        ctx.strokeStyle = "#e7e0f0";
        ctx.fillStyle = "#55495f";
        ctx.font = "12px sans-serif";
        ctx.beginPath();
        for (let i = -5; i <= 5; i++) {
            if (i === 0) continue;
            const offset = i * step;
            ctx.moveTo(offset, -center);
            ctx.lineTo(offset, center);
            ctx.moveTo(-center, -offset);
            ctx.lineTo(center, -offset);
            ctx.fillText(String(i), offset - 6, 15);
            ctx.fillText(String(i), 6, -offset + 4);
        }
        ctx.stroke();

        ctx.strokeStyle = "#55495f";
        ctx.beginPath();
        ctx.moveTo(-center, 0);
        ctx.lineTo(center, 0);
        ctx.moveTo(0, -center);
        ctx.lineTo(0, center);
        ctx.stroke();
        ctx.fillText("X", center - 14, -8);
        ctx.fillText("Y", 9, -center + 14);

        const selected = radios.find(radio => radio.checked);
        const y = readNumber(yInput);
        if (selected && y > -3 && y < 5) {
            ctx.fillStyle = "#6d43af";
            ctx.beginPath();
            ctx.arc(Number(selected.value) * step, -y * step, 4, 0, 2 * Math.PI);
            ctx.fill();
        }
    }

    canvas.addEventListener("click", event => {
        if (!radiusIsValid(readNumber(rInput))) {
            message.textContent = "Введите R строго между 1 и 4.";
            rInput.focus();
            return;
        }

        const bounds = canvas.getBoundingClientRect();
        const px = (event.clientX - bounds.left) * canvas.width / bounds.width;
        const py = (event.clientY - bounds.top) * canvas.height / bounds.height;
        const x = (px - center) / step;
        const y = (center - py) / step;

        const closest = radios.reduce((best, radio) =>
            Math.abs(Number(radio.value) - x) < Math.abs(Number(best.value) - x)
                ? radio : best
        );
        closest.checked = true;
        const roundedY = Math.round(y * 100) / 100;
        yInput.value = String(Math.max(-2.99, Math.min(4.99, roundedY)));
        rInput.value = rInput.value.trim();
        message.textContent = "";
        draw();
        checkButton.click();
    });

    radios.forEach(radio => radio.addEventListener("change", draw));
    yInput.addEventListener("input", draw);
    rInput.addEventListener("input", () => {
        message.textContent = "";
        draw();
    });
    draw();
});