// Gráfico del reporte de stock (Etapa 4 - Parte B).
// Lee los datos de la tabla de movimientos (atributos data-*), así no hace falta JSON ni otro endpoint.
(function () {
    var canvas = document.getElementById('graficoMovimiento');
    if (!canvas) { return; }
    var aviso = document.getElementById('graficoAviso');

    if (typeof Chart === 'undefined') {            // CDN sin conexión: se oculta el gráfico, la tabla sigue visible
        canvas.style.display = 'none';
        if (aviso) { aviso.textContent = 'No se pudo cargar el gráfico (sin conexión al CDN). La tabla muestra los mismos datos.'; }
        return;
    }

    var filas = document.querySelectorAll('#tablaMovimiento tbody tr[data-nombre]');
    var etiquetas = [], entradas = [], salidas = [];
    for (var i = 0; i < filas.length && i < 10; i++) {          // ya vienen ordenadas por unidades movidas
        etiquetas.push(filas[i].getAttribute('data-nombre'));
        entradas.push(parseInt(filas[i].getAttribute('data-entradas'), 10) || 0);
        salidas.push(parseInt(filas[i].getAttribute('data-salidas'), 10) || 0);
    }
    if (etiquetas.length === 0) {
        canvas.style.display = 'none';
        if (aviso) { aviso.textContent = 'No hubo entradas ni salidas de stock en este periodo.'; }
        return;
    }

    new Chart(canvas, {
        type: 'bar',
        data: {
            labels: etiquetas,
            datasets: [
                { label: 'Entradas (compras)', data: entradas, backgroundColor: '#198754' },
                { label: 'Salidas (ventas)',   data: salidas,  backgroundColor: '#eaaa22' }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: { legend: { position: 'bottom' } },
            scales: { y: { beginAtZero: true, ticks: { precision: 0 }, title: { display: true, text: 'Unidades' } } }
        }
    });
})();
